≤◊h∫◊.∂ÿ^ï´-„M4°˝∂”œ ◊¨EQUIRED, (result.exceptionOrNull() as BackupFailure).code)
        assertEquals(1, dao.countAllSavedItems())
    }

    @Test
    fun previewSurfacesLiveTombstoneConflictBeforeMergeAndKeepsTheRecord() = runBlocking {
        seedNativeProfile()
        local.selectProfile("PROFILE-NATIVE")
        files.content = """{"version":4,"profiles":[{"id":"PROFILE-NATIVE","items":[],
            "deleted_keys":{"movie:555":"2026-12-01T00:00:00.000Z"}}]}"""
        val gateway = AndroidBackupGateway(context, database, files)

        val preview = gateway.inspect("content://backup/conflict.json", BackupRestoreMode.MERGE)
        assertEquals(1, preview.conflicts.size)
        assertEquals("movie:555", preview.conflicts.single().mediaKey)
        assertEquals("Yerel", preview.conflicts.single().profileName)
        assertEquals("2026-12-01T00:00:00.000Z", preview.conflicts.single().tombstoneDeletedAt)

        val outcome = gateway.restore("content://backup/conflict.json", BackupRestoreMode.MERGE)
        assertEquals(1, outcome.conflictCount)
        assertTrue("√áakƒ±≈üma sonu√ß mesajƒ±nda g√∂r√ºnmeli.", outcome.message.contains("√ßakƒ±≈üma"))
        assertNotNull("Yerel canlƒ± kayƒ±t korunmalƒ±.", dao.getSavedItem("PROFILE-NATIVE", "movie", "555"))
        assertEquals(0, dao.getTombstones("PROFILE-NATIVE").size)
    }

    private suspend fun seedNativeProfile() {
        dao.insertProfile(
            ProfileEntity(
                profileId = "PROFILE-NATIVE",
                name = "Yerel",
                createdAt = "2026-01-01T00:00:00.000Z",
                preferencesJson = "{}",
                isDemo = false,
                sourceSchemaVersion = 3
            )
        )
        dao.insertSavedItems(
            listOf(
                SavedItemEntity(
                    profileId = "PROFILE-NATIVE",
                    mediaType = "movie",
                    mediaId = "555",
                    title = "Yerel Kayƒ±t",
                    status = "watchlist",
                    personalRating = null,
                    updatedAt = "2026-01-01T00:00:00.000Z",
                    payloadJson = """{"id":555,"media_type":"movie","title":"Yerel Kayƒ±t","status":"watchlist"}"""
                )
            )
        )
    }

    companion object {
        const val PREFERENCES = "cinethos-local-settings"
        const val RESTART_DB = "cinethos-restart-test.db"
    }
}

/** SAF stand-in so the whole N-04 path runs without a document provider. */
class InMemoryBackupFileGateway(var content: String) : BackupFileGateway {
    var written: ByteArray? = null

    override suspend fun readBytes(uri: String, maxBytes: Long): ByteArray {
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            throw BackupFailure(BackupFailureCode.TOO_LARGE, "Dosya √ßok b√ºy√ºk.")
        }
        return bytes
    }

    override suspend fun writeBytes(uri: String, bytes: ByteArray) {
        written = bytes
    }
}
