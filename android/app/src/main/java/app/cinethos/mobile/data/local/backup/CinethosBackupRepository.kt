package app.cinethos.mobile.data.local.backup

import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.dao.CinethosDao
import androidx.room.withTransaction
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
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

        if (mode == ImportMode.REPLACE_ALL) {
            // Replace only the profile represented by the backup. This also
            // preserves any legacy extra local profiles instead of deleting data.
            dao.applyLegacyBackupAtomically(
                profiles = profiles,
                items = items,
                actors = actors,
                tombstones = tombstones,
                cinemaKunye = decoded.cinemaKunye,
                metadata = metadata
            )
        } else {
            dao.applyBackupAtomically(
                profiles = profiles,
                items = items,
                actors = actors,
                tombstones = tombstones,
                cinemaKunye = decoded.cinemaKunye,
                metadata = metadata,
                replaceAll = false
            )
        }

        return resultOf(decoded, profiles, items, actors, tombstones)
    }

    /**
     * Internal lossless import for legacy WebView snapshots. Old snapshots
     * may hold several profiles; every profile and row is preserved.
     */
    internal suspend fun importLegacyMigrationJson(json: String): ImportResult {
        val decoded = CinethosBackupCodec.decodeLegacyMigration(json)
        val profiles = decoded.profiles.map { it.profile }
        val items = decoded.profiles.flatMap { it.items }
        val actors = decoded.profiles.flatMap { it.favoriteActors }
        val tombstones = decoded.profiles.flatMap { it.tombstones }
        dao.applyLegacyMigrationAtomically(
            profiles = profiles,
            items = items,
            actors = actors,
            tombstones = tombstones,
            cinemaKunye = decoded.cinemaKunye,
            metadata = decoded.metadata
        )
        return resultOf(decoded, profiles, items, actors, tombstones)
    }

    private fun resultOf(
        decoded: CinethosBackupCodec.DecodedBackup,
        profiles: List<app.cinethos.mobile.data.local.entity.ProfileEntity>,
        items: List<app.cinethos.mobile.data.local.entity.SavedItemEntity>,
        actors: List<app.cinethos.mobile.data.local.entity.FavoriteActorEntity>,
        tombstones: List<app.cinethos.mobile.data.local.entity.TombstoneEntity>
    ): ImportResult = ImportResult(
        backupVersion = decoded.backupVersion,
        profileCount = profiles.size,
        itemCount = items.size,
        favoriteActorCount = actors.size,
        tombstoneCount = tombstones.size,
        cinemaKunyeCount = decoded.cinemaKunye.size,
        activeProfileId = decoded.activeProfileId
    )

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
