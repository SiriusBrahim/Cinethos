package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onChildAt
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.screens.HomeScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class HomeActivityUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun homeShowsRecentActivityRowsWithDates() {
        val older = FakeLocalStore.item(id = "603", title = "The Matrix")
            .toMediaUi()
            .copy(activityAtMs = 1_767_225_600_000) // 2026-01-01 UTC
        val newer = FakeLocalStore.item(id = "438631", title = "Dune", status = "watching")
            .toMediaUi()
            .copy(activityAtMs = 1_767_312_000_000) // 2026-01-02 UTC

        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                HomeScreen(
                    profileName = "Test",
                    items = listOf(older, newer),
                    catalogConfigured = false,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onOpenDiscover = {},
                    onOpenBackup = {},
                    onOpenProfile = {}
                )
            }
        }

        compose.onNodeWithTag("home_screen")
            .performScrollToNode(hasTestTag("home_recent_activity"))
        compose.onNodeWithTag("home_recent_activity").assertIsDisplayed()
        compose.onNodeWithText("Son aktiviteler").assertIsDisplayed()
        compose.onNodeWithTag("home_recent_activity").onChildren().assertCountEquals(2)
        compose.onNodeWithTag("home_recent_activity").onChildAt(0)
            .assertTextContains("Dune")
        compose.onNodeWithTag("home_recent_activity").onChildAt(1)
            .assertTextContains("The Matrix")
    }
}
