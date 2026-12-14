package app.cinethos.mobile.data.migration

import android.content.Context
import java.io.File

/**
 * A1 — eski WebView deposunun varlığını tespit eder.
 *
 * Gerçek Android WebView profil yapısını dikkate alır:
 *  - app_webview/Default/Local Storage
 *  - app_webview/Default/IndexedDB
 *  - app_webview/Default/databases
 *  - app_webview/IndexedDB (eski sürümler)
 *  - app_webview_<suffix> alternatif profil dizinleri
 *
 * Göç yalnızca eski WebView verisi gerçekten varsa başlar; yeni kurulumda
 * boşuna WebView oluşturulmaz.
 */
object LegacyWebViewDataLocator {
    private val DATA_DIR_NAMES = setOf(
        "IndexedDB",
        "Local Storage",
        "databases",
        "Session Storage",
        "Cache"
    )

    fun exists(context: Context): Boolean {
        val dataDir = File(context.applicationInfo.dataDir)
        val candidates = dataDir.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("app_webview") }
            .orEmpty()
        if (candidates.isEmpty()) {
            return exists(File(dataDir, "app_webview"))
        }
        return candidates.any { exists(it) }
    }

    internal fun exists(webViewDir: File): Boolean {
        if (!webViewDir.isDirectory) return false
        // Doğrudan alt dizinler (eski yapı).
        if (DATA_DIR_NAMES.any { File(webViewDir, it).exists() && File(webViewDir, it).isDirectory }) {
            return true
        }
        // Profil dizinleri (Default, Profile 1, ...).
        val children = webViewDir.listFiles()?.filter { it.isDirectory } ?: return false
        return children.any { profile ->
            DATA_DIR_NAMES.any { name ->
                val candidate = File(profile, name)
                candidate.exists() && candidate.isDirectory
            }
        }
    }
}