package app.cinethos.mobile.ui.contract

import androidx.room.Room
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import android.content.Context

/**
 * P1.2 — Geçici ağ hatası "Sana Özel" aday havuzunu süreç ömrü boyunca
 * boş önbellekle kilitlememeli. Hata sonrası sonraki istek gerçek veriyle
 * başarılı olmalı; uygulama yeniden başlatmak gerekmemeli.
 */
@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [35])
class TmdbGatewayRecoveryTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var gateway: TmdbCatalogGateway

    @Volatile
    private var failing = true

    private val pageBody = """
        {"page":1,"total_pages":1,"total_results":1,"results":[
          {"id":603,"media_type":"movie","title":"Matrix","release_date":"1999-03-31",
           "poster_path":"/m.jpg","vote_average":8.2,"vote_count":24000,"popularity":70.0,
           "genre_ids":[28]}
        ]}
    """.trimIndent()

    private val emptyPage = """{"page":2,"total_pages":1,"total_results":0,"results":[]}"""

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (failing) return MockResponse().setResponseCode(503).setBody("")
                val path = request.requestUrl?.queryParameter("path").orEmpty()
                val page = request.requestUrl?.queryParameter("page").orEmpty()
                return when {
                    path.startsWith("/trending/") || path.startsWith("/discover/") ->
                        if (page == "1" || page.isEmpty()) live(pageBody) else live(emptyPage)
                    else -> MockResponse().setResponseCode(404).setBody("")
                }
            }
        }
        server.start()
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val dao = database.cinethosDao()
        val context: Context = RuntimeEnvironment.getApplication()
        gateway = TmdbCatalogGateway(
            repository = TmdbCatalogRepository(config, TmdbApi(config), dao),
            localRepository = CinethosLocalRepository(
                dao,
                context.getSharedPreferences(CinethosLocalRepository.PREFERENCES_NAME, Context.MODE_PRIVATE)
            ),
            dao = dao
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun transientOutageDoesNotPoisonForYouPoolUntilRestart() = runBlocking {
        val profileId = "PROFILE-R"
        database.cinethosDao().insertProfiles(
            listOf(
                ProfileEntity(
                    profileId = profileId,
                    name = "R",
                    createdAt = "2026-01-01T00:00:00Z",
                    preferencesJson = "{}",
                    isDemo = false,
                    sourceSchemaVersion = 3
                )
            )
        )

        val first = gateway.forYou(profileId, CatalogMediaType.MOVIE, emptySet(), 20)
        assertTrue("Kesinti sırasında öneri hata durumuna düşmeli.", first is RecommendationLoadState.Error)

        failing = false
        val second = gateway.forYou(profileId, CatalogMediaType.MOVIE, emptySet(), 20)
        assertTrue(
            "Hata sonrası havuz yeniden çekilmeli; boş havuz önbelleğe alınmamalı.",
            second is RecommendationLoadState.Content
        )
        assertEquals(
            "Matrix",
            (second as RecommendationLoadState.Content).items.single().media.title
        )
    }

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)
}
