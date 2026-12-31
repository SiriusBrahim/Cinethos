package app.cinethos.mobile

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
        val keyPattern = Regex("""<string\s+name="(a11y_[^"]+)"""")
        val englishKeys = keyPattern.findAll(english.readText()).map { it.groupValues[1] }.toSet()
        val turkishKeys = keyPattern.findAll(turkish.readText()).map { it.groupValues[1] }.toSet()
        assertTrue(englishKeys.isNotEmpty())
        assertEquals(englishKeys, turkishKeys)
    }
}
