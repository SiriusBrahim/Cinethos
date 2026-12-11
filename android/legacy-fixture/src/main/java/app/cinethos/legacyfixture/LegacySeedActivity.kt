package app.cinethos.legacyfixture

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream
import java.io.File

/**
 * Round 16 — eski `https://localhost` origin'ine gerçek WebView ile veri yazar.
 * Veri yazıldıktan ve WebView yok edildikten sonra `files/legacy-seed.done`
 * dosyası oluşturulur; CI bu dosyayı bekler.
 */
class LegacySeedActivity : Activity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        webView.addJavascriptInterface(Bridge(), BRIDGE)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                if (!request.url.toString().startsWith("$ORIGIN/")) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        404,
                        "Not Found",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                val html = "<!doctype html><meta charset=\"utf-8\"><body>legacy seed</body>"
                return WebResourceResponse(
                    "text/html",
                    "utf-8",
                    ByteArrayInputStream(html.toByteArray(Charsets.UTF_8))
                )
            }

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(SCRIPT, null)
            }
        }
        webView.loadUrl("$ORIGIN/legacy-seed-${System.nanoTime()}.html")
    }

    override fun onDestroy() {
        runCatching { webView.destroy() }
        super.onDestroy()
    }

    private inner class Bridge {
        @JavascriptInterface
        fun done(value: String) {
            runOnUiThread {
                val marker = File(filesDir, MARKER_FILE)
                runCatching { webView.stopLoading() }
                runCatching { webView.destroy() }
                marker.writeText(value)
                finish()
            }
        }
    }

    private companion object {
        const val ORIGIN = "https://localhost"
        const val BRIDGE = "CinethosLegacySeed"
        const val MARKER_FILE = "legacy-seed.done"

        val SCRIPT = """
            (function () {
              try {
                localStorage.clear();
                localStorage.setItem('cinetrack.profiles.v1', JSON.stringify([
                  { id: 'profile-alpha', name: 'Alpha' },
                  { id: 'profile-beta', name: 'Beta' }
                ]));
                localStorage.setItem('cinetrack.activeProfile.v1', 'profile-beta');
                localStorage.setItem('cinetrack.profile.profile-alpha.watchlist.v1', JSON.stringify([
                  { id: 603, media_type: 'movie', title: 'The Matrix', status: 'watchlist', personal_rating: 8.5, updatedAt: '2025-01-01T00:00:00.000Z' },
                  { id: 1399, media_type: 'tv', title: 'Game of Thrones', status: 'completed' }
                ]));
                localStorage.setItem('cinetrack.profile.profile-alpha.preferences.v1', JSON.stringify({
                  disliked: ['tv:1399'], hidden: ['movie:680'], providers: [8], mood: 'merak'
                }));
                localStorage.setItem('cinetrack_fav_actors_profile-alpha', JSON.stringify([
                  { id: 6193, name: 'Fixture Actor One', profile_path: null }
                ]));
                localStorage.setItem('cinetrack.profile.profile-beta.watchlist.v1', '[]');
                localStorage.setItem('cinetrack_deleted_keys_profile-beta', JSON.stringify({
                  'movie:999': '2025-01-02T00:00:00.000Z'
                }));
                window.$BRIDGE.done('ready');
              } catch (error) {
                window.$BRIDGE.done('error:' + String(error));
              }
            })();
        """.trimIndent()
    }
}
