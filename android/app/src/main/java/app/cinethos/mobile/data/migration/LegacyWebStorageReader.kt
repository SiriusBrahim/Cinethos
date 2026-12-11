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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * A1 — eski Capacitor WebView deposunu okur.
 *
 * Capacitor varsayılan origin'i `https://localhost`'tur. Aynı origin'de
 * yüklenen bir sonda sayfası eski `localStorage` verisini okuyabilir; veri
 * JavaScript köprüsüyle String olarak geri gelir.
 *
 * Sonuç [LegacyWebStorageReadResult] ile açıkça ayrılır: başarılı boş okuma
 * ile hata/zaman aşımı/iptal birbirine karışmaz.
 */
class LegacyWebStorageReader(
    private val context: Context,
    private val webViewFactory: (Context) -> WebView = { WebView(it) }
) {

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun read(): LegacyWebStorageReadResult = suspendCancellableCoroutine { continuation ->
        val mainHandler = Handler(Looper.getMainLooper())
        val finished = AtomicBoolean(false)
        val cancelled = AtomicBoolean(false)
        val webViewRef = AtomicReference<WebView?>(null)
        var timeoutRunnable: Runnable? = null

        fun finish(result: LegacyWebStorageReadResult) {
            // Tek seferlik tamamlama: iptal/timeout/JS callback yarışı burada
            // çözülür; continuation ikinci kez resume edilmez.
            if (!finished.compareAndSet(false, true)) return
            timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
            val webView = webViewRef.getAndSet(null)
            val destroyAction = Runnable {
                runCatching { webView?.stopLoading() }
                runCatching { webView?.destroy() }
            }
            if (Looper.myLooper() == Looper.getMainLooper()) {
                destroyAction.run()
            } else {
                mainHandler.post(destroyAction)
            }
            if (continuation.isActive) continuation.resume(result)
        }

        val setup = Runnable {
            // Coroutine iptal edilmişse WebView oluşturulmaz. İptal bayrağı
            // Runnable gönderilmeden önce görünür hale gelir; finished ve
            // continuation durumu da başta kontrol edilir.
            if (finished.get()) return@Runnable
            if (!continuation.isActive) return@Runnable
            if (cancelled.get()) return@Runnable

            val webView = try {
                webViewFactory(context)
            } catch (error: Exception) {
                // Oluşturma sırasında iptal/timeout olmuşsa WebView sahipsiz
                // kalmamalı; hemen ana iş parçacığında temizlenir.
                if (finished.get() || cancelled.get()) return@Runnable
                finish(LegacyWebStorageReadResult.ReadFailed(error))
                return@Runnable
            }

            // Oluşturma sürerken iptal/timeout gerçekleştiyse oluşturulan
            // WebView güvenli biçimde temizlenir; continuation tamamlanmaz
            // (iptal/cleanup zaten tamamlamıştır).
            if (finished.get() || cancelled.get() || !continuation.isActive) {
                runCatching { webView.stopLoading() }
                runCatching { webView.destroy() }
                return@Runnable
            }

            try {
            webViewRef.set(webView)
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.settings.allowFileAccess = false
            webView.settings.allowContentAccess = false
            webView.settings.javaScriptCanOpenWindowsAutomatically = false
            webView.addJavascriptInterface(object {
                @JavascriptInterface
                fun post(json: String) {
                    val result = parseDump(json)
                    mainHandler.post { finish(result) }
                }
            }, BRIDGE_NAME)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (!request.url.toString().startsWith(PROBE_URL)) {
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

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: android.webkit.WebResourceError
                ) {
                    if (request.isForMainFrame) {
                        mainHandler.post {
                            finish(
                                LegacyWebStorageReadResult.ReadFailed(
                                    Exception(error.description?.toString() ?: "WebView yükleme hatası")
                                )
                            )
                        }
                    }
                }

                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(DUMP_SCRIPT, null)
                }
            }
            val timeout = Runnable { finish(LegacyWebStorageReadResult.Timeout) }
            timeoutRunnable = timeout
            mainHandler.postDelayed(timeout, READ_TIMEOUT_MS)
            webView.loadUrl(PROBE_URL)
        } catch (error: Exception) {
            val webView = webViewRef.getAndSet(null)
            runCatching { webView?.stopLoading() }
            runCatching { webView?.destroy() }
            finish(LegacyWebStorageReadResult.ReadFailed(error))
        }
        }
        mainHandler.post(setup)

        continuation.invokeOnCancellation {
            // İptal durumu Runnable gönderilmeden önce görünür hale gelir.
            cancelled.set(true)
            mainHandler.post {
                if (finished.compareAndSet(false, true)) {
                    timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                    val webView = webViewRef.getAndSet(null)
                    // Temizlik yalnızca ana iş parçacığında ve tek seferde yapılır.
                    runCatching { webView?.stopLoading() }
                    runCatching { webView?.destroy() }
                }
            }
        }
    }

    companion object {
        internal const val BRIDGE_NAME = "CinethosLegacyBridge"
        internal const val PROBE_URL = "https://localhost/__cinethos_legacy_probe"
        internal const val READ_TIMEOUT_MS = 10_000L

        internal fun parseDump(json: String): LegacyWebStorageReadResult {
            val root = runCatching { JSONObject(json) }.getOrNull()
                ?: return LegacyWebStorageReadResult.ReadFailed(
                    IllegalArgumentException("geçersiz JSON")
                )
            if (root.has("error")) {
                val message = root.optString("error").ifBlank { "WebView okuma hatası" }
                return LegacyWebStorageReadResult.ReadFailed(Exception(message))
            }
            val storage = root.optJSONObject("localStorage")
                ?: return LegacyWebStorageReadResult.ReadFailed(
                    IllegalStateException("localStorage eksik")
                )
            val result = linkedMapOf<String, String>()
            val keys = storage.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = storage.opt(key)
                if (value is String) result[key] = value
            }
            return if (result.isEmpty()) {
                LegacyWebStorageReadResult.SuccessEmpty
            } else {
                LegacyWebStorageReadResult.SuccessWithData(result)
            }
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