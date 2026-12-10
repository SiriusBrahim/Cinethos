package app.cinethos.mobile.bridge

import app.cinethos.mobile.CinethosApplication
import app.cinethos.mobile.data.local.CinethosDatabase
import androidx.room.withTransaction
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.data.backup.BackupFailure
import app.cinethos.mobile.data.backup.BackupFailureCode
import app.cinethos.mobile.data.backup.BackupFileGateway
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec.ProfileBundle
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import org.json.JSONObject

/** Versioned, read-only boundary between React and native Kotlin services. */
private data class RoomExportSnapshot(
    val profiles: List<ProfileEntity>,
    val items: List<SavedItemEntity>,
    val favoriteActors: List<FavoriteActorEntity>,
    val tombstones: List<TombstoneEntity>,
    val cinemaKunye: List<CinemaKunyeEntity>,
    val metadata: List<DocumentMetadataEntity>,
    val activeProfileId: String
)

@CapacitorPlugin(name = "CinethosNative")
class CinethosNativePlugin : Plugin() {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @PluginMethod
    fun getCapabilities(call: PluginCall) {
        val app = activity.application as? CinethosApplication
        if (app == null) {
            call.resolve(BridgeContract.failure(
                code = "NATIVE_SERVICES_UNAVAILABLE",
                message = "Cinethos native services are unavailable.",
                requestId = call.getString("requestId")
            ))
            return
        }

        val features = JSArray()
        if (app.database.isOpen) features.put("local.room")
        features.put("local.snapshot.export")
        features.put("local.backup.inspect")
        features.put("local.backup.import")
        if (app.catalogGateway.isConfigured) features.put("tmdb.catalog")

        val data = JSObject()
            .put("bridgeVersion", BridgeContract.VERSION)
            .put("platform", "android")
            .put("databaseReady", app.database.isOpen)
            .put("databaseSchemaVersion", CinethosDatabase.SCHEMA_VERSION)
            .put("tmdbConfigured", app.catalogGateway.isConfigured)
            .put("features", features)
        call.resolve(BridgeContract.success(data, call.getString("requestId")))
    }

