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

        assertEquals(1, response.getInt("contractVersion"))
        assertEquals("ct-test-1", response.getString("requestId"))
        assertTrue(response.getBoolean("ok"))
        assertEquals("android", response.getJSONObject("data").getString("platform"))
    }

    @Test
    fun failureEnvelopeHasStableTypedError() {
        val response = BridgeContract.failure(
            code = "SNAPSHOT_EXPORT_FAILED",
            message = "Snapshot failed",
            retryable = true,
            requestId = "ct-test-2"
        )

        assertEquals(1, response.getInt("contractVersion"))
        assertEquals("ct-test-2", response.getString("requestId"))
        assertFalse(response.getBoolean("ok"))
        val error = response.getJSONObject("error")
        assertEquals("SNAPSHOT_EXPORT_FAILED", error.getString("code"))
        assertTrue(error.getBoolean("retryable"))
    }
}
