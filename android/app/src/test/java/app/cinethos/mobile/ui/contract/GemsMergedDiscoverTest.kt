package app.cinethos.mobile.ui.contract

import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.repository.TmdbCatalogRepository
import app.cinethos.mobile.domain.catalog.DiscoverGems
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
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
 * P3-10: "Gizli Cevherler · Tümü" akışı.
 *
 * Film ve dizi sonuçları birleşir, aynı anahtar bir kez görünür ve liste
 * `vote_average` azalan sırada döner (HTML `mergeDiscoverResults('gems')`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GemsMergedDiscoverTest {
    private lateinit var server: MockWebServer
    private lateinit var database: CinethosDatabase
    private lateinit var gateway: TmdbCatalogGateway

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        database = androidx.room.Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        gateway = TmdbCatalogGateway(
            TmdbCatalogRepository(config = config, api = TmdbApi(config), dao = database.cinethosDao())
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        database.close()
    }

    @Test
    fun mergedGemsAreSortedByRatingAndDeduplicated() = runBlocking {
        server.enqueue(
            live(
                """
                {"page":1,"total_pages":4,"total_results":80,"results":[
                  {"id":10,"title":"A","release_date":"2020-01-01","vote_average":8.0,
                   "vote_count":500,"popularity":9.0,"genre_ids":[18]},
                  {"id":11,"title":"B","release_date":"2020-01-01","vote_average":9.2,
                   "vote_count":400,"popularity":8.0,"genre_ids":[18]},
                  {"id":10,"title":"A (tekrar)","release_date":"2020-01-01","vote_average":8.0,
                   "vote_count":500,"popularity":9.0,"genre_ids":[18]}
                ]}
                """.trimIndent()
            )
        )
        server.enqueue(
            live(
                """
                {"page":1,"total_pages":2,"total_results":20,"results":[
                  {"id":1399,"name":"C","first_air_date":"2019-01-01","vote_average":8.6,
                   "vote_count":600,"popularity":7.0,"genre_ids":[18]}
                ]}
                """.trimIndent()
            )
        )

        val state = gateway.discoverAll(
            CatalogFilter(DiscoverGems.FILTER_ID, DiscoverGems.LABEL)
        ) as CatalogLoadState.Content

        assertEquals(
            "Film + dizi birleşimi puan azalan sırada olmalı ve tekrar düşmeli.",
            listOf("movie:11", "tv:1399", "movie:10"),
            state.items.map { it.key }
        )
        assertTrue("İki türde de sonraki sayfa varsa hasMore true olmalı.", state.hasMore)
        val first = server.takeRequest().requestUrl!!
        val second = server.takeRequest().requestUrl!!
        assertTrue(
            "Her iki tür de istenmeli.",
            first.queryParameter("path")!!.startsWith("/discover/movie") &&
                second.queryParameter("path")!!.startsWith("/discover/tv")
        )
    }

    private fun live(body: String): MockResponse =
        MockResponse().setResponseCode(200)
            .setHeader("X-CineTrack-Source", "live")
            .setBody(body)
}
