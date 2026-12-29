package app.cinethos.mobile.data.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Native GoTrue + PostgREST adapter. Only the public anon key belongs here;
 * authorization is always the current user's access token and RLS remains
 * the server-side ownership boundary.
 *
 * Writes go through the `push_cloud_records` RPC. The client sends the server
 * revision it last saw; the database locks the row, checks the revision and
 * rejects stale writes with the current server row as a conflict.
 */
class SupabaseCloudGateway(
    rawUrl: String,
    private val anonKey: String,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val table: String = "cloud_records"
) : CloudGateway {
    private val baseUrl: String

    init {
        val parsed = runCatching { java.net.URI(rawUrl.trim()) }.getOrNull()
            ?: throw CloudConfigurationException("Bulut adresi geçerli değil.")
        if (parsed.scheme != "https" && parsed.host !in setOf("localhost", "127.0.0.1")) {
            throw CloudConfigurationException("Bulut adresi HTTPS olmalıdır.")
        }
        if (parsed.host.isNullOrBlank() || parsed.userInfo != null || parsed.query != null || parsed.fragment != null ||
            (parsed.path.isNotBlank() && parsed.path != "/")) {
            throw CloudConfigurationException("Bulut adresi geçersiz.")
        }
        if (anonKey.isBlank()) throw CloudConfigurationException("Bulut public anahtarı yapılandırılmamış.")
        if (anonKey.startsWith("sb_secret_", ignoreCase = true)) {
            throw CloudConfigurationException("Supabase secret anahtarı istemcide kullanılamaz.")
        }
        if (isPrivilegedJwt(anonKey)) {
            throw CloudConfigurationException("service_role anahtarı istemcide kullanılamaz.")
        }
        baseUrl = "${parsed.scheme}://${parsed.rawAuthority}"
        require(table.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) { "Geçersiz tablo adı." }
    }

    override suspend fun signUp(email: String, password: String): CloudAuthResult = withContext(Dispatchers.IO) {
        requireCredentials(email, password)
        val body = JSONObject().put("email", email.trim()).put("password", password)
        val json = request("/auth/v1/signup", "POST", body)
        val session = sessionFrom(json)
        val confirmedAt = (json as? JSONObject)?.optJSONObject("user")
            ?.optString("email_confirmed_at").orEmpty()
        CloudAuthResult(session, session == null || confirmedAt.isBlank() || confirmedAt == "null")
    }

    override suspend fun signIn(email: String, password: String): CloudSession = withContext(Dispatchers.IO) {
        requireCredentials(email, password)
        val body = JSONObject().put("email", email.trim()).put("password", password)
        sessionFrom(request("/auth/v1/token?grant_type=password", "POST", body))
            ?: throw CloudRequestException("Oturum bilgisi alınamadı.", 200, "incomplete_session", false)
    }

    override suspend fun refresh(refreshToken: String): CloudSession = withContext(Dispatchers.IO) {
        if (refreshToken.isBlank()) {
            throw CloudRequestException("Yenileme anahtarı yok.", 401, "missing_refresh_token", false)
        }
        val body = JSONObject().put("refresh_token", refreshToken)
        sessionFrom(request("/auth/v1/token?grant_type=refresh_token", "POST", body))
            ?: throw CloudRequestException("Oturum yenilenemedi.", 200, "incomplete_session", false)
    }

    override suspend fun signOut(session: CloudSession) = withContext(Dispatchers.IO) {
        request("/auth/v1/logout", "POST", JSONObject(), session.accessToken)
        Unit
    }

    override suspend fun requestPasswordReset(email: String) = withContext(Dispatchers.IO) {
        requireEmail(email)
        request("/auth/v1/recover", "POST", JSONObject().put("email", email.trim()))
        Unit
    }

    override suspend fun resendVerification(email: String) = withContext(Dispatchers.IO) {
        requireEmail(email)
        request("/auth/v1/resend", "POST", JSONObject().put("type", "signup").put("email", email.trim()))
        Unit
    }

    /**
     * Pages through the user's rows with a stable order. A failed, malformed
     * or oversized page aborts the whole pull; partial data is never reported
     * as a successful sync. Duplicate ids across pages are collapsed.
     */
    override suspend fun pullRecords(session: CloudSession): List<CloudRecord> = withContext(Dispatchers.IO) {
        val user = URLEncoder.encode(session.userId, Charsets.UTF_8.name())
        val records = LinkedHashMap<String, CloudRecord>()
        var offset = 0
        var pages = 0
        while (true) {
            pages += 1
            if (pages > MAX_PAGES) {
                throw CloudRequestException("Bulut kayıt sayısı güvenli sınırı aştı.", 200, "too_many_records", false)
            }
            val rows = request(
                "/rest/v1/$table?select=*&user_id=eq.$user&order=user_id.asc,id.asc&limit=$PAGE_SIZE&offset=$offset",
                "GET",
                null,
                session.accessToken
            )
            val array = rows as? JSONArray
                ?: throw CloudRequestException("Bulut kayıt yanıtı geçersiz.", 200, "invalid_response", false)
            if (array.length() > PAGE_SIZE) {
                throw CloudRequestException("Bulut sayfası beklenenden büyük.", 200, "invalid_response", false)
            }
            for (i in 0 until array.length()) {
                val row = array.optJSONObject(i)
                    ?: throw CloudRequestException("Bulut kayıt yanıtı geçersiz.", 200, "invalid_response", false)
                val record = parseRow(row)
                    ?: throw CloudRequestException("Bulut kayıt yanıtı geçersiz.", 200, "invalid_response", false)
                if (!records.containsKey(record.id)) records[record.id] = record
                if (records.size > MAX_RECORDS) {
                    throw CloudRequestException("Bulut kayıt sayısı güvenli sınırı aştı.", 200, "too_many_records", false)
                }
            }
            if (array.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        records.values.toList()
    }

    override suspend fun pushRecords(
        session: CloudSession,
        requests: List<CloudPushRequest>
    ): CloudPushResult = withContext(Dispatchers.IO) {
        if (requests.isEmpty()) return@withContext CloudPushResult(emptySet(), emptyList())
        val sentIds = requests.map { it.record.id }.toSet()
        require(sentIds.size == requests.size) { "Aynı kayıt tek istekte iki kez gönderilemez." }
        val rows = JSONArray()
        requests.forEach { (record, expectedRevision) ->
            require(record.profileId.matches(PROFILE_ID) && record.key.isNotBlank() && record.kind in setOf("profile", "item")) {
                "Geçersiz bulut kaydı."
            }
            require(expectedRevision >= 0) { "Geçersiz beklenen sürüm." }
            rows.put(JSONObject()
                .put("id", record.id)
                .put("profile_id", record.profileId)
                .put("kind", record.kind)
                .put("record_key", record.key)
                .put("revision", record.revision)
                .put("expected_revision", expectedRevision)
                .put("updated_at", record.updatedAt)
                .put("deleted_at", record.deletedAt ?: JSONObject.NULL)
                .put("device_id", record.deviceId)
                .put("payload", record.payload ?: JSONObject.NULL))
        }
        val response = request(
            "/rest/v1/rpc/push_cloud_records",
            "POST",
            JSONObject().put("p_records", rows),
            session.accessToken
        ) as? JSONObject
            ?: throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
        val acceptedJson = response.optJSONArray("accepted")
            ?: throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
        val conflictsJson = response.optJSONArray("conflicts")
            ?: throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
        val accepted = linkedSetOf<String>()
        for (i in 0 until acceptedJson.length()) {
            val id = acceptedJson.optString(i)
            if (id.isBlank() || id !in sentIds) {
                throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
            }
            accepted += id
        }
        val conflicts = mutableListOf<CloudSyncConflict>()
        for (i in 0 until conflictsJson.length()) {
            val entry = conflictsJson.optJSONObject(i)
                ?: throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
            val id = entry.optString("id")
            val reason = entry.optString("reason")
            val remote = entry.optJSONObject("remote")?.let { parseRow(it) }
            if (id.isBlank() || id !in sentIds || reason.isBlank() || remote == null || remote.id != id) {
                throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
            }
            conflicts += CloudSyncConflict(id = id, reason = reason, local = null, remote = remote)
        }
        val conflictIds = conflicts.map { it.id }.toSet()
        if (conflictIds.size != conflicts.size || accepted.intersect(conflictIds).isNotEmpty() ||
            accepted.size + conflicts.size != sentIds.size) {
            throw CloudRequestException("Bulut yazma yanıtı geçersiz.", 200, "invalid_response", false)
        }
        CloudPushResult(accepted, conflicts)
    }

    override suspend fun deleteAccount(session: CloudSession) = withContext(Dispatchers.IO) {
        request("/rest/v1/rpc/delete_my_account", "POST", JSONObject(), session.accessToken)
        Unit
    }

    private fun parseRow(row: JSONObject): CloudRecord? {
        val id = row.optString("id")
        val profileId = row.optString("profile_id")
        val key = row.optString("record_key")
        val kind = row.optString("kind")
        if (id.isBlank() || profileId.isBlank() || key.isBlank() || kind !in setOf("profile", "item")) return null
        if (!profileId.matches(PROFILE_ID)) return null
        return CloudRecord(
            id = id,
            profileId = profileId,
            kind = kind,
            key = key,
            revision = row.optInt("revision", 1).coerceAtLeast(1),
            updatedAt = row.optString("updated_at"),
            deletedAt = row.optString("deleted_at").takeIf { it.isNotBlank() && it != "null" },
            deviceId = row.optString("device_id", "unknown"),
            payload = row.optJSONObject("payload")
        )
    }

    private fun request(
        path: String,
        method: String,
        body: Any?,
        accessToken: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .header("apikey", anonKey)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        extraHeaders.forEach { (key, value) -> builder.header(key, value) }
        val requestBody = body?.toString()?.toRequestBody("application/json; charset=utf-8".toMediaType())
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post(requestBody ?: "{}".toRequestBody("application/json".toMediaType()))
            else -> throw IllegalArgumentException("Unsupported HTTP method")
        }
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (_: Exception) {
            throw CloudRequestException("Bulut servisine ulaşılamadı.", 0, "network_error", true)
        }
        response.use {
            val text = it.body?.string().orEmpty()
            val parsed: Any? = if (text.isBlank()) null else runCatching {
                if (text.trimStart().startsWith("[")) JSONArray(text) else JSONObject(text)
            }.getOrNull()
            if (!it.isSuccessful) {
                val json = parsed as? JSONObject
                val code = json?.optString("code").orEmpty().ifBlank { "cloud_request_failed" }
                val status = it.code
                val retryable = status == 0 || status == 408 || status == 429 || status >= 500
                throw CloudRequestException(safeError(json, status), status, code, retryable)
            }
            return parsed
        }
    }

    private fun sessionFrom(value: Any?): CloudSession? {
        val json = value as? JSONObject ?: return null
        val access = json.optString("access_token")
        val refresh = json.optString("refresh_token")
        val user = json.optJSONObject("user")
        val userId = user?.optString("id").orEmpty().ifBlank { jwtSubject(access).orEmpty() }
        if (access.isBlank() || refresh.isBlank() || userId.isBlank()) return null
        val expiresAt = if (json.has("expires_at")) json.optLong("expires_at") * 1000L
            else System.currentTimeMillis() + json.optLong("expires_in", 3600L) * 1000L
        return CloudSession(userId, user?.optString("email")?.takeIf { it.isNotBlank() }, access, refresh, expiresAt)
    }

    private fun requireEmail(email: String) {
        require(email.trim().matches(EMAIL) && email.trim().length <= 254) {
            "Geçerli bir e-posta adresi gir."
        }
    }

    private fun requireCredentials(email: String, password: String) {
        requireEmail(email)
        require(password.length in 8..128) { "Parola en az 8 karakter olmalıdır." }
    }

    private fun safeError(json: JSONObject?, status: Int): String {
        val message = json?.optString("msg").orEmpty()
            .ifBlank { json?.optString("message").orEmpty() }
            .ifBlank { json?.optString("error_description").orEmpty() }
            .ifBlank { json?.optString("error").orEmpty() }
        val redacted = message
            .replace(Regex("eyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{5,}"), "[redacted]")
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[redacted-email]")
        return redacted.take(180).ifBlank { "Bulut isteği başarısız (HTTP $status)." }
    }

    private fun isPrivilegedJwt(token: String): Boolean {
        val payload = token.split('.').getOrNull(1) ?: return false
        val decoded = decodeJwtPayload(payload) ?: return false
        val role = runCatching { JSONObject(decoded).optString("role") }.getOrDefault("")
        return role == "service_role" || role == "supabase_admin"
    }

    private fun jwtSubject(token: String): String? {
        val payload = token.split('.').getOrNull(1) ?: return null
        val decoded = decodeJwtPayload(payload) ?: return null
        return runCatching { JSONObject(decoded).optString("sub").takeIf { it.isNotBlank() } }.getOrNull()
    }

    private fun decodeJwtPayload(payload: String): String? {
        val normalized = payload.replace('-', '+').replace('_', '/').trimEnd('=')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return runCatching {
            android.util.Base64.decode(padded, android.util.Base64.DEFAULT).toString(Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        const val PAGE_SIZE = 500
        private const val MAX_PAGES = 100
        private const val MAX_RECORDS = 50_000
        private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        private val PROFILE_ID = Regex("^[A-Za-z0-9_-]{1,100}$")
    }
}