    /**
     * Direct TMDB read path for the bundled Android WebView. The web build uses
     * /api/tmdb on its server origin; an APK has no colocated Node server, so
     * requests must use the native client and its build-time credential.
     */
    @PluginMethod
    fun fetchTmdb(call: PluginCall) {
        val requestId = call.getString("requestId")
        val path = call.getString("path")?.trim()?.trimStart('/')
        val paramsJson = call.getString("paramsJson") ?: "{}"
        if (
            requestId.isNullOrBlank() ||
            path.isNullOrBlank() ||
            path.length > 200 ||
            !path.matches(Regex("[A-Za-z0-9_/-]+")) ||
            path.split('/').any { it == "." || it == ".." }
        ) {
            call.resolve(BridgeContract.failure("INVALID_TMDB_REQUEST", "TMDB isteği geçersiz.", requestId = requestId))
            return
        }
        val app = activity.application as? CinethosApplication
        if (app == null || !app.catalogGateway.isConfigured) {
            call.resolve(BridgeContract.failure("TMDB_NOT_CONFIGURED", "Android uygulamasında TMDB anahtarı yapılandırılmamış.", requestId = requestId))
            return
        }
        ioScope.launch {
            try {
                val paramsObject = JSONObject(paramsJson)
                require(paramsObject.length() <= 40) { "TMDB parametre sınırı aşıldı." }
                val params = linkedMapOf<String, String>()
                val keys = paramsObject.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    require(key.matches(Regex("[A-Za-z0-9_.-]{1,80}")) && key !in setOf("api_key", "access_token", "Authorization")) {
                        "TMDB parametresi geçersiz."
                    }
                    val value = paramsObject.opt(key)
                    require(value is String || value is Number || value is Boolean) { "TMDB parametre değeri geçersiz." }
                    params[key] = value.toString()
                }
                val json = app.tmdbApi.get(path, params)
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(
                        JSObject().put("json", json).put("source", "live"),
                        requestId
                    ))
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "TMDB_REQUEST_FAILED",
                        message = error.message ?: "TMDB verisi alınamadı.",
                        retryable = true,
                        requestId = requestId
                    ))
                }
            }
        }
    }

    @PluginMethod
    fun saveTextFile(call: PluginCall) {
        val requestId = call.getString("requestId")
        val fileName = call.getString("fileName")?.takeIf {
            it.matches(Regex("[A-Za-z0-9._-]{1,120}")) && !it.startsWith(".")
        }
        val content = call.getString("content")
        val mimeType = call.getString("mimeType") ?: "application/json"
        if (fileName == null || content == null || mimeType != "application/json") {
            call.resolve(BridgeContract.failure("INVALID_FILE_REQUEST", "Dosya kaydetme isteği geçersiz.", requestId = requestId))
            return
        }
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > 24 * 1024 * 1024) {
            call.resolve(BridgeContract.failure("FILE_SIZE_UNSUPPORTED", "Dosya boş veya 24 MiB sınırını aşıyor.", requestId = requestId))
            return
        }
        ioScope.launch {
            try {
                val savedLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Cinethos")
                    }
                    val resolver = activity.applicationContext.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("İndirme klasöründe dosya oluşturulamadı.")
                    try {
                        resolver.openOutputStream(uri, "w")?.use { it.write(bytes) }
                            ?: throw IllegalStateException("Dosya yazma akışı açılamadı.")
                        uri.toString()
                    } catch (error: Exception) {
                        resolver.delete(uri, null, null)
                        throw error
                    }
                } else {
                    val directory = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: throw IllegalStateException("Uygulama indirme klasörü kullanılamıyor.")
                    if (!directory.exists() && !directory.mkdirs()) throw IllegalStateException("İndirme klasörü oluşturulamadı.")
                    val file = File(directory, fileName)
                    file.writeBytes(bytes)
                    file.absolutePath
                }
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(
                        JSObject().put("fileName", fileName).put("savedLocation", savedLocation).put("byteLength", bytes.size),
                        requestId
                    ))
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "FILE_SAVE_FAILED",
                        message = error.message ?: "Dosya cihaza kaydedilemedi.",
                        retryable = true,
                        requestId = requestId
                    ))
                }
            }
        }
    }


    @PluginMethod
    fun inspectBackupDocument(call: PluginCall) {
        val requestId = call.getString("requestId")
        val app = activity.application as? CinethosApplication
        val content = call.getString("content")
        val fileName = call.getString("fileName")?.takeIf {
            it.matches(Regex("[A-Za-z0-9._-]{1,120}")) && !it.startsWith(".")
        }
        val mode = parseBackupMode(call.getString("mode"))
        val validation = validateBackupRequest(app, content, fileName, mode, requestId)
        if (validation != null) {
            call.resolve(validation)
            return
        }
        val json = content!!
        val name = fileName!!
        val importMode = mode!!
        val nativeApp = app!!
        ioScope.launch {
            try {
                val dao = nativeApp.database.cinethosDao()
                val service = JsonBackupService(nativeApp.database, dao, inlineBackupGateway(json))
                val preview = service.inspect("memory://$name", name, importMode).getOrThrow()
                val conflicts = JSArray()
                preview.conflicts.forEach { conflict ->
                    conflicts.put(
                        JSObject()
                            .put("profileId", conflict.profileId)
                            .put("mediaKey", conflict.mediaKey)
                            .put("localUpdatedAt", conflict.localUpdatedAt)
                            .put("tombstoneDeletedAt", conflict.tombstoneDeletedAt)
                    )
                }
                val data = JSObject()
                    .put("bridgeVersion", BridgeContract.VERSION)
                    .put("fileName", preview.fileName)
                    .put("version", preview.version)
                    .put("activeProfileId", preview.activeProfileId)
                    .put("exportedAt", preview.exportedAt)
                    .put("profileCount", preview.profileCount)
                    .put("itemCount", preview.itemCount)
                    .put("favoriteActorCount", preview.favoriteActorCount)
                    .put("tombstoneCount", preview.tombstoneCount)
                    .put("cinemaKunyeCount", preview.cinemaKunyeCount)
                    .put("currentProfileCount", preview.currentProfileCount)
                    .put("currentItemCount", preview.currentItemCount)
                    .put("currentCinemaKunyeCount", preview.currentCinemaKunyeCount)
                    .put("added", preview.added)
                    .put("updated", preview.updated)
                    .put("unchanged", preview.unchanged)
                    .put("removed", preview.removed)
                    .put("mode", preview.mode.name)
                    .put("conflicts", conflicts)
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(data, requestId))
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "BACKUP_INSPECT_FAILED",
                        message = error.message ?: "Yedek önizlemesi oluşturulamadı.",
                        requestId = requestId
                    ))
                }
            }
        }
    }

    @PluginMethod
    fun importBackupDocument(call: PluginCall) {
        val requestId = call.getString("requestId")
        val app = activity.application as? CinethosApplication
        val content = call.getString("content")
        val fileName = call.getString("fileName")?.takeIf {
            it.matches(Regex("[A-Za-z0-9._-]{1,120}")) && !it.startsWith(".")
        }
        val mode = parseBackupMode(call.getString("mode"))
        val confirmed = call.getBoolean("confirmed", false)
        val validation = validateBackupRequest(app, content, fileName, mode, requestId)
        if (validation != null) {
            call.resolve(validation)
            return
        }
        if (confirmed != true) {
            call.resolve(BridgeContract.failure(
                code = "CONFIRMATION_REQUIRED",
                message = "Room verisini değiştirmek için açık onay gerekli.",
                requestId = requestId
            ))
            return
        }
        val json = content!!
        val name = fileName!!
        val importMode = mode!!
        val nativeApp = app!!
        ioScope.launch {
            try {
                val dao = nativeApp.database.cinethosDao()
                val service = JsonBackupService(nativeApp.database, dao, inlineBackupGateway(json))
                val summary = service.import("memory://$name", importMode, confirmed = true).getOrThrow()
                val currentActive = nativeApp.localRepository.activeProfileId()
                val targetProfile = if (
                    importMode == CinethosBackupRepository.ImportMode.MERGE &&
                    currentActive != null && dao.getProfile(currentActive) != null
                ) currentActive else summary.activeProfileId
                if (dao.getProfile(targetProfile) != null) {
                    nativeApp.localRepository.selectProfile(targetProfile)
                }
                val data = JSObject()
                    .put("bridgeVersion", BridgeContract.VERSION)
                    .put("mode", summary.mode.name)
                    .put("profileCount", summary.profileCount)
                    .put("itemCount", summary.itemCount)
                    .put("favoriteActorCount", summary.favoriteActorCount)
                    .put("tombstoneCount", summary.tombstoneCount)
                    .put("cinemaKunyeCount", summary.cinemaKunyeCount)
                    .put("activeProfileId", summary.activeProfileId)
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(data, requestId))
                }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "BACKUP_IMPORT_FAILED",
                        message = error.message ?: "Room verisi içe aktarılamadı.",
                        requestId = requestId
                    ))
                }
            }
        }
    }

    private fun parseBackupMode(value: String?): CinethosBackupRepository.ImportMode? =
        when (value) {
            "MERGE" -> CinethosBackupRepository.ImportMode.MERGE
            "REPLACE_ALL" -> CinethosBackupRepository.ImportMode.REPLACE_ALL
            else -> null
        }

    private fun validateBackupRequest(
        app: CinethosApplication?,
        content: String?,
        fileName: String?,
        mode: CinethosBackupRepository.ImportMode?,
        requestId: String?
    ): JSObject? {
        val code: String
        val message: String
        when {
            app == null -> {
                code = "NATIVE_SERVICES_UNAVAILABLE"
                message = "Cinethos native services are unavailable."
            }
            requestId.isNullOrBlank() || content.isNullOrEmpty() || fileName == null || mode == null -> {
                code = "INVALID_BACKUP_REQUEST"
                message = "Yedek içe aktarma isteği geçersiz."
            }
            content!!.toByteArray(Charsets.UTF_8).size > 24 * 1024 * 1024 -> {
                code = "BACKUP_TOO_LARGE"
                message = "Yedek dosyası 24 MiB sınırını aşıyor."
            }
            else -> return null
        }
        return BridgeContract.failure(code, message, requestId = requestId)
    }

    private fun inlineBackupGateway(content: String): BackupFileGateway =
        object : BackupFileGateway {
            private val bytes = content.toByteArray(Charsets.UTF_8)

            override suspend fun readBytes(uri: String, maxBytes: Long): ByteArray {
                if (bytes.size.toLong() > maxBytes) {
                    throw BackupFailure(BackupFailureCode.TOO_LARGE, "Yedek dosyası izin verilen boyutu aşıyor.")
                }
                return bytes.copyOf()
            }

            override suspend fun writeBytes(uri: String, bytes: ByteArray) {
                throw BackupFailure(BackupFailureCode.WRITE_FAILED, "Bellek içi yedek köprüsü dosya yazmayı desteklemiyor.")
            }
        }

    @PluginMethod
    fun exportDocument(call: PluginCall) {
        val app = activity.application as? CinethosApplication
        if (app == null) {
            call.resolve(BridgeContract.failure(
                code = "NATIVE_SERVICES_UNAVAILABLE",
                message = "Cinethos native services are unavailable.",
                requestId = call.getString("requestId")
            ))
            return
        }

        val requestId = call.getString("requestId")
        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                // Read every backup-owned table under one SQLite read transaction.
                // Encode the immutable snapshot after the transaction closes.
                val snapshot = app.database.withTransaction {
                    val profiles = dao.getAllProfiles()
                    val metadata = dao.getAllMetadata()
                    RoomExportSnapshot(
                        profiles = profiles,
                        items = dao.getAllSavedItems(),
                        favoriteActors = dao.getAllFavoriteActors(),
                        tombstones = dao.getAllTombstones(),
                        cinemaKunye = dao.getAllCinemaKunye(),
                        metadata = metadata,
                        activeProfileId = metadata.firstOrNull { it.key == "activeProfileId" }?.value
                            ?.takeIf { id -> profiles.any { it.profileId == id } }
                            ?: profiles.firstOrNull()?.profileId.orEmpty()
                    )
                }

                if (snapshot.profiles.isEmpty()) {
                    val hasOrphanedData = snapshot.items.isNotEmpty() ||
                        snapshot.favoriteActors.isNotEmpty() ||
                        snapshot.tombstones.isNotEmpty() ||
                        snapshot.cinemaKunye.isNotEmpty() ||
                        snapshot.metadata.isNotEmpty()
                    if (hasOrphanedData) {
                        throw IllegalStateException("Room has backup data without a profile; refusing an incomplete empty snapshot.")
                    }
                    // Empty Room is valid before migration. Do not synthesize a profile.
                    val emptyDocument = JSObject()
                        .put("version", 4)
                        .put("schemaVersion", 3)
                        .put("engineVersion", "")
                        .put("activeProfileId", "")
                        .put("snapshotKind", "room-state-snapshot")
                        .put("importable", false)
                        .put("profiles", JSArray())
                        .put("cinemaKunye", JSObject()
                            .put("schemaVersion", 1)
                            .put("updatedAt", "")
                            .put("entries", JSObject()))
                        .put("exportedAt", Instant.now().toString())
                    val data = JSObject()
                        .put("bridgeVersion", BridgeContract.VERSION)
                        .put("json", emptyDocument.toString())
                        .put("profileCount", 0)
                        .put("itemCount", 0)
                    activity.runOnUiThread {
                        call.resolve(BridgeContract.success(data, requestId))
                    }
                    return@launch
                }

                val bundles = snapshot.profiles.map { profile ->
                    ProfileBundle(
                        profile = profile,
                        items = snapshot.items.filter { it.profileId == profile.profileId },
                        favoriteActors = snapshot.favoriteActors.filter { it.profileId == profile.profileId },
                        tombstones = snapshot.tombstones.filter { it.profileId == profile.profileId }
                    )
                }
                val bundledItemCount = bundles.sumOf { it.items.size }
                val bundledActorCount = bundles.sumOf { it.favoriteActors.size }
                val bundledTombstoneCount = bundles.sumOf { it.tombstones.size }
                if (
                    bundledItemCount != snapshot.items.size ||
                    bundledActorCount != snapshot.favoriteActors.size ||
                    bundledTombstoneCount != snapshot.tombstones.size
                ) {
                    throw IllegalStateException("Room contains records without a matching profile; refusing an incomplete snapshot.")
                }
                val document = CinethosBackupCodec.encode(
                    profiles = bundles,
                    activeProfileId = snapshot.activeProfileId,
                    cinemaKunye = snapshot.cinemaKunye,
                    metadata = snapshot.metadata,
                    nowIso = Instant.now().toString()
                )
                val data = JSObject()
                    .put("bridgeVersion", BridgeContract.VERSION)
                    .put("json", document)
                    .put("profileCount", bundles.size)
                    .put("itemCount", snapshot.items.size)
                activity.runOnUiThread {
                    call.resolve(BridgeContract.success(data, requestId))
                }
            } catch (_: Exception) {
                activity.runOnUiThread {
                    call.resolve(BridgeContract.failure(
                        code = "SNAPSHOT_EXPORT_FAILED",
                        message = "Native data snapshot could not be created.",
                        retryable = true,
                        requestId = requestId
                    ))
                }
            }
        }
    }
}
