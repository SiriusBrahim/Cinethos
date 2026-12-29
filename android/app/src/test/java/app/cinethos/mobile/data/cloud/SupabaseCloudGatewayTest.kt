package app.cinethos.mobile.data.cloud

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class SupabaseCloudGatewayTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    private fun gateway() = SupabaseCloudGateway(server.url("/").toString(), "public-anon-key")

    @Test fun signInMapsSessionAndUsesPasswordGrant() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(
            """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val session = gateway().signIn("test@example.test", "password")
        assertEquals("user-1", session.userId)
        assertEquals("access", session.accessToken)
        val request = server.takeRequest()
        assertEquals("/auth/v1/token?grant_type=password", request.path)
        assertEquals("public-anon-key", request.getHeader("apikey"))
        assertTrue(request.body.readUtf8().contains("\"password\":\"password\""))
    }

    @Test fun signupWithoutSessionRequiresEmailVerification() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(
            """{"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val result = gateway().signUp("test@example.test", "password")
        assertNull(result.session)
        assertTrue(result.emailVerificationRequired)
    }

    @Test fun signupWithUnconfirmedSessionRequiresVerification() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(
            """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val result = gateway().signUp("test@example.test", "password")
        assertNotNull(result.session)
        assertTrue(result.emailVerificationRequired)
    }

    @Test fun passwordResetUsesRecoveryEndpoint() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        gateway().requestPasswordReset("test@example.test")
        val request = server.takeRequest()
        assertEquals("/auth/v1/recover", request.path)
        assertTrue(request.body.readUtf8().contains("test@example.test"))
    }

    @Test fun pullMapsOnlyValidCloudRows() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(
            """[{"id":"p1:item:movie:10","profile_id":"p1","kind":"item","record_key":"movie:10","revision":2,"updated_at":"2026-12-01T00:00:00Z","device_id":"device-a","payload":{"title":"Arrival"}},{"id":"bad"}]"""
        ))
        val session = CloudSession("user-1", null, "access", "refresh", 0)
        val rows = gateway().pullRecords(session)
        assertEquals(1, rows.size)
        assertEquals("Arrival", rows.single().payload?.optString("title"))
        assertTrue(server.takeRequest().requestUrl?.encodedQuery.orEmpty().contains("user_id=eq.user-1"))
    }

    @Test fun pushUsesIdempotentUpsertAndAuthenticatedUser() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(201))
        val session = CloudSession("user-1", null, "access", "refresh", 0)
        val record = CloudRecord(
            "p1:item:movie:10", "p1", "item", "movie:10", 1,
            "2026-12-01T00:00:00Z", null, "device-a", JSONObject().put("title", "Arrival")
        )
        gateway().pushRecords(session, listOf(record))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertTrue(request.path!!.contains("on_conflict=id"))
        assertEquals("Bearer access", request.getHeader("Authorization"))
        assertTrue(request.body.readUtf8().contains("\"user_id\":\"user-1\""))
    }

    @Test fun serviceRoleJwtIsRejected() {
        val payload = android.util.Base64.encodeToString(
            """{"role":"service_role"}""".toByteArray(), android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        ).trimEnd('=')
        val key = "header.$payload.signature"
        val error = runCatching { SupabaseCloudGateway(server.url("/").toString(), key) }.exceptionOrNull()
        assertTrue(error is CloudConfigurationException)
    }

    @Test fun privilegedSupabaseSecretKeyIsRejected() {
        val error = runCatching {
            SupabaseCloudGateway(server.url("/").toString(), "sb_secret_do_not_use_in_client")
        }.exceptionOrNull()
        assertTrue(error is CloudConfigurationException)
    }

    @Test fun nonRootSupabaseUrlIsRejected() {
        val error = runCatching {
            SupabaseCloudGateway(server.url("/unexpected").toString(), "public-anon-key")
        }.exceptionOrNull()
        assertTrue(error is CloudConfigurationException)
    }

    @Test fun serverErrorDoesNotExposeSensitiveEmailOrToken() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody(
            """{"message":"Invalid token eyJabcdefghijk.abcdefghijk.abcdefghi for person@example.test"}"""
        ))
        val session = CloudSession("user-1", null, "access", "refresh", 0)
        val error = runCatching { gateway().pullRecords(session) }.exceptionOrNull()
        assertTrue(error is CloudRequestException)
        assertFalse(error!!.message.orEmpty().contains("person@example.test"))
        assertFalse(error.message.orEmpty().contains("eyJabcdefghijk"))
    }
}
