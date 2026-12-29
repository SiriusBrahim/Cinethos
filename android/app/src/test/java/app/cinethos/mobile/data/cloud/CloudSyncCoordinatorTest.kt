package app.cinethos.mobile.data.cloud

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloudSyncCoordinatorTest {
    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var dao: CinethosDao
    private lateinit var gateway: FakeCloudGateway
    private lateinit var sessions: InMemorySessionStore
    private lateinit var coordinator: CloudSyncCoordinator
    private var nowMs = IsoTime.parseIso("2026-06-01T12:00:00Z")!!

    private val user1 = CloudSession("user-1", "test@example.test", "access-1", "refresh-1", Long.MAX_VALUE)

    @Before fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries().build()
        dao = database.cinethosDao()
        gateway = FakeCloudGateway()
        gateway.signInSession = user1
        sessions = InMemorySessionStore()
        coordinator = CloudSyncCoordinator(
            gatewayProvider = { gateway },
            sessionStore = sessions,
            dao = dao,
            stateStore = CloudSyncStateStore(context),
            deviceId = "device-test",
            now = { nowMs }
        )
    }

    @After fun tearDown() {
        database.close()
    }

    private fun newCoordinator() = CloudSyncCoordinator(
        gatewayProvider = { gateway },
        sessionStore = sessions,
        dao = dao,
        stateStore = CloudSyncStateStore(context),
        deviceId = "device-test",
        now = { nowMs }
    )

    private suspend fun seedProfile(id: String, name: String = "Ana Profil") {
        if (dao.getProfile(id) == null) {
            dao.insertProfile(
                ProfileEntity(
                    id, name, "2026-01-01T00:00:00Z",
                    """{"disliked":[],"hidden":[],"providers":[],"mood":"","reminders":false,"notified":[]}""",
                    false, 3
                )
            )
        }
        if (dao.getMetadata("activeProfileId") == null) {
            dao.putMetadata(listOf(DocumentMetadataEntity("activeProfileId", id)))
        }
    }

    private suspend fun seedItem(
        profileId: String = "PROFILE-A",
        mediaId: String = "10",
        title: String = "Arrival",
        status: String = "watchlist",
        updatedAt: String = "2026-01-02T00:00:00Z",
        rating: Double? = null
    ) {
        dao.upsertSavedItems(listOf(
            SavedItemEntity(
                profileId, "movie", mediaId, title, status, rating, updatedAt,
                JSONObject().put("title", title).put("media_type", "movie")
                    .put("status", status).put("personal_rating", rating ?: JSONObject.NULL).toString()
            )
        ))
    }

    private fun remoteRecord(
        profileId: String = "PROFILE-A",
        kind: String = "item",
        key: String = "movie:10",
        revision: Int = 1,
        updatedAt: String = "2026-03-01T00:00:00Z",
        deletedAt: String? = null,
        deviceId: String = "device-other",
        payload: JSONObject? = JSONObject().put("title", "Remote").put("status", "watching")
    ) = CloudRecord(
        id = "$profileId:$kind:$key",
        profileId = profileId,
        kind = kind,
        key = key,
        revision = revision,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        deviceId = deviceId,
        payload = payload
    )

    @Test fun signInLinksActiveProfileAndSignOutClearsSessionAndState() = runBlocking {
        seedProfile("PROFILE-A")
        seedProfile("PROFILE-B")
        dao.putMetadata(listOf(DocumentMetadataEntity("activeProfileId", "PROFILE-A")))
        coordinator.signIn("test@example.test", "password123")

        val snapshot = coordinator.snapshot()
        assertTrue(snapshot.configured)
        assertTrue(snapshot.signedIn)
        assertEquals("test@example.test", snapshot.email)
        assertEquals(setOf("PROFILE-A"), snapshot.linkedProfileIds)

        val report = coordinator.sync()
        assertTrue(report.ok)
        assertNotNull(coordinator.snapshot().lastSyncAt)

        gateway.signOutError = CloudRequestException("Ağ yok", 0, "network_error", true)
        coordinator.signOut()
        assertEquals(1, gateway.signOutCalls)
        assertNull(sessions.read())
        val after = coordinator.snapshot()
        assertFalse(after.signedIn)
        assertTrue(after.linkedProfileIds.isEmpty())
        assertTrue(CloudSyncStateStore(context).read("user-1").base.isEmpty())
    }

    @Test fun signUpRequiringVerificationDoesNotPersistSession() = runBlocking {
        seedProfile("PROFILE-A")
        gateway.signUpResult = CloudAuthResult(null, true)
        val result = coordinator.signUp("test@example.test", "password123")
        assertNull(result.session)
        assertTrue(result.emailVerificationRequired)
        assertNull(sessions.read())
        assertFalse(coordinator.snapshot().signedIn)
        assertTrue(CloudSyncStateStore(context).read("user-1").linkedProfileIds.isEmpty())
    }

    @Test fun firstSyncPushesLocalDataAndSecondSyncIsIdempotent() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        dao.upsertTombstones(listOf(TombstoneEntity("PROFILE-A", "movie:20", "2026-01-03T00:00:00Z")))
        coordinator.signIn("test@example.test", "password123")

        val first = coordinator.sync()
        assertTrue(first.ok)
        assertEquals(3, first.pushed)
        assertEquals(0, first.pulled)
        assertEquals(3, gateway.serverRows("user-1").size)
        val firstPushCalls = gateway.pushCalls

        val second = coordinator.sync()
        assertTrue(second.ok)
        assertEquals(0, second.pushed)
        assertEquals(0, second.pulled)
        assertEquals(firstPushCalls, gateway.pushCalls)
        assertEquals(3, gateway.serverRows("user-1").size)
        assertEquals(3, CloudSyncStateStore(context).read("user-1").base.size)
    }

    @Test fun pullAppliesLinkedTombstoneAndExplicitRemoteProfileImport() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem(mediaId = "10", updatedAt = "2026-01-02T00:00:00Z")
        coordinator.signIn("test@example.test", "password123")

        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-A", kind = "item", key = "movie:10",
                revision = 2, updatedAt = "2026-03-01T00:00:00Z",
                deletedAt = "2026-03-01T00:00:00Z", payload = null
            )
        )
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-B", kind = "profile", key = "preferences",
                revision = 1, updatedAt = "2026-02-01T00:00:00Z",
                payload = JSONObject().put("name", "Bulut Profili").put("createdAt", "2026-02-01T00:00:00Z")
                    .put("preferences", JSONObject().put("mood", "sakin")).put("isDemo", false)
                    .put("sourceSchemaVersion", 3)
            )
        )
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-B", kind = "item", key = "tv:5",
                revision = 1, updatedAt = "2026-02-02T00:00:00Z",
                payload = JSONObject().put("title", "Dizi").put("status", "watching")
            )
        )

        val report = coordinator.sync()
        assertTrue(report.ok)
        assertEquals(1, report.pulled)
        assertNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertEquals("2026-03-01T00:00:00Z", dao.getTombstones("PROFILE-A").single { it.mediaKey == "movie:10" }.deletedAt)
        // Uzak profil kendiliğinden içe alınmaz.
        assertNull(dao.getProfile("PROFILE-B"))
        assertFalse(coordinator.snapshot().linkedProfileIds.contains("PROFILE-B"))

        val discovered = coordinator.discoverRemoteProfiles()
        assertEquals(listOf("PROFILE-B"), discovered.map { it.profileId })
        assertEquals("Bulut Profili", discovered.single().name)
        val imported = coordinator.importRemoteProfile("PROFILE-B")
        assertTrue(imported.ok)
        assertEquals("Bulut Profili", dao.getProfile("PROFILE-B")?.name)
        assertEquals("Dizi", dao.getSavedItem("PROFILE-B", "tv", "5")?.title)
        assertTrue(coordinator.snapshot().linkedProfileIds.contains("PROFILE-B"))
        assertTrue(coordinator.discoverRemoteProfiles().isEmpty())
    }

    @Test fun pushFailureKeepsPendingQueueAndNextSyncRetriesWithoutDuplicate() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        gateway.pushError = CloudRequestException("Bulut servisine ulaşılamadı.", 0, "network_error", true)

        val failed = coordinator.sync()
        assertFalse(failed.ok)
        assertTrue(failed.retryable)
        assertEquals(0, failed.pushed)
        assertEquals(2, coordinator.snapshot().pendingCount)
        assertTrue(gateway.serverRows("user-1").isEmpty())

        gateway.pushError = null
        val retried = coordinator.sync()
        assertTrue(retried.ok)
        assertEquals(2, retried.pushed)
        assertEquals(0, coordinator.snapshot().pendingCount)
        assertEquals(2, gateway.serverRows("user-1").size)
        assertEquals(2, gateway.pushCalls)

        val third = coordinator.sync()
        assertTrue(third.ok)
        assertEquals(0, third.pushed)
        assertEquals(2, gateway.serverRows("user-1").size)
    }

    @Test fun pullFailureDoesNotMutateRoomAndIsRetryable() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        gateway.pullError = CloudRequestException("Bulut servisine ulaşılamadı.", 503, "unavailable", true)

        val report = coordinator.sync()
        assertFalse(report.ok)
        assertTrue(report.retryable)
        assertEquals(0, gateway.pushCalls)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertEquals(0, gateway.serverRows("user-1").size)
    }

    @Test fun remoteTombstoneAppliesAndDoesNotResurrectOnNextSync() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem(mediaId = "10", updatedAt = "2026-01-02T00:00:00Z")
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-A", key = "movie:10", revision = 2,
                updatedAt = "2026-03-01T00:00:00Z", deletedAt = "2026-03-01T00:00:00Z", payload = null
            )
        )
        val applied = coordinator.sync()
        assertTrue(applied.ok)
        assertEquals(1, applied.pulled)
        assertNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertNotNull(dao.getTombstones("PROFILE-A").firstOrNull { it.mediaKey == "movie:10" })

        val next = coordinator.sync()
        assertTrue(next.ok)
        assertEquals(0, next.pulled)
        assertEquals(0, next.pushed)
        assertNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertEquals("2026-03-01T00:00:00Z", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").deletedAt)
    }

    @Test fun bothModifiedConflictRequiresChoiceAndKeepLocalBumpsRevision() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        gateway.putRemote(
            "user-1",
            remoteRecord(
                key = "movie:10", revision = 2, updatedAt = "2026-03-15T00:00:00Z",
                payload = JSONObject().put("title", "Remote").put("status", "watching")
            )
        )
        val conflicted = coordinator.sync()
        assertEquals(1, conflicted.conflicts.size)
        assertEquals("both-modified", conflicted.conflicts.single().reason)
        assertEquals("completed", dao.getSavedItem("PROFILE-A", "movie", "10")?.status)
        assertEquals("Remote", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))
        assertEquals(1, coordinator.snapshot().conflicts.size)

        val conflictId = conflicted.conflicts.single().id
        val resolved = coordinator.resolveConflict(conflictId, keepLocal = true)
        assertTrue(resolved.ok)
        assertEquals(1, resolved.pushed)
        assertTrue(coordinator.snapshot().conflicts.isEmpty())
        val winning = gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10")
        assertEquals(3, winning.revision)
        assertEquals("completed", winning.payload?.optString("status"))
        assertEquals("Arrival", winning.payload?.optString("title"))
        assertEquals("completed", dao.getSavedItem("PROFILE-A", "movie", "10")?.status)

        val convergence = coordinator.sync()
        assertTrue(convergence.ok)
        assertEquals(0, convergence.pushed)
        assertEquals(0, convergence.pulled)
    }

    @Test fun useRemoteConflictChoiceAppliesRemoteToRoom() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        gateway.putRemote(
            "user-1",
            remoteRecord(
                key = "movie:10", revision = 2, updatedAt = "2026-03-15T00:00:00Z",
                payload = JSONObject().put("title", "Remote").put("status", "watching")
            )
        )
        val conflicted = coordinator.sync()
        val conflictId = conflicted.conflicts.single().id
        val resolved = coordinator.resolveConflict(conflictId, keepLocal = false)
        assertTrue(resolved.ok)
        assertEquals(1, resolved.pulled)
        assertTrue(coordinator.snapshot().conflicts.isEmpty())
        val item = dao.getSavedItem("PROFILE-A", "movie", "10")!!
        assertEquals("Remote", item.title)
        assertEquals("watching", item.status)
        assertEquals("Remote", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))

        val convergence = coordinator.sync()
        assertTrue(convergence.ok)
        assertEquals(0, convergence.pushed)
        assertEquals(0, convergence.pulled)
    }

    @Test fun remoteDeleteOlderThanLocalEditIsConflictAndDoesNotDeleteLocal() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem(updatedAt = "2026-04-01T00:00:00Z")
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        gateway.putRemote(
            "user-1",
            remoteRecord(
                key = "movie:10", revision = 2, updatedAt = "2026-03-01T00:00:00Z",
                deletedAt = "2026-03-01T00:00:00Z", payload = null
            )
        )
        val report = coordinator.sync()
        assertEquals(1, report.conflicts.size)
        assertEquals("deleted-remotely-but-edited-locally", report.conflicts.single().reason)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
        assertTrue(dao.getTombstones("PROFILE-A").none { it.mediaKey == "movie:10" })
        assertEquals("2026-03-01T00:00:00Z", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").deletedAt)
    }

    @Test fun corruptRemoteRecordFailsClosedWithoutWrites() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        gateway.putRemote(
            "user-1",
            CloudRecord(
                id = "PROFILE-A:item:bad key", profileId = "PROFILE-A", kind = "item", key = "bad key",
                revision = 1, updatedAt = "2026-03-01T00:00:00Z", deletedAt = null,
                deviceId = "device-other", payload = JSONObject().put("title", "Kötü")
            )
        )
        val report = coordinator.sync()
        assertFalse(report.ok)
        assertFalse(report.retryable)
        assertEquals(0, gateway.pushCalls)
        assertEquals(1, dao.getAllProfiles().size)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
    }

    @Test fun importRemoteProfileFailsClosedOnCorruptRecordWithoutWrites() = runBlocking {
        seedProfile("PROFILE-A")
        coordinator.signIn("test@example.test", "password123")
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-B", kind = "profile", key = "preferences",
                payload = JSONObject().put("name", "B").put("createdAt", "2026-02-01T00:00:00Z")
                    .put("preferences", JSONObject()).put("isDemo", false).put("sourceSchemaVersion", 3)
            )
        )
        gateway.putRemote(
            "user-1",
            CloudRecord(
                id = "PROFILE-B:item:bad key", profileId = "PROFILE-B", kind = "item", key = "bad key",
                revision = 1, updatedAt = "2026-02-02T00:00:00Z", deletedAt = null,
                deviceId = "device-other", payload = JSONObject().put("title", "C")
            )
        )
        val report = coordinator.importRemoteProfile("PROFILE-B")
        assertFalse(report.ok)
        assertNull(dao.getProfile("PROFILE-B"))
        assertFalse(coordinator.snapshot().linkedProfileIds.contains("PROFILE-B"))
    }

    @Test fun sessionRefreshPersistsNewTokensAndUsesNewAccessToken() = runBlocking {
        seedProfile("PROFILE-A")
        gateway.signInSession = CloudSession("user-1", "old@example.test", "old-access", "old-refresh", 1000L)
        gateway.refreshSession = CloudSession("", "new@example.test", "new-access", "new-refresh", nowMs + 3_600_000L)
        coordinator.signIn("old@example.test", "password123")
        assertEquals("old-access", sessions.read()?.accessToken)

        val report = coordinator.sync()
        assertTrue(report.ok)
        assertEquals(1, gateway.refreshCalls)
        val session = sessions.read()!!
        assertEquals("user-1", session.userId)
        assertEquals("new@example.test", session.email)
        assertEquals("new-access", session.accessToken)
        assertEquals("new-refresh", session.refreshToken)
        assertTrue(gateway.pushedSessions.all { it.accessToken == "new-access" })
    }

    @Test fun accountIsolationUsesSeparateBaseAndRemoteRows() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)
        assertEquals(2, gateway.serverRows("user-1").size)

        gateway.signInSession = CloudSession("user-2", "other@example.test", "access-2", "refresh-2", Long.MAX_VALUE)
        coordinator.signIn("other@example.test", "password123")
        val second = coordinator.sync()
        assertTrue(second.ok)
        assertEquals(2, second.pushed)
        assertEquals(2, gateway.serverRows("user-2").size)
        assertEquals(2, CloudSyncStateStore(context).read("user-2").base.size)
        assertEquals(2, CloudSyncStateStore(context).read("user-1").base.size)

        seedItem(title = "Yeni Başlık", updatedAt = "2026-05-01T00:00:00Z")
        val update = coordinator.sync()
        assertTrue(update.ok)
        assertEquals("Yeni Başlık", gateway.serverRows("user-2").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))
        assertEquals("Arrival", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))
    }

    @Test fun unlinkingProfileStopsFutureUploadsWithoutTouchingLocalData() = runBlocking {
        seedProfile("PROFILE-A")
        seedProfile("PROFILE-B", "B")
        seedItem(profileId = "PROFILE-A")
        coordinator.signIn("test@example.test", "password123")
        coordinator.setProfileLinked("PROFILE-B", true)
        assertEquals(setOf("PROFILE-A", "PROFILE-B"), coordinator.snapshot().linkedProfileIds)

        coordinator.setProfileLinked("PROFILE-A", false)
        val report = coordinator.sync()
        assertTrue(report.ok)
        assertEquals(1, report.pushed)
        assertTrue(gateway.pushedRecords.all { it.profileId == "PROFILE-B" })
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
    }

    @Test fun unlinkedProfileIsNotPulledEvenWhenServerHasRows() = runBlocking {
        seedProfile("PROFILE-A")
        seedProfile("PROFILE-B", "B")
        seedItem(profileId = "PROFILE-A", title = "Local Arrival")
        coordinator.signIn("test@example.test", "password123")
        coordinator.setProfileLinked("PROFILE-B", true)
        assertTrue(coordinator.sync().ok)
        assertTrue(gateway.serverRows("user-1").containsKey("PROFILE-A:item:movie:10"))

        coordinator.setProfileLinked("PROFILE-A", false)
        // Sunucuda bağlantısı kaldırılan profile ait daha yeni veri ve yeni bir profil var.
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-A", key = "movie:10", revision = 2,
                updatedAt = "2026-04-01T00:00:00Z",
                payload = JSONObject().put("title", "Server Overwrite").put("status", "completed")
            )
        )
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-R", kind = "profile", key = "preferences", revision = 1,
                payload = JSONObject().put("name", "Uzak").put("createdAt", "2026-02-01T00:00:00Z")
                    .put("preferences", JSONObject()).put("isDemo", false).put("sourceSchemaVersion", 3)
            )
        )
        val pushesBefore = gateway.pushCalls
        val report = coordinator.sync()
        assertTrue(report.ok)
        assertEquals(0, report.pulled)
        assertEquals(pushesBefore, gateway.pushCalls)
        assertEquals("Local Arrival", dao.getSavedItem("PROFILE-A", "movie", "10")?.title)
        assertEquals("Server Overwrite", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))
        assertFalse(coordinator.snapshot().linkedProfileIds.contains("PROFILE-A"))
        assertFalse(coordinator.snapshot().linkedProfileIds.contains("PROFILE-R"))
        assertNull(dao.getProfile("PROFILE-R"))
        assertEquals(setOf("PROFILE-B"), coordinator.snapshot().linkedProfileIds)
    }

    @Test fun unlinkingAllProfilesStaysUnlinkedAfterRestartAndPreservesLocalData() = runBlocking {
        seedProfile("PROFILE-A")
        seedProfile("PROFILE-B", "B")
        seedItem(profileId = "PROFILE-A", title = "Keep Me")
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        coordinator.setProfileLinked("PROFILE-A", false)
        coordinator.setProfileLinked("PROFILE-B", false)
        assertEquals(emptySet<String>(), coordinator.snapshot().linkedProfileIds)
        val empty = coordinator.sync()
        assertTrue(empty.ok)
        assertEquals(0, empty.pulled)
        assertEquals(0, empty.pushed)

        // Uygulama yeniden açılır: boş seçim varsayılan profille doldurulmaz.
        val restarted = newCoordinator()
        assertEquals(emptySet<String>(), restarted.snapshot().linkedProfileIds)
        gateway.putRemote(
            "user-1",
            remoteRecord(
                profileId = "PROFILE-A", key = "movie:10", revision = 2,
                payload = JSONObject().put("title", "Remote").put("status", "watching")
            )
        )
        val report = restarted.sync()
        assertTrue(report.ok)
        assertEquals(0, report.pulled)
        assertEquals(0, report.pushed)
        assertEquals(emptySet<String>(), restarted.snapshot().linkedProfileIds)
        assertEquals("Keep Me", dao.getSavedItem("PROFILE-A", "movie", "10")?.title)
        assertTrue(CloudSyncStateStore(context).read("user-1").profileSelectionInitialized)
    }

    @Test fun serverRevisionConflictDuringPushIsReportedAndDoesNotOverwrite() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem(updatedAt = "2026-01-02T00:00:00Z")
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)

        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        gateway.beforePush = {
            gateway.putRemote(
                "user-1",
                remoteRecord(
                    profileId = "PROFILE-A", key = "movie:10", revision = 2,
                    updatedAt = "2026-05-01T00:00:00Z", deviceId = "device-other",
                    payload = JSONObject().put("title", "Server Won").put("status", "watching")
                )
            )
        }
        val report = coordinator.sync()
        assertEquals(1, report.conflicts.size)
        val conflict = report.conflicts.single()
        assertEquals("revision-mismatch", conflict.reason)
        assertEquals("completed", conflict.local?.payload?.optString("status"))
        assertEquals(2, conflict.remote.revision)
        assertEquals("Server Won", conflict.remote.payload?.optString("title"))
        val server = gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10")
        assertEquals(2, server.revision)
        assertEquals("Server Won", server.payload?.optString("title"))
        assertEquals("completed", dao.getSavedItem("PROFILE-A", "movie", "10")?.status)
        assertEquals(0, coordinator.snapshot().pendingCount)
        assertEquals(1, coordinator.snapshot().conflicts.size)
    }

    @Test fun resolveConflictKeepLocalDoesNotOverwriteWhenServerChangesAgain() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)
        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        gateway.putRemote(
            "user-1",
            remoteRecord(
                key = "movie:10", revision = 2, updatedAt = "2026-03-15T00:00:00Z",
                payload = JSONObject().put("title", "Remote").put("status", "watching")
            )
        )
        val conflicted = coordinator.sync()
        val conflictId = conflicted.conflicts.single().id
        gateway.beforePush = {
            gateway.putRemote(
                "user-1",
                remoteRecord(
                    key = "movie:10", revision = 3, updatedAt = "2026-05-15T00:00:00Z",
                    deviceId = "device-third",
                    payload = JSONObject().put("title", "Third Device").put("status", "watchlist")
                )
            )
        }
        val report = coordinator.resolveConflict(conflictId, keepLocal = true)
        assertFalse(report.ok)
        assertEquals(1, report.conflicts.size)
        assertEquals(3, report.conflicts.single().remote.revision)
        assertEquals("Third Device", gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").payload?.optString("title"))
        assertEquals(3, gateway.serverRows("user-1").getValue("PROFILE-A:item:movie:10").revision)
        assertEquals(1, coordinator.snapshot().conflicts.size)
    }

    @Test fun corruptStateFailsClosedAndSignOutRecoversWithoutTouchingRoom() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)
        val pullCallsBefore = gateway.pullCalls
        val pushCallsBefore = gateway.pushCalls
        context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE)
            .edit().putString("user_user-1", "{broken").commit()

        val snapshot = coordinator.snapshot()
        assertEquals(CloudSyncStateStore.CORRUPT_MESSAGE, snapshot.lastError)
        assertTrue(snapshot.linkedProfileIds.isEmpty())
        val report = coordinator.sync()
        assertFalse(report.ok)
        assertFalse(report.retryable)
        assertEquals(CloudSyncStateStore.CORRUPT_MESSAGE, report.error)
        assertEquals(pullCallsBefore, gateway.pullCalls)
        assertEquals(pushCallsBefore, gateway.pushCalls)
        assertEquals(
            "{broken",
            context.getSharedPreferences("cinethos_cloud_sync_state", Context.MODE_PRIVATE)
                .getString("user_user-1", null)
        )
        val linkError = runCatching { coordinator.setProfileLinked("PROFILE-A", false) }.exceptionOrNull()
        assertTrue(linkError is IllegalStateException)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))

        coordinator.signOut()
        assertNull(sessions.read())
        assertFalse(CloudSyncStateStore(context).read("user-1").corrupt)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
    }

    @Test fun signOutWaitsForRunningSyncAndNoWriteStartsAfterSignOut() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        val started = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        gateway.pullStarted = started
        gateway.pullGate = gate
        val syncJob = async { coordinator.sync() }
        withTimeout(5_000) { started.await() }

        val signOutJob = launch { coordinator.signOut() }
        yield()
        yield()
        assertNotNull("signOut must wait for the running sync", sessions.read())
        assertEquals(0, gateway.signOutCalls)

        gate.complete(Unit)
        val report = withTimeout(5_000) { syncJob.await() }
        withTimeout(5_000) { signOutJob.join() }
        assertTrue(report.ok)
        assertNull(sessions.read())
        assertEquals(1, gateway.signOutCalls)
        val pullsAfter = gateway.pullCalls
        val pushesAfter = gateway.pushCalls
        assertEquals(1, sessions.read()?.let { 1 } ?: 1)

        val afterSignOut = coordinator.sync()
        assertFalse(afterSignOut.ok)
        assertEquals(pullsAfter, gateway.pullCalls)
        assertEquals(pushesAfter, gateway.pushCalls)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
    }

    @Test fun signInWithAnotherUserDuringSyncDoesNotMixBaseOrConflicts() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)
        assertEquals(2, CloudSyncStateStore(context).read("user-1").base.size)

        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        val started = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        gateway.pullStarted = started
        gateway.pullGate = gate
        val syncJob = async { coordinator.sync() }
        withTimeout(5_000) { started.await() }

        gateway.signInSession = CloudSession("user-2", "other@example.test", "access-2", "refresh-2", Long.MAX_VALUE)
        val signInJob = launch { coordinator.signIn("other@example.test", "password123") }
        yield()
        yield()
        assertEquals("user-1", sessions.read()?.userId)

        gate.complete(Unit)
        withTimeout(5_000) { syncJob.await() }
        withTimeout(5_000) { signInJob.join() }
        assertEquals("user-2", sessions.read()?.userId)
        val user2State = CloudSyncStateStore(context).read("user-2")
        assertTrue(user2State.base.isEmpty())
        assertTrue(user2State.conflicts.isEmpty())
        assertEquals(setOf("PROFILE-A"), user2State.linkedProfileIds)
        assertEquals(2, CloudSyncStateStore(context).read("user-1").base.size)
        assertTrue(coordinator.snapshot().conflicts.isEmpty())
        assertTrue(gateway.pushedSessions.all { it.userId == "user-1" })
    }

    @Test fun unlinkDuringSyncIsSerializedBeforeNextUpload() = runBlocking {
        seedProfile("PROFILE-A")
        seedProfile("PROFILE-B", "B")
        seedItem(profileId = "PROFILE-A")
        coordinator.signIn("test@example.test", "password123")
        coordinator.setProfileLinked("PROFILE-B", true)
        assertTrue(coordinator.sync().ok)

        seedItem(profileId = "PROFILE-B", mediaId = "20", title = "B Item", updatedAt = "2026-04-01T00:00:00Z")
        val started = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        gateway.pullStarted = started
        gateway.pullGate = gate
        val syncJob = async { coordinator.sync() }
        withTimeout(5_000) { started.await() }

        val unlinkJob = launch { coordinator.setProfileLinked("PROFILE-A", false) }
        yield()
        yield()
        assertTrue(coordinator.snapshot().linkedProfileIds.contains("PROFILE-A"))

        gate.complete(Unit)
        withTimeout(5_000) { syncJob.await() }
        withTimeout(5_000) { unlinkJob.join() }
        assertFalse(coordinator.snapshot().linkedProfileIds.contains("PROFILE-A"))

        gateway.pullStarted = null
        gateway.pullGate = null
        val pushesBefore = gateway.pushCalls
        val afterUnlink = coordinator.sync()
        assertTrue(afterUnlink.ok)
        assertEquals(pushesBefore, gateway.pushCalls)
        assertTrue(gateway.pushedRecords.filter { it.key == "movie:10" }.size == 1)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "10"))
    }

    @Test fun signOutDropsOldConflictStateAndNewUserStartsClean() = runBlocking {
        seedProfile("PROFILE-A")
        seedItem()
        coordinator.signIn("test@example.test", "password123")
        assertTrue(coordinator.sync().ok)
        seedItem(status = "completed", updatedAt = "2026-04-01T00:00:00Z")
        gateway.putRemote(
            "user-1",
            remoteRecord(
                key = "movie:10", revision = 2, updatedAt = "2026-03-15T00:00:00Z",
                payload = JSONObject().put("title", "Remote").put("status", "watching")
            )
        )
        assertEquals(1, coordinator.sync().conflicts.size)

        coordinator.signOut()
        assertTrue(CloudSyncStateStore(context).read("user-1").conflicts.isEmpty())
        assertTrue(CloudSyncStateStore(context).read("user-1").base.isEmpty())
        gateway.signInSession = CloudSession("user-2", "other@example.test", "access-2", "refresh-2", Long.MAX_VALUE)
        coordinator.signIn("other@example.test", "password123")
        val snapshot = coordinator.snapshot()
        assertTrue(snapshot.conflicts.isEmpty())
        assertTrue(CloudSyncStateStore(context).read("user-2").base.isEmpty())
        assertEquals("completed", dao.getSavedItem("PROFILE-A", "movie", "10")?.status)
    }
}

