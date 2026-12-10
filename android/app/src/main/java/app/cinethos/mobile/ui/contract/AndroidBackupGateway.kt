package app.cinethos.mobile.ui.contract

import android.content.Context
import android.content.SharedPreferences
import app.cinethos.mobile.data.backup.AndroidBackupFileGateway
import app.cinethos.mobile.data.backup.BackupFileGateway
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.repository.CinethosLocalRepository

/**
 * SAF-facing adapter around the N-04 backup service.
 *
 * The UI owns the file pickers, preview, destructive confirmation and progress
 * presentation. This adapter delegates parsing, the consistent Room snapshot,
 * the transactional apply and the rollback to [JsonBackupService], so malformed
 * or partially written files cannot mutate local data.
 */
class AndroidBackupGateway(
    context: Context,
    database: CinethosDatabase,
    files: BackupFileGateway = AndroidBackupFileGateway(context),
    preferences: SharedPreferences = context.applicationContext.getSharedPreferences(
        CinethosLocalRepository.PREFERENCES_NAME,
        Context.MODE_PRIVATE
    ),
    localRepository: CinethosLocalRepository? = null
) : BackupGateway {
    private val dao = database.cinethosDao()
    private val service = JsonBackupService(
        database = database,
        dao = dao,
        files = files
    )

    /**
     * Room metadata and SharedPreferences must never disagree about the active
     * profile: the next cold start reads the preference while the screens read
     * Room, so a stale id shows an empty app and can point at a deleted profile.
     */
    private val local = localRepository ?: CinethosLocalRepository(dao, preferences)

    override val isAvailable: Boolean = true

    override suspend fun inspect(uri: String, mode: BackupRestoreMode): BackupPreview {
        val importMode = if (mode == BackupRestoreMode.REPLACE_ALL) {
            CinethosBackupRepository.ImportMode.REPLACE_ALL
        } else {
            CinethosBackupRepository.ImportMode.MERGE
        }
        val preview = service.inspect(uri, fileName(uri), importMode)
            .getOrElse { throw IllegalArgumentException(it.message ?: "Yedek dosyası doğrulanamadı.", it) }
        return BackupPreview(
            schemaVersion = preview.version,
            profileCount = preview.profileCount,
            itemCount = preview.itemCount,
            favoriteActorCount = preview.favoriteActorCount,
            tombstoneCount = preview.tombstoneCount,
            activeProfileName = dao.getProfile(preview.activeProfileId)?.name,
            exportedAt = preview.exportedAt,
            conflicts = preview.conflicts.map { conflict ->
                BackupConflictInfo(
                    profileName = dao.getProfile(conflict.profileId)?.name,
                    mediaKey = conflict.mediaKey,
                    localUpdatedAt = conflict.localUpdatedAt,
                    tombstoneDeletedAt = conflict.tombstoneDeletedAt
                )
            }
        )
    }

    override suspend fun export(uri: String): BackupOutcome {
        val summary = service.exportTo(uri)
            .getOrElse { throw IllegalStateException(it.message ?: "Yedek oluşturulamadı.", it) }
        return BackupOutcome(
            message = "Yedek oluşturuldu.",
            profileCount = summary.profileCount,
            itemCount = summary.itemCount
        )
    }

    override suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome {
        val importMode = if (mode == BackupRestoreMode.REPLACE_ALL) {
            CinethosBackupRepository.ImportMode.REPLACE_ALL
        } else {
            CinethosBackupRepository.ImportMode.MERGE
        }
        // The screen only calls restore after the preview and, for REPLACE_ALL,
        // the destructive confirmation dialog.
        val activeBeforeImport = dao.getMetadata("activeProfileId")
        val summary = service.import(uri, importMode, confirmed = true)
            .getOrElse { throw IllegalStateException(it.message ?: "Yedek geri yüklenemedi.", it) }
        synchroniseActiveProfile(importMode, summary.activeProfileId, activeBeforeImport)
        val conflictNote = if (summary.conflicts.isNotEmpty()) {
            " ${summary.conflicts.size} canlı kayıt/silme işareti çakışması: yerel kayıtlar korundu, silme işaretleri uygulanmadı."
        } else ""
        return BackupOutcome(
            message = if (mode == BackupRestoreMode.REPLACE_ALL) {
                "Yedek geri yüklendi; mevcut profil verisi değiştirildi."
            } else {
                "Yedek birleştirildi; mevcut kayıtlar korundu."
            } + conflictNote,
            profileCount = summary.profileCount,
            itemCount = summary.itemCount,
            conflictCount = summary.conflicts.size
        )
    }

    /**
     * REPLACE_ALL adopts the document's active profile (the previous one no
     * longer exists); MERGE keeps the profile the user is currently using. Both
     * the Room metadata row and the SharedPreferences entry are written so a
     * restart cannot land on a profile that is not in the database.
     */
    private suspend fun synchroniseActiveProfile(
        mode: CinethosBackupRepository.ImportMode,
        importedActiveProfileId: String,
        activeBeforeImport: String?
    ) {
        val target = if (
            mode == CinethosBackupRepository.ImportMode.MERGE &&
            activeBeforeImport != null &&
            dao.getProfile(activeBeforeImport) != null
        ) activeBeforeImport else importedActiveProfileId
        if (dao.getProfile(target) != null) {
            local.selectProfile(target)
        }
    }

    private fun fileName(uri: String): String =
        uri.substringAfterLast('/').ifBlank { "cinethos-backup.json" }
}

class UnavailableBackupGateway(
    private val reason: String = "Yedekleme altyapısı bu sürümde etkin değil."
) : BackupGateway {
    override val isAvailable: Boolean = false

    override suspend fun inspect(uri: String, mode: BackupRestoreMode): BackupPreview =
        throw BackupUnavailableException(reason)

    override suspend fun export(uri: String): BackupOutcome = throw BackupUnavailableException(reason)

    override suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome =
        throw BackupUnavailableException(reason)
}
