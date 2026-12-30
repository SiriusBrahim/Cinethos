package app.cinethos.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class LibraryResponsiveLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactLibraryFiltersStackCountAndExposeScrollableControls() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLibraryPalette provides CinethosLibraryPalette()) {
                Box(Modifier.width(320.dp)) {
                    LibraryCountFilterAndSortRow(
                        count = 6,
                        selectedFormat = LibraryMediaFormat.ALL,
                        selectedGenre = "Bilim Kurgu ve Fantastik Macera",
                        availableGenres = listOf("Bilim Kurgu ve Fantastik Macera", "Dram"),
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
            .assert(hasScrollAction())

        listOf("Format", "Tür", "Sırala").forEach { title ->
            composeRule.onNodeWithTag("library-filter-$title")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
        composeRule.onNodeWithText("Format").assertExists()
        composeRule.onNodeWithText("Tür").assertExists()
        composeRule.onNodeWithText("Sırala").assertExists()
    }
}
