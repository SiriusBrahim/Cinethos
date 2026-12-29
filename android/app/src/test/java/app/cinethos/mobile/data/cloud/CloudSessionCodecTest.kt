package app.cinethos.mobile.data.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSessionCodecTest {
    @Test fun sessionRoundTrips() {
        val session = CloudSession("user-1", "test@example.test", "access-token", "refresh-token", 123456L)
        val encoded = CloudSessionCodec.encode(session)
        val decoded = CloudSessionCodec.decode(encoded)
        assertEquals(session, decoded)
        assertTrue(encoded.contains("access-token"))
    }

    @Test fun malformedOrBlankSessionIsRejected() {
        assertNull(CloudSessionCodec.decode("{broken"))
        assertNull(CloudSessionCodec.decode("""{"userId":"u","accessToken":"","refreshToken":"r","expiresAtEpochMs":1}"""))
        assertTrue(runCatching {
            CloudSessionCodec.encode(CloudSession("", null, "a", "r", 1))
        }.isFailure)
        assertTrue(runCatching {
            CloudSessionCodec.encode(CloudSession("u", null, "a", " ", 1))
        }.isFailure)
    }
}
