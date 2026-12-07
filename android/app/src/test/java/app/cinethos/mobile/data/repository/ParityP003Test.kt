package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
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

/**
 * A2 parity regresyonu — HTML `ClientLibraryService` referansı P-003.
 *
 * Fixture `android/app/src/test/resources/parity/p-003.json` dosyadan okunur;
 * beklenen `preferencesAfterOperations` değerleri Android çıktısıyla karşılaştırılır.
 * Referans davranış: kaydetme, durum değiştirme ve puanlama hidden/disliked
 * tercihlerini temizlemez; ilgisiz tercihler değişmez.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ParityP003Test {
    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository

    private val fixture: JSONObject by lazy {
        val stream = javaClass.classLoader!!.getResourceAsStream("parity/p-003.json")
            ?: error("P-003 fixture test kaynaklarında bulunamadı: parity/p-003.json")
        JSONObject(stream.bufferedReader().use { it.readText() })
    }

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("parity-p003-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveStatusAndRatingMatchHtmlReferencePreferences() = runBlocking {
        val input = fixture.getJSONObject("input")
        val expected = fixture.getJSONObject("expected")
        val expectedPrefs = expected.getJSONObject("preferencesAfterOperations")
        val profile = seedProfile(input)

        // 1) Hidden işaretli içerik kaydedilir → hidden korunur.
        val savedHidden = repository.saveItem(
            profile.profileId, "movie", "680", "Fixture Film 680",
            "completed", payload(680, "movie", "Fixture Film 680", "watchlist")
        )
        assertEquals("hidden", repository.currentSpecialStatus(profile.profileId, "movie", "680"))
        assertEquals(expected.getJSONObject("saveResult").getString("status"), savedHidden.status)
        assertEquals(
            expected.getJSONObject("saveResult").getInt("rating").toDouble(),
            repository.getItem(profile.profileId, "movie", "680")!!.personalRating!!,
            0.001
        )

        // 2) Disliked işaretli içerik kaydedilir → disliked korunur, hidden hâlâ durur.
        val savedDisliked = repository.saveItem(
            profile.profileId, "tv", "1399", "Fixture Dizi 1399",
            "watchlist", payload(1399, "tv", "Fixture Dizi 1399", "watchlist")
        )
        assertEquals("disliked", repository.currentSpecialStatus(profile.profileId, "tv", "1399"))
        assertEquals("hidden", repository.currentSpecialStatus(profile.profileId, "movie", "680"))
        assertNotNull(savedDisliked)

        // 3) İzleme durumu değişir → her iki özel tercih de korunur.
        repository.setWatchStatus(savedDisliked, "watching")
        val statusExpected = expected.getJSONObject("setStatusResult")
        assertEquals(statusExpected.getString("status"), repository.getItem(profile.profileId, "tv", "1399")!!.status)
        assertEquals("disliked", repository.currentSpecialStatus(profile.profileId, "tv", "1399"))
        assertEquals("hidden", repository.currentSpecialStatus(profile.profileId, "movie", "680"))

        // HTML zincirinin puanlama ayağı da tercihleri değiştirmemeli.
        repository.setRating(repository.getItem(profile.profileId, "movie", "680")!!, 10.0)
        assertEquals(
            expected.getJSONObject("rateResult").getInt("rating").toDouble(),
            repository.getItem(profile.profileId, "movie", "680")!!.personalRating!!,
            0.001
        )

        // 4) HTML referansıyla tam tercih karşılaştırması.
        val actualPrefs = preferencesOf(profile.profileId)
        assertJsonEquals(expectedPrefs, actualPrefs)

        // 5) İlgisiz tercihler değişmemiş olmalı (fixture ile birebir).
        for (field in listOf("providers", "mood", "reminders", "notified")) {
            assertEquals(
                "İlgisiz tercih değişti: $field",
                input.getJSONObject("initialPreferences").get(field).toString(),
                actualPrefs.get(field).toString()
            )
        }
        assertEquals(setOf("movie:680"), keySet(expectedPrefs.getJSONArray("hidden")))
        assertEquals(setOf("tv:1399"), keySet(expectedPrefs.getJSONArray("disliked")))
        assertNull(repository.currentSpecialStatus(profile.profileId, "movie", "1399"))
    }

    @Test
    fun unrelatedPreferenceFieldsSurviveLibraryWrites() = runBlocking {
        val input = fixture.getJSONObject("input")
        val profile = seedProfile(input)
        val before = input.getJSONObject("initialPreferences").toString()

        repository.saveItem(
            profile.profileId, "movie", "680", "Fixture Film 680",
            "completed", payload(680, "movie", "Fixture Film 680", "watchlist")
        )
        repository.setWatchStatus(
            repository.getItem(profile.profileId, "movie", "680")!!, "watching"
        )

        val actual = preferencesOf(profile.profileId)
        assertEquals(
            keySet(JSONObject(before).getJSONArray("notified")),
            keySet(actual.getJSONArray("notified"))
        )
        assertEquals("", actual.getString("mood"))
        assertEquals(false, actual.getBoolean("reminders"))
        assertEquals(0, actual.getJSONArray("providers").length())
        assertEquals(0, actual.getJSONArray("notified").length())
    }

    @Test
    fun removeWritesTombstoneAndKeepsPreferences() = runBlocking {
        val input = fixture.getJSONObject("input")
        val expected = fixture.getJSONObject("expected")
        val profile = seedProfile(input)

        assertTrue(repository.removeItem(profile.profileId, "movie", "680"))
        assertNull(repository.getItem(profile.profileId, "movie", "680"))

        // HTML referansı: silme yalnızca tombstone yazar, tercihler korunur.
        val tombstones = database.cinethosDao().getTombstones(profile.profileId)
        val expectedKeys = expected.getJSONObject("tombstones").keys().asSequence().toSet()
        assertEquals(expectedKeys, tombstones.map { it.mediaKey }.toSet())
        assertTrue(tombstones.all { it.deletedAt.isNotBlank() })
        assertEquals(
            "hidden",
            repository.currentSpecialStatus(profile.profileId, "movie", "680")
        )
        assertEquals(
            "disliked",
            repository.currentSpecialStatus(profile.profileId, "tv", "1399")
        )
        assertJsonEquals(expected.getJSONObject("preferencesAfterOperations"), preferencesOf(profile.profileId))

        // Aynı kaydı tekrar silmek ikinci tombstone üretmez.
        assertFalse(repository.removeItem(profile.profileId, "movie", "680"))
        assertEquals(1, database.cinethosDao().getTombstones(profile.profileId).size)
    }

    private suspend fun seedProfile(input: JSONObject): ProfileEntity {
        val profile = repository.createProfile("P-003")
        val prefs = JSONObject(input.getJSONObject("initialPreferences").toString())
        database.cinethosDao().upsertProfile(profile.copy(preferencesJson = prefs.toString()))
        val expected = fixture.getJSONObject("expected")
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(
                profile.profileId, "movie", "680", "Fixture Film 680", "completed",
                expected.getJSONObject("saveResult").getInt("rating").toDouble(), null,
                payload(680, "movie", "Fixture Film 680", "completed")
            ),
            SavedItemEntity(
                profile.profileId, "tv", "1399", "Fixture Dizi 1399", "watchlist",
                null, null, payload(1399, "tv", "Fixture Dizi 1399", "watchlist")
            )
        ))
        return profile
    }

    private suspend fun preferencesOf(profileId: String): JSONObject =
        JSONObject(database.cinethosDao().getProfile(profileId)!!.preferencesJson)

    private fun payload(id: Int, mediaType: String, title: String, status: String): String =
        JSONObject()
            .put("id", id)
            .put("media_type", mediaType)
            .put("title", title)
            .put("status", status)
            .toString()

    private fun keySet(array: JSONArray): Set<String> =
        (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() }.toSet()

    private fun assertJsonEquals(expected: JSONObject, actual: JSONObject) {
        val expectedKeys = expected.keys().asSequence().toSet()
        val actualKeys = actual.keys().asSequence().toSet()
        assertEquals("Tercih alanları farklı", expectedKeys, actualKeys)
        for (key in expectedKeys) {
            val e = expected.get(key)
            val a = actual.get(key)
            if (e is JSONArray && a is JSONArray) {
                assertEquals("Tercih farkı: $key", keySet(e), keySet(a))
            } else {
                assertEquals("Tercih farkı: $key", e.toString(), a.toString())
            }
        }
    }
}
