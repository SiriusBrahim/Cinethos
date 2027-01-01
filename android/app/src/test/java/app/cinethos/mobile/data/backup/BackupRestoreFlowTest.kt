package app.cinethos.mobile.data.backup

import android.content.Context
import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.ui.contract.AndroidBackupGateway
import app.cinethos.mobile.ui.contract.BackupRestoreMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P1.2 — Geri yükleme sonrası mevcut oturumdaki Room akışlarının güncellendiğini
 * doğrular. Kullanıcı hatası: veri Room'a yazılıyor ama ekranlar ancak uygulama
 * yeniden başlatılınca güncel veriyi gösteriyordu.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupRestoreFlowTest {
    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var dao: CinethosDao
    private lateinit var local: CinethosLocalRepository
    private lateinit var files: FakeFiles
    private lateinit var gateway: AndroidBackupGateway

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.cinethosDao()
        local = CinethosLocalRepository(
            dao,
            context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
        )
        files = FakeFiles()
        gateway = AndroidBackupGateway(context, database, files)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun restoreUpdatesObservedActiveProfileAndItemsWithoutRestart() = runBlocking {
        dao.insertProfiles(listOf(profile("PROFILE-LOCAL", "Yerel")))
        dao.insertSavedItems(listOf(item("PROFILE-LOCAL", "1", "Yerel film")))
        local.selectProfile("PROFILE-LOCAL")
        files.content = backupDocument(
            profileId = "PROFILE-BACKUP",
            items = listOf(10L to "Geri Yüklenen Bir", 11L to "Geri Yüklenen İki")
        )

        val activeValues = Channel<String?>(Channel.UNLIMITED)
        val backlog = Channel<List<SavedItemEntity>>(Channel.UNLIMITED)
        val collector = launch(Dispatchers.Default) {
            launch { local.observeActiveProfileId().collect { activeValues.send(it) } }
            launch { local.observeItems("PROFILE-BACKUP").collect { backlog.send(it) } }
        }
        try {
            assertEquals(
                "PROFILE-LOCAL",
                activeValues.awaitValue { it == "PROFILE-LOCAL" }
            )

            val outcome = gateway.restore("content://backup/restore.json", BackupRestoreMode.REPLACE_ALL)

            assertEquals(2, outcome.itemCount)
            assertEquals(
                "Aktif profil akışı geri yükleme sonrası yeni profile geçmeli.",
                "PROFILE-BACKUP",
                activeValues.awaitValue { it == "PROFILE-BACKUP" }
            )
            val items = backlog.awaitValue { it.size == 2 }
            assertEquals(setOf("Geri Yüklenen Bir", "Geri Yüklenen İki"), items.map { it.title }.toSet())
        } finally {
            collector.cancel()
        }

        // Yerel profil ve kaydı korunur; profil izolasyonu bozulmaz.
        assertEquals(setOf("PROFILE-LOCAL", "PROFILE-BACKUP"), dao.getAllProfiles().map { it.profileId }.toSet())
        assertEquals("Yerel film", dao.getSavedItem("PROFILE-LOCAL", "movie", "1")?.title)
        assertEquals("PROFILE-BACKUP", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun mergeRestoreKeepsActiveProfileAndUpdatesItsObservedItems() = runBlocking {
        dao.insertProfiles(listOf(profile("PROFILE-LOCAL", "Yerel")))
        local.selectProfile("PROFILE-LOCAL")
        files.content = backupDocument(
            profileId = "PROFILE-LOCAL",
            items = listOf(20L to "Birleşen Kayıt")
        )

        val backlog = Channel<List<SavedItemEntity>>(Channel.UNLIMITED)
        val collector = launch(Dispatchers.Default) {
            local.observeItems("PROFILE-LOCAL").collect { backlog.send(it) }
        }
        try {
            val initial = backlog.awaitValue { true }
            assertTrue(initial.isEmpty())

            gateway.restore("content://backup/merge.json", BackupRestoreMode.MERGE)

            val items = backlog.awaitValue { it.isNotEmpty() }
            assertEquals("Birleşen Kayıt", items.single().title)
        } finally {
            collector.cancel()
        }
        assertEquals("PROFILE-LOCAL", dao.getMetadata("activeProfileId"))
    }

    @Test
    fun mergeMapsBackupActiveProfileIntoCurrentLocalProfileWhenIdsDiffer() = runBlocking {
        dao.insertProfiles(listOf(profile("PROFILE-LOCAL", "Benim Profilim")))
        local.selectProfile("PROFILE-LOCAL")
        files.content = backupDocument(
            profileId = "PROFILE-BACKUP",
            items = listOf(30L to "Farklı Kimlikli Yedek Kaydı")
        )

        val backlog = Channel<List<SavedItemEntity>>(Channel.UNLIMITED)
        val collector = launch(Dispatchers.Default) {
            local.observeItems("PROFILE-LOCAL").collect { backlog.send(it) }
        }
        try {
            assertTrue(backlog.awaitValue { true }.isEmpty())
            val outcome = gateway.restore("content://backup/merge-different-id.json", BackupRestoreMode.MERGE)
            assertEquals(1, outcome.itemCount)

            val merged = backlog.awaitValue { it.isNotEmpty() }
            assertEquals("Farklı Kimlikli Yedek Kaydı", merged.single().title)
            assertEquals("PROFILE-LOCAL", merged.single().profileId)
        } finally {
            collector.cancel()
        }

        assertEquals("PROFILE-LOCAL", dao.getMetadata("activeProfileId"))
        assertEquals("Benim Profilim", dao.getProfile("PROFILE-LOCAL")?.name)
        assertEquals(null, dao.getProfile("PROFILE-BACKUP"))
        assertEquals(1, dao.countAllSavedItems())
    }

    private suspend fun <T> ReceiveChannel<T>.awaitValue(predicate: (T) -> Boolean): T =
        withTimeout(5_000) {
            var value = receive()
            while (!predicate(value)) value = receive()
            value
        }

    private fun profile(id: String, name: String) = ProfileEntity(
        profileId = id,
        name = name,
        createdAt = "2026-01-01T00:00:00Z",
        preferencesJson = "{}",
        isDemo = false,
        sourceSchemaVersion = 3
    )

    private fun item(profileId: String, id: String, title: String) = SavedItemEntity(
        profileId = profileId,
        mediaType = "movie",
        mediaId = id,
        title = title,
        status = "watchlist",
        personalRating = null,
        updatedAt = "2026-01-01T00:00:00.000Z",
        payloadJson = """{"id": $id, "media_type": "movie", "title": "$title", "status": "watchlist"}"""
    )

    private fun backupDocument(profileId: String, items: List<Pair<Long, String>>): String {
        val itemJson = items.joinToString(",") { (id, title) ->
            """{"id": $id, "media_type": "movie", "title": "$title", "status": "watchlist"}"""
        }
        return """
            {
              "version": 4,
              "activeProfileId": "$profileId",
              "profiles": [
                {
                  "id": "$profileId",
                  "name": "Yedek Profili",
                  "createdAt": "2026-01-01T00:00:00Z",
                  "preferences": {},
                  "items": [$itemJson],
                  "favoriteActors": [],
                  "isDemo": false
                }
              ],
              "exportedAt": "2026-12-01T00:00:00Z"
            }
        """.trimIndent()
    }

    private class FakeFiles : BackupFileGateway {
        var content: String = ""
        override suspend fun readBytes(uri: String, maxBytes: Long): ByteArray =
            content.toByteArray(Charsets.UTF_8)

        override suspend fun writeBytes(uri: String, bytes: ByteArray) = Unit
    }
}
