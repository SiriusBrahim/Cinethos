package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import androidx.compose.ui.unit.dp

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class NavigationUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val store = FakeLocalStore(listOf(FakeLocalStore.item()))

    @Test
    fun bottomNavigationSearchAndBackWorkOnSmallScreen() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CinethosApp(store = store)
            }
        }

        compose.onNodeWithTag("home_screen").assertIsDisplayed()
        compose.onNodeWithTag("nav_home")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        compose.onNodeWithTag("nav_discover").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("discover_not_configured").assertIsDisplayed()

        compose.onNodeWithTag("nav_library").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("library_grid").assertIsDisplayed()

        compose.onNodeWithTag("search_action").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("search_screen").assertIsDisplayed()
        compose.onNodeWithTag("search_field").performTextInput("Matrix")
        compose.waitForIdle()
        compose.onNodeWithText("The Matrix").assertIsDisplayed()

        compose.onNodeWithContentDescription("Geri").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("library_screen").assertIsDisplayed()
    }
}
