package app.cinethos.mobile.ui.store

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A14 — surfaced (48 saatlik cooldown) kayıtları profil kapsamlı olmalı.
 * Bir profilde gösterilen içerik diğer profilin öneri akışını etkilememeli.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SurfacedStoreProfileIsolationTest {

    private val now = 1_800_000_000_000L
    private val cooldown = 48L * 60 * 60 * 1000

    private fun store() = SharedPreferencesSurfacedStore(RuntimeEnvironment.getApplication())

    @Before
    fun clearState() {
        RuntimeEnvironment.getApplication()
            .getSharedPreferences("cinethos-surfaced", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun profilesDoNotConsumeEachOthersCooldown() {
        val store = store()
        store.recordSurfaced("PROFILE-A", listOf("movie:603", "tv:1399"), now)
        store.recordSurfaced("PROFILE-B", listOf("movie:27205"), now)

        assertEquals(setOf("movie:603", "tv:1399"), store.activeCooldownKeys("PROFILE-A", now + 1_000, cooldown))
        assertEquals(setOf("movie:27205"), store.activeCooldownKeys("PROFILE-B", now + 1_000, cooldown))
        assertTrue(store.activeCooldownKeys("PROFILE-C", now + 1_000, cooldown).isEmpty())
    }

    @Test
    fun cooldownExpiresPerProfile() {
        val store = store()
        store.recordSurfaced("PROFILE-A", listOf("movie:603"), now)
        assertTrue(store.activeCooldownKeys("PROFILE-A", now + cooldown + 1, cooldown).isEmpty())
    }

    @Test
    fun clearRemovesOnlyTheRequestedProfile() {
        val store = store()
        store.recordSurfaced("PROFILE-A", listOf("movie:603"), now)
        store.recordSurfaced("PROFILE-B", listOf("movie:603"), now)

        store.clear("PROFILE-A")

        assertTrue(store.activeCooldownKeys("PROFILE-A", now + 1_000, cooldown).isEmpty())
        assertEquals(setOf("movie:603"), store.activeCooldownKeys("PROFILE-B", now + 1_000, cooldown))

        store.clearAll()
        assertTrue(store.activeCooldownKeys("PROFILE-B", now + 1_000, cooldown).isEmpty())
    }

    @Test
    fun inMemoryStoreHasTheSameProfileScope() {
        val store = InMemorySurfacedStore()
        store.recordSurfaced("PROFILE-A", listOf("movie:1"), now)
        store.recordSurfaced("PROFILE-B", listOf("movie:2"), now)
        assertEquals(setOf("movie:1"), store.activeCooldownKeys("PROFILE-A", now, cooldown))
        assertEquals(setOf("movie:2"), store.activeCooldownKeys("PROFILE-B", now, cooldown))
        store.clear("PROFILE-A")
        assertTrue(store.activeCooldownKeys("PROFILE-A", now, cooldown).isEmpty())
        assertEquals(setOf("movie:2"), store.activeCooldownKeys("PROFILE-B", now, cooldown))
    }
}
