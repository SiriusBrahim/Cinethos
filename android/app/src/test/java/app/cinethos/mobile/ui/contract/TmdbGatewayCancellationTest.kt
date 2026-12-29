package app.cinethos.mobile.ui.contract

import androidx.room.Room
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.ui.model.MediaUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A3: gateway suspend paths must propagate cancellation, not return Result.failure. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbGatewayCancellationTest {
    private lateinit var database: CinethosDatabase
    private lateinit var local: CinethosLocalRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        local = CinethosLocalRepository(database.cinethosDao(), context.getSharedPreferences("gateway-cancel-test", 0))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun addToLibraryPropagatesCancellationFromDetailLookup() = runBlocking {
        val cancellingClient = OkHttpClient.Builder()
            .addInterceptor { throw CancellationException("cancelled by caller") }
            .build()
        val config = TmdbConfig(
            baseUrl = "http://127.0.0.1:1/",
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val repository = TmdbCatalogRepository(
            config = config,
            api = TmdbApi(config, client = cancellingClient),
            dao = database.cinethosDao()
        )
        val gateway = TmdbCatalogGateway(
            repository = repository,
            localRepository = local,
            dao = database.cinethosDao()
        )
        val profile = local.createProfile("Test")
        val item = MediaUi(
            key = "tv:1399",
            profileId = "",
            mediaType = "tv",
            mediaId = "1399",
            title = "Test Dizisi",
            originalTitle = null,
            year = "2011",
            overview = "",
            tagline = null,
            posterPath = null,
            backdropPath = null,
            voteAverage = 8.4,
            genres = emptyList(),
            cast = emptyList(),
            runtimeMinutes = null,
            seasonCount = null,
            watchStatus = "",
            personalRating = null,
            specialStatus = null,
            updatedAt = null,
            releaseStatus = null,
            numberOfEpisodes = null
        )

        var propagated = false
        try {
            gateway.addToLibrary(item, profile.profileId, "watchlist")
        } catch (_: CancellationException) {
            propagated = true
        }
        assertTrue("Gateway must rethrow CancellationException", propagated)
    }
}
