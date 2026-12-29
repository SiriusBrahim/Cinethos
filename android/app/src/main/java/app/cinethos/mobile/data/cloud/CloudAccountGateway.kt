package app.cinethos.mobile.data.cloud

/** UI-facing snapshot; never contains access/refresh tokens or passwords. */
data class CloudAccountSnapshot(
    val configured: Boolean = false,
    val signedIn: Boolean = false,
    val email: String? = null,
    val userId: String? = null,
    val linkedProfileIds: Set<String> = emptySet(),
    val lastSyncAt: String? = null,
    val pendingCount: Int = 0,
    val conflicts: List<CloudSyncConflict> = emptyList(),
    val lastError: String? = null,
    val lastRetryable: Boolean = false
)

/** Native Compose cloud account/sync boundary. */
interface CloudAccountGateway {
    suspend fun snapshot(): CloudAccountSnapshot
    suspend fun signUp(email: String, password: String): CloudAuthResult
    suspend fun signIn(email: String, password: String)
    suspend fun signOut()
    suspend fun requestPasswordReset(email: String)
    suspend fun resendVerification(email: String)
    suspend fun sync(): CloudSyncReport
    suspend fun setProfileLinked(profileId: String, linked: Boolean)
    suspend fun resolveConflict(recordId: String, keepLocal: Boolean): CloudSyncReport
    /** Lists cloud profiles that are not present/linked on this device. */
    suspend fun discoverRemoteProfiles(): List<CloudRemoteProfile> = emptyList()
    /** Explicit user choice to import and link one remote profile. */
    suspend fun importRemoteProfile(profileId: String): CloudSyncReport =
        CloudSyncReport(false, 0, 0, emptyList(), false, "Uzak profil içe alınamadı.")
}

object UnavailableCloudAccountGateway : CloudAccountGateway {
    private const val MESSAGE = "Bulut hesabı bu derlemede yapılandırılmadı; yerel kullanım etkilenmez."
    override suspend fun snapshot(): CloudAccountSnapshot = CloudAccountSnapshot(configured = false)
    override suspend fun signUp(email: String, password: String): CloudAuthResult = throw IllegalStateException(MESSAGE)
    override suspend fun signIn(email: String, password: String) = throw IllegalStateException(MESSAGE)
    override suspend fun signOut() = Unit
    override suspend fun requestPasswordReset(email: String) = throw IllegalStateException(MESSAGE)
    override suspend fun resendVerification(email: String) = throw IllegalStateException(MESSAGE)
    override suspend fun sync(): CloudSyncReport = CloudSyncReport(
        ok = false,
        pulled = 0,
        pushed = 0,
        conflicts = emptyList(),
        retryable = false,
        error = MESSAGE
    )
    override suspend fun setProfileLinked(profileId: String, linked: Boolean) = throw IllegalStateException(MESSAGE)
    override suspend fun resolveConflict(recordId: String, keepLocal: Boolean): CloudSyncReport =
        sync()
}
