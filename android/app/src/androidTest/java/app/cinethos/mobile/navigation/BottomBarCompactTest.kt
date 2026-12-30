package app.cinethos.mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.CinethosTheme
import app.cinethos.mobile.CinethosThemeSettings
import app.cinethos.mobile.R
import app.cinethos.mobile.core.designsystem.components.BottomBar
import app.cinethos.mobile.core.designsystem.components.navItems
import app.cinethos.mobile.resolveCinethosPalette
import org.junit.Rule
import org.junit.Test

class BottomBarCompactTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class Harness(initialVisible: Boolean, initialSelected: Int) {
        var visible by mutableStateOf(initialVisible)
        var selected by mutableIntStateOf(initialSelected)
    }

    private fun label(resId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId)

    private fun showBottomBar(
        initialVisible: Boolean,
        initialSelected: Int = 0,
        hostWidth: Dp = 320.dp
    ): Harness {
        val harness = Harness(initialVisible, initialSelected)
        composeRule.setContent {
            CinethosTheme(
                palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)
            ) {
                Box(Modifier.width(hostWidth)) {
                    BottomBar(
                        selectedIndex = harness.selected,
                        onDestinationSelected = { harness.selected = it },
                        isVisible = harness.visible,
                        onCompactClick = { harness.visible = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return harness
    }

    @Test
    fun collapsedBottomBarExposesExpandAffordanceAndTouchTarget() {
        showBottomBar(initialVisible = false, initialSelected = 2)

        val selectedLabel = label(R.string.nav_taste)
        val expandLabel = label(R.string.nav_expand)
        val collapsedState = label(R.string.nav_state_collapsed)

        composeRule.onNodeWithTag("primary-navigation-compact")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertWidthIsEqualTo(76.dp)
            .assertContentDescriptionEquals("$selectedLabel, $expandLabel")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, collapsedState))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun expandingBottomBarPreservesSelectedTab() {
        showBottomBar(initialVisible = false, initialSelected = 3)

        composeRule.onNodeWithTag("primary-navigation-compact").performClick()
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("primary-navigation-compact").assertDoesNotExist()
        composeRule.onNodeWithTag("primary-navigation-expanded")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    label(R.string.nav_state_expanded)
                )
            )
        composeRule.onNodeWithTag("primary-navigation-tab-3")
            .assertIsDisplayed()
            .assertIsSelected()
    }

    @Test
    fun collapsingAndReExpandingRetainsChosenDestination() {
        val harness = showBottomBar(initialVisible = true, initialSelected = 0)

        composeRule.onNodeWithTag("primary-navigation-tab-1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("primary-navigation-tab-1").assertIsSelected()

        composeRule.runOnIdle { harness.visible = false }
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("primary-navigation-tab-1").assertDoesNotExist()
        composeRule.onNodeWithTag("primary-navigation-compact")
            .assertIsDisplayed()
            .assertContentDescriptionEquals(
                "${label(R.string.nav_explore)}, ${label(R.string.nav_expand)}"
            )

        composeRule.onNodeWithTag("primary-navigation-compact").performClick()
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("primary-navigation-tab-1")
            .assertIsDisplayed()
            .assertIsSelected()
    }

    @Test
    fun navigationFitsCompactWidthWithoutOverflowInBothStates() {
        val hostWidth = 280.dp
        val harness = showBottomBar(initialVisible = true, hostWidth = hostWidth)

        navItems.indices.forEach { index ->
            composeRule.onNodeWithTag("primary-navigation-tab-$index")
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }

        composeRule.runOnIdle { harness.visible = false }
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("primary-navigation-compact")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .assertWidthIsEqualTo(76.dp)
    }
}
