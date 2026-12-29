package app.cinethos.mobile.domain.catalog

import android.content.Context
import app.cinethos.mobile.core.network.TmdbApi
import app.cinethos.mobile.core.network.TmdbConfig
import app.cinethos.mobile.ui.contract.isHideListedAvailable
import app.cinethos.mobile.ui.store.SharedPreferencesDiscoverPreferences
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * P1-7 — "Gizli Cevherler" (gems) keşif listesi.
 *
 * HTML kaynağı: `src/app/catalog-loader.ts` gems dalı. Burada sorgu ölçütleri,
 * gerçek HTTP isteğinde kullanılan parametreler, gizleme kapsamı ve profil
 * bazlı tercih kalıcılığı (gerçek SharedPreferences) doğrulanır.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GemsDiscoverTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private val pageBody = """
        {"page":1,"total_pages":3,"total_results":60,"results":[
          {"id":550,"title":"Dövüş Kulübü","release_date":"1999-10-15","vote_average":8.4,
           "vote_count":25000,"popularity":61.2,"genre_ids":[18]}
        ]}
    """.trimIndent()

    @Test
    fun movieParametersMatchTheHtmlGemsQuery() {
        val params = DiscoverGems.paramsFor("movie", "2011-12-10", page = 2)
        assertEquals("popularity.asc", params["sort_by"])
        assertEquals("7.0", params["vote_average.gte"])
        assertEquals("200", params["vote_count.gte"])
        assertEquals("3000", params["vote_count.lte"])
        assertEquals("2011-12-10", params["primary_release_date.gte"])
        assertEquals("2", params["page"])
        assertNull("Film sorgusu dizi tarih anahtarı taşımamalı.", params["first_air_date.gte"])
    }

    @Test
    fun tvParametersUseTheFirstAirDateWindow() {
        val params = DiscoverGems.paramsFor("tv", "2011-12-10")
        assertEquals("2011-12-10", params["first_air_date.gte"])
        assertNull(params["primary_release_date.gte"])
        assertEquals("3000", params["vote_count.lte"])
    }

    @Test
    fun cutoffIsFifteenYearsBeforeToday() {
        assertEquals(
            "2011-12-10",
            DiscoverGems.cutoffDate(LocalDate.of(2026, 12, 10))
        )
    }

    @Test
    fun realRequestCarriesGemsParametersAndOverridesTheDefaultVoteFloor() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("X-CineTrack-Source", "live")
                .setBody(pageBody)
        )
        val config = TmdbConfig(
            baseUrl = server.url("/").toString().trimEnd('/'),
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true,
            allowInsecureLoopbackForTests = true
        )
        val api = TmdbApi(config)

        api.discover(
            mediaType = "movie",
            page = 1,
            sortBy = DiscoverGems.SORT_BY,
            extra = DiscoverGems.paramsFor("movie", "2011-12-10", 1)
        )

        val url = server.takeRequest().requestUrl!!
        assertEquals("popularity.asc", url.queryParameter("sort_by"))
        assertEquals("7.0", url.queryParameter("vote_average.gte"))
        assertEquals(
            "Gems kotası varsayılan 50'yi ezmeli.",
            "200",
            url.queryParameter("vote_count.gte")
        )
        assertEquals("3000", url.queryParameter("vote_count.lte"))
        assertEquals("2011-12-10", url.queryParameter("primary_release_date.gte"))
        assertEquals("tr-TR", url.queryParameter("language"))
    }

    @Test
    fun hideListedCheckboxIsAvailableForGems() {
        assertTrue("HTML HIDE_LISTED_CATEGORIES gems içerir.", isHideListedAvailable(DiscoverGems.FILTER_ID))
        assertFalse(isHideListedAvailable("upcoming"))
    }

    @Test
    fun preferenceIsPersistedPerProfileInRealSharedPreferences() {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("cinethos-ui-settings", Context.MODE_PRIVATE)
            .edit().clear().commit()

        val first = SharedPreferencesDiscoverPreferences(context)
        assertFalse("Varsayılan kapalı.", first.isHideListedItems("PROFILE-A"))

        first.setHideListedItems("PROFILE-A", true)

        // Yeni örnek = uygulama yeniden başladı; değer diskte kalmalı.
        val restarted = SharedPreferencesDiscoverPreferences(context)
        assertTrue(restarted.isHideListedItems("PROFILE-A"))
        assertFalse("Profil bazlı olmalı.", restarted.isHideListedItems("PROFILE-B"))

        // Kalıcılık gerçekten dosyada mı? Ham tercih dosyasından doğrula.
        val raw = context.getSharedPreferences("cinethos-ui-settings", Context.MODE_PRIVATE)
        assertTrue(raw.getBoolean("discoverHideListedItems:PROFILE-A", false))
    }

    @Test
    fun gemsPageUrlKeepsPaging() {
        val url = "https://api.themoviedb.org/3/discover/tv".toHttpUrl()
            .newBuilder()
            .apply { DiscoverGems.paramsFor("tv", "2011-12-10", 4).forEach { (k, v) -> addQueryParameter(k, v) } }
            .build()
        assertEquals("4", url.queryParameter("page"))
    }
}
