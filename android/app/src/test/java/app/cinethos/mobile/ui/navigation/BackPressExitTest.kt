package app.cinethos.mobile.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class BackPressExitTest {

    private var now = 1_000L
    private val handler = BackPressExitHandler(windowMs = 2_000L) { now }

    @Test
    fun firstPressWarnsOnly() {
        assertEquals(BackPressExitHandler.Outcome.WARN, handler.onBack())
        assertEquals("Çıkmak için tekrar geri tuşuna basın", handler.message(BackPressExitHandler.Outcome.WARN))
    }

    @Test
    fun secondPressStillDoesNotExit() {
        handler.onBack()
        now += 400
        assertEquals(BackPressExitHandler.Outcome.WARN_AGAIN, handler.onBack())
    }

    @Test
    fun thirdPressExits() {
        handler.onBack()
        now += 300
        handler.onBack()
        now += 300
        assertEquals(BackPressExitHandler.Outcome.EXIT, handler.onBack())
    }

    @Test
    fun counterResetsAfterTheTwoSecondWindow() {
        handler.onBack()
        now += 2_500
        assertEquals(BackPressExitHandler.Outcome.WARN, handler.onBack())
        now += 100
        assertEquals(BackPressExitHandler.Outcome.WARN_AGAIN, handler.onBack())
    }

    @Test
    fun exitResetsTheSequence() {
        handler.onBack(); now += 10
        handler.onBack(); now += 10
        assertEquals(BackPressExitHandler.Outcome.EXIT, handler.onBack())
        now += 10
        assertEquals(BackPressExitHandler.Outcome.WARN, handler.onBack())
    }
}
