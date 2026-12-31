package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * P1.2 — Yedek geri yükleme aktif profili değiştirdiğinde ekranların uygulama
 * yeniden başlatılmadan yeni profilin verilerine geçtiğini doğrular.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class BackupRestoreUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun restoredProfileDataAppearsWithoutRestartingTheApp() {
        val profileA = FakeLocalStore.testProfile.copy(profileId = "PROFILE-A", name = "Profil A")
        val oldItem = FakeLocalStore.item(id = "1", title = "Eski Film").copy(profileId = "PROFILE-A")
        val store = FakeLocalStore(
            initialItems = listOf(oldItem),
            initialProfiles = listOf(profileA)
        )

        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CinethosApp(store = store)
            }
        }

        compose.onNodeWithTag("nav_library").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Eski Film").assertIsDisplayed()

        val profileB = FakeLocalStore.testProfile.copy(profileId = "PROFILE-B", name = "Profil B")
        val newItem = FakeLocalStore.item(id = "2", title = "Yeni Film").copy(profileId = "PROFILE-B")
        compose.runOnUiThread {
            store.simulateRestore(profileB, listOf(newItem))
        }

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("Yeni Film")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Yeni Film").assertIsDisplayed()
        assertTrue(
            "Önceki profilin kaydı yeni aktif profilde görünmemeli.",
            compose.onAllNodesWithText("Eski Film").fetchSemanticsNodes().isEmpty()
        )
    }
}
