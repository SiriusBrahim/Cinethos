package app.cinethos.mobile.data.local.backup

import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import androidx.room.withTransaction
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.Stage3RecordEntity
import app.cinethos.mobile.bridge.Stage3ProfileRecords
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Persistence boundary for importing and exporting complete Cinethos backups.
 * Parsing/validation completes before the DAO transaction is allowed to mutate
 * the database.
 */
class CinethosBackupRepository(
    private val database: CinethosDatabase
) {
    private val dao: CinethosDao = database.cinethosDao()
    enum class ImportMode {
        /** Replace every backup-owned table in one Room transaction. */
        REPLACE_ALL,
        /** Upsert incoming primary keys and retain rows not present in the file. */
        MERGE
    }

    data class ImportResult(
        val backupVersion: Int,
        val profileCount: Int,
        val itemCount: Int,
        val favoriteActorCount: Int,
        val tombstoneCount: Int,
        val cinemaKunyeCount: Int,
        val activeProfileId: String
    )

    suspend fun importJson(json: String, mode: ImportMode): ImportResult {
        // Strict parse and all input validation happen before any DB write.
        val decoded = CinethosBackupCodec.decode(json)
        val profiles = decoded.profiles.map { it.profile }
        val items = decoded.profiles.flatMap { it.items }
        val actors = decoded.profiles.flatMap { it.favoriteActors }
        val tombstones = decoded.profiles.flatMap { it.tombstones }
        val metadata = decoded.metadata
        val stage3Records = buildStage3Records(decoded)

        if (mode == ImportMode.REPLACE_ALL && !decoded.fullDocument) {
            // HTML eski tek profilli yedekte yalnız temsil edilen profili
            // değiştirir; diğer profiller ve verileri korunur.
            dao.applyLegacyBackupAtomically(
                profiles = profiles,
                items = items,
                actors = actors,
                tombstones = tombstones,
                cinemaKunye = decoded.cinemaKunye,
                metadata = metadata,
                stage3Records = stage3Records
            )
        } else {
            dao.applyBackupAtomically(
                profiles = profiles,
                items = items,
                actors = actors,
                tombstones = tombstones,
                cinemaKunye = decoded.cinemaKunye,
                metadata = metadata,
                replaceAll = mode == ImportMode.REPLACE_ALL,
                stage3Records = stage3Records
            )
        }

        return ImportResult(
            backupVersion = decoded.backupVersion,
            profileCount = profiles.size,
            itemCount = items.size,
            favoriteActorCount = actors.size,
            tombstoneCount = tombstones.size,
            cinemaKunyeCount = decoded.cinemaKunye.size,
            activeProfileId = decoded.activeProfileId
        )
    }

    private fun buildStage3Records(decoded: CinethosBackupCodec.DecodedBackup): List<Stage3RecordEntity> {
        val now = System.currentTimeMillis()
        val profiles = decoded.profiles.map { it.profile }
        val records = mutableListOf(
            Stage3RecordEntity("profiles", "global", "profiles", Stage3ProfileRecords.encodeProfiles(profiles), now),
            Stage3RecordEntity("activeProfile", "global", "activeProfile", JSONObject.quote(decoded.activeProfileId), now)
        )
        decoded.profiles.forEach { bundle ->
            val profileId = bundle.profile.profileId
            val items = JSONArray()
            bundle.items.forEach { item ->
                val payload = JSONObject(item.payloadJson)
                    .put("id", item.mediaId.toLongOrNull() ?: item.mediaId)
                    .put("media_type", item.mediaType)
                    .put("title", item.title)
                    .put("status", item.status)
                if (item.personalRating != null || !payload.has("personal_rating")) payload.put("personal_rating", item.personalRating ?: JSONObject.NULL)
                if (!item.updatedAt.isNullOrBlank()) payload.put("updatedAt", item.updatedAt)
                items.put(payload)
            }
            val actors = JSONArray()
            bundle.favoriteActors.forEach { actor ->
                actors.put(JSONObject(actor.payloadJson).put("id", actor.actorId).put("name", actor.name))
            }
            val tombstones = JSONObject()
            bundle.tombstones.forEach { tombstone -> tombstones.put(tombstone.mediaKey, tombstone.deletedAt) }
            records += Stage3RecordEntity("preferences", profileId, "preferences", bundle.profile.preferencesJson, now)
            records += Stage3RecordEntity("savedItems", profileId, "savedItems", items.toString(), now)
            records += Stage3RecordEntity("favoriteActors", profileId, "favoriteActors", actors.toString(), now)
            records += Stage3RecordEntity("tombstones", profileId, "tombstones", tombstones.toString(), now)
        }
        return records
    }

    suspend fun exportJson(nowIso: String = currentIsoUtc()): String =
        database.withTransaction {
            val profiles = dao.getAllProfiles().map { profile ->
                CinethosBackupCodec.ProfileBundle(
                    profile = profile,
                    items = dao.getSavedItemsForProfile(profile.profileId),
                    favoriteActors = dao.getFavoriteActorsForProfile(profile.profileId),
                    tombstones = dao.getTombstones(profile.profileId)
                )
            }
            val metadata = dao.getAllMetadata()
            val activeProfileId = metadata.firstOrNull { it.key == "activeProfileId" }?.value
                ?.takeIf { id -> profiles.any { it.profile.profileId == id } }
                ?: profiles.firstOrNull()?.profile?.profileId
                ?: throw IllegalStateException("Dışa aktarılacak profil bulunamadı.")

            CinethosBackupCodec.encode(
                profiles = profiles,
                activeProfileId = activeProfileId,
                cinemaKunye = dao.getAllCinemaKunye(),
                metadata = metadata,
                nowIso = nowIso
            )
        }
}

private fun currentIsoUtc(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    .apply { timeZone = TimeZone.getTimeZone("UTC") }
    .format(Date())
