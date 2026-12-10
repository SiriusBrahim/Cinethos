package app.cinethos.mobile.ui.store

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks surfaced (shown) recommendation keys with timestamps for cooldown.
 * Items surfaced within the cooldown period are excluded from future
 * recommendations. Expired items can be recycled.
 *
 * HTML equivalent: `ct:surfaced` IndexedDB store.
 */
interface SurfacedStore {
    /** Returns keys surfaced within the cooldown period. */
    fun activeCooldownKeys(nowMs: Long, cooldownMs: Long): Set<String>
    /** Records a batch of surfaced keys with the current timestamp. */
    fun recordSurfaced(keys: Collection<String>, nowMs: Long)
    /** Clears all surfaced state (e.g. on reset). */
    fun clear()
}

class SharedPreferencesSurfacedStore(context: Context) : SurfacedStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun activeCooldownKeys(nowMs: Long, cooldownMs: Long): Set<String> {
        val result = mutableSetOf<String>()
        val all = prefs.all
        for ((key, value) in all) {
            if (!key.startsWith(KEY_PREFIX)) continue
            val surfacedAt = (value as? Long) ?: continue
            if (nowMs - surfacedAt < cooldownMs) {
                result.add(key.removePrefix(KEY_PREFIX))
            }
        }
        return result
    }

    override fun recordSurfaced(keys: Collection<String>, nowMs: Long) {
        val editor = prefs.edit()
        for (key in keys) {
            editor.putLong("$KEY_PREFIX$key", nowMs)
        }
        editor.apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "cinethos-surfaced"
        const val KEY_PREFIX = "surfaced:"
        const val COOLDOWN_MS = 48 * 60 * 60 * 1000L // 48 hours
    }
}

class InMemorySurfacedStore : SurfacedStore {
    private val surfaced = ConcurrentHashMap<String, Long>()

    override fun activeCooldownKeys(nowMs: Long, cooldownMs: Long): Set<String> =
        surfaced.filter { nowMs - it.value < cooldownMs }.keys.toSet()

    override fun recordSurfaced(keys: Collection<String>, nowMs: Long) {
        for (key in keys) surfaced[key] = nowMs
    }

    override fun clear() = surfaced.clear()
}