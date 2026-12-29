package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.sync.Mutex

/**
 * Local-first cloud coordinator. Room is read/written first (or in one atomic
 * pull transaction); Supabase receives idempotent upserts only after the plan
 * is safe. Transcripts/tokens never enter this class's logs or state store.
 */
class CloudSyncCoordinator(
    private val gatewayProvider: () -> CloudGateway?,
    private val sessionStore: CloudSessionStore,
    private val dao: CinethosDao,
    private val stateStore: CloudSyncStateStore,
    private val deviceId: String,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val onSessionChanged: (Boolean) -> Unit = {},
    private val batchSize: Int = 100
) : CloudAccountGateway {
    private val syncMutex = Mutex()

    fun isConfigured(): Boolean = runCatching { gatewayProvider() != null }.getOrDefault(false)

    fun currentSession(): CloudSession? = sessionStore.read()

    override suspend fun snapshot(): CloudAccountSnapshot {
        val gateway = runCatching { gatewayProvider() }.getOrNull()
        val session = sessionStore.read()
        val state = if (session != null) stateStore.read(session.userId) else CloudSyncState()
        return CloudAccountSnapshot(
            configured = gateway != null,
            signedIn = session != null,
            email = session?.email,
            userId = session?.userId,
            linkedProfileIds = state.linkedProfileIds,
            lastSyncAt = state.lastSyncAt,
            pendingCount = state.pendingIds.size,
            conflicts = state.conflicts,
            lastError = state.lastError,
            lastRetryable = state.lastRetryable
        )
    }

    override suspend fun signUp(email: String, password: String): CloudAuthResult {
        val gateway = requireGateway()
        val result = gateway.signUp(email, password)
        result.session?.let { session ->
            sessionStore.write(session)
            ensureDefaultLink(session.userId)
            onSessionChanged(true)
        }
        return result
    }

    override suspend fun signIn(email: String, password: String) {
        val session = requireGateway().signIn(email, password)
        sessionStore.write(session)
        ensureDefaultLink(session.userId)
        onSessionChanged(true)
    }

    override suspend fun signOut() {
        val session = sessionStore.read()
        if (session != null) {
            runCatching { gatewayProvider()?.signOut(session) }
            runCatching { stateStore.write(session.userId, CloudSyncState()) }
        }
        sessionStore.clear()
        onSessionChanged(false)
    }

    override suspend fun requestPasswordReset(email: String) {
        requireGateway().requestPasswordReset(email)
    }

    override suspend fun resendVerification(email: String) {
        requireGateway().resendVerification(email)
    }

    override suspend fun setProfileLinked(profileId: String, linked: Boolean) {
        val session = sessionStore.read() ?: throw IllegalStateException("Önce bulut hesabına giriş yap.")
        require(dao.getProfile(profileId) != null) { "Profil bulunamadı." }
        val state = stateStore.read(session.userId)
        val next = if (linked) state.linkedProfileIds + profileId else state.linkedProfileIds - profileId
        stateStore.write(session.userId, state.copy(linkedProfileIds = next))
    }

    override suspend fun sync(): CloudSyncReport {
        if (!syncMutex.tryLock()) {
            return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = emptyList(),
                retryable = true, error = "Eşitleme zaten sürüyor.", skippedBusy = true
            )
        }
        try {
            return runSyncLocked()
        } finally {
            syncMutex.unlock()
        }
    }

    override suspend fun resolveConflict(recordId: String, keepLocal: Boolean): CloudSyncReport {
        if (!syncMutex.tryLock()) {
            return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = emptyList(),
                retryable = true, error = "Eşitleme zaten sürüyor.", skippedBusy = true
            )
        }
        try {
            return resolveConflictLocked(recordId, keepLocal)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun runSyncLocked(): CloudSyncReport {
        val gateway = runCatching { gatewayProvider() }.getOrNull()
            ?: return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = emptyList(),
                retryable = false, error = "Bulut bağlantısı yapılandırılmadı."
            )
        val initial = sessionStore.read()
            ?: return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = emptyList(),
                retryable = false, error = "Bulut hesabına giriş yapılmadı."
            )
        val stateBefore = stateStore.read(initial.userId)
        val session = try {
            ensureFreshSession(gateway, initial)
        } catch (error: Exception) {
            val retryable = retryable(error)
            if (error is CloudRequestException && !retryable && error.httpStatus in setOf(400, 401, 403)) {
                sessionStore.clear()
                runCatching { onSessionChanged(false) }
            }
            persistFailure(initial.userId, stateBefore, error, retryable)
            return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = stateBefore.conflicts,
                retryable = retryable, error = safeError(error)
            )
        }

        var state = stateStore.read(session.userId)
        var localProfiles = dao.getAllProfiles()
        if (state.linkedProfileIds.isEmpty()) {
            val defaultId = dao.getMetadata("activeProfileId")
                ?.takeIf { id -> localProfiles.any { it.profileId == id } }
                ?: localProfiles.firstOrNull()?.profileId
            if (defaultId != null) {
                state = state.copy(linkedProfileIds = setOf(defaultId))
                stateStore.write(session.userId, state)
            }
        }
        val mappedIds = state.linkedProfileIds.intersect(localProfiles.map { it.profileId }.toSet())
        val localRecords = CloudRecordMapper.buildLocalRecords(
            profiles = localProfiles.filter { it.profileId in mappedIds },
            itemsByProfile = mappedIds.associateWith { dao.getSavedItemsForProfile(it) },
            actorsByProfile = mappedIds.associateWith { dao.getFavoriteActorsForProfile(it) },
            tombstonesByProfile = mappedIds.associateWith { dao.getTombstones(it) },
            base = state.base,
            deviceId = deviceId,
            nowIso = IsoTime.format(now())
        )

        val remote: List<CloudRecord>
        try {
            remote = gateway.pullRecords(session)
            remote.forEach { CloudRecordMapper.validate(it) }
        } catch (error: Exception) {
            val retryable = retryable(error)
            persistFailure(session.userId, state, error, retryable, localRecords.size)
            return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = state.conflicts,
                retryable = retryable, error = safeError(error)
            )
        }

        val plan = CloudSyncPlanner.plan(localRecords, remote, state.base)
        val mutableBase = state.base.toMutableMap()
        val linked = state.linkedProfileIds.toMutableSet()
        var pulled = 0
        if (plan.pull.isNotEmpty()) {
            try {
                val normalizedPulled = applyPulled(plan.pull)
                pulled = normalizedPulled.size
                normalizedPulled.forEach { record ->
                    mutableBase[record.id] = record
                    if (dao.getProfile(record.profileId) != null) linked += record.profileId
                }
            } catch (error: Exception) {
                persistFailure(session.userId, state, error, false, localRecords.size)
                return CloudSyncReport(
                    ok = false, pulled = 0, pushed = 0, conflicts = plan.conflicts,
                    retryable = false, error = "Bulut verisi yerel veriye uygulanamadı: ${safeError(error)}"
                )
            }
        }

        var pushed = 0
        var pushFailure: Exception? = null
        val pending = plan.push.map { it.id }.toMutableSet()
        for (batch in plan.push.chunked(batchSize.coerceIn(1, 200))) {
            try {
                gateway.pushRecords(session, batch)
                pushed += batch.size
                batch.forEach { record ->
                    mutableBase[record.id] = record
                    pending.remove(record.id)
                }
            } catch (error: Exception) {
                pushFailure = error
                break
            }
        }

        val nowIso = IsoTime.format(now())
        val remainingPending = if (pushFailure != null) {
            plan.push.drop(pushed).map { it.id }.toSet() + pending
        } else emptySet()
        val nextState = CloudSyncState(
            linkedProfileIds = linked.filter { id -> dao.getProfile(id) != null }.toSet(),
            base = mutableBase,
            conflicts = plan.conflicts,
            pendingIds = remainingPending,
            lastSyncAt = if (pushFailure == null) nowIso else state.lastSyncAt,
            lastError = pushFailure?.let { safeError(it) },
            lastRetryable = pushFailure != null && retryable(pushFailure!!)
        )
        val stateSaved = runCatching { stateStore.write(session.userId, nextState) }.isSuccess
        val ok = pushFailure == null && stateSaved
        return CloudSyncReport(
            ok = ok,
            pulled = pulled,
            pushed = pushed,
            conflicts = plan.conflicts,
            retryable = if (pushFailure != null) retryable(pushFailure!!) else !stateSaved,
            error = when {
                pushFailure != null -> safeError(pushFailure!!)
                !stateSaved -> "Eşitleme durumu kaydedilemedi."
                else -> null
            }
        )
    }

    private suspend fun resolveConflictLocked(recordId: String, keepLocal: Boolean): CloudSyncReport {
        val gateway = runCatching { gatewayProvider() }.getOrNull()
            ?: return CloudSyncReport(false, 0, 0, emptyList(), false, "Bulut bağlantısı yapılandırılmadı.")
        val initial = sessionStore.read()
            ?: return CloudSyncReport(false, 0, 0, emptyList(), false, "Bulut hesabına giriş yapılmadı.")
        val state = stateStore.read(initial.userId)
        val conflict = state.conflicts.firstOrNull { it.id == recordId }
            ?: return CloudSyncReport(false, 0, 0, state.conflicts, false, "Çakışma bulunamadı.")
        val session = try {
            ensureFreshSession(gateway, initial)
        } catch (error: Exception) {
            val retryable = retryable(error)
            persistFailure(initial.userId, state, error, retryable)
            return CloudSyncReport(false, 0, 0, state.conflicts, retryable, safeError(error))
        }
        val (localPush, remotePull) = CloudSyncPlanner.resolveConflict(conflict, keepLocal)
        return try {
            val mutableBase = state.base.toMutableMap()
            val linked = state.linkedProfileIds.toMutableSet()
            if (remotePull != null) {
                CloudRecordMapper.validate(remotePull)
                val normalized = applyPulled(listOf(remotePull)).single()
                mutableBase[remotePull.id] = normalized
                if (dao.getProfile(remotePull.profileId) != null) linked += remotePull.profileId
            }
            if (localPush != null) {
                val nowIso = IsoTime.format(now())
                val push = localPush.copy(
                    revision = maxOf(localPush.revision, conflict.remote.revision + 1),
                    updatedAt = nowIso,
                    // Kullanıcı yerel silmeyi açıkça seçtiyse silme damgası da
                    // yeni karar zamanına taşınır; aksi halde planlayıcı aynı
                    // kaydı tekrar çakışma sayardı.
                    deletedAt = if (localPush.deletedAt != null) nowIso else localPush.deletedAt,
                    deviceId = deviceId
                )
                CloudRecordMapper.validate(push)
                gateway.pushRecords(session, listOf(push))
                mutableBase[push.id] = push
            }
            val next = state.copy(
                base = mutableBase,
                conflicts = state.conflicts.filterNot { it.id == recordId },
                linkedProfileIds = linked.filter { id -> dao.getProfile(id) != null }.toSet(),
                pendingIds = state.pendingIds - recordId,
                lastSyncAt = IsoTime.format(now()),
                lastError = null,
                lastRetryable = false
            )
            stateStore.write(session.userId, next)
            CloudSyncReport(
                ok = true,
                pulled = if (remotePull != null) 1 else 0,
                pushed = if (localPush != null) 1 else 0,
                conflicts = next.conflicts,
                retryable = false
            )
        } catch (error: Exception) {
            val retryable = retryable(error)
            persistFailure(session.userId, state, error, retryable)
            CloudSyncReport(false, 0, 0, state.conflicts, retryable, safeError(error))
        }
    }

    private suspend fun ensureFreshSession(
        gateway: CloudGateway,
        initial: CloudSession
    ): CloudSession {
        if (initial.expiresAtEpochMs - 60_000L > now()) return initial
        val refreshed = gateway.refresh(initial.refreshToken)
        val merged = CloudSession(
            userId = refreshed.userId.ifBlank { initial.userId },
            email = refreshed.email ?: initial.email,
            accessToken = refreshed.accessToken,
            refreshToken = refreshed.refreshToken.ifBlank { initial.refreshToken },
            expiresAtEpochMs = refreshed.expiresAtEpochMs
        )
        sessionStore.write(merged)
        return merged
    }

    private suspend fun ensureDefaultLink(userId: String) {
        val state = stateStore.read(userId)
        if (state.linkedProfileIds.isNotEmpty()) return
        val profiles = dao.getAllProfiles()
        val active = dao.getMetadata("activeProfileId")
            ?.takeIf { id -> profiles.any { it.profileId == id } }
            ?: profiles.firstOrNull()?.profileId
        if (active != null) {
            stateStore.write(userId, state.copy(linkedProfileIds = setOf(active)))
        }
    }

    private suspend fun applyPulled(records: List<CloudRecord>): List<CloudRecord> {
        val profiles = mutableListOf<ProfileEntity>()
        val actors = mutableListOf<FavoriteActorEntity>()
        val replaceActors = mutableListOf<String>()
        val items = mutableListOf<SavedItemEntity>()
        val tombstones = mutableListOf<TombstoneEntity>()
        val deletedItems = mutableListOf<SavedItemEntity>()
        val clearedTombstones = mutableListOf<TombstoneEntity>()
        for (record in records) {
            CloudRecordMapper.validate(record)
            if (record.kind == "profile") {
                profiles += CloudRecordMapper.profileFromRecord(record)
                val mappedActors = CloudRecordMapper.actorsFromProfileRecord(record, emptyList())
                if (mappedActors != null) {
                    replaceActors += record.profileId
                    actors += mappedActors
                }
            } else if (!record.deletedAt.isNullOrBlank()) {
                tombstones += CloudRecordMapper.tombstoneFromRecord(record)
                val key = CloudRecordMapper.mediaKeyOf(record)
                    ?: throw IllegalArgumentException("INVALID_CLOUD_ITEM_KEY")
                deletedItems += SavedItemEntity(
                    profileId = record.profileId,
                    mediaType = key.first,
                    mediaId = key.second,
                    title = "",
                    status = "watchlist",
                    personalRating = null,
                    updatedAt = null,
                    payloadJson = "{}"
                )
            } else {
                val item = CloudRecordMapper.itemFromRecord(record)
                items += item
                clearedTombstones += TombstoneEntity(record.profileId, record.key, "")
            }
        }
        dao.applyCloudPull(
            profiles = profiles,
            favoriteActors = actors,
            replaceActorProfiles = replaceActors,
            items = items,
            tombstones = tombstones,
            deletedItems = deletedItems,
            clearedTombstones = clearedTombstones
        )
        // Base kaydı, Room'a yazılan kanonik payload ile saklanır. Aksi halde
        // sunucudan gelen eksik alanlı payload sonraki turda yerel değişiklik
        // sanılıp gereksiz geri yazma (echo push) üretirdi.
        return records.map { record ->
            when {
                record.kind == "profile" -> {
                    val profile = dao.getProfile(record.profileId)
                        ?: throw IllegalStateException("CLOUD_PROFILE_NOT_FOUND")
                    val actorsForProfile = dao.getFavoriteActorsForProfile(record.profileId)
                    record.copy(payload = CloudRecordMapper.profilePayload(profile, actorsForProfile))
                }
                !record.deletedAt.isNullOrBlank() -> record
                else -> {
                    val media = CloudRecordMapper.mediaKeyOf(record)
                        ?: throw IllegalArgumentException("INVALID_CLOUD_ITEM_KEY")
                    val item = dao.getSavedItem(record.profileId, media.first, media.second)
                        ?: throw IllegalStateException("CLOUD_ITEM_NOT_APPLIED")
                    record.copy(payload = CloudRecordMapper.itemPayload(item))
                }
            }
        }
    }

    private suspend fun persistFailure(
        userId: String,
        state: CloudSyncState,
        error: Exception,
        retryable: Boolean,
        localCount: Int = 0
    ) {
        val pending = if (state.pendingIds.isEmpty() && localCount > 0) emptySet() else state.pendingIds
        runCatching {
            stateStore.write(
                userId,
                state.copy(
                    pendingIds = pending,
                    lastError = safeError(error),
                    lastRetryable = retryable
                )
            )
        }
    }

    private fun retryable(error: Exception): Boolean = when (error) {
        is CloudRequestException -> error.retryable
        is IllegalArgumentException, is IllegalStateException -> false
        else -> true
    }

    internal fun safeError(error: Exception): String {
        val raw = error.message?.trim().orEmpty()
        if (raw.isEmpty()) return "Bulut işlemi tamamlanamadı."
        return raw
            .replace(Regex("eyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{5,}"), "[redacted]")
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[redacted-email]")
            .take(180)
    }

    private fun requireGateway(): CloudGateway =
        runCatching { gatewayProvider() }.getOrNull()
            ?: throw IllegalStateException("Bulut bağlantısı yapılandırılmadı.")
}
