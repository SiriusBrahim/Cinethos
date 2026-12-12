package app.cinethos.mobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.ui.navigation.AppLayout
import app.cinethos.mobile.ui.navigation.ModuleRegistry
import app.cinethos.mobile.ui.navigation.ModuleStatus
import app.cinethos.mobile.ui.navigation.Routes
import app.cinethos.mobile.ui.navigation.TopLevelDestination
import app.cinethos.mobile.ui.screens.MoreScreen
import app.cinethos.mobile.ui.theme.CinethosDarkPalette
import app.cinethos.mobile.ui.theme.CinethosLightPalette
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.LocalCinethosPalette
import app.cinethos.mobile.ui.theme.Motion
import app.cinethos.mobile.ui.theme.ShellSizes
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Faz 3 — tasarım token'ları, modül kayıt defteri, beş hedefli kabuk ve
 * "Daha Fazla" hub'ı.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class DesignSystemTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun paletteAndScaleMirrorHtmlTokens() {
        // src/styles/tokens.css: --gold #d3b579, --accent #63b8ab, --danger #e0645e
        assertEquals(Color(0xFFD3B579), CinethosDarkPalette.gold)
        assertEquals(Color(0xFF63B8AB), CinethosDarkPalette.accent)
        assertEquals(Color(0xFFE0645E), CinethosDarkPalette.danger)
        assertEquals(Color(0xFF6FBF8A), CinethosDarkPalette.success)
        assertEquals(Color(0xFFA58FD0), CinethosDarkPalette.purple)
        // Açık tema aynı anlamı korur ama zeminde farklı ton kullanır.
        assertTrue(CinethosLightPalette.gold != CinethosDarkPalette.gold)
        // --space-1..8, --radius-lg 14px, --header-h-mobile 56px, --dur-fast 120ms
        assertEquals(4.dp, Space.xs)
        assertEquals(12.dp, Space.md)
        assertEquals(56.dp, ShellSizes.header)
        assertEquals(120, Motion.fast)
    }

    @Test
    fun themePublishesMatchingPalette() {
        val mode = mutableStateOf(ThemeMode.DARK)
        var gold: Color? = null
        compose.setContent {
            CinethosTheme(mode.value) { gold = LocalCinethosPalette.current.gold }
        }
        compose.waitForIdle()
        assertEquals(CinethosDarkPalette.gold, gold)

        mode.value = ThemeMode.LIGHT
        compose.waitForIdle()
        assertEquals(CinethosLightPalette.gold, gold)
    }

    @Test
    fun registryCoversEveryHtmlModule() {
        // src/app/module-registry.ts birincil modül kimlikleri.
        val htmlIds = setOf(
            "home", "discover", "list", "taste-map", "relationships",
            "series", "season-calendar", "operations", "profile", "backup", "settings"
        )
        assertEquals(htmlIds, ModuleRegistry.modules.map { it.id }.toSet())
        // Taşındı sayılan her modülün gerçek bir route'u olmalı.
        ModuleRegistry.available().forEach { module ->
            assertTrue("${module.id} route'suz", module.route != null)
        }
        assertEquals(ModuleStatus.PLANNED, ModuleRegistry.byId("taste-map")?.status)
        assertEquals(ModuleStatus.PLANNED, ModuleRegistry.byId("operations")?.status)
    }

    @Test
    fun navigationHasFiveTargetsIncludingMoreHub() {
        assertEquals(5, TopLevelDestination.entries.size)
        assertEquals(
            listOf("Ana Sayfa", "Keşfet", "Kütüphane", "Profil", "Daha Fazla"),
            TopLevelDestination.entries.map { it.label }
        )
        assertEquals(Routes.MORE, TopLevelDestination.MORE.route)
        // Dock hedefleri hub'da tekrar listelenmez.
        val dockRoutes = TopLevelDestination.entries.map { it.route }.toSet()
        assertFalse(ModuleRegistry.moreHub.any { it.route in dockRoutes })
    }

    @Test
    fun wideScreensSwitchToRailAt840Dp() {
        assertFalse(AppLayout.useNavigationRail(360.dp))
        assertFalse(AppLayout.useNavigationRail(839.dp))
        assertTrue(AppLayout.useNavigationRail(840.dp))
        assertTrue(AppLayout.useNavigationRail(1280.dp))
    }

    @Test
    fun moreHubOpensAvailableModulesOnly() {
        val opened = mutableListOf<String>()
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                MoreScreen(onOpenRoute = { opened += it })
            }
        }

        compose.onNodeWithTag("more_module_settings")
            .performScrollTo()
            .performClick()
        compose.waitForIdle()
        assertEquals(listOf(Routes.SETTINGS), opened)

        // Planlı modül tıklama aksiyonu taşımaz ve "Yakında" olarak işaretlidir.
        compose.onNodeWithTag("more_module_taste-map")
            .performScrollTo()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test
    fun moreHubRowsRespectTouchTargets() {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) { MoreScreen() }
        }
        compose.onNodeWithTag("more_module_backup")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .assertIsDisplayed()
    }

    @Test
    fun moreHubSurvivesLargeFontScale() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1.3f)
            ) {
                CinethosTheme(ThemeMode.DARK) { MoreScreen() }
            }
        }
        compose.onNodeWithTag("more_module_settings").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("more_planned_notice").performScrollTo().assertIsDisplayed()
    }
}
