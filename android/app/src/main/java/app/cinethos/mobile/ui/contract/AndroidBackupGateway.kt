package app.cinethos.mobile.ui.contract

import android.content.Context
import android.net.Uri
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SAF-facing adapter around the existing, tested backup codec/repository.
 *
 * The UI supplies a document URI from the system picker. This adapter only
 * reads/writes the selected document and delegates parse/validate/transaction
 * work to Agent A's backup layer, so malformed or partial files cannot mutate
 * local data.
 */
class AndroidBackupGateway(
    private val context: Context,
    private val repository: CinethosBackupRepository
) : BackupGateway {
    override val isAvailable: Boolean = true

    override suspend fun inspect(uri: String): BackupPreview = withContext(Dispatchers.IO) {
        val text = readDocument(uri)
        val decoded = try {
            CinethosBackupCodec.decode(text)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException(error.message ?: "Yedek dosyası doğrulanamadı.", error)
        }
        BackupPreview(
            schemaVersion = decoded.backupVersion,
            profileCount = decoded.profiles.size,
            itemCount = decoded.profiles.sumOf { it.items.size },
            favoriteActorCount = decoded.profiles.sumOf { it.favoriteActors.size },
            tombstoneCount = decoded.profiles.sumOf { it.tombstones.size },
            activeProfileName = decoded.profiles
                .firstOrNull { it.profile.profileId == decoded.activeProfileId }
                ?.profile?.name,
            exportedAt = decoded.exportedAt
        )
    }

    override suspend fun export(uri: String): BackupOutcome = withContext(Dispatchers.IO) {
        val json = repository.exportJson()
        context.contentResolver.openOutputStream(Uri.parse(uri), "wt")?.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Seçilen dosya yazılamadı.")
        val decoded = CinethosBackupCodec.decode(json)
        BackupOutcome(
            message = "Yedek oluşturuldu.",
            profileCount = decoded.profiles.size,
            itemCount = decoded.profiles.sumOf { it.items.size }
        )
    }

    override suspend fun restore(uri: String, mode: BackupRestoreMode): BackupOutcome =
        withContext(Dispatchers.IO) {
            val text = readDocument(uri)
            val result = repository.importJson(
                text,
                if (mode == BackupRestoreMode.REPLACE_ALL) {
                    CinethosBackupRepository.ImportMode.REPLACE_ALL
                } else {
                    CinethosBackupRepository.ImportMode.MERGE
                }
            )
            BackupOutcome(
                message = if (mode == BackupRestoreMode.REPLACE_ALL) {
                    "Yedek geri yüklendi; mevcut profil verisi değiştirildi."
                } else {
                    "Yedek birleştirildi; mevcut kayıtlar korundu."
                },
                profileCount = result.profileCount,
                itemCount = result.itemCount
            )
        }

    private fun readDocument(uri: String): String {
        val parsed = Uri.parse(uri)
        val bytes = context.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
            ?: throw IllegalStateException("Seçilen dosya okunamadı.")
        if (bytes.size > CinethosBackupCodec.MAX_BYTES) {
            throw IllegalArgumentException("Yedek dosyası 25 MiB sınırını aşıyor.")
        }
        return bytes.toString(Charsets.UTF_8)
    }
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
