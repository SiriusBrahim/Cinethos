package app.cinethos.mobile.data.cloud

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SupabaseCloudGatewayTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    private fun gateway() = SupabaseCloudGateway(server.url("/").toString(), "public-anon-key")

    private fun session(userId: String = "user-1", token: String = "access") =
        CloudSession(userId, null, token, "refresh", 0)

    private fun record(
        profileId: String = "p1",
        kind: String = "item",
        key: String = "movie:10",
        revision: Int = 1,
        deviceId: String = "device-a",
        payload: JSONObject? = JSONObject().put("title", "Arrival")
    ) = CloudRecord(
        id = "$profileId:$kind:$key",
        profileId = profileId,
        kind = kind,
        key = key,
        revision = revision,
        updatedAt = "2026-12-01T00:00:00Z",
        deletedAt = null,
        deviceId = deviceId,
        payload = payload
    )

    private fun jsonResponse(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).setBody(body)

    private fun rowJson(
        profileId: String,
        index: Int,
        kind: String = "item",
        key: String? = null
    ): JSONObject {
        val recordKey = key ?: "movie:$index"
        return JSONObject()
            .put("id", "$profileId:$kind:$recordKey")
            .put("profile_id", profileId)
            .put("kind", kind)
            .put("record_key", recordKey)
            .put("revision", 1)
            .put("updated_at", "2026-12-01T00:00:00Z")
            .put("device_id", "device-a")
            .put("payload", JSONObject().put("title", "Item $index"))
    }

    private fun pagedDispatcher(
        rows: List<JSONObject>,
        failOffset: Int? = null,
        overridePages: Map<Int, List<JSONObject>> = emptyMap()
    ): Dispatcher = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            val offset = request.requestUrl?.queryParameter("offset")?.toIntOrNull() ?: 0
            if (failOffset != null && offset == failOffset) {
                return jsonResponse("""{"message":"unavailable"}""", 503)
            }
            val page = overridePages[offset] ?: rows.drop(offset).take(SupabaseCloudGateway.PAGE_SIZE)
            return jsonResponse(JSONArray(page).toString())
        }
    }

    private data class Row(
        val profileId: String,
        val kind: String,
        val key: String,
        val revision: Int,
        val deviceId: String,
        val payload: String?
    )

    /** Minimal stateful model of the SQL push_cloud_records contract. */
    private inner class RpcServer {
        val rowsByUser = mutableMapOf<String, MutableMap<String, Row>>()
        val requests = mutableListOf<JSONObject>()
        var forceError: JSONObject? = null

        fun install() {
            server.dispatcher = object : Dispatcher() {
                @Synchronized
                override fun dispatch(request: RecordedRequest): MockResponse {
                    assertEquals("/rest/v1/rpc/push_cloud_records", request.path)
                    val token = request.getHeader("Authorization").orEmpty().removePrefix("Bearer ")
                    val body = JSONObject(request.body.readUtf8())
                    requests += body
                    forceError?.let { return jsonResponse(it.toString(), 400) }
                    val records = body.getJSONArray("p_records")
                    val accepted = JSONArray()
                    val conflicts = JSONArray()
                    val userRows = rowsByUser.getOrPut(token) { mutableMapOf() }
                    for (i in 0 until records.length()) {
                        val item = records.getJSONObject(i)
                        assertFalse("Client must not send user_id", item.has("user_id"))
                        val id = item.getString("id")
                        val profileId = item.getString("profile_id")
                        val kind = item.getString("kind")
                        val key = item.getString("record_key")
                        val revision = item.getInt("revision")
                        val expected = item.getInt("expected_revision")
                        val deviceId = item.optString("device_id", "unknown")
                        val payload = if (item.isNull("payload")) null else item.getJSONObject("payload").toString()
                        val existing = userRows[id]
                        if (existing == null) {
                            if (expected != 0) {
                                return jsonResponse(
                                    """{"message":"cloud_record_missing","code":"P0002"}""", 400
                                )
                            }
                            userRows[id] = Row(profileId, kind, key, revision, deviceId, payload)
                            accepted.put(id)
                            continue
                        }
                        val idempotent = existing.revision == revision &&
                            existing.profileId == profileId && existing.kind == kind &&
                            existing.key == key && existing.deviceId == deviceId &&
                            existing.payload == payload &&
                            (expected == existing.revision - 1 || expected == existing.revision)
                        if (idempotent) {
                            accepted.put(id)
                            continue
                        }
                        if (expected != existing.revision) {
                            conflicts.put(JSONObject()
                                .put("id", id)
                                .put("reason", "revision-mismatch")
                                .put("remote", rowObject(id, existing)))
                            continue
                        }
                        if (revision <= existing.revision) {
                            return jsonResponse(
                                """{"message":"revision_regression","code":"22023"}""", 400
                            )
                        }
                        userRows[id] = Row(
                            profileId, kind, key,
                            maxOf(existing.revision + 1, revision), deviceId, payload
                        )
                        accepted.put(id)
                    }
                    return jsonResponse(
                        JSONObject().put("accepted", accepted).put("conflicts", conflicts).toString()
                    )
                }
            }
        }

        private fun rowObject(id: String, row: Row): JSONObject = JSONObject()
            .put("id", id)
            .put("profile_id", row.profileId)
            .put("kind", row.kind)
            .put("record_key", row.key)
            .put("revision", row.revision)
            .put("updated_at", "2026-12-01T00:00:00Z")
            .put("deleted_at", JSONObject.NULL)
            .put("device_id", row.deviceId)
            .put("payload", row.payload?.let { JSONObject(it) } ?: JSONObject.NULL)
    }

    @Test fun signInMapsSessionAndUsesPasswordGrant() = runBlocking {
        server.enqueue(jsonResponse(
            """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val session = gateway().signIn("test@example.test", "password")
        assertEquals("user-1", session.userId)
        val request = server.takeRequest()
        assertEquals("/auth/v1/token?grant_type=password", request.path)
        assertTrue(request.body.readUtf8().contains("password"))
    }

    @Test fun signupWithoutSessionRequiresEmailVerification() = runBlocking {
        server.enqueue(jsonResponse("""{"user":{"id":"user-1","email":"test@example.test"}}"""))
        val result = gateway().signUp("test@example.test", "password")
        assertNull(result.session)
        assertTrue(result.emailVerificationRequired)
    }

    @Test fun signupWithUnconfirmedSessionRequiresVerification() = runBlocking {
        server.enqueue(jsonResponse(
            """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val result = gateway().signUp("test@example.test", "password")
        assertNotNull(result.session)
        assertTrue(result.emailVerificationRequired)
    }

    @Test fun passwordResetUsesRecoveryEndpoint() = runBlocking {
        server.enqueue(jsonResponse("{}"))
        gateway().requestPasswordReset("test@example.test")
        assertEquals("/auth/v1/recover", server.takeRequest().path)
    }

    // ------------------------------------------------------------ pagination

    @Test fun pullHandlesZeroRecords() = runBlocking {
        server.dispatcher = pagedDispatcher(emptyList())
        val rows = gateway().pullRecords(session())
        assertTrue(rows.isEmpty())
        val request = server.takeRequest()
        val url = request.requestUrl!!
        assertEquals("0", url.queryParameter("offset"))
        assertEquals(SupabaseCloudGateway.PAGE_SIZE.toString(), url.queryParameter("limit"))
        assertEquals("user_id.asc,id.asc", url.queryParameter("order"))
    }

    @Test fun pullHandlesSinglePage() = runBlocking {
        val data = (1..3).map { rowJson("p1", it) }
        server.dispatcher = pagedDispatcher(data)
        val rows = gateway().pullRecords(session())
        assertEquals(3, rows.size)
        assertEquals(1, server.requestCount)
    }

    @Test fun pullHandlesMultiplePagesAndPartialLastPage() = runBlocking {
        val data = (1..1200).map { rowJson("p1", it) }
        server.dispatcher = pagedDispatcher(data)
        val rows = gateway().pullRecords(session())
        assertEquals(1200, rows.size)
        assertEquals(1200, rows.map { it.id }.toSet().size)
        assertEquals(3, server.requestCount)
    }

    @Test fun pullFinishesAfterExactFullPages() = runBlocking {
        val data = (1..1000).map { rowJson("p1", it) }
        server.dispatcher = pagedDispatcher(data)
        val rows = gateway().pullRecords(session())
        assertEquals(1000, rows.size)
        assertEquals(3, server.requestCount)
    }

    @Test fun pullDeduplicatesRecordSeenOnTwoPages() = runBlocking {
        val firstPage = (1..500).map { rowJson("p1", it) }
        val secondPage = (500..999).map { rowJson("p1", it) }
        val thirdPage = listOf(rowJson("p1", 1000))
        server.dispatcher = pagedDispatcher(
            emptyList(),
            overridePages = mapOf(0 to firstPage, 500 to secondPage, 1000 to thirdPage)
        )
        val rows = gateway().pullRecords(session())
        assertEquals(1000, rows.size)
        assertEquals(1000, rows.map { it.id }.toSet().size)
    }

    @Test fun pullFailureOnMiddlePageThrowsAndReturnsNoPartialResult() = runBlocking {
        val data = (1..1200).map { rowJson("p1", it) }
        server.dispatcher = pagedDispatcher(data, failOffset = 500)
        val error = runCatching { gateway().pullRecords(session()) }.exceptionOrNull()
        assertTrue(error is CloudRequestException)
        assertEquals(503, (error as CloudRequestException).httpStatus)
        assertTrue(error.retryable)
    }

    @Test fun pullRejectsMalformedPageOrRow() = runBlocking {
        val malformed = gateway()
        server.enqueue(jsonResponse("{}"))
        val objectError = runCatching { malformed.pullRecords(session()) }.exceptionOrNull()
        assertTrue(objectError is CloudRequestException)
        assertEquals("invalid_response", (objectError as CloudRequestException).errorCode)

        server.enqueue(jsonResponse("""[{"id":"bad"}]"""))
        val rowError = runCatching { malformed.pullRecords(session()) }.exceptionOrNull()
        assertTrue(rowError is CloudRequestException)
        assertEquals("invalid_response", (rowError as CloudRequestException).errorCode)
    }

    // --------------------------------------------------- optimistic concurrency

    @Test fun pushUsesRpcWithoutTrustingClientUserId() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val result = gateway().pushRecords(session(), listOf(CloudPushRequest(record(), 0)))
        assertEquals(setOf("p1:item:movie:10"), result.acceptedIds)
        assertTrue(result.conflicts.isEmpty())
        val sent = rpc.requests.single().getJSONArray("p_records").getJSONObject(0)
        assertFalse(sent.has("user_id"))
        assertEquals(0, sent.getInt("expected_revision"))
        val request = server.takeRequest()
        assertEquals("Bearer access", request.getHeader("Authorization"))
        assertEquals("/rest/v1/rpc/push_cloud_records", request.path)
    }

    @Test fun pushCreatesNewRecordAndUpdatesWithExpectedRevision() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        val created = g.pushRecords(session(), listOf(CloudPushRequest(record(revision = 1), 0)))
        assertTrue(created.acceptedIds.contains("p1:item:movie:10"))
        val updated = record(revision = 2, payload = JSONObject().put("title", "Updated"))
        val result = g.pushRecords(session(), listOf(CloudPushRequest(updated, 1)))
        assertTrue(result.acceptedIds.contains(updated.id))
        assertEquals(2, rpc.rowsByUser.getValue("access").getValue(updated.id).revision)
    }

    @Test fun concurrentWritesFromSameRevisionLetOnlyFirstDeviceWin() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        val deviceA = record(revision = 1, deviceId = "device-a", payload = JSONObject().put("title", "A"))
        val deviceB = record(revision = 1, deviceId = "device-b", payload = JSONObject().put("title", "B"))
        val results = coroutineScope {
            listOf(
                async { g.pushRecords(session(token = "access-a"), listOf(CloudPushRequest(deviceA, 0))) },
                async { g.pushRecords(session(token = "access-b"), listOf(CloudPushRequest(deviceB, 0))) }
            ).awaitAll()
        }
        // Different tokens mean two accounts; repeat on the same account for the
        // real two-device race.
        assertTrue(results.all { it.acceptedIds.isNotEmpty() })

        rpc.rowsByUser.clear()
        val winner = coroutineScope {
            listOf(
                async { g.pushRecords(session(token = "access"), listOf(CloudPushRequest(deviceA, 0))) },
                async { g.pushRecords(session(token = "access"), listOf(CloudPushRequest(deviceB, 0))) }
            ).awaitAll()
        }
        assertEquals(1, winner.count { it.acceptedIds.isNotEmpty() })
        val conflictResult = winner.single { it.conflicts.isNotEmpty() }
        assertEquals(1, conflictResult.conflicts.size)
        val conflict = conflictResult.conflicts.single()
        assertEquals("revision-mismatch", conflict.reason)
        assertEquals(1, conflict.remote.revision)
        assertEquals(1, rpc.rowsByUser.getValue("access").getValue(deviceA.id).revision)
    }

    @Test fun staleSecondWriteAfterFirstSucceededIsRejectedWithServerRow() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        val first = record(revision = 1, deviceId = "device-a", payload = JSONObject().put("title", "First"))
        val stale = record(revision = 1, deviceId = "device-b", payload = JSONObject().put("title", "Stale"))
        assertTrue(g.pushRecords(session(), listOf(CloudPushRequest(first, 0))).acceptedIds.isNotEmpty())
        val second = g.pushRecords(session(), listOf(CloudPushRequest(stale, 0)))
        assertTrue(second.acceptedIds.isEmpty())
        val conflict = second.conflicts.single()
        assertEquals(first.id, conflict.id)
        assertEquals("First", conflict.remote.payload?.optString("title"))
        assertEquals("device-a", conflict.remote.deviceId)
        assertEquals(1, rpc.rowsByUser.getValue("access").getValue(first.id).revision)
    }

    @Test fun idempotentRetryOfSameWriteIsAcceptedWithoutNewRevision() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        val request = CloudPushRequest(record(revision = 1), 0)
        assertTrue(g.pushRecords(session(), listOf(request)).acceptedIds.isNotEmpty())
        val retry = g.pushRecords(session(), listOf(request))
        assertTrue(retry.acceptedIds.isNotEmpty())
        assertTrue(retry.conflicts.isEmpty())
        assertEquals(1, rpc.rowsByUser.getValue("access").getValue(record().id).revision)
    }

    @Test fun revisionRegressionIsRejectedAsNonRetryableError() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        assertTrue(g.pushRecords(session(), listOf(CloudPushRequest(record(revision = 2), 0))).acceptedIds.isNotEmpty())
        val regression = record(revision = 2, payload = JSONObject().put("title", "Backwards"))
        val error = runCatching {
            g.pushRecords(session(), listOf(CloudPushRequest(regression, 2)))
        }.exceptionOrNull()
        assertTrue(error is CloudRequestException)
        assertEquals(400, (error as CloudRequestException).httpStatus)
        assertFalse(error.retryable)
        assertEquals(2, rpc.rowsByUser.getValue("access").getValue(regression.id).revision)
    }

    @Test fun differentUsersCanWriteSameLocalRecordIdIndependently() = runBlocking {
        val rpc = RpcServer().also { it.install() }
        val g = gateway()
        val userA = record(payload = JSONObject().put("title", "A"))
        val userB = record(payload = JSONObject().put("title", "B"))
        val a = g.pushRecords(session("user-1", "access-1"), listOf(CloudPushRequest(userA, 0)))
        val b = g.pushRecords(session("user-2", "access-2"), listOf(CloudPushRequest(userB, 0)))
        assertTrue(a.acceptedIds.isNotEmpty())
        assertTrue(b.acceptedIds.isNotEmpty())
        assertEquals("A", rpc.rowsByUser.getValue("access-1").getValue(userA.id).payload?.let { JSONObject(it).getString("title") })
        assertEquals("B", rpc.rowsByUser.getValue("access-2").getValue(userB.id).payload?.let { JSONObject(it).getString("title") })
    }

    @Test fun malformedPushResponseFailsClosed() = runBlocking {
        val g = gateway()
        server.enqueue(jsonResponse("""{"accepted":["unknown"],"conflicts":[]}"""))
        val error = runCatching {
            g.pushRecords(session(), listOf(CloudPushRequest(record(), 0)))
        }.exceptionOrNull()
        assertTrue(error is CloudRequestException)
        assertEquals("invalid_response", (error as CloudRequestException).errorCode)

        server.enqueue(jsonResponse("""{"accepted":[],"conflicts":[{"id":"p1:item:movie:10","reason":"revision-mismatch"}]}"""))
        val conflictError = runCatching {
            g.pushRecords(session(), listOf(CloudPushRequest(record(), 0)))
        }.exceptionOrNull()
        assertTrue(conflictError is CloudRequestException)
        assertEquals("invalid_response", (conflictError as CloudRequestException).errorCode)
    }

    @Test fun invalidRecordIsRejectedBeforeNetwork() = runBlocking {
        val invalid = record(profileId = "bad id")
        assertTrue(runCatching {
            gateway().pushRecords(session(), listOf(CloudPushRequest(invalid, 0)))
        }.isFailure)
        assertEquals(0, server.requestCount)
    }

    @Test fun serviceRoleJwtIsRejected() {
        val payload = android.util.Base64.encodeToString(
            """{"role":"service_role"}""".toByteArray(), android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        ).trimEnd('=')
        val error = runCatching { SupabaseCloudGateway(server.url("/").toString(), "header.$payload.signature") }.exceptionOrNull()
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

    @Test fun refreshUsesRefreshTokenGrantAndMapsSession() = runBlocking {
        server.enqueue(jsonResponse(
            """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600,"user":{"id":"user-1","email":"test@example.test"}}"""
        ))
        val session = gateway().refresh("refresh-1")
        assertEquals("access-2", session.accessToken)
        assertEquals("refresh-2", session.refreshToken)
    }

    @Test fun signOutUsesAuthenticatedLogoutEndpoint() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        gateway().signOut(session("user-1", "access-1"))
        val request = server.takeRequest()
        assertEquals("/auth/v1/logout", request.path)
        assertEquals("Bearer access-1", request.getHeader("Authorization"))
    }

    @Test fun deleteAccountUsesOwnDataRpc() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        gateway().deleteAccount(session("user-1", "access-1"))
        val request = server.takeRequest()
        assertEquals("/rest/v1/rpc/delete_my_account", request.path)
        assertEquals("Bearer access-1", request.getHeader("Authorization"))
    }

    @Test fun serverErrorDoesNotExposeSensitiveEmailOrToken() = runBlocking {
        server.enqueue(jsonResponse(
            """{"message":"Invalid token eyJabcdefghijk.abcdefghijk.abcdefghi for person@example.test"}""", 401
        ))
        val error = runCatching { gateway().pullRecords(session()) }.exceptionOrNull()
        assertTrue(error is CloudRequestException)
        assertFalse(error!!.message.orEmpty().contains("person@example.test"))
        assertFalse(error.message.orEmpty().contains("eyJabcdefghijk"))
    }
}
