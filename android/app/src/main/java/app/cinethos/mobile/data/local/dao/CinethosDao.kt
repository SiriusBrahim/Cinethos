²×hº×.¶Ø^•«-ãM4¡ý¸×®Ê×¬sNotEmpty()) { "Backup must contain at least one profile." }
        for (profile in profiles) {
            deleteSavedItemsForProfile(profile.profileId)
            deleteFavoriteActorsForProfile(profile.profileId)
            deleteTombstonesForProfile(profile.profileId)
            upsertProfile(profile)
        }
        if (items.isNotEmpty()) insertSavedItems(items)
        if (actors.isNotEmpty()) insertFavoriteActors(actors)
        if (tombstones.isNotEmpty()) insertTombstones(tombstones)
        if (cinemaKunye.isNotEmpty()) upsertCinemaKunye(cinemaKunye)
        if (metadata.isNotEmpty()) putMetadata(metadata)
    }


    @Query("SELECT * FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId ORDER BY recordKey")
    suspend fun getStage3Records(groupName: String, scopeId: String): List<Stage3RecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStage3Records(records: List<Stage3RecordEntity>)

    @Query("DELETE FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId")
    suspend fun deleteStage3RecordsForScope(groupName: String, scopeId: String)

    @Query("DELETE FROM stage3_records WHERE groupName = :groupName AND scopeId = :scopeId AND recordKey = :recordKey")
    suspend fun deleteStage3Record(groupName: String, scopeId: String, recordKey: String): Int

    @Query("SELECT * FROM stage3_idempotency WHERE requestId = :requestId LIMIT 1")
    suspend fun getStage3Idempotency(requestId: String): Stage3IdempotencyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStage3Idempotency(entry: Stage3IdempotencyEntity)

    @Transaction
    suspend fun applyStage3Write(requestId: String, operation: String, responseJson: String, groupName: String, scopeId: String, records: List<Stage3RecordEntity>, replaceScope: Boolean = true): String {
        val prior = getStage3Idempotency(requestId)
        if (prior != null) {
            check(prior.operation == operation) { "IDEMPOTENCY_CONFLICT" }
            return prior.responseJson
        }
        if (replaceScope) deleteStage3RecordsForScope(groupName, scopeId)
        upsertStage3Records(records)
        insertStage3Idempotency(Stage3IdempotencyEntity(requestId, operation, responseJson, System.currentTimeMillis()))
        return responseJson
    }

}

/** `mediaKey` ("movie:42") â†’ Room birincil anahtar Ã¼Ã§lÃ¼sÃ¼. */
private fun tripleOf(profileId: String, mediaKey: String): Triple<String, String, String>? {
    val separator = mediaKey.indexOf(':')
    if (separator <= 0) return null
    return Triple(profileId, mediaKey.substring(0, separator), mediaKey.substring(separator + 1))
}

/** Gelen ISO damga, eldeki damgadan kesin olarak eskiyse true. */
private fun isOlderIso(candidate: String, reference: String): Boolean {
    val candidateMs = IsoTime.parseIso(candidate) ?: return false
    val referenceMs = IsoTime.parseIso(reference) ?: return false
    return candidateMs < referenceMs
}
