package app.cinethos.mobile.data.migration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.data.local.CinethosDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Round 16 — C bölümü: kontrollü eski sürüm fixture'ı ile paket yükseltmesi
 * sonrası göç doğrulaması.
 *
 * Bu test YALNIZ CI yükseltme akışında çalışır (`-e legacyUpgrade true`).
 * Eski APK gerçek Capacitor sürümü değildir; aynı `applicationId`, aynı
 * `https://localhost` origin ve aynı imzayla üretilen bir fixture'dır.
 * Sonuç raporunda "gerçek uygulama yükseltmesi" olarak adlandırılmaz.
 */
@RunWith(AndroidJUnit4::class)
class LegacyUpgradeImportInstrumentedTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun requireUpgradeFlow() {
        assumeTrue(
            "Yalnız CI yükseltme akışında çalışır",
            InstrumentationRegistry.getArguments().getString("legacyUpgrade") == "true"
        )
    }

    @Test
    fun legacyFixtureDataMigratesOverTheUpgrade(): Unit = runBlocking {
        val database = CinethosDatabase.build(context)
        try {
            val dao = database.cinethosDao()
            val state = withTimeout(120_000) {
                var current = dao.getMetadata("legacyWebMigration.v1")
                while (current == null || current == "in_progress") {
                    delay(500)
                    current = dao.getMetadata("legacyWebMigration.v1")
                }
                current
            }
            assertEquals("Göç durumu done olmalı (detay: ${dao.getMetadata("legacyWebMigration.detail")})", "done", state)

            assertEquals(listOf("PROFILE-ALPHA", "PROFILE-BETA"), dao.getAllProfiles().map { it.profileId })
            assertEquals("PROFILE-BETA", dao.getMetadata("activeProfileId"))

            val items = dao.getSavedItemsForProfile("PROFILE-ALPHA")
            assertEquals(2, items.size)
            assertEquals(
                setOf("movie:603", "tv:1399"),
                items.map { it.mediaType + ":" + it.mediaId }.toSet()
            )
            assertTrue(dao.getFavoriteActorsForProfile("PROFILE-ALPHA").any { it.actorId == 6193L })
            assertTrue(dao.getTombstones("PROFILE-BETA").any { it.mediaKey == "movie:999" })

            // Ham döküm gerçek cihaz dosya sisteminde kurtarma kopyası olarak var.
            val recovery = File(context.filesDir, "legacy/legacy-web-storage.json")
            assertTrue("Kurtarma dosyası yazılmalı: $recovery", recovery.isFile)

            // Aynı veritabanında yeniden çalıştırma çift kayıt üretmez.
            assertEquals(2, dao.countAllSavedItems())
        } finally {
            database.close()
        }
    }
}
