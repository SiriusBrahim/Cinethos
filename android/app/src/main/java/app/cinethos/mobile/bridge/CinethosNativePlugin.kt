package app.cinethos.mobile.bridge

import app.cinethos.mobile.CinethosApplication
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

/**
 * Versioned boundary between the unchanged React UI and native Kotlin services.
 *
 * The first bridge increment is deliberately read-only: it proves that the
 * Capacitor WebView can reach the one Room database and can export the canonical
 * web-compatible document before any production writes are routed to Room.
 */
@CapacitorPlugin(name = "CinethosNative")
class CinethosNativePlugin : Plugin() {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @PluginMethod
    fun getCapabilities(call: PluginCall) {
        val app = activity.application as? CinethosApplication
        if (app == null) {
            call.reject("Cinethos native services are unavailable.")
            return
        }

        val features = JSArray()
            .put("room")
            .put("webBackupV4")
            .put("tmdbRepository")
            .put("nativeRecommendationEngine")

        call.resolve(
            JSObject()
                .put("bridgeVersion", BRIDGE_VERSION)
                .put("platform", "android")
                .put("databaseReady", app.database.isOpen)
                .put("tmdbConfigured", app.catalogGateway.isConfigured)
                .put("features", features)
        )
    }

    @PluginMethod
    fun exportDocument(call: PluginCall) {
        val app = activity.application as? CinethosApplication
        if (app == null) {
            call.reject("Cinethos native services are unavailable.")
            return
        }

        ioScope.launch {
            try {
                val dao = app.database.cinethosDao()
                val profiles = dao.getAllProfiles()
                check(profiles.isNotEmpty()) { "Dışa aktarılacak profil bulunamadı." }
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
                val result = JSObject()
                    .put("bridgeVersion", BRIDGE_VERSION)
                    .put("json", document)
                    .put("profileCount", bundles.size)
                    .put("itemCount", bundles.sumOf { it.items.size })
                activity.runOnUiThread { call.resolve(result) }
            } catch (error: Exception) {
                activity.runOnUiThread {
                    call.reject("Native data snapshot could not be created.", error)
                }
            }
        }
    }

    companion object {
        const val BRIDGE_VERSION = 1
    }
}
