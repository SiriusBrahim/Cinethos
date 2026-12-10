²×hº×.¶Ø^•«-ãM4¡ýyÓoÊ×¬tem, null)
        assertTrue(repository.getSpecialPreferences(profile.profileId).isEmpty())
    }

    @Test
    fun watchStatusChangePreservesIndependentSpecialPreferences() = runBlocking {
        val profile = repository.createProfile("Test")
        val item = SavedItemEntity(
            profile.profileId, "tv", "77", "Ã–rnek Dizi", "watchlist",
            null, null, """{"id":77,"media_type":"tv","title":"Ã–rnek Dizi"}"""
        )
        database.cinethosDao().upsertSavedItems(listOf(item))
        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_DISLIKED)
        repository.setSpecialStatus(item, CinethosLocalRepository.SPECIAL_HIDDEN)

        repository.setWatchStatus(item, "completed")

        val prefs = repository.getSpecialPreferences(profile.profileId)["tv:77"]
        assertNotNull("Ä°zleme durumu Ã¶zel tercihten baÄŸÄ±msÄ±z kalmalÄ±", prefs)
        assertTrue(prefs!!.disliked)
        assertTrue(prefs.hidden)
        assertEquals("completed", repository.getItem(profile.profileId, "tv", "77")?.status)
    }

    @Test
    fun customItemSurvivesRepositoryReopen() = runBlocking {
        val profile = repository.createProfile("Test")
        val draft = app.cinethos.mobile.ui.model.CustomItemDraft(
            title = "Kendi Filmi",
            year = "2026",
            rating = "8.5",
            posterUrl = "https://example.com/p.jpg",
            status = "watching"
        )
        val ui = draft.toMediaUi(profileId = profile.profileId, idFactory = { "custom-1" })
        repository.saveItem(
            profileId = profile.profileId,
            mediaType = ui.mediaType,
            mediaId = ui.mediaId,
            title = ui.title,
            status = ui.watchStatus,
            payloadJson = ui.toLibraryPayload()
        )

        // "UygulamayÄ± kapatÄ±p aÃ§ma": aynÄ± veritabanÄ± Ã¼zerinde yeni repository.
        val reopened = CinethosLocalRepository(
            database.cinethosDao(),
            context.getSharedPreferences("repository-test", 0)
        )
        val stored = reopened.getItem(profile.profileId, "movie", "custom-1")!!
        val payload = org.json.JSONObject(stored.payloadJson)

        assertEquals("Kendi Filmi", stored.title)
        assertEquals("watching", stored.status)
        assertTrue(payload.optBoolean("custom"))
        assertEquals("https://example.com/p.jpg", payload.optString("poster_url"))
        assertEquals(8.5, payload.getDouble("vote_average"), 0.001)
    }

    @Test
    fun localSearchUsesTheSingleActiveProfile() = runBlocking {
        val profile = repository.createProfile("Profilim")
        database.cinethosDao().upsertSavedItems(listOf(
            SavedItemEntity(profile.profileId, "movie", "1", "Arrival", "completed", null, null, "{}")
        ))

        assertEquals(listOf("Arrival"), repository.searchLocal(profile.profileId, "arr").map { it.title })
        assertTrue(repository.searchLocal(profile.profileId, "Interstellar").isEmpty())
    }
}
