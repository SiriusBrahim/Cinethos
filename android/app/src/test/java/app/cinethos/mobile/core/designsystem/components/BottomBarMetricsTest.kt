package app.cinethos.mobile.core.designsystem.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarMetricsTest {

    @Test
    fun compactWidthUsesPreferredWidthWhenSpaceAllows() {
        assertEquals(76.dp, calculateCompactBottomBarWidth(280.dp))
        assertEquals(76.dp, calculateCompactBottomBarWidth(76.dp))
    }

    @Test
    fun compactWidthNeverExceedsAvailableWidth() {
        assertEquals(60.dp, calculateCompactBottomBarWidth(60.dp))
        assertEquals(76.dp, calculateCompactBottomBarWidth(200.dp))
    }

    @Test
    fun compactWidthIsZeroForUnavailableWidth() {
        assertEquals(0.dp, calculateCompactBottomBarWidth(0.dp))
        assertEquals(0.dp, calculateCompactBottomBarWidth((-10).dp))
    }

    @Test
    fun reducedMotionRemovesCollapseTransitionDelay() {
        assertEquals(0, bottomBarTransitionDurationMillis(reducedMotion = true))
        assertEquals(240, bottomBarTransitionDurationMillis(reducedMotion = false))
    }
}
