package app.cinethos.mobile.data.migration

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume

/**
 * A1 — eski Capacitor WebView deposunu okur.
 *
 * Capacitor varsayılan origin'i `https://localhost`'tur. Aynı origin'de
 * yüklenen bir sonda sayfası eski `localStorage` verisini okuyabilir; veri
 * JavaScript köprüsüyle String olarak geri gelir.
 *
 * Not: cihaz/emülatörde doğrulanmamıştır (NOT RUN). Origin farklıysa (ör.
 * eski sürüm `http://localhost` kullandıysa) okuma boş döner ve göç
 * atlanır; bu durumda kullanıcı eski uygulamadan indirdiği JSON yedeğini
 * içe aktarır.
 */
class LegacyWebStorageReader(private val context: Context) {

    // JS yalnızca kendi sonda sayfamızda çalışır; sayfa shouldInterceptRequest ile
    // sabit URL'den servis edilir, dosya/içerik erişimi kapalıdır ve dış istekler
    // engellenir. Eski localStorage'ı okumak için JavaScript zorunludur.
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun read(): Map<String, String> = suspendCancellableCoroutine { continuation ->
        val main = Handler(Looper.getMainLooper())
        main.post {
            val webView = WebView(context)
            var finished = false

            fun finish(values: Map<String, String>) {
                if (finished) return
                finished = true
                runCatching { webView.destroy() }
                if (continuation.isActive) continuation.resume(values)
            }

            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.settings.allowFileAccess = false
            webView.settings.allowContentAccess = false
            webView.settings.javaScriptCanOpenWindowsAutomatically = false
            webView.addJavascriptInterface(object {
                @JavascriptInterface
                fun post(json: String) {
                    finish(parseDump(json))
                }
            }, BRIDGE_NAME)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (!request.url.toString().startsWith(PROBE_URL)) {
                        // Sonda sayfası dış kaynak yüklemez; dış istekleri kapat.
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            404,
                            "Not Found",
                            emptyMap(),
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    return WebResourceResponse(
                        "text/html",
                        "utf-8",
                        ByteArrayInputStream(PROBE_HTML.toByteArray(Charsets.UTF_8))
                    )
                }

                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(DUMP_SCRIPT, null)
                }
            }
            webView.loadUrl(PROBE_URL)
        }
    }

    companion object {
        internal const val BRIDGE_NAME = "CinethosLegacyBridge"
        internal const val PROBE_URL = "https://localhost/__cinethos_legacy_probe"

        internal fun parseDump(json: String): Map<String, String> {
            val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
            val storage = root.optJSONObject("localStorage") ?: return emptyMap()
            val result = linkedMapOf<String, String>()
            val keys = storage.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = storage.opt(key)
                if (value is String) result[key] = value
            }
            return result
        }

        private val PROBE_HTML = """
            <!doctype html><meta charset="utf-8"><script>
            (function () {
              try {
                var out = {};
                for (var i = 0; i < localStorage.length; i++) {
                  var key = localStorage.key(i);
                  out[key] = localStorage.getItem(key);
                }
                window.$BRIDGE_NAME.post(JSON.stringify({ localStorage: out }));
              } catch (error) {
                window.$BRIDGE_NAME.post(JSON.stringify({ localStorage: {}, error: String(error) }));
              }
            })();
            </script>
        """.trimIndent()

        private const val DUMP_SCRIPT = "void 0"
    }
}
