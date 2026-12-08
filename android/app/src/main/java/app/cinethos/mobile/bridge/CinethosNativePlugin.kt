package app.cinethos.mobile.bridge

import app.cinethos.mobile.CinethosApplication
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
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
