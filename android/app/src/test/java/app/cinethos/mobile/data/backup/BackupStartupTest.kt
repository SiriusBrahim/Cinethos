package app.cinethos.mobile.data.backup

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.ui.CinethosApp
import app.cinethos.mobile.ui.store.RepositoryLocalStore
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Cold-start regression: after importing the real backup the Compose shell must
 * compose without throwing, even when the persisted active-profile preference
 * still points at a profile that REPLACE_ALL removed.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class BackupStartupTest {

    private val compose = createComposeRule()

    /**
     * Compose must dispose its collectors before the in-memory database is
     * closed; closing first makes Room's invalidation flow query a closed pool
     * during rule teardown.
     */
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun after() {
            if (::database.isInitialized) database.close()
        }
    }).around(compose)

    private lateinit var context: Context
    private lateinit var database: CinethosDatabase
    private lateinit var local: CinethosLocalRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("cinethos-local-settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        local = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("cinethos-local-settings", Context.MODE_PRIVATE)
        )
    }

    @Test
    fun homeRendersImportedRealBackupAfterColdStart() {
        runBlocking {
            val files = InMemoryBackupFileGateway(RealWebBackupFixture.v3Document())
            JsonBackupService(database, database.cinethosDao(), files)
                .import("content://backup/real.json", ImportMode.REPLACE_ALL, confirmed = true)
                .getOrThrow()
        }

        val store = RepositoryLocalStore(local)
        compose.setContent { CinethosTheme(ThemeMode.DARK) { CinethosApp(store = store) } }
        compose.waitForIdle()

        compose.onNodeWithTag("home_screen").assertIsDisplayed()
        compose.onNodeWithText("İyi akşamlar, ibrahim").assertIsDisplayed()
    }

    @Test
    fun staleActiveProfilePreferenceDoesNotBreakColdStart() {
        // The device may still hold a profile id from before the import.
        context.getSharedPreferences("cinethos-local-settings", Context.MODE_PRIVATE)
            .edit().putString("activeProfileId", "PROFILE-GONE").commit()
        runBlocking {
            val files = InMemoryBackupFileGateway(RealWebBackupFixture.v3Document())
            JsonBackupService(database, database.cinethosDao(), files)
                .import("content://backup/real.json", ImportMode.REPLACE_ALL, confirmed = true)
                .getOrThrow()
        }

        val store = RepositoryLocalStore(local)
        compose.setContent { CinethosTheme(ThemeMode.DARK) { CinethosApp(store = store) } }
        compose.waitForIdle()

        compose.onNodeWithTag("home_screen").assertIsDisplayed()
        assertEquals("PROFILE-DEFAULT", kotlinx.coroutines.runBlocking { local.activeProfileId() })
    }
}
