package app.cinethos.mobile.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTransitionTest {

    @Test
    fun reducedMotionRemovesRouteTransitionDurations() {
        assertEquals(
            NavigationTransitionDurations(slideMillis = 0, fadeInMillis = 0, fadeOutMillis = 0),
            navigationTransitionDurations(reducedMotion = true)
        )
    }

    @Test
    fun defaultRouteTransitionsKeepExistingDurations() {
        assertEquals(
            NavigationTransitionDurations(slideMillis = 300, fadeInMillis = 220, fadeOutMillis = 180),
            navigationTransitionDurations(reducedMotion = false)
        )
    }
}
