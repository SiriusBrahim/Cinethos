package app.cinethos.mobile

import androidx.compose.ui.unit.dp
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosWindowClass
import app.cinethos.mobile.core.designsystem.resolveCinethosLayoutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinethosLayoutTest {

    @Test
    fun requiredWidthMatrixMapsToExpectedWindowClasses() {
        listOf(320, 360, 393, 412).forEach { width ->
            val info = resolveCinethosLayoutInfo(width.dp, 800.dp, 1f)
            assertEquals("${width}dp must be compact", CinethosWindowClass.Compact, info.windowClass)
            assertTrue(info.isCompact)
            assertEquals(1, info.recommendedColumns)
            assertEquals(16.dp, info.screenHorizontalPadding)
            assertFalse(info.isLandscape)
        }

        val tablet = resolveCinethosLayoutInfo(600.dp, 800.dp, 1f)
        assertEquals(CinethosWindowClass.Medium, tablet.windowClass)
        assertTrue(tablet.isAtLeastMedium)
        assertEquals(2, tablet.recommendedColumns)
        assertEquals(24.dp, tablet.screenHorizontalPadding)
        assertFalse(tablet.isLandscape)

        val largeTablet = resolveCinethosLayoutInfo(840.dp, 800.dp, 1f)
        assertEquals(CinethosWindowClass.Expanded, largeTablet.windowClass)
        assertTrue(largeTablet.isExpanded)
        assertEquals(3, largeTablet.recommendedColumns)
        assertEquals(24.dp, largeTablet.screenHorizontalPadding)

        val landscape = resolveCinethosLayoutInfo(840.dp, 400.dp, 2f)
        assertTrue(landscape.isLandscape)
        assertEquals(2f, landscape.fontScale)
    }

    @Test
    fun contentWidthLimitsKeepTabletLayoutsBalanced() {
        assertTrue(CinethosLayout.MaxContentWidth > CinethosLayout.DetailMaxWidth)
        assertTrue(CinethosLayout.DetailMaxWidth > CinethosLayout.SettingsMaxWidth)
        assertTrue(CinethosLayout.SettingsMaxWidth > CinethosLayout.CompactMaxWidth)
        assertTrue(CinethosLayout.GridMinCellWidth >= 140.dp)
    }
}
