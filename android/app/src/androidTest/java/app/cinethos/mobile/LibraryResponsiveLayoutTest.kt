package app.cinethos.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasScrollAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.LibraryMediaFormat
import app.cinethos.mobile.LibrarySortOrder
import org.junit.Rule
import org.junit.Test

class LibraryResponsiveLayoutTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun compactLibraryFiltersStackCountAndExposeScrollableControls() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLibraryPalette provides CinethosLibraryPalette()) {
                Box(Modifier.width(320.dp)) {
                    LibraryCountFilterAndSortRow(
                        count = 6,
                        selectedFormat = LibraryMediaFormat.ALL,
                        selectedGenre = null,
                        availableGenres = listOf("Bilim Kurgu", "Dram"),
                        sortBy = LibrarySortOrder.RECENT,
                        onSelectFormat = {},
                        onSelectGenre = {},
                        onSelectSort = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("library-item-count").assertIsDisplayed()
        composeRule.onNodeWithTag("library-filter-controls")
            .assertIsDisplayed()
            .assertHasScrollAction()

        composeRule.onNodeWithText("Format").assertExists()
        composeRule.onNodeWithText("Tür").assertExists()
        composeRule.onNodeWithText("Sırala").assertExists()
    }
}
