package app.cinethos.mobile.data.migration

import android.content.Context
import java.io.File

/**
 * A1 — eski WebView deposunun varlığını tespit eder.
 *
 * Göç yalnızca eski WebView verisi gerçekten varsa başlatılır; yeni kurulumda
 * boşuna WebView oluşturulmaz ve testler etkilenmez.
 */
object LegacyWebViewDataLocator {
    fun exists(context: Context): Boolean =
        exists(File(context.applicationInfo.dataDir, "app_webview"))

    internal fun exists(webViewDir: File): Boolean {
        if (!webViewDir.isDirectory) return false
        return listOf("IndexedDB", "Local Storage", "databases").any { File(webViewDir, it).exists() }
    }
}
