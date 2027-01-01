package app.cinethos.mobile

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.taste.TasteMatchTier
import app.cinethos.mobile.taste.titleRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CinethosDesignSystemTest {

    @Test
    fun paletteDifferentiatesLightDarkAndOledThemes() {
        val light = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.LIGHT),
            systemIsDark = true
        )
        val dark = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.DARK),
            systemIsDark = false
        )
        val oled = resolveCinethosPalette(
            CinethosThemeSettings(appearanceMode = CinethosAppearanceMode.OLED),
            systemIsDark = false
        )

        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertTrue(oled.isDark)
        assertTrue(oled.isOled)
        assertFalse(dark.isOled)
        assertEquals(Color.Black, oled.background)
        assertNotEquals(light.background, dark.background)
        assertNotEquals(dark.background, oled.background)
        assertNotEquals(light.textPrimary, dark.textPrimary)
        assertNotEquals(light.textSecondary, dark.textSecondary)
        assertNotEquals(light.accent, dark.accent)
        assertNotEquals(light.onAccent, dark.onAccent)

        val lightMatches = setOf(
            light.matchSignature, light.matchStrong, light.matchBalanced,
            light.matchCautious, light.matchExperiment
        )
        val darkMatches = setOf(
            dark.matchSignature, dark.matchStrong, dark.matchBalanced,
            dark.matchCautious, dark.matchExperiment
        )
        assertEquals(5, lightMatches.size)
        assertEquals(5, darkMatches.size)
        assertNotEquals(light.matchSignature, dark.matchSignature)
        assertNotEquals(light.success, light.error)
        assertNotEquals(dark.success, dark.error)
    }

    @Test
    fun typographyScaleHasMinimum11SpAndOrderedHierarchy() {
        val scale = listOf(
            "Display" to CinethosTypography.Display,
            "Headline" to CinethosTypography.Headline,
            "TitleLarge" to CinethosTypography.TitleLarge,
            "TitleMedium" to CinethosTypography.TitleMedium,
            "BodyLarge" to CinethosTypography.BodyLarge,
            "BodyMedium" to CinethosTypography.BodyMedium,
            "LabelLarge" to CinethosTypography.LabelLarge,
            "LabelMedium" to CinethosTypography.LabelMedium,
            "Caption" to CinethosTypography.Caption
        )
        scale.forEach { (name, style) ->
            val size = style.fontSize?.value ?: error("$name has no fontSize")
            assertTrue("$name must be at least 11sp", size >= 11f)
        }
        val sizes = scale.map { it.second.fontSize!!.value }
        assertEquals(sizes.sortedDescending(), sizes)
        assertTrue(sizes.first() > sizes.last())
        assertEquals(11f, CinethosTypography.MinimumReadableSp.value)
    }

    @Test
    fun shapesAndSpacingUseStandard4DpScale() {
        val density = Density(1f)
        val size = Size(100f, 100f)
        assertEquals(8f, CinethosShapes.Small.topStart.toPx(size, density))
        assertEquals(12f, CinethosShapes.Medium.topStart.toPx(size, density))
        assertEquals(16f, CinethosShapes.Large.topStart.toPx(size, density))
        assertEquals(20f, CinethosShapes.XLarge.topStart.toPx(size, density))
        assertEquals(24f, CinethosShapes.Hero.topStart.toPx(size, density))

        val spacing = listOf(
            CinethosSpacing.Xs, CinethosSpacing.Sm, CinethosSpacing.Md,
            CinethosSpacing.Lg, CinethosSpacing.Xl, CinethosSpacing.Xxl,
            CinethosSpacing.Xxxl, CinethosSpacing.TouchTarget
        )
        spacing.forEach { value ->
            assertEquals("Spacing must use the 4dp scale", 0f, value.value % 4f)
        }
        assertEquals(48.dp, CinethosSpacing.TouchTarget)
    }

    @Test
    fun semanticTypographyShapeAndSpacingRolesAreStable() {
        assertEquals(CinethosTypography.ScreenTitle, CinethosTypography.Headline)
        assertEquals(CinethosTypography.SectionTitle, CinethosTypography.TitleMedium)
        assertEquals(CinethosTypography.BodyMedium, CinethosTypography.Body)
        assertEquals(CinethosTypography.LabelLarge, CinethosTypography.Button)
        assertEquals(CinethosTypography.BodyMedium, CinethosMaterialTypography.bodyMedium)
        assertEquals(CinethosTypography.LabelLarge, CinethosMaterialTypography.labelLarge)

        val semanticType = listOf(
            "ScreenTitle" to CinethosTypography.ScreenTitle,
            "SectionTitle" to CinethosTypography.SectionTitle,
            "CardTitle" to CinethosTypography.CardTitle,
            "Body" to CinethosTypography.Body,
            "Secondary" to CinethosTypography.Secondary,
            "Button" to CinethosTypography.Button,
            "Overline" to CinethosTypography.Overline,
            "Caption" to CinethosTypography.Caption,
            "RankNumber" to CinethosTypography.RankNumber,
            "RatingValue" to CinethosTypography.RatingValue,
            "Monogram" to CinethosTypography.Monogram
        )
        semanticType.forEach { (name, style) ->
            val size = style.fontSize?.value ?: error("$name has no fontSize")
            assertTrue("$name must be at least 11sp", size >= 11f)
            assertTrue("$name must define line height", (style.lineHeight.value) > 0f)
        }

        assertEquals(CinethosShapes.XLarge, CinethosShapes.LargeCard)
        assertEquals(CinethosShapes.Large, CinethosShapes.Card)
        assertEquals(CinethosShapes.Medium, CinethosShapes.SmallCard)
        assertEquals(CinethosShapes.XLarge, CinethosShapes.Dialog)
        assertEquals(CinethosShapes.Medium, CinethosShapes.Button)
        assertEquals(CinethosShapes.Pill, CinethosShapes.Chip)
        assertEquals(CinethosShapes.Pill, CinethosShapes.IconControl)

        val spacingRoles = listOf(
            CinethosSpacing.Xxs, CinethosSpacing.ScreenHorizontal, CinethosSpacing.CardPadding,
            CinethosSpacing.SectionGap, CinethosSpacing.LargeSectionGap
        )
        spacingRoles.forEach { value ->
            assertEquals("Spacing role must use the 4dp scale", 0f, value.value % 4f)
        }
        assertEquals(4.dp, CinethosSpacing.Xxs)
        assertEquals(16.dp, CinethosSpacing.ScreenHorizontal)
        assertEquals(16.dp, CinethosSpacing.CardPadding)
        assertEquals(24.dp, CinethosSpacing.SectionGap)
        assertEquals(32.dp, CinethosSpacing.LargeSectionGap)
    }

    @Test
    fun lightDarkAndOledCoreColorsMeetContrastTargets() {
        CinethosAppearanceMode.entries
            .filter { it != CinethosAppearanceMode.SYSTEM }
            .forEach { mode ->
                CinethosAccentPalette.entries.forEach { accent ->
                    val palette = resolveCinethosPalette(
                        CinethosThemeSettings(appearanceMode = mode, accentPalette = accent),
                        systemIsDark = mode != CinethosAppearanceMode.LIGHT
                    )
                    val label = "${mode.name}/${accent.name}"
                    val surfaces = listOf(
                        "background" to palette.background,
                        "backgroundElevated" to palette.backgroundElevated,
                        "cardSurface" to palette.cardSurface,
                        "surface" to palette.surface
                    )
                    surfaces.forEach { (surfaceName, surface) ->
                        assertContrast("$label textPrimary on $surfaceName", palette.textPrimary, surface, 4.5)
                        assertContrast("$label textSecondary on $surfaceName", palette.textSecondary, surface, 4.5)
                        assertContrast("$label accent on $surfaceName", palette.accent, surface, 4.5)
                    }
                    assertContrast("$label onAccent on accent", palette.onAccent, palette.accent, 4.5)
                    assertContrast("$label error on background", palette.error, palette.background, 4.5)
                    assertContrast("$label error on cardSurface", palette.error, palette.cardSurface, 4.5)
                    assertContrast("$label success on background", palette.success, palette.background, 4.5)
                    assertContrast("$label success on cardSurface", palette.success, palette.cardSurface, 4.5)
                    assertContrast("$label warning on background", palette.warning, palette.background, 4.5)
                    assertContrast("$label warning on cardSurface", palette.warning, palette.cardSurface, 4.5)
                }
            }
    }

    private fun assertContrast(label: String, foreground: Color, background: Color, minimum: Double) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            "$label contrast %.2f is below %.1f".format(java.util.Locale.US, ratio, minimum),
            ratio >= minimum
        )
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    @Test
    fun primaryScreensUseCentralSpacingTokens() {
        val screenFiles = listOf(
            "HomeScreen.kt", "HomeCollectionScreens.kt", "LibraryScreen.kt", "ProfileScreen.kt",
            "DetailScreen.kt", "SeriesDetailScreen.kt", "SettingsFlowScreen.kt",
            "OperationsCenterScreen.kt", "AuxiliaryScreens.kt",
            "explore/CinethosExploreScreen.kt", "feature/search/SearchScreen.kt",
            "taste/TasteScreen.kt", "about/CinethosAboutScreen.kt",
            "about/ReleaseNotesScreen.kt", "about/AboutSubscreens.kt"
        )
        val forbidden = listOf(
            Regex("""horizontal\s*=\s*1[68]\.dp"""),
            Regex("""padding\(16\.dp\)"""),
            Regex("""Arrangement\.spacedBy\(24\.dp\)"""),
            Regex("""padding\(20\.dp\)""")
        )
        val combined = StringBuilder()
        screenFiles.forEach { relative ->
            val file = File("src/main/java/app/cinethos/mobile/$relative")
            assertTrue("Screen source $relative must exist", file.isFile)
            val text = file.readText()
            forbidden.forEach { pattern ->
                assertFalse(
                    "$relative must use spacing tokens instead of ${pattern.pattern}",
                    pattern.containsMatchIn(text)
                )
            }
            combined.append(text)
        }
        val all = combined.toString()
        assertTrue("Screens must use CinethosSpacing.ScreenHorizontal", all.contains("CinethosSpacing.ScreenHorizontal"))
        assertTrue("Screens must use CinethosSpacing.CardPadding", all.contains("CinethosSpacing.CardPadding"))
        assertTrue("Screens must use CinethosSpacing.SectionGap", all.contains("CinethosSpacing.SectionGap"))
        assertTrue("Screens must use CinethosSpacing.TouchTarget", all.contains("CinethosSpacing.TouchTarget"))
    }

    @Test
    fun reducedMotionZeroesTransitionDurations() {
        assertEquals(0, reducedMotionDurationMillis(reducedMotion = true, normalDurationMillis = 320))
        assertEquals(320, reducedMotionDurationMillis(reducedMotion = false, normalDurationMillis = 320))
    }

    @Test
    fun accessibilityStringsHaveEnglishAndTurkishParity() {
        val english = File("src/main/res/values/strings.xml")
        val turkish = File("src/main/res/values-tr/strings.xml")
        assertTrue("English strings.xml must exist", english.isFile)
        assertTrue("Turkish strings.xml must exist", turkish.isFile)
        val englishText = english.readText()
        val turkishText = turkish.readText()
        val keyPattern = Regex("""<string\s+name="([^"]+)"""")
        val englishKeys = keyPattern.findAll(englishText).map { it.groupValues[1] }.toSet()
        val turkishKeys = keyPattern.findAll(turkishText).map { it.groupValues[1] }.toSet()
        assertTrue(englishKeys.isNotEmpty())
        assertEquals(englishKeys, turkishKeys)

        val entryPattern = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""")
        val placeholders = Regex("""%(\d+)\$[sd]""")
        val englishEntries = entryPattern.findAll(englishText).associate { match ->
            match.groupValues[1] to match.groupValues[2]
        }
        val turkishEntries = entryPattern.findAll(turkishText).associate { match ->
            match.groupValues[1] to match.groupValues[2]
        }
        assertEquals(englishEntries.keys, englishKeys)
        assertEquals(turkishEntries.keys, turkishKeys)
        val englishFormats = englishEntries.mapValues { (_, value) ->
            placeholders.findAll(value).map { it.value }.toSet()
        }
        val turkishFormats = turkishEntries.mapValues { (_, value) ->
            placeholders.findAll(value).map { it.value }.toSet()
        }
        assertEquals(englishFormats, turkishFormats)

        val dynamicKeys = listOf(
            "a11y_watch_state", "a11y_expand_section", "a11y_collapse_section", "a11y_sort_order",
            "watch_state_none", "watch_state_watchlist", "watch_state_watching", "watch_state_watched",
            "watch_state_clear", "status_planned", "status_watching", "status_watched", "status_all",
            "status_planned_description", "status_watching_description", "status_watched_description",
            "search_sort_match_desc", "search_sort_alpha_asc",
            "library_filter_format", "library_filter_genre", "library_filter_sort", "library_list_prefix",
            "operations_export_data", "operations_export_subtitle", "taste_sort",
            "taste_tier_signature_title", "taste_tier_strong_title", "taste_tier_balanced_title",
            "taste_tier_cautious_title", "taste_tier_experiment_title", "taste_match_analysis"
        )
        val sharedLoanWords = setOf("library_filter_format")
        dynamicKeys.forEach { key ->
            assertTrue("English strings must define $key", englishEntries.containsKey(key))
            assertTrue("Turkish strings must define $key", turkishEntries.containsKey(key))
            if (key !in sharedLoanWords) {
                assertNotEquals("Turkish value must be localized for $key", englishEntries[key], turkishEntries[key])
            }
        }
    }

    @Test
    fun dynamicAccessibilityLabelsMapToDistinctLocalizedResources() {
        val detailWatchStates = DetailWatchState.entries.map { it.labelRes() }
        assertEquals(
            setOf(
                R.string.watch_state_none, R.string.watch_state_watchlist,
                R.string.watch_state_watching, R.string.watch_state_watched
            ),
            detailWatchStates.toSet()
        )
        assertEquals(detailWatchStates.size, detailWatchStates.toSet().size)
        assertNotEquals(DetailWatchState.NONE.labelRes(), DetailWatchState.WATCHLIST.labelRes())
        assertNotEquals(DetailWatchState.WATCHLIST.labelRes(), DetailWatchState.WATCHING.labelRes())
        assertNotEquals(DetailWatchState.WATCHING.labelRes(), DetailWatchState.WATCHED.labelRes())

        val libraryStatusLabels = LibraryWatchStatus.entries.map { it.labelRes() }
        val libraryStatusDescriptions = LibraryWatchStatus.entries.map { it.descriptionRes() }
        assertEquals(
            setOf(R.string.status_planned, R.string.status_watching, R.string.status_watched),
            libraryStatusLabels.toSet()
        )
        assertEquals(3, libraryStatusDescriptions.toSet().size)
        assertEquals(
            setOf(R.string.status_all, R.string.status_planned, R.string.status_watching, R.string.status_watched),
            LibraryStatusFilter.entries.map { it.labelRes() }.toSet()
        )
        assertEquals(
            setOf(R.string.status_watched, R.string.status_watching, R.string.status_planned),
            SeriesEntryStatus.entries.map { it.labelRes() }.toSet()
        )

        val tierTitles = TasteMatchTier.entries.map { it.titleRes() }
        assertEquals(5, tierTitles.size)
        assertEquals(5, tierTitles.toSet().size)
        assertEquals(
            setOf(
                R.string.taste_tier_signature_title, R.string.taste_tier_strong_title,
                R.string.taste_tier_balanced_title, R.string.taste_tier_cautious_title,
                R.string.taste_tier_experiment_title
            ),
            tierTitles.toSet()
        )
    }
}
