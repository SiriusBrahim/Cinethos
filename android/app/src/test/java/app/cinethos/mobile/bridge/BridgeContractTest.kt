package app.cinethos.mobile.bridge

import com.getcapacitor.JSObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeContractTest {
    @Test
    fun successEnvelopeHasStableVersionAndRequestId() {
        val response = BridgeContract.success(
            JSObject().put("platform", "android"),
            "ct-test-1"
        )

        assertTrue(response.toString().contains("\"contractVersion\":1"))
        assertTrue(response.toString().contains("\"requestId\":\"ct-test-1\""))
        assertTrue(response.toString().contains("\"ok\":true"))
        assertTrue(response.toString().contains("\"platform\":\"android\""))
    }

    @Test
    fun failureEnvelopeHasStableTypedError() {
        val response = BridgeContract.failure(
            code = "SNAPSHOT_EXPORT_FAILED",
            message = "Snapshot failed",
            retryable = true,
            requestId = "ct-test-2"
        )

        assertTrue(response.toString().contains("\"contractVersion\":1"))
        assertTrue(response.toString().contains("\"requestId\":\"ct-test-2\""))
        assertTrue(response.toString().contains("\"ok\":false"))
        assertTrue(response.toString().contains("\"code\":\"SNAPSHOT_EXPORT_FAILED\""))
        assertTrue(response.toString().contains("\"retryable\":true"))
    }
}
