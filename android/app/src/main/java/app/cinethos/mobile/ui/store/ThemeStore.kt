package app.cinethos.mobile.ui.store

import android.content.Context
import app.cinethos.mobile.ui.theme.ThemeMode

interface ThemeStore {
    fun get(): ThemeMode
    fun set(mode: ThemeMode)
}

class SharedPreferencesThemeStore(context: Context) : ThemeStore {
    private val preferences = context.applicationContext
        .getSharedPreferences("cinethos-ui-settings", Context.MODE_PRIVATE)

    override fun get(): ThemeMode = ThemeMode.fromStorage(preferences.getString(KEY_THEME, null))

    override fun set(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME, mode.storageValue).apply()
    }

    private companion object {
        const val KEY_THEME = "themeMode"
    }
}

class InMemoryThemeStore(initial: ThemeMode = ThemeMode.SYSTEM) : ThemeStore {
    private var mode = initial
    override fun get(): ThemeMode = mode
    override fun set(mode: ThemeMode) {
        this.mode = mode
    }
}