private class InMemorySessionStore : CloudSessionStore {
    private var session: CloudSession? = null
    override fun read(): CloudSession? = session
    override fun write(session: CloudSession) { this.session = session }
    override fun clear() { session = null }
}

private class FakeCloudGateway : CloudGateway {
    var signInSession = CloudSession("user-1", "test@example.test", "access-1", "refresh-1", Long.MAX_VALUE)
    var refreshSession: CloudSession? = null
    var signUpResult = CloudAuthResult(null, true)
    var signOutError: Exception? = null
    var pullError: Exception? = null
    var pushError: Exception? = null
    var beforePush: (suspend () -> Unit)? = null
    var pullStarted: CompletableDeferred<Unit>? = null
    var pullGate: CompletableDeferred<Unit>? = null
    var signOutCalls = 0
    var refreshCalls = 0
    var pullCalls = 0
    var pushCalls = 0
    val pushedSessions = mutableListOf<CloudSession>()
    val pushedRecords = mutableListOf<CloudRecord>()
    private val rowsByUser = mutableMapOf<String, MutableMap<String, CloudRecord>>()

    fun serverRows(userId: String): Map<String, CloudRecord> = rowsByUser[userId].orEmpty()

    fun putRemote(userId: String, record: CloudRecord) {
        rowsByUser.getOrPut(userId) { mutableMapOf() }[record.id] = record
    }

