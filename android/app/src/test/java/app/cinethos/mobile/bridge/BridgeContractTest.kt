package app.cinethos.mobile.bridge

import com.getcapacitor.JSObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BridgeContractTest {
    @Test
    fun successEnvelopeHasStableVersionAndRequestId() {
        val response = BridgeContract.success(
            JSObject().put("platform", "android"),
            "ct-test-1"
        )

        val json = response.toString()
        assertTrue(json.contains("\"contractVersion\":1"))
        assertTrue(json.contains("\"requestId\":\"ct-test-1\""))
        assertTrue(json.contains("\"ok\":true"))
        assertTrue(json.contains("\"platform\":\"android\""))
    }

    @Test
    fun failureEnvelopeHasStableTypedError() {
        val response = BridgeContract.failure(
            code = "SNAPSHOT_EXPORT_FAILED",
            message = "Snapshot failed",
            retryable = true,
            requestId = "ct-test-2"
        )

        val json = response.toString()
        assertTrue(json.contains("\"contractVersion\":1"))
        assertTrue(json.contains("\"requestId\":\"ct-test-2\""))
        assertTrue(json.contains("\"ok\":false"))
        assertTrue(json.contains("\"code\":\"SNAPSHOT_EXPORT_FAILED\""))
        assertTrue(json.contains("\"retryable\":true"))
    }
}
