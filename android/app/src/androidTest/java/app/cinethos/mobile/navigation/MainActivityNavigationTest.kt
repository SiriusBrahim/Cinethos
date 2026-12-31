package app.cinethos.mobile.navigation

import app.cinethos.mobile.MainActivity
import app.cinethos.mobile.R
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeIsSelectedWhenTheAppStarts() {
        val homeLabel = composeRule.activity.getString(R.string.nav_home)

        composeRule
            .onNodeWithContentDescription(homeLabel)
            .assertIsSelected()
    }

    @Test
    fun settingsSidebarDestinationUsesBackStackAndReturnsToPrimaryScreen() {
        val openMenuLabel = composeRule.activity.getString(R.string.a11y_open_navigation_menu)
        composeRule
            .onNodeWithContentDescription(openMenuLabel)
            .performClick()

        val settingsRow = composeRule.onNodeWithText(composeRule.activity.getString(R.string.sidebar_settings))
        settingsRow.assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        settingsRow.performClick()

        composeRule.onNodeWithText("Ayarlar").assertExists()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule
            .onNodeWithContentDescription(openMenuLabel)
            .assertExists()
    }

    @Test
    fun homePrimaryActionsMeetMinimumTouchTargetSize() {
        composeRule.onNodeWithTag("home-hero-details-action-Dune: Part Two")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)

        composeRule.onNodeWithTag("home-content-list")
            .performScrollToNode(hasText("Türlere Göre Keşfet"))

        composeRule.onNodeWithTag("home-genre-chip-Tümü")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun seriesUniverseDetailReturnsToItsAuxiliaryParent() {
        val openMenuLabel = composeRule.activity.getString(R.string.a11y_open_navigation_menu)
        composeRule
            .onNodeWithContentDescription(openMenuLabel)
            .performClick()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.sidebar_series))
            .performClick()

        composeRule.onNodeWithText("Seriler ve Evrenler").assertExists()
        composeRule.onNodeWithText("Dune Evreni").performClick()
        composeRule.onNodeWithText("Yayın Sırası").assertExists()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("Seriler ve Evrenler").assertExists()
    }

    @Test
    fun sidebarKeepsBrandAndProfileVisibleWhileMenuItemsScroll() {
        val openMenuLabel = composeRule.activity.getString(R.string.a11y_open_navigation_menu)
        composeRule
            .onNodeWithContentDescription(openMenuLabel)
            .performClick()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.sidebar_about))
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("sidebar-brand-title").assertIsDisplayed()
        composeRule.onNodeWithText("Sinema Tutkunu").assertIsDisplayed()
    }

    @Test
    fun allPrimaryNavigationDestinationsCanBeSelected() {
        val destinations = listOf(
            R.string.nav_home,
            R.string.nav_explore,
            R.string.nav_taste,
            R.string.nav_library,
            R.string.nav_profile
        )
        val compactTag = "primary-navigation-compact"

        destinations.forEachIndexed { index, destinationLabel ->
            val tabTag = "primary-navigation-tab-$index"
            val label = composeRule.activity.getString(destinationLabel)

            fun waitForNavigationStage(stage: String, condition: () -> Boolean) {
                try {
                    composeRule.waitUntil(timeoutMillis = 5_000, condition = condition)
                } catch (error: Throwable) {
                    val compactNodes = composeRule.onAllNodesWithTag(compactTag)
                        .fetchSemanticsNodes()
                    val tabNodes = composeRule.onAllNodesWithTag(tabTag)
                        .fetchSemanticsNodes()
                    throw AssertionError(
                        "Navigation timeout: stage=$stage, index=$index, label=$label, " +
                            "compactNodeCount=${compactNodes.size}, tabNodeCount=${tabNodes.size}, " +
                            "tabSemantics=${tabNodes.map { it.config }}",
                        error
                    )
                }
            }

            waitForNavigationStage("compact-or-tab-available") {
                composeRule.onAllNodesWithTag(compactTag).fetchSemanticsNodes().isNotEmpty() ||
                    composeRule.onAllNodesWithTag(tabTag).fetchSemanticsNodes().isNotEmpty()
            }

            if (composeRule.onAllNodesWithTag(compactTag).fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag(compactTag).performClick()
                composeRule.waitForIdle()
            }

            waitForNavigationStage("expanded-tab-available") {
                composeRule.onAllNodesWithTag(tabTag).fetchSemanticsNodes().isNotEmpty()
            }
            // The expanded tab semantics are published while the capsule is animating.
            // Advance past the 240 ms visibility transition before interacting with it.
            composeRule.mainClock.advanceTimeBy(300)
            composeRule.waitForIdle()

            val tab = composeRule.onNodeWithTag(tabTag)
            tab.assertIsDisplayed()
            tab.assertHasClickAction()
            tab.performClick()

            waitForNavigationStage("tab-selected") {
                composeRule.onAllNodesWithTag(tabTag).fetchSemanticsNodes().any { node ->
                    node.config.contains(SemanticsProperties.Selected) &&
                        node.config[SemanticsProperties.Selected]
                }
            }

            composeRule.onNodeWithTag(tabTag).assertIsSelected()
            composeRule.onNodeWithContentDescription(label).assertIsSelected()
        }
    }
}