    override suspend fun signUp(email: String, password: String): CloudAuthResult = signUpResult
    override suspend fun signIn(email: String, password: String): CloudSession = signInSession
    override suspend fun refresh(refreshToken: String): CloudSession {
        refreshCalls += 1
        return refreshSession ?: throw CloudRequestException("Oturum yenilenemedi.", 401, "invalid_refresh", false)
    }
    override suspend fun signOut(session: CloudSession) {
        signOutCalls += 1
        signOutError?.let { throw it }
    }
    override suspend fun requestPasswordReset(email: String) = Unit
    override suspend fun resendVerification(email: String) = Unit
    override suspend fun pullRecords(session: CloudSession): List<CloudRecord> {
        pullCalls += 1
        pullStarted?.complete(Unit)
        pullGate?.await()
        pullError?.let { throw it }
        return rowsByUser[session.userId]?.values?.toList().orEmpty()
    }
    override suspend fun pushRecords(
        session: CloudSession,
        requests: List<CloudPushRequest>
    ): CloudPushResult {
        pushCalls += 1
        pushedSessions += session
        pushError?.let { throw it }
        beforePush?.invoke()
        val rows = rowsByUser.getOrPut(session.userId) { mutableMapOf() }
        val accepted = linkedSetOf<String>()
        val conflicts = mutableListOf<CloudSyncConflict>()
        requests.forEach { request ->
            val record = request.record
            val existing = rows[record.id]
            if (existing == null) {
                if (request.expectedRevision != 0) {
                    throw CloudRequestException("cloud_record_missing", 400, "P0002", false)
                }
                val stored = record.copy(revision = maxOf(1, record.revision))
                rows[record.id] = stored
                pushedRecords += stored
                accepted += record.id
                return@forEach
            }
            val sameContent = existing.profileId == record.profileId && existing.kind == record.kind &&
                existing.key == record.key && existing.deviceId == record.deviceId &&
                (existing.deletedAt ?: "") == (record.deletedAt ?: "") &&
                CloudSyncPlanner.stableStringify(existing.payload) == CloudSyncPlanner.stableStringify(record.payload)
            val idempotent = existing.revision == record.revision && sameContent &&
                (request.expectedRevision == existing.revision - 1 || request.expectedRevision == existing.revision)
            if (idempotent) {
                accepted += record.id
                return@forEach
            }
            if (request.expectedRevision != existing.revision) {
                conflicts += CloudSyncConflict(record.id, "revision-mismatch", record, existing)
                return@forEach
            }
            if (record.revision <= existing.revision) {
                throw CloudRequestException("revision_regression", 400, "22023", false)
            }
            val stored = record.copy(revision = maxOf(existing.revision + 1, record.revision))
            rows[record.id] = stored
            pushedRecords += stored
            accepted += record.id
        }
        return CloudPushResult(accepted, conflicts)
    }
    override suspend fun deleteAccount(session: CloudSession) {
        rowsByUser.remove(session.userId)
    }
}
