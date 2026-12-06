package app.cinethos.mobile.data.repository

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.domain.library.EffectiveItemState
import app.cinethos.mobile.domain.library.EffectiveItemStateResolver
import app.cinethos.mobile.domain.library.ItemPreferences
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.SearchMerger
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.buildLibraryIndex
import app.cinethos.mobile.ui.model.toMediaUi
import kotlinx.coroutines.runBlocking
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
 * Faz 2/F — gerçek kullanım senaryoları (Room + arama birleşimi + etkin durum).
 *
 * Testler gerçek kullanıcı verisine veya yedeklere dokunmaz; her test kendi
 * bellek içi veritabanını kurar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RealWorldScenarioTest {

    private lateinit var database: CinethosDatabase
    private lateinit var repository: CinethosLocalRepository
    private lateinit var context: android.content.Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("scenario-test", 0)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun preview(
        type: String,
        id: String,
        title: String
    ): MediaUi = MediaUi(
        key = "$type:$id",
        profileId = "",
        mediaType = type,
        mediaId = id,
        title = title,
        originalTitle = null,
        year = null,
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null
    )

    private suspend fun save(
        profileId: String,
        type: String,
        id: String,
        title: String,
        status: String
    ) = repository.saveItem(
        profileId = profileId,
        mediaType = type,
        mediaId = id,
        title = title,
        status = status,
        payloadJson = """{"id":"$id","media_type":"$type","title":"$title"}"""
    )

    @Test
    fun interstellarSearchFindsTheExistingLibraryRecord() = runBlocking {
        val profile = repository.createProfile("Test")
        save(profile.profileId, "movie", "157336", "Interstellar", WatchStatus.COMPLETED)

        val local = repository.getSavedItems(profile.profileId).map { it.toMediaUi() }
        val index = buildLibraryIndex(local)
        val results = SearchMerger.merge(
            allItems = local,
            query = "Interstellar",
            mediaType = null,
            libraryIndex = index,
            remote = listOf(preview("movie", "157336", "Interstellar"))
        )

        assertEquals(1, results.local.size)
        assertEquals("TMDB kaynağı ayrı bölümde kalmalı", 1, results.remote.size)
        assertEquals(WatchStatus.COMPLETED, results.local.single().effectiveStatus)
        assertEquals(WatchStatus.COMPLETED, results.remote.single().effectiveStatus)
    }

    @Test
    fun darkIsSavedAsTvAndSurvivesRestart() = runBlocking {
        val profile = repository.createProfile("Test")
        save(profile.profileId, "tv", "70523", "Dark", WatchStatus.WATCHLIST)

        val reopened = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("scenario-test", 0)
        )
        val tv = reopened.getItem(profile.profileId, "tv", "70523")
        val movie = reopened.getItem(profile.profileId, "movie", "70523")

        assertNotNull("Dizi kaydı yeniden açılışta korunmalı", tv)
        assertEquals("Dark", tv!!.title)
        assertNull("Aynı sayısal id film tarafında kayıt üretmemeli", movie)
        assertEquals(WatchStatus.WATCHLIST, tv.status)
    }

    @Test
    fun sameNumericIdKeepsMovieAndTvRowsSeparate() = runBlocking {
        val profile = repository.createProfile("Test")
        save(profile.profileId, "movie", "1399", "Film 1399", WatchStatus.WATCHLIST)
        save(profile.profileId, "tv", "1399", "Dizi 1399", WatchStatus.COMPLETED)

        val items = repository.getSavedItems(profile.profileId)
        assertEquals(2, items.size)
        assertEquals(WatchStatus.COMPLETED, repository.getItem(profile.profileId, "tv", "1399")!!.status)
        assertEquals(WatchStatus.WATCHLIST, repository.getItem(profile.profileId, "movie", "1399")!!.status)

        // Durum değişikliği diğer türün kaydını etkilememeli.
        repository.setWatchStatus(repository.getItem(profile.profileId, "movie", "1399")!!, "watching")
        assertEquals("watching", repository.getItem(profile.profileId, "movie", "1399")!!.status)
        assertEquals("completed", repository.getItem(profile.profileId, "tv", "1399")!!.status)
    }

    @Test
    fun statusChangeSurvivesRestart() = runBlocking {
        val profile = repository.createProfile("Test")
        val saved = save(profile.profileId, "movie", "603", "The Matrix", WatchStatus.WATCHLIST)
        repository.setWatchStatus(saved, WatchStatus.COMPLETED)

        val reopened = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("scenario-test", 0)
        )
        assertEquals(WatchStatus.COMPLETED, reopened.getItem(profile.profileId, "movie", "603")!!.status)
    }

    @Test
    fun hiddenAndDislikedStayOutOfRecommendationsButNotOutOfTheLibrary() = runBlocking {
        val profile = repository.createProfile("Test")
        val hidden = save(profile.profileId, "movie", "603", "The Matrix", WatchStatus.COMPLETED)
        val disliked = save(profile.profileId, "tv", "1399", "Game of Thrones", WatchStatus.COMPLETED)

        repository.setSpecialStatus(hidden, CinethosLocalRepository.SPECIAL_HIDDEN)
        repository.setSpecialStatus(disliked, CinethosLocalRepository.SPECIAL_DISLIKED)

        val prefs = repository.getSpecialPreferences(profile.profileId)
        val index = buildLibraryIndex(
            repository.getSavedItems(profile.profileId).map { entity ->
                entity.toMediaUi(prefs["${entity.mediaType}:${entity.mediaId}"]?.effectivePreference)
            }
        )

        assertTrue(index.excludedKeys.containsAll(setOf("movie:603", "tv:1399")))
        // Kayıtlar silinmedi: kütüphanede duruyorlar.
        assertEquals(2, repository.getSavedItems(profile.profileId).size)

        val hiddenState = EffectiveItemStateResolver.resolve(
            inLibrary = true,
            preferences = prefs["movie:603"] ?: ItemPreferences.NONE
        )
        val dislikedState = EffectiveItemStateResolver.resolve(
            inLibrary = true,
            preferences = prefs["tv:1399"] ?: ItemPreferences.NONE
        )
        assertEquals(EffectiveItemState.HIDDEN, hiddenState.state)
        assertEquals(EffectiveItemState.DISLIKED, dislikedState.state)
        assertTrue(hiddenState.inLibrary && dislikedState.inLibrary)
    }
}

