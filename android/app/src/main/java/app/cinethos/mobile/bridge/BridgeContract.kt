package app.cinethos.mobile.bridge

import com.getcapacitor.JSObject

/**
 * Wire contract shared with src/services/native-android.ts.
 * Keep field names and semantics synchronized with docs/ANDROID_BRIDGE_CONTRACT.md.
 */
internal object BridgeContract {
    const val VERSION = 1

    fun success(data: JSObject, requestId: String?): JSObject =
        JSObject()
            .put("contractVersion", VERSION)
            .put("requestId", requestId)
            .put("ok", true)
            .put("data", data)

    fun failure(
        code: String,
        message: String,
        retryable: Boolean = false,
        requestId: String?
    ): JSObject =
        JSObject()
            .put("contractVersion", VERSION)
            .put("requestId", requestId)
            .put("ok", false)
            .put(
                "error",
                JSObject()
                    .put("code", code)
                    .put("message", message)
                    .put("retryable", retryable)
            )
}
