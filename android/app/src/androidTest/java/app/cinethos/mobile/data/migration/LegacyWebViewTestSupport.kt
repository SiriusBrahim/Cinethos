package app.cinethos.mobile.data.migration

import android.app.Instrumentation
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Round 16 — gerçek Android WebView üzerinde `https://localhost` origin'ine
 * yazan/okuyan yardımcı. Robolectric kullanmaz; cihaz WebView motoru çalışır.
 *
 * Her işlem kendi WebView'ini oluşturur ve iş bitince yok eder. Böylece
 * "WebView kapatılıp yeniden açıldığında veri kalıcı mı" sorusu gerçek
 * yeniden oluşturma ile sınanır.
 */
internal class LegacyWebViewTestSupport(
    private val instrumentation: Instrumentation,
    private val context: Context
) {
    companion object {
        const val ORIGIN = "https://localhost"
        private const val SEED_BRIDGE = "CinethosSeedBridge"
        private const val READ_BRIDGE = "CinethosReadBridge"

        /** localStorage yazımının disk kuyruğuna işlenmesi için kısa bekleme. */
        private const val SETTLE_MS = 2_000L
        private const val DESTROY_SETTLE_MS = 750L
        private const val TIMEOUT_SECONDS = 30L

        fun pageResponse(body: String): WebResourceResponse =
            WebResourceResponse(
                "text/html",
                "utf-8",
                ByteArrayInputStream(body.toByteArray(Charsets.UTF_8))
            )

        fun notFound(): WebResourceResponse = WebResourceResponse(
            "text/plain",
            "utf-8",
            404,
            "Not Found",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0))
        )

        fun writeScript(values: Map<String, String>, bridge: String): String {
            val calls = values.entries.joinToString("\n") { (key, value) ->
                "localStorage.setItem(${JSONObject.quote(key)}, ${JSONObject.quote(value)});"
            }
            return """
                (function () {
                  try {
                    localStorage.clear();
                    $calls
                    window.$bridge.post(JSON.stringify({ ok: true }));
                  } catch (error) {
                    window.$bridge.post(JSON.stringify({ ok: false, error: String(error) }));
                  }
                })();
            """.trimIndent()
        }

        fun readScript(bridge: String): String = """
            (function () {
              try {
                var out = {};
                for (var i = 0; i < localStorage.length; i++) {
                  var key = localStorage.key(i);
                  out[key] = localStorage.getItem(key);
                }
                window.$bridge.post(JSON.stringify({ ok: true, localStorage: out }));
              } catch (error) {
                window.$bridge.post(JSON.stringify({ ok: false, error: String(error) }));
              }
            })();
        """.trimIndent()
    }

    fun seed(values: Map<String, String>) {
        val latch = CountDownLatch(1)
        val failure = AtomicReference<String?>(null)
        val webViewRef = AtomicReference<WebView?>(null)

        instrumentation.runOnMainSync {
            val webView = WebView(context)
            webViewRef.set(webView)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.addJavascriptInterface(
                object : Any() {
                    @JavascriptInterface
                    fun post(json: String) {
                        val root = runCatching { JSONObject(json) }.getOrNull()
                        if (root?.optBoolean("ok") != true) {
                            failure.set(root?.optString("error") ?: "seed başarısız")
                        }
                        latch.countDown()
                    }
                },
                SEED_BRIDGE
            )
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (!request.url.toString().startsWith("$ORIGIN/")) return notFound()
                    return pageResponse("<!doctype html><meta charset=\"utf-8\"><body>seed</body>")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(writeScript(values, SEED_BRIDGE), null)
                }
            }
            webView.loadUrl("$ORIGIN/standalone-seed-${System.nanoTime()}.html")
        }

        check(latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "WebView seed zaman aşımı" }
        failure.get()?.let { throw IllegalStateException("WebView seed hatası: $it") }
        // Chromium localStorage yazımını geri planda diske işler; yeni WebView
        // açılmadan önce kısa süre beklenir.
        Thread.sleep(SETTLE_MS)
        instrumentation.runOnMainSync { webViewRef.getAndSet(null)?.destroy() }
        Thread.sleep(DESTROY_SETTLE_MS)
    }

    fun read(): Map<String, String> {
        val latch = CountDownLatch(1)
        val failure = AtomicReference<String?>(null)
        val dump = AtomicReference<Map<String, String>>(emptyMap())
        val webViewRef = AtomicReference<WebView?>(null)

        instrumentation.runOnMainSync {
            val webView = WebView(context)
            webViewRef.set(webView)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.addJavascriptInterface(
                object : Any() {
                    @JavascriptInterface
                    fun post(json: String) {
                        val root = runCatching { JSONObject(json) }.getOrNull()
                        if (root?.optBoolean("ok") != true) {
                            failure.set(root?.optString("error") ?: "read başarısız")
                            latch.countDown()
                            return
                        }
                        val storage = root.optJSONObject("localStorage") ?: JSONObject()
                        val result = linkedMapOf<String, String>()
                        val keys = storage.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            result[key] = storage.optString(key)
                        }
                        dump.set(result)
                        latch.countDown()
                    }
                },
                READ_BRIDGE
            )
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (!request.url.toString().startsWith("$ORIGIN/")) return notFound()
                    return pageResponse("<!doctype html><meta charset=\"utf-8\"><body>read</body>")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(readScript(READ_BRIDGE), null)
                }
            }
            webView.loadUrl("$ORIGIN/standalone-read-${System.nanoTime()}.html")
        }

        check(latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "WebView read zaman aşımı" }
        failure.get()?.let { throw IllegalStateException("WebView read hatası: $it") }
        instrumentation.runOnMainSync { webViewRef.getAndSet(null)?.destroy() }
        Thread.sleep(DESTROY_SETTLE_MS)
        return dump.get()
    }

    /** Tüm origin verisini temizler; testler arasında kirli localStorage bırakmaz. */
    fun clearAllStorage() {
        val cleared = AtomicBoolean(false)
        val latch = CountDownLatch(1)
        val webViewRef = AtomicReference<WebView?>(null)
        instrumentation.runOnMainSync {
            val webView = WebView(context)
            webViewRef.set(webView)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.addJavascriptInterface(
                object : Any() {
                    @JavascriptInterface
                    fun post(@Suppress("UNUSED_PARAMETER") value: String) {
                        if (cleared.compareAndSet(false, true)) latch.countDown()
                    }
                },
                READ_BRIDGE
            )
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (!request.url.toString().startsWith("$ORIGIN/")) return notFound()
                    return pageResponse("<!doctype html><meta charset=\"utf-8\"><body>clear</body>")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(
                        "(function(){localStorage.clear();window.$READ_BRIDGE.post('ok');})();",
                        null
                    )
                }
            }
            webView.loadUrl("$ORIGIN/standalone-clear-${System.nanoTime()}.html")
        }
        // Ana iş parçacığı bloke edilmez; aksi halde onPageFinished hiç çalışmaz.
        latch.await(10, TimeUnit.SECONDS)
        instrumentation.runOnMainSync { webViewRef.getAndSet(null)?.destroy() }
    }

    /** Testin ana iş parçacığında çalışması gereken küçük yardımcı. */
    fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    fun mainHandler(): Handler = Handler(Looper.getMainLooper())
}

/**
 * `destroy()` / `stopLoading()` çağrılarını sayan gerçek WebView alt sınıfı.
 * Temizliğin tam bir kez ve doğru sırada yapıldığını cihazda doğrular.
 */
internal class TrackingWebView(context: Context) : WebView(context) {
    val destroyCalls = java.util.concurrent.atomic.AtomicInteger(0)
    val stopLoadingCalls = java.util.concurrent.atomic.AtomicInteger(0)

    override fun destroy() {
        destroyCalls.incrementAndGet()
        super.destroy()
    }

    override fun stopLoading() {
        stopLoadingCalls.incrementAndGet()
        super.stopLoading()
    }
}
