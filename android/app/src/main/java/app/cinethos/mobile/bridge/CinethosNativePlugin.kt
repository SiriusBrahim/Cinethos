package app.cinethos.mobile.bridge

import app.cinethos.mobile.CinethosApplication
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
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
import org.json.JSONArray
import org.json.JSONTokener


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


    @PluginMethod
    fun readStage3Records(call: PluginCall) {
        val requestId = call.getString("requestId")
        val group = call.getString("group")
        val scopeId = call.getString("scopeId") ?: "global"
        val includeMissingProfile = call.getBoolean("includeMissingProfile", false) == true
        val app = activity.application as? CinethosApplication
        if (requestId.isNullOrBlank() || group !in STAGE3_GROUPS || app == null ||
            !scopeId.matches(Regex("[A-Za-z0-9_-]{1,100}")) ||
            (group in GLOBAL_ONLY_STAGE3_GROUPS && scopeId != "global")) {
            call.resolve(BridgeContract.failure("INVALID_PERSISTENCE_REQUEST", "Kalıcı veri isteği geçersiz.", requestId = requestId)); return
        }
        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                // Gerçek Room profiles tablosu tek doğruluk kaynağıdır. Tablo
                // doluysa JSON aynası değil, tablo okunur.
                if (group == "profiles") {
                    val profiles = dao.getAllProfiles()
                    if (profiles.isNotEmpty()) {
                        val json = JSONArray().put(
                            JSONObject()
                                .put("key", "profiles")
                                .put("payloadJson", Stage3ProfileRecords.encodeProfiles(profiles))
                        )
                        val data = JSObject().put("schemaVersion", 1).put("group", group)
                            .put("scopeId", scopeId).put("recordsJson", json.toString())
                        call.resolve(BridgeContract.success(data, requestId)); return@launch
                    }
                }
                if (group == "activeProfile") {
                    val active = dao.getMetadata("activeProfileId")
                    if (!active.isNullOrBlank() && dao.getProfile(active) != null) {
                        val json = JSONArray().put(
                            JSONObject().put("key", "activeProfile").put("payloadJson", JSONObject.quote(active))
                        )
                        val data = JSObject().put("schemaVersion", 1).put("group", group)
                            .put("scopeId", scopeId).put("recordsJson", json.toString())
                        call.resolve(BridgeContract.success(data, requestId)); return@launch
                    }
                }
                // Profil satırı eksikse normal okuma her zaman PROFILE_NOT_FOUND
                // döner; gruplar dolu olsa bile satır eksikliği gizlenmez. Kurtarma
                // planlayıcısı mevcut grupları `includeMissingProfile=true` ile
                // ayrıca okur; böylece dolu gruplar ezilmez.
                val profileRowMissing =
                    (group in PROFILE_STAGE3_GROUPS || scopeId != "global") && dao.getProfile(scopeId) == null
                if (profileRowMissing && !includeMissingProfile) {
                    call.resolve(BridgeContract.failure("PROFILE_NOT_FOUND", "İstenen profil bulunamadı.", requestId = requestId)); return@launch
                }
                val rows = dao.getStage3Records(group!!, scopeId)
                val json = JSONArray()
                rows.forEach { json.put(JSONObject().put("key", it.recordKey).put("payloadJson", it.payloadJson)) }
                val data = JSObject().put("schemaVersion", 1).put("group", group).put("scopeId", scopeId).put("recordsJson", json.toString())
                call.resolve(BridgeContract.success(data, requestId))
            } catch (_: Exception) {
                call.resolve(BridgeContract.failure("PERSISTENCE_READ_FAILED", "Kalıcı veriler okunamadı.", true, requestId))
            }
        }
    }

    private val STAGE3_GROUPS = setOf("profiles", "activeProfile", "savedItems", "preferences", "favoriteActors", "tombstones", "cinemaKunye", "uiPreferences", "offlineQueue", "surfacedHistory", "skipLog", "discoveryHistory", "tasteMap", "candidatePoolUserData", "stockUserData", "seriesIndexUserData", "appSettings")
    private val PROFILE_STAGE3_GROUPS = setOf("preferences", "favoriteActors", "tombstones", "savedItems", "skipLog", "discoveryHistory", "tasteMap")
    private val GLOBAL_ONLY_STAGE3_GROUPS = setOf("profiles", "activeProfile", "cinemaKunye", "offlineQueue", "surfacedHistory", "appSettings")


    @PluginMethod
    fun writeStage3Records(call: PluginCall) {
        val requestId = call.getString("requestId")
        val group = call.getString("group")
        val scopeId = call.getString("scopeId") ?: "global"
        val raw = call.getString("recordsJson")
        val app = activity.application as? CinethosApplication
        if (requestId.isNullOrBlank() || requestId.length > 120 || group !in STAGE3_GROUPS || app == null ||
            !scopeId.matches(Regex("[A-Za-z0-9_-]{1,100}")) || raw.isNullOrBlank() || raw.length > 2_000_000 ||
            (group in GLOBAL_ONLY_STAGE3_GROUPS && scopeId != "global")) {
            call.resolve(BridgeContract.failure("INVALID_PERSISTENCE_REQUEST", "Kalıcı veri yazma isteği geçersiz.", requestId = requestId)); return
        }
        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                if ((group in PROFILE_STAGE3_GROUPS || scopeId != "global") && dao.getProfile(scopeId) == null) {
                    call.resolve(BridgeContract.failure("PROFILE_NOT_FOUND", "İstenen profil bulunamadı.", requestId = requestId)); return@launch
                }
                val arr = JSONArray(raw)
                require(arr.length() <= 5000)
                val seen = mutableSetOf<String>()
                val now = System.currentTimeMillis()
                val records = (0 until arr.length()).map { i ->
                    val row = arr.getJSONObject(i)
                    val key = row.getString("key")
                    val payload = row.getString("payloadJson")
                    require(key.isNotBlank() && key.length <= 240 && seen.add(key) && payload.length <= 500_000)
                    JSONObject(payload)
                    Stage3RecordEntity(group!!, scopeId, key, payload, now)
                }
                // `profiles` yazımı gerçek Room profil satırlarını da oluşturur;
                // `activeProfile` yazımı Room metadata'sını da günceller. İkisi de
                // aynı transaction içinde yapılır.
                var profilesToUpsert: List<ProfileEntity> = emptyList()
                var activateProfileId: String? = null
                if (group == "profiles") {
                    require(records.size == 1 && records[0].recordKey == "profiles") { "PROFILE_SNAPSHOT_INVALID" }
                    profilesToUpsert = Stage3ProfileRecords.parseProfiles(records[0].payloadJson)
                } else if (group == "activeProfile") {
                    require(records.size == 1 && records[0].recordKey == "activeProfile") { "ACTIVE_PROFILE_INVALID" }
                    activateProfileId = Stage3ProfileRecords.parseActiveProfileId(records[0].payloadJson)
                }
                val operation = "write:$group:$scopeId"
                val result = JSONObject().put("schemaVersion", 1).put("group", group).put("scopeId", scopeId).put("recordCount", records.size).toString()
                val committed = dao.applyStage3Write(
                    requestId,
                    operation,
                    result,
                    group!!,
                    scopeId,
                    records,
                    profilesToUpsert = profilesToUpsert,
                    activateProfileId = activateProfileId
                )
                call.resolve(BridgeContract.success(JSObject(committed), requestId))
            } catch (e: IllegalArgumentException) {
                val code = when (e.message) {
                    "PROFILE_NOT_FOUND" -> "PROFILE_NOT_FOUND"
                    "PROFILE_SNAPSHOT_INVALID", "ACTIVE_PROFILE_INVALID" -> "INVALID_PERSISTENCE_REQUEST"
                    else -> "PERSISTENCE_WRITE_FAILED"
                }
                call.resolve(BridgeContract.failure(code, "Kalıcı veri yazılamadı.", code == "PERSISTENCE_WRITE_FAILED", requestId))
            } catch (e: IllegalStateException) {
                val code = if (e.message == "IDEMPOTENCY_CONFLICT") "IDEMPOTENCY_CONFLICT" else "PERSISTENCE_WRITE_FAILED"
                call.resolve(BridgeContract.failure(code, "Kalıcı veri yazılamadı.", code == "PERSISTENCE_WRITE_FAILED", requestId))
            } catch (_: Exception) {
                call.resolve(BridgeContract.failure("PERSISTENCE_WRITE_FAILED", "Kalıcı veri yazılamadı.", true, requestId))
            }
        }
    }

    /**
     * Tek Stage 3 kaydını siler. Aynı grup/kapsamdaki diğer kayıtlar korunur;
     * silme ve idempotency kaydı tek Room transaction'ında yazılır.
     */
    @PluginMethod
    fun deleteStage3Records(call: PluginCall) {
        val requestId = call.getString("requestId")
        val group = call.getString("group")
        val scopeId = call.getString("scopeId") ?: "global"
        val recordKey = call.getString("recordKey")
        val app = activity.application as? CinethosApplication
        if (requestId.isNullOrBlank() || requestId.length > 120 || group !in STAGE3_GROUPS || app == null ||
            !scopeId.matches(Regex("[A-Za-z0-9_-]{1,100}")) || recordKey.isNullOrBlank() || recordKey.length > 240 ||
            (group in GLOBAL_ONLY_STAGE3_GROUPS && scopeId != "global")) {
            call.resolve(BridgeContract.failure("INVALID_PERSISTENCE_REQUEST", "Kalıcı veri silme isteği geçersiz.", requestId = requestId)); return
        }
        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                if ((group in PROFILE_STAGE3_GROUPS || scopeId != "global") && dao.getProfile(scopeId) == null) {
                    call.resolve(BridgeContract.failure("PROFILE_NOT_FOUND", "İstenen profil bulunamadı.", requestId = requestId)); return@launch
                }
                val operation = "delete:$group:$scopeId:$recordKey"
                val result = JSONObject()
                    .put("schemaVersion", 1)
                    .put("group", group)
                    .put("scopeId", scopeId)
                    .put("recordKey", recordKey)
                    .toString()
                val committed = dao.applyStage3Delete(requestId, operation, result, group!!, scopeId, recordKey)
                call.resolve(BridgeContract.success(JSObject(committed), requestId))
            } catch (e: IllegalStateException) {
                val code = if (e.message == "IDEMPOTENCY_CONFLICT") "IDEMPOTENCY_CONFLICT" else "PERSISTENCE_WRITE_FAILED"
                call.resolve(BridgeContract.failure(code, "Kalıcı veri silinemedi.", code == "PERSISTENCE_WRITE_FAILED", requestId))
            } catch (_: Exception) {
                call.resolve(BridgeContract.failure("PERSISTENCE_WRITE_FAILED", "Kalıcı veri silinemedi.", true, requestId))
            }
        }
    }

    /**
     * Profil oluşturma/kayıt onarımı. `profilesJson` yalnızca Room'a eklenecek
     * eksik/yeni profil satırlarını içerir; mevcut profil satırları asla
     * upsert edilmez. Hedef grup kayıtları, gerçek Room satırlarından yeniden
     * kurulan `profiles`/`activeProfile` aynaları ve aktif profil tek
     * transaction'da yazılır. Hata halinde hiçbir satır kalmaz.
     */
    @PluginMethod
    fun createRoomProfile(call: PluginCall) {
        val requestId = call.getString("requestId")
        val profilesJson = call.getString("profilesJson")
        val activeProfileId = call.getString("activeProfileId")
        val initialRecordsJson = call.getString("initialRecordsJson") ?: "[]"
        val app = activity.application as? CinethosApplication
        if (requestId.isNullOrBlank() || requestId.length > 120 || app == null ||
            profilesJson.isNullOrBlank() || profilesJson.length > 2_000_000 ||
            activeProfileId.isNullOrBlank() || !activeProfileId.matches(Regex("[A-Za-z0-9_-]{1,100}")) ||
            initialRecordsJson.length > 2_000_000) {
            call.resolve(BridgeContract.failure("INVALID_PERSISTENCE_REQUEST", "Profil oluşturma isteği geçersiz.", requestId = requestId)); return
        }
        val profilesPayload = profilesJson
        val activeId = activeProfileId
        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                val targetProfiles = Stage3ProfileRecords.parseProfiles(profilesPayload, allowEmpty = true)
                val records = parseInitialRecords(initialRecordsJson)
                    .filterNot { it.groupName == "profiles" || it.groupName == "activeProfile" }
                require(targetProfiles.isNotEmpty() || records.isNotEmpty()) { "PROFILE_TARGET_EMPTY" }
                val committed = dao.registerProfilesWithRecords(
                    requestId,
                    targetProfiles,
                    activeId,
                    records
                )
                call.resolve(BridgeContract.success(JSObject(committed), requestId))
            } catch (e: IllegalArgumentException) {
                val code = if (e.message == "PROFILE_NOT_FOUND") "PROFILE_NOT_FOUND" else "PERSISTENCE_WRITE_FAILED"
                call.resolve(BridgeContract.failure(code, "Profil Room'a oluşturulamadı.", true, requestId))
            } catch (_: Exception) {
                call.resolve(BridgeContract.failure("PERSISTENCE_WRITE_FAILED", "Profil Room'a oluşturulamadı.", true, requestId))
            }
        }
    }

    /** `{group, scopeId, key, payloadJson}` listesini doğrulanmış Stage 3 satırlarına çevirir. */
    private fun parseInitialRecords(raw: String): List<Stage3RecordEntity> {
        val array = JSONArray(raw)
        require(array.length() <= 5000) { "INVALID_PERSISTENCE_REQUEST" }
        val now = System.currentTimeMillis()
        val seen = mutableSetOf<String>()
        return (0 until array.length()).map { index ->
            val row = array.getJSONObject(index)
            val group = row.getString("group")
            val scopeId = row.getString("scopeId")
            val key = row.getString("key")
            val payload = row.getString("payloadJson")
            require(group != "profiles" && group != "activeProfile") { "INVALID_PERSISTENCE_REQUEST" }
            require(group in STAGE3_GROUPS) { "INVALID_PERSISTENCE_REQUEST" }
            require(scopeId.matches(Regex("[A-Za-z0-9_-]{1,100}"))) { "INVALID_PERSISTENCE_REQUEST" }
            require(!(group in GLOBAL_ONLY_STAGE3_GROUPS && scopeId != "global")) { "INVALID_PERSISTENCE_REQUEST" }
            require(key.isNotBlank() && key.length <= 240 && payload.length <= 500_000) { "INVALID_PERSISTENCE_REQUEST" }
            require(seen.add("$group\u0000$scopeId\u0000$key")) { "INVALID_PERSISTENCE_REQUEST" }
            JSONTokener(payload).nextValue()
            Stage3RecordEntity(group, scopeId, key, payload, now)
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
                val snapshot = readRoomExportSnapshot(app.database, dao)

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
