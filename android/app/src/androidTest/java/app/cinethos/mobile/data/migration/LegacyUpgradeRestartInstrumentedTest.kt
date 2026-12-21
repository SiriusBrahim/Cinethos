package app.cinethos.mobile.data.migration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.data.local.CinethosDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Round 16 — C bölümü, ikinci açılış: veri kalıcı ve yeniden içe aktarma yok.
 * CI akışı uygulamayı durdurup yeniden başlattıktan sonra bu testi çalıştırır.
 */
@RunWith(AndroidJUnit4::class)
class LegacyUpgradeRestartInstrumentedTest {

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
    fun migratedDataSurvivesRestartWithoutSecondImport(): Unit = runBlocking {
        val database = CinethosDatabase.build(context)
        try {
            val dao = database.cinethosDao()
            assertEquals("done", dao.getMetadata("legacyWebMigration.v1"))
            assertEquals(listOf("PROFILE-ALPHA", "PROFILE-BETA"), dao.getAllProfiles().map { it.profileId })
            assertEquals("İkinci açılışta çift kayıt olmamalı", 2, dao.countAllSavedItems())
            assertEquals(2, dao.countProfiles())
            assertTrue(dao.getFavoriteActorsForProfile("PROFILE-ALPHA").any { it.actorId == 6193L })
            assertTrue(dao.getTombstones("PROFILE-BETA").any { it.mediaKey == "movie:999" })
        } finally {
            database.close()
        }
    }
}
