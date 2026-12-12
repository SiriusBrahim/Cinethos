package app.cinethos.mobile.ui.store

import android.content.Context

/**
 * Keşfet filtre tercihlerini profil bazında saklar. HTML aynı değeri
 * `localStorage` + profil `ui-prefs` kaydında tutar; Android uygulama yeniden
 * başladığında ve tür değiştiğinde tercihi korur.
 */
interface DiscoverPreferencesStore {
    fun isHideListedItems(profileId: String): Boolean
    fun setHideListedItems(profileId: String, value: Boolean)
}

class SharedPreferencesDiscoverPreferences(context: Context) : DiscoverPreferencesStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun isHideListedItems(profileId: String): Boolean =
        preferences.getBoolean(key(profileId), false)

    override fun setHideListedItems(profileId: String, value: Boolean) {
        preferences.edit().putBoolean(key(profileId), value).apply()
    }

    private fun key(profileId: String): String = "$KEY_HIDE_LISTED:$profileId"

    private companion object {
        const val PREFERENCES_NAME = "cinethos-ui-settings"
        const val KEY_HIDE_LISTED = "discoverHideListedItems"
    }
}

class InMemoryDiscoverPreferences(private val initial: Boolean = false) : DiscoverPreferencesStore {
    private val values = mutableMapOf<String, Boolean>()

    override fun isHideListedItems(profileId: String): Boolean = values[profileId] ?: initial

    override fun setHideListedItems(profileId: String, value: Boolean) {
        values[profileId] = value
    }
}
