package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Local-first cloud coordinator. Room is read/written first (or in one atomic
 * pull transaction); Supabase receives optimistic-concurrency writes only
 * after the plan is safe. Session changes and profile link changes share the
 * same mutex as sync, so an old session can never write into a new session's
 * state. Transcripts/tokens never enter this class's logs or state store.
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
            linkedProfileIds = if (state.corrupt) emptySet() else state.linkedProfileIds,
            lastSyncAt = if (state.corrupt) null else state.lastSyncAt,
            pendingCount = if (state.corrupt) 0 else state.pendingIds.size,
            conflicts = if (state.corrupt) emptyList() else state.conflicts,
            lastError = if (state.corrupt) CloudSyncStateStore.CORRUPT_MESSAGE else state.lastError,
            lastRetryable = if (state.corrupt) false else state.lastRetryable
        )
    }

    override suspend fun signUp(email: String, password: String): CloudAuthResult = syncMutex.withLock {
        val gateway = requireGateway()
        val result = gateway.signUp(email, password)
        result.session?.let { session ->
            sessionStore.write(session)
            ensureDefaultLink(session.userId)
            onSessionChanged(true)
        }
        result
    }

    override suspend fun signIn(email: String, password: String) {
        syncMutex.withLock {
            val session = requireGateway().signIn(email, password)
            sessionStore.write(session)
            ensureDefaultLink(session.userId)
            onSessionChanged(true)
        }
    }

    override suspend fun signOut() {
        syncMutex.withLock {
            val session = sessionStore.read()
            if (session != null) {
                runCatching { gatewayProvider()?.signOut(session) }
                // Explicit sign-out is the recovery path for a corrupt state:
                // only the cloud mapping is cleared; Room data stays intact.
                runCatching { stateStore.write(session.userId, CloudSyncState()) }
            }
            sessionStore.clear()
            runCatching { onSessionChanged(false) }
        }
    }

    override suspend fun requestPasswordReset(email: String) {
        requireGateway().requestPasswordReset(email)
    }

    override suspend fun resendVerification(email: String) {
        requireGateway().resendVerification(email)
    }

    override suspend fun setProfileLinked(profileId: String, linked: Boolean) {
        syncMutex.withLock {
            val session = sessionStore.read() ?: throw IllegalStateException("Önce bulut hesabına giriş yap.")
            require(dao.getProfile(profileId) != null) { "Profil bulunamadı." }
            val state = stateStore.read(session.userId)
            if (state.corrupt) throw IllegalStateException(CloudSyncStateStore.CORRUPT_MESSAGE)
            val next = if (linked) state.linkedProfileIds + profileId else state.linkedProfileIds - profileId
            stateStore.write(
                session.userId,
                state.copy(
                    linkedProfileIds = next,
                    profileSelectionInitialized = true,
                    lastError = null,
                    lastRetryable = false
                )
            )
        }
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

    override suspend fun discoverRemoteProfiles(): List<CloudRemoteProfile> = syncMutex.withLock {
        val gateway = requireGateway()
        val initial = sessionStore.read() ?: throw IllegalStateException("Bulut hesabına giriş yapılmadı.")
        val session = ensureFreshSession(gateway, initial)
        val remote = gateway.pullRecords(session)
        val localIds = dao.getAllProfiles().map { it.profileId }.toSet()
        val linked = stateStore.read(session.userId).linkedProfileIds
        remote.forEach { CloudRecordMapper.validate(it) }
        remote.asSequence()
            .filter { it.kind == "profile" && it.deletedAt.isNullOrBlank() }
            .filter { it.profileId !in localIds && it.profileId !in linked }
            .map { record ->
                CloudRemoteProfile(
                    profileId = record.profileId,
                    name = record.payload?.optString("name").orEmpty().trim().ifBlank { record.profileId }.take(40),
                    updatedAt = record.updatedAt
                )
            }
            .distinctBy { it.profileId }
            .sortedBy { it.profileId }
            .toList()
    }

    override suspend fun importRemoteProfile(profileId: String): CloudSyncReport = syncMutex.withLock {
        val gateway = requireGateway()
        val initial = sessionStore.read()
            ?: return@withLock CloudSyncReport(false, 0, 0, emptyList(), false, "Bulut hesabına giriş yapılmadı.")
        val state = stateStore.read(initial.userId)
        if (state.corrupt) return@withLock corruptReport()
        require(profileId.matches(Regex("[A-Za-z0-9_-]{1,100}"))) { "Geçersiz profil kimliği." }
        require(dao.getProfile(profileId) == null) { "Bu profil zaten yerelde var; bağlantıyı aç veya kapat." }
        val session = ensureFreshSession(gateway, initial)
        if (!isCurrentSession(session)) return@withLock sessionChangedReport()
        val remote = gateway.pullRecords(session).filter { it.profileId == profileId }
        if (remote.none { it.kind == "profile" && it.deletedAt.isNullOrBlank() }) {
            return@withLock CloudSyncReport(false, 0, 0, state.conflicts, false, "Uzak profil bulunamadı.")
        }
        val normalized = try {
            remote.forEach { CloudRecordMapper.validate(it) }
            applyPulled(remote)
        } catch (error: Exception) {
            return@withLock CloudSyncReport(
                false, 0, 0, state.conflicts, false,
                "Bulut verisi yerel veriye uygulanamadı: ${safeError(error)}"
            )
        }
        val base = state.base.toMutableMap()
        normalized.forEach { base[it.id] = it }
        val next = state.copy(
            linkedProfileIds = state.linkedProfileIds + profileId,
            profileSelectionInitialized = true,
            base = base,
            lastSyncAt = IsoTime.format(now()),
            lastError = null,
            lastRetryable = false
        )
        if (!isCurrentSession(session)) return@withLock sessionChangedReport()
        val saved = runCatching { stateStore.write(session.userId, next) }.isSuccess
        return@withLock CloudSyncReport(
            ok = saved,
            pulled = normalized.size,
            pushed = 0,
            conflicts = next.conflicts,
            retryable = !saved,
            error = if (saved) null else "Eşitleme durumu kaydedilemedi."
        )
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
        if (stateBefore.corrupt) return corruptReport()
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
        if (!isCurrentSession(session)) return sessionChangedReport()

        var state = stateStore.read(session.userId)
        if (state.corrupt) return corruptReport()
        val localProfiles = dao.getAllProfiles()
        if (!state.profileSelectionInitialized) {
            val defaultId = dao.getMetadata("activeProfileId")
                ?.takeIf { id -> localProfiles.any { it.profileId == id } }
                ?: localProfiles.firstOrNull()?.profileId
            if (defaultId != null) {
                state = state.copy(
                    linkedProfileIds = setOf(defaultId),
                    profileSelectionInitialized = true
                )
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
            // Only explicitly linked profiles are considered. Rows of unlinked
            // profiles stay untouched on the server and are never applied to Room.
            remote = gateway.pullRecords(session).filter { it.profileId in mappedIds }
            remote.forEach { CloudRecordMapper.validate(it) }
        } catch (error: Exception) {
            val retryable = retryable(error)
            persistFailure(session.userId, state, error, retryable, localRecords.size)
            return CloudSyncReport(
                ok = false, pulled = 0, pushed = 0, conflicts = state.conflicts,
                retryable = retryable, error = safeError(error)
            )
        }
        if (!isCurrentSession(session)) return sessionChangedReport()

        val plan = CloudSyncPlanner.plan(localRecords, remote, state.base)
        val mutableBase = state.base.toMutableMap()
        var pulled = 0
        if (plan.pull.isNotEmpty()) {
            try {
                val normalizedPulled = applyPulled(plan.pull)
                pulled = normalizedPulled.size
                normalizedPulled.forEach { record -> mutableBase[record.id] = record }
            } catch (error: Exception) {
                persistFailure(session.userId, state, error, false, localRecords.size)
                return CloudSyncReport(
                    ok = false, pulled = 0, pushed = 0, conflicts = plan.conflicts,
                    retryable = false, error = "Bulut verisi yerel veriye uygulanamadı: ${safeError(error)}"
                )
            }
        }
        if (!isCurrentSession(session)) return sessionChangedReport()

        val allConflicts = plan.conflicts.toMutableList()
        val remainingPending = plan.push.map { it.id }.toMutableSet()
        var pushed = 0
        var pushFailure: Exception? = null
        for (batch in plan.push.chunked(batchSize.coerceIn(1, 200))) {
            if (!isCurrentSession(session)) return sessionChangedReport()
            try {
                val requests = batch.map { record ->
                    CloudPushRequest(record, state.base[record.id]?.revision ?: 0)
                }
                val result = gateway.pushRecords(session, requests)
                result.acceptedIds.forEach { id ->
                    val record = batch.firstOrNull { it.id == id } ?: return@forEach
                    mutableBase[id] = record
                    remainingPending.remove(id)
                    pushed += 1
                }
                result.conflicts.forEach { conflict ->
                    allConflicts.removeAll { it.id == conflict.id }
                    allConflicts += CloudSyncConflict(
                        id = conflict.id,
                        reason = conflict.reason,
                        local = batch.firstOrNull { it.id == conflict.id },
                        remote = conflict.remote
                    )
                    remainingPending.remove(conflict.id)
                }
            } catch (error: Exception) {
                pushFailure = error
                break
            }
        }

        if (!isCurrentSession(session)) return sessionChangedReport()
        val nowIso = IsoTime.format(now())
        val nextState = CloudSyncState(
            linkedProfileIds = state.linkedProfileIds.filter { id -> dao.getProfile(id) != null }.toSet(),
            profileSelectionInitialized = true,
            base = mutableBase,
            conflicts = allConflicts,
            pendingIds = remainingPending,
            lastSyncAt = if (pushFailure == null) nowIso else state.lastSyncAt,
            lastError = pushFailure?.let { safeError(it) },
            lastRetryable = pushFailure != null && retryable(pushFailure)
        )
        val stateSaved = runCatching { stateStore.write(session.userId, nextState) }.isSuccess
        val ok = pushFailure == null && stateSaved
        return CloudSyncReport(
            ok = ok,
            pulled = pulled,
            pushed = pushed,
            conflicts = allConflicts,
            retryable = if (pushFailure != null) retryable(pushFailure) else !stateSaved,
            error = when {
                pushFailure != null -> safeError(pushFailure)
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
        if (state.corrupt) return corruptReport()
        val conflict = state.conflicts.firstOrNull { it.id == recordId }
            ?: return CloudSyncReport(false, 0, 0, state.conflicts, false, "Çakışma bulunamadı.")
        val session = try {
            ensureFreshSession(gateway, initial)
        } catch (error: Exception) {
            val retryable = retryable(error)
            persistFailure(initial.userId, state, error, retryable)
            return CloudSyncReport(false, 0, 0, state.conflicts, retryable, safeError(error))
        }
        if (!isCurrentSession(session)) return sessionChangedReport()
        val (localPush, remotePull) = CloudSyncPlanner.resolveConflict(conflict, keepLocal)
        return try {
            val mutableBase = state.base.toMutableMap()
            var conflicts = state.conflicts
            if (remotePull != null) {
                CloudRecordMapper.validate(remotePull)
                val normalized = applyPulled(listOf(remotePull)).single()
                mutableBase[remotePull.id] = normalized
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
                if (!isCurrentSession(session)) return sessionChangedReport()
                val result = gateway.pushRecords(
                    session,
                    listOf(CloudPushRequest(push, expectedRevision = conflict.remote.revision))
                )
                val serverConflict = result.conflicts.firstOrNull { it.id == push.id }
                if (serverConflict != null || push.id !in result.acceptedIds) {
                    // Server changed again after the user decided; keep the new
                    // server row as an unresolved conflict instead of overwriting.
                    val updated = if (serverConflict != null) {
                        CloudSyncConflict(push.id, serverConflict.reason, push, serverConflict.remote)
                    } else {
                        conflict
                    }
                    conflicts = conflicts.filterNot { it.id == recordId } + updated
                    val next = state.copy(conflicts = conflicts, lastError = "Sunucu kaydı bu sırada değişti.")
                    stateStore.write(session.userId, next)
                    return CloudSyncReport(
                        ok = false, pulled = 0, pushed = 0, conflicts = conflicts,
                        retryable = false, error = "Sunucu kaydı bu sırada değişti; çakışma güncellendi."
                    )
                }
                mutableBase[push.id] = push
            }
            if (!isCurrentSession(session)) return sessionChangedReport()
            val next = state.copy(
                base = mutableBase,
                conflicts = conflicts.filterNot { it.id == recordId },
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
        if (state.corrupt || state.profileSelectionInitialized) return
        val profiles = dao.getAllProfiles()
        val active = dao.getMetadata("activeProfileId")
            ?.takeIf { id -> profiles.any { it.profileId == id } }
            ?: profiles.firstOrNull()?.profileId
        if (active != null) {
            stateStore.write(
                userId,
                state.copy(linkedProfileIds = setOf(active), profileSelectionInitialized = true)
            )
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
        if (state.corrupt) return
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

    private fun isCurrentSession(session: CloudSession): Boolean =
        sessionStore.read()?.userId == session.userId

    private fun corruptReport(): CloudSyncReport = CloudSyncReport(
        ok = false,
        pulled = 0,
        pushed = 0,
        conflicts = emptyList(),
        retryable = false,
        error = CloudSyncStateStore.CORRUPT_MESSAGE
    )

    private fun sessionChangedReport(): CloudSyncReport = CloudSyncReport(
        ok = false,
        pulled = 0,
        pushed = 0,
        conflicts = emptyList(),
        retryable = false,
        error = "Oturum değişti; eşitleme durduruldu."
    )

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
