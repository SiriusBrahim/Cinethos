package app.cinethos.mobile.data.migration

import android.webkit.WebStorage
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference

/**
 * Round 16 — B bölümü: gerçek Android WebView motoru üzerinde
 * `https://localhost` origin testleri. Robolectric kullanılmaz.
 */
@RunWith(AndroidJUnit4::class)
class LegacyWebViewOriginInstrumentedTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var support: LegacyWebViewTestSupport

    @Before
    fun setUp() {
        support = LegacyWebViewTestSupport(instrumentation, context)
        // Önceki testten kalan origin verisini temizle; testler birbirine bağımlı olmasın.
        WebStorage.getInstance().deleteAllData()
        support.clearAllStorage()
    }

    @After
    fun tearDown() {
        WebStorage.getInstance().deleteAllData()
    }

    @Test
    fun realWebViewPersistsLocalStorageWhenRecreated() {
        val values = mapOf(
            "cinetrack.profiles.v1" to """[{"id":"profile-alpha","name":"Alpha"}]""",
            "cinetrack.profile.profile-alpha.watchlist.v1" to """[{"id":603,"media_type":"movie","title":"The Matrix","status":"watchlist"}]"""
        )
        support.seed(values)

        // Yeni WebView = yeni renderer/oturum. Veri diskten okunmalı.
        val reread = support.read()
        assertEquals(values["cinetrack.profiles.v1"], reread["cinetrack.profiles.v1"])
        assertEquals(
            values["cinetrack.profile.profile-alpha.watchlist.v1"],
            reread["cinetrack.profile.profile-alpha.watchlist.v1"]
        )
    }

    @Test
    fun legacyReaderReadsTheSameLocalhostOriginAsTheLegacyApp() = runBlocking {
        val values = mapOf(
            "cinetrack.profiles.v1" to """[{"id":"profile-alpha","name":"Alpha"}]""",
            "cinetrack.activeProfile.v1" to "profile-alpha",
            "cinetrack.profile.profile-alpha.watchlist.v1" to """[{"id":603,"media_type":"movie","title":"The Matrix","status":"watchlist"}]""",
            "cinetrack.profile.profile-alpha.preferences.v1" to """{"hidden":["movie:680"]}""",
            "cinetrack_fav_actors_profile-alpha" to """[{"id":6193,"name":"Fixture Actor One"}]"""
        )
        support.seed(values)

        val reader = LegacyWebStorageReader(context)
        val result = withTimeout(30_000) { reader.read() }

        assertTrue(
            "Beklenen SuccessWithData, gelen: $result",
            result is LegacyWebStorageReadResult.SuccessWithData
        )
        assertEquals(values, (result as LegacyWebStorageReadResult.SuccessWithData).data)
    }

    @Test
    fun legacyReaderReportsEmptyStorageAsSuccessEmpty() = runBlocking {
        val result = withTimeout(30_000) { LegacyWebStorageReader(context).read() }
        assertEquals(LegacyWebStorageReadResult.SuccessEmpty, result)
    }

    @Test
    fun legacyReaderCleansUpItsWebViewExactlyOnce() = runBlocking {
        support.seed(
            mapOf("cinetrack.profiles.v1" to """[{"id":"profile-alpha","name":"Alpha"}]""")
        )

        val created = AtomicReference<TrackingWebView?>(null)
        val reader = LegacyWebStorageReader(context) { webViewContext ->
            TrackingWebView(webViewContext).also { created.set(it) }
        }
        val result = withTimeout(30_000) { reader.read() }

        assertTrue(result is LegacyWebStorageReadResult.SuccessWithData)
        val webView = created.get() ?: error("WebView oluşturulmadı")
        assertEquals("destroy tam bir kez çağrılmalı", 1, webView.destroyCalls.get())
        assertTrue("stopLoading en az bir kez çağrılmalı", webView.stopLoadingCalls.get() >= 1)
    }

    @Test
    fun legacyReaderRejectsMalformedBridgePayload() {
        // Köprüden bozuk JSON gelirse okuma başarısız sayılır; sessizce boş
        // başarı dönmez.
        val result = LegacyWebStorageReader.parseDump("bu json değil")
        assertTrue(result is LegacyWebStorageReadResult.ReadFailed)

        val missing = LegacyWebStorageReader.parseDump("""{"other":{}}""")
        assertTrue(missing is LegacyWebStorageReadResult.ReadFailed)
    }

    @Test
    fun legacyReaderKeepsMalformedStoredValuesAsRawStrings() = runBlocking {
        // localStorage değerleri string'tir; geçersiz iç JSON okuma katmanında
        // çökmez, ham olarak döner. Dönüşüm katmanı bunu güvenle reddeder.
        support.seed(
            mapOf(
                "cinetrack.profiles.v1" to "{broken",
                "cinetrack.profile.profile-alpha.watchlist.v1" to "not-json"
            )
        )
        val result = withTimeout(30_000) { LegacyWebStorageReader(context).read() }
        assertTrue(result is LegacyWebStorageReadResult.SuccessWithData)
        assertEquals(
            "{broken",
            (result as LegacyWebStorageReadResult.SuccessWithData).data["cinetrack.profiles.v1"]
        )
        assertEquals(null, LegacyWebStorageSnapshot.toBackupJson(result.data))
    }
}
