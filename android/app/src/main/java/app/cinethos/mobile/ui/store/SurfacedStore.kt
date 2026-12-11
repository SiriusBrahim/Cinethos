package app.cinethos.mobile.ui.store

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks surfaced (shown) recommendation keys with timestamps for cooldown.
 * Items surfaced within the cooldown period are excluded from future
 * recommendations. Expired items can be recycled.
 *
 * A14: every read, write and clear is scoped to one profile. Two profiles on
 * the same device must not consume each other's cooldown window.
 *
 * HTML equivalent: `ct:surfaced` IndexedDB store (per-profile document).
 */
interface SurfacedStore {
    /** Returns keys surfaced for [profileId] within the cooldown period. */
    fun activeCooldownKeys(profileId: String, nowMs: Long, cooldownMs: Long): Set<String>
    /** Records a batch of surfaced keys for [profileId] with the current timestamp. */
    fun recordSurfaced(profileId: String, keys: Collection<String>, nowMs: Long)
    /** Clears the surfaced state of one profile. */
    fun clear(profileId: String)
    /** Clears the surfaced state of every profile. */
    fun clearAll()
}

class SharedPreferencesSurfacedStore(context: Context) : SurfacedStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun activeCooldownKeys(profileId: String, nowMs: Long, cooldownMs: Long): Set<String> {
        val prefix = prefixFor(profileId)
        val result = mutableSetOf<String>()
        val all = prefs.all
        for ((key, value) in all) {
            if (!key.startsWith(prefix)) continue
            val surfacedAt = (value as? Long) ?: continue
            if (nowMs - surfacedAt < cooldownMs) {
                result.add(key.removePrefix(prefix))
            }
        }
        return result
    }

    override fun recordSurfaced(profileId: String, keys: Collection<String>, nowMs: Long) {
        if (profileId.isBlank()) return
        val editor = prefs.edit()
        val prefix = prefixFor(profileId)
        for (key in keys) {
            editor.putLong("$prefix$key", nowMs)
        }
        editor.apply()
    }

    override fun clear(profileId: String) {
        val prefix = prefixFor(profileId)
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith(prefix)) editor.remove(key)
        }
        editor.apply()
    }

    override fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun prefixFor(profileId: String) = "$KEY_PREFIX$profileId:"

    private companion object {
        const val PREFERENCES_NAME = "cinethos-surfaced"
        const val KEY_PREFIX = "surfaced:"
    }
}

class InMemorySurfacedStore : SurfacedStore {
    private val surfaced = ConcurrentHashMap<String, Long>()

    override fun activeCooldownKeys(profileId: String, nowMs: Long, cooldownMs: Long): Set<String> {
        val prefix = prefixFor(profileId)
        return surfaced
            .filterKeys { it.startsWith(prefix) }
            .filter { nowMs - it.value < cooldownMs }
            .keys
            .map { it.removePrefix(prefix) }
            .toSet()
    }

    override fun recordSurfaced(profileId: String, keys: Collection<String>, nowMs: Long) {
        if (profileId.isBlank()) return
        val prefix = prefixFor(profileId)
        for (key in keys) surfaced["$prefix$key"] = nowMs
    }

    override fun clear(profileId: String) {
        val prefix = prefixFor(profileId)
        surfaced.keys.filter { it.startsWith(prefix) }.forEach { surfaced.remove(it) }
    }

    override fun clearAll() = surfaced.clear()

    private fun prefixFor(profileId: String) = "$profileId|"
}
