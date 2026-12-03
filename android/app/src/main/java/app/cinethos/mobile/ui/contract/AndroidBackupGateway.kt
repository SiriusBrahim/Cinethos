package app.cinethos.mobile.ui.contract

import android.content.Context
import app.cinethos.mobile.data.backup.AndroidBackupFileGateway
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository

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
    database: CinethosDatabase
) : BackupGateway {
    private val dao = database.cinethosDao()
    private val service = JsonBackupService(
        database = database,
        dao = dao,
        files = AndroidBackupFileGateway(context)
    )

    override val isAvailable: Boolean = true

    override suspend fun inspect(uri: String): BackupPreview {
        val preview = service.inspect(uri, fileName(uri), CinethosBackupRepository.ImportMode.MERGE)
            .getOrElse { throw IllegalArgumentException(it.message ?: "Yedek dosyası doğrulanamadı.", it) }
        return BackupPreview(
            schemaVersion = preview.version,
            profileCount = preview.profileCount,
            itemCount = preview.itemCount,
            favoriteActorCount = preview.favoriteActorCount,
            tombstoneCount = preview.tombstoneCount,
            activeProfileName = dao.getProfile(preview.activeProfileId)?.name,
            exportedAt = preview.exportedAt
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
        val summary = service.import(uri, importMode, confirmed = true)
            .getOrElse { throw IllegalStateException(it.message ?: "Yedek geri yüklenemedi.", it) }
        return BackupOutcome(
            message = if (mode == BackupRestoreMode.REPLACE_ALL) {
                "Yedek geri yüklendi; mevcut profil verisi değiştirildi."
            } else {
                "Yedek birleştirildi; mevcut kayıtlar korundu."
            },
            profileCount = summary.profileCount,
            itemCount = summary.itemCount
        )
    }

    private fun fileName(uri: String): String =
        uri.substringAfterLast('/').ifBlank { "cinethos-backup.json" }
}

class UnavailableBackupGateway(
    private val reason: String = "Yedekleme altyapısı bu sürümde etkin değil."
) : BackupGateway {
    override val isAvailable: Boolean = false

    override suspend fun inspect(uri: String): BackupPreview = throw BackupUnavailableException(reason)

    override suspend fun export(uri: String): BackupOutcome = throw BackupUnavailableException(reason)

    override suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome =
        throw BackupUnavailableException(reason)
}
