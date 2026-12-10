package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A10 rollback kanıtı — gerçek Room veritabanı + SQLite trigger ile hata enjeksiyonu.
 *
 * `removeItem` tek `@Transaction` içinde önce kaydı siler, sonra tombstone yazar.
 * Tombstone INSERT'i trigger ile `RAISE(ABORT)` yaptırıldığında Room transaction'ı
 * geri almalıdır: saved item veritabanında kalmalı, tombstone oluşmamalı,
 * profil tercihleri ve diğer profil verileri değişmemelidir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoveItemRollbackTest {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    private val initialPreferences = JSONObject(
        """{"disliked":["tv:1399"],"hidden":["movie:680"],"providers":[],"mood":"","reminders":false,"notified":[]}"""
    )

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("a10-rollback-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun tombstoneWriteFailureRollsBackDeleteAndKeepsPreferences() = runBlocking {
        val profile = repository.createProfile("A10 Rollback")
        database.cinethosDao().upsertProfile(
            profile.copy(preferencesJson = initialPreferences.toString())
        )
        // Çok profilli eski Room verisini temsil eden test fixture; yeni profil API'si
        // tek profil kuralını koruduğundan ikinci kayıt doğrudan DAO ile seed edilir.
        val otherProfile = profile.copy(profileId = "PROFILE-OTHER", name = "Diğer Profil")
        database.cinethosDao().upsertProfile(otherProfile)
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(
                profile.profileId, "movie", "680", "A10 Film", "completed",
                9.0, null, """{"id":680,"media_type":"movie","title":"A10 Film","status":"completed"}"""
            ),
            // Aynı numeric ID, farklı mediaType: silme yalnız movie'yi etkilemeli.
            SavedItemEntity(
                profile.profileId, "tv", "680", "A10 Dizi", "watching",
                null, null, """{"id":680,"media_type":"tv","title":"A10 Dizi","status":"watching"}"""
            ),
            SavedItemEntity(
                otherProfile.profileId, "movie", "680", "Diğer Film", "watchlist",
                null, null, """{"id":680,"media_type":"movie","title":"Diğer Film","status":"watchlist"}"""
            )
        ))

        // Hata enjeksiyonu: yalnız bu profil/anahtar için tombstone INSERT'i abort eder.
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_tombstone_insert
            BEFORE INSERT ON tombstones
            WHEN NEW.profileId = '${profile.profileId}' AND NEW.mediaKey = 'movie:680'
            BEGIN
                SELECT RAISE(ABORT, 'injected tombstone failure');
            END
            """.trimIndent()
        )

        var thrown: Throwable? = null
        try {
            repository.removeItem(profile.profileId, "movie", "680")
        } catch (t: Throwable) {
            thrown = t
        }
        assertNotNull("removeItem hata üretmeliydi (tombstone yazımı başarısız)", thrown)

        // Rollback: kayıt yerinde, tombstone yok.
        assertNotNull(
            "Transaction geri alınmadı: saved item silinmiş",
            repository.getItem(profile.profileId, "movie", "680")
        )
        assertTrue(
            "Başarısız tombstone yazımına rağmen tombstone oluşmuş",
            database.cinethosDao().getTombstones(profile.profileId).isEmpty()
        )

        // Tercihler ve diğer veriler değişmedi.
        assertEquals(
            "hidden",
            repository.currentSpecialStatus(profile.profileId, "movie", "680")
        )
        assertEquals(
            "disliked",
            repository.currentSpecialStatus(profile.profileId, "tv", "1399")
        )
        assertEquals(
            initialPreferences.toString(),
            JSONObject(database.cinethosDao().getProfile(profile.profileId)!!.preferencesJson).toString()
        )
        assertNotNull(
            "Aynı profildeki tv:680 kaydı etkilenmemeli",
            repository.getItem(profile.profileId, "tv", "680")
        )
        assertNotNull(
            "Diğer profilin kaydı etkilenmemeli",
            repository.getItem(otherProfile.profileId, "movie", "680")
        )

        // Trigger kaldırıldığında aynı çağrı başarılı olmalı: silme + tombstone.
        database.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_tombstone_insert")
        assertTrue(repository.removeItem(profile.profileId, "movie", "680"))
        assertNull(repository.getItem(profile.profileId, "movie", "680"))
        assertEquals(
            setOf("movie:680"),
            database.cinethosDao().getTombstones(profile.profileId).map { it.mediaKey }.toSet()
        )
    }
}
