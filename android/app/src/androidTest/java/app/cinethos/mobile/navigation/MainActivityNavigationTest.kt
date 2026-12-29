package app.cinethos.mobile.navigation

import app.cinethos.mobile.MainActivity
import app.cinethos.mobile.R
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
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
        composeRule
            .onNodeWithContentDescription("Navigasyon menüsünü aç")
            .performClick()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.sidebar_settings))
            .performClick()

        composeRule.onNodeWithText("Ayarlar").assertExists()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule
            .onNodeWithContentDescription("Navigasyon menüsünü aç")
            .assertExists()
    }

    @Test
    fun seriesUniverseDetailReturnsToItsAuxiliaryParent() {
        composeRule
            .onNodeWithContentDescription("Navigasyon menüsünü aç")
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
    fun allPrimaryNavigationDestinationsCanBeSelected() {
        val destinations = listOf(
            R.string.nav_home,
            R.string.nav_explore,
            R.string.nav_taste,
            R.string.nav_library,
            R.string.nav_profile
        )

        destinations.forEach { labelResource ->
            val label = composeRule.activity.getString(labelResource)

            val tabTag = "primary-navigation-tab-${destinations.indexOf(labelResource)}"

            composeRule
                .onNodeWithTag(tabTag)
                .performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                val expandedTabSelected = composeRule
                    .onAllNodesWithTag(tabTag)
                    .fetchSemanticsNodes()
                    .any { node ->
                        node.config.contains(SemanticsProperties.Selected) &&
                            node.config[SemanticsProperties.Selected]
                    }
                val compactBarVisible = composeRule
                    .onAllNodesWithTag("primary-navigation-compact")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
                expandedTabSelected || compactBarVisible
            }

            if (composeRule
                    .onAllNodesWithTag(tabTag)
                    .fetchSemanticsNodes()
                    .isEmpty()
            ) {
                composeRule
                    .onNodeWithTag("primary-navigation-compact")
                    .performClick()
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule
                    .onAllNodesWithTag(tabTag)
                    .fetchSemanticsNodes()
                    .any { node ->
                        node.config.contains(SemanticsProperties.Selected) &&
                            node.config[SemanticsProperties.Selected]
                    }
            }

            composeRule
                .onNodeWithTag(tabTag)
                .assertIsSelected()
        }
    }
}
