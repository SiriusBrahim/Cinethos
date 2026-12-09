package app.cinethos.mobile.bridge

import app.cinethos.mobile.CinethosApplication
import app.cinethos.mobile.data.local.CinethosDatabase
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

/** Versioned, read-only boundary between React and native Kotlin services. */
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
                val profiles = dao.getAllProfiles()
                if (profiles.isEmpty()) {
                    activity.runOnUiThread {
                        call.resolve(BridgeContract.failure(
                            code = "NO_PROFILES",
                            message = "Dışa aktarılacak profil bulunamadı.",
                            requestId = requestId
                        ))
                    }
                    return@launch
                }

                val bundles = profiles.map { profile ->
                    ProfileBundle(
                        profile = profile,
                        items = dao.getSavedItemsForProfile(profile.profileId),
                        favoriteActors = dao.getFavoriteActorsForProfile(profile.profileId),
                        tombstones = dao.getTombstones(profile.profileId)
                    )
                }
                val activeProfileId = app.localRepository.activeProfileId()
                    ?.takeIf { id -> profiles.any { it.profileId == id } }
                    ?: profiles.first().profileId
                val document = CinethosBackupCodec.encode(
                    profiles = bundles,
                    activeProfileId = activeProfileId,
                    cinemaKunye = dao.getAllCinemaKunye(),
                    metadata = dao.getAllMetadata(),
                    nowIso = Instant.now().toString()
                )
                val data = JSObject()
                    .put("bridgeVersion", BridgeContract.VERSION)
                    .put("json", document)
                    .put("profileCount", bundles.size)
                    .put("itemCount", bundles.sumOf { it.items.size })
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
