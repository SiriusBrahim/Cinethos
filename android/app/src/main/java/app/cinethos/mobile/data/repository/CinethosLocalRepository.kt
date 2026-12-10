²×hº×.¶Ø^•«-ãM4¡ý´ç­Ê×¬us: String?
    ) {
        val profile = dao.getProfile(profileId) ?: error("Profil bulunamadÄ±.")
        val key = mediaKey(mediaType, mediaId)
        val prefs = JSONObject(profile.preferencesJson)
        val disliked = prefs.optJSONArray("disliked").toStringSet()
        val hidden = prefs.optJSONArray("hidden").toStringSet()
        // Web (`handleToggleDislike` / `handleToggleHide`) yalnÄ±zca kendi
        // listesini deÄŸiÅŸtirir. Bir tercih diÄŸerini silmez; `null` ise
        // kullanÄ±cÄ±nÄ±n "kaldÄ±r" eylemidir ve iki listeyi de temizler.
        when (status) {
            SPECIAL_DISLIKED -> disliked.add(key)
            SPECIAL_HIDDEN -> hidden.add(key)
            null -> {
                disliked.remove(key)
                hidden.remove(key)
            }
        }
        prefs.put("disliked", JSONArray(disliked.sorted()))
        prefs.put("hidden", JSONArray(hidden.sorted()))
        dao.upsertProfile(profile.copy(preferencesJson = prefs.toString()))
    }

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    private fun mediaKey(type: String, id: String) = "$type:$id"

    private fun JSONArray?.toStringSet(): MutableSet<String> {
        val result = linkedSetOf<String>()
        if (this != null) for (i in 0 until length()) {
            optString(i).takeIf { it.isNotBlank() }?.let(result::add)
        }
        return result
    }

    private fun JSONArray?.containsValue(value: String): Boolean {
        if (this == null) return false
        for (i in 0 until length()) if (optString(i) == value) return true
        return false
    }

    companion object {
        const val SPECIAL_DISLIKED = "disliked"
        const val SPECIAL_HIDDEN = "hidden"
        val WATCH_STATUSES = setOf("watchlist", "watching", "completed")
        /** Shared preference file shared with the backup gateway and the UI theme. */
        const val PREFERENCES_NAME = "cinethos-local-settings"
        private const val KEY_ACTIVE_PROFILE = "activeProfileId"
        private const val EMPTY_PREFERENCES = """{"disliked":[],"hidden":[],"providers":[],"mood":"","reminders":false,"notified":[]}"""

        fun create(context: Context): CinethosLocalRepository {
            val database = Room.databaseBuilder(
                context.applicationContext,
                CinethosDatabase::class.java,
                CinethosDatabase.DATABASE_NAME
            )
                // Opening an existing v1 database without the migration used to
                // throw on start-up; the canonical builder ships the same migrations.
                .addMigrations(CinethosDatabase.MIGRATION_1_2)
                .build()
            return CinethosLocalRepository(
                database.cinethosDao(),
                context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            )
        }
    }
}
