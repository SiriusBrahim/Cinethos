package app.cinethos.mobile.data.backup

import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupCodec
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BackupFailureCode {
    EMPTY_FILE,
    TOO_LARGE,
    INVALID_DOCUMENT,
    CONFIRMATION_REQUIRED,
    READ_FAILED,
    WRITE_FAILED,
    ROLLED_BACK,
    ROLLBACK_FAILED
}

class BackupFailure(
    val code: BackupFailureCode,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * N-04 — Storage Access Framework bridge on top of the canonical backup codec.
 *
 * The codec/repository already guarantee strict parsing and an atomic apply;
 * this service adds what a phone needs: file IO through SAF, a preview with
 * per-record impact, an explicit destructive confirmation, and a verified
 * restore when an import fails midway.
 */
class JsonBackupService(
    private val database: CinethosDatabase,
    private val dao: CinethosDao,
    private val files: BackupFileGateway,
    private val repository: CinethosBackupRepository = CinethosBackupRepository(database)
) {
    data class ExportSummary(val profileCount: Int, val itemCount: Int, val fileName: String)

    data class FilePreview(
        val fileName: String,
        val version: Int,
        val activeProfileId: String,
        val exportedAt: String,
        val profileCount: Int,
        val itemCount: Int,
        val favoriteActorCount: Int,
        val tombstoneCount: Int,
        val currentProfileCount: Int,
        val currentItemCount: Int,
        val added: Int,
        val updated: Int,
        val unchanged: Int,
        val removed: Int,
        val mode: CinethosBackupRepository.ImportMode
    )

    data class ImportSummary(
        val mode: CinethosBackupRepository.ImportMode,
        val profileCount: Int,
        val itemCount: Int,
        val favoriteActorCount: Int,
        val tombstoneCount: Int,
        val activeProfileId: String
    )

    suspend fun exportTo(uri: String): Result<ExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = snapshot()
            if (snapshot.profiles.isEmpty()) {
                throw BackupFailure(BackupFailureCode.INVALID_DOCUMENT, "Dışa aktarılacak profil yok.")
            }
            val activeProfileId = snapshot.activeProfileId
            val document = CinethosBackupCodec.encode(
                profiles = snapshot.bundles(),
                activeProfileId = activeProfileId,
                cinemaKunye = snapshot.cinemaKunye,
                metadata = snapshot.metadata,
                nowIso = nowIso()
            )
            val bytes = document.toByteArray(Charsets.UTF_8)
            if (bytes.size > CinethosBackupCodec.MAX_BYTES) {
                throw BackupFailure(
                    BackupFailureCode.TOO_LARGE,
                    "Yedek ${CinethosBackupCodec.MAX_BYTES / (1024 * 1024)} MB sınırını aşıyor."
                )
            }
            files.writeBytes(uri, bytes)
            ExportSummary(
                profileCount = snapshot.profiles.size,
                itemCount = snapshot.items.size,
                fileName = uri.substringAfterLast('/').ifBlank { "cinethos-backup.json" }
            )
        }.recoverCatching { error ->
            throw asBackupFailure(error, BackupFailureCode.WRITE_FAILED, "Yedek dosyası yazılamadı.")
        }
    }

    suspend fun inspect(
        uri: String,
        fileName: String,
        mode: CinethosBackupRepository.ImportMode
    ): Result<FilePreview> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decode(readText(uri))
            val currentItems = dao.getAllSavedItems()
            val incomingItems = decoded.profiles.flatMap { it.items }
            val currentByKey = currentItems.associateBy { key(it.profileId, it.mediaType, it.mediaId) }
            val incomingKeys = incomingItems.map { key(it.profileId, it.mediaType, it.mediaId) }.toSet()

            var added = 0
            var updated = 0
            var unchanged = 0
            for (item in incomingItems) {
                val existing = currentByKey[key(item.profileId, item.mediaType, item.mediaId)]
                when {
                    existing == null -> added += 1
                    existing.payloadJson == item.payloadJson -> unchanged += 1
                    else -> updated += 1
                }
            }
            val removed = if (mode == CinethosBackupRepository.ImportMode.REPLACE_ALL) {
                currentByKey.keys.count { it !in incomingKeys }
            } else {
                0
            }

            FilePreview(
                fileName = fileName,
                version = decoded.backupVersion,
                activeProfileId = decoded.activeProfileId,
                exportedAt = decoded.exportedAt,
                profileCount = decoded.profiles.size,
                itemCount = incomingItems.size,
                favoriteActorCount = decoded.profiles.sumOf { it.favoriteActors.size },
                tombstoneCount = decoded.profiles.sumOf { it.tombstones.size },
                currentProfileCount = dao.getAllProfiles().size,
                currentItemCount = currentItems.size,
                added = added,
                updated = updated,
                unchanged = unchanged,
                removed = removed,
                mode = mode
            )
        }.recoverCatching { error ->
            throw asBackupFailure(error, BackupFailureCode.INVALID_DOCUMENT, "Yedek dosyası okunamadı.")
        }
    }

    /**
     * Applies the document. [confirmed] must only be true after the user saw the
     * preview and, for REPLACE_ALL, the destructive confirmation dialog.
     */
    suspend fun import(
        uri: String,
        mode: CinethosBackupRepository.ImportMode,
        confirmed: Boolean
    ): Result<ImportSummary> = withContext(Dispatchers.IO) {
        if (!confirmed) {
            return@withContext Result.failure(
                BackupFailure(
                    BackupFailureCode.CONFIRMATION_REQUIRED,
                    "İçe aktarma için önizleme onayı gerekli."
                )
            )
        }
        runCatching {
            // Re-read at apply time: the file could have changed after the preview.
            val text = readText(uri)
            val decoded = decode(text)
            val before = snapshot()

            try {
                repository.importJson(text, mode)
            } catch (cancellation: CancellationException) {
                // Room already rolled the transaction back; never report a fake failure.
                throw cancellation
            } catch (error: Exception) {
                val restored = restore(before)
                throw BackupFailure(
                    if (restored) BackupFailureCode.ROLLED_BACK else BackupFailureCode.ROLLBACK_FAILED,
                    if (restored) {
                        "İçe aktarma tamamlanamadı; cihazdaki veriler değiştirilmedi."
                    } else {
                        "İçe aktarma başarısız oldu ve geri alma doğrulanamadı. Yedeği yeniden deneyin."
                    },
                    error
                )
            }

            val profiles = decoded.profiles.map { it.profile }
            val items = decoded.profiles.flatMap { it.items }
            val verified = dao.getAllProfiles().size >= profiles.size &&
                dao.countAllSavedItems() >= items.size
            if (!verified) {
                val restored = restore(before)
                throw BackupFailure(
                    if (restored) BackupFailureCode.ROLLED_BACK else BackupFailureCode.ROLLBACK_FAILED,
                    if (restored) {
                        "İçe aktarma sonrası doğrulama başarısız oldu; önceki veriler geri yüklendi."
                    } else {
                        "İçe aktarma sonrası doğrulama başarısız oldu ve geri alma doğrulanamadı."
                    }
                )
            }

            ImportSummary(
                mode = mode,
                profileCount = profiles.size,
                itemCount = items.size,
                favoriteActorCount = decoded.profiles.sumOf { it.favoriteActors.size },
                tombstoneCount = decoded.profiles.sumOf { it.tombstones.size },
                activeProfileId = decoded.activeProfileId
            )
        }.recoverCatching { error ->
            throw asBackupFailure(error, BackupFailureCode.INVALID_DOCUMENT, "İçe aktarma tamamlanamadı.")
        }
    }

    fun suggestedFileName(profileId: String? = null): String {
        val safeProfile = profileId?.filter { it.isLetterOrDigit() || it == '_' || it == '-' }?.take(32)
        val parts = buildList {
            add("cinethos")
            add("backup")
            if (!safeProfile.isNullOrEmpty()) add(safeProfile)
            add(SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date()))
        }
        return parts.joinToString("-") + ".json"
    }

    // ------------------------------------------------------------------ helpers

    private suspend fun readText(uri: String): String {
        val bytes = files.readBytes(uri, CinethosBackupCodec.MAX_BYTES.toLong())
        if (bytes.isEmpty()) {
            throw BackupFailure(BackupFailureCode.EMPTY_FILE, "Seçilen dosya boş.")
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun decode(text: String): CinethosBackupCodec.DecodedBackup = try {
        CinethosBackupCodec.decode(text)
    } catch (error: Exception) {
        throw BackupFailure(
            BackupFailureCode.INVALID_DOCUMENT,
            (error as? IllegalArgumentException)?.message ?: "Bu dosya geçerli bir Cinethos yedeği değil.",
            error
        )
    }

    private data class Snapshot(
        val profiles: List<ProfileEntity>,
        val items: List<SavedItemEntity>,
        val favoriteActors: List<FavoriteActorEntity>,
        val tombstones: List<TombstoneEntity>,
        val cinemaKunye: List<CinemaKunyeEntity>,
        val metadata: List<DocumentMetadataEntity>,
        val activeProfileId: String
    ) {
        fun bundles(): List<CinethosBackupCodec.ProfileBundle> = profiles.map { profile ->
            CinethosBackupCodec.ProfileBundle(
                profile = profile,
                items = items.filter { it.profileId == profile.profileId },
                favoriteActors = favoriteActors.filter { it.profileId == profile.profileId },
                tombstones = tombstones.filter { it.profileId == profile.profileId }
            )
        }
    }

    private suspend fun snapshot(): Snapshot = database.withTransaction {
        val profiles = dao.getAllProfiles()
        Snapshot(
            profiles = profiles,
            items = dao.getAllSavedItems(),
            favoriteActors = profiles.flatMap { dao.getFavoriteActorsForProfile(it.profileId) },
            tombstones = profiles.flatMap { dao.getTombstones(it.profileId) },
            cinemaKunye = dao.getAllCinemaKunye(),
            metadata = dao.getAllMetadata(),
            activeProfileId = dao.getAllMetadata().firstOrNull { it.key == "activeProfileId" }?.value
                ?.takeIf { id -> profiles.any { it.profileId == id } }
                ?: profiles.firstOrNull()?.profileId.orEmpty()
        )
    }

    private suspend fun restore(snapshot: Snapshot): Boolean = try {
        dao.applyBackupAtomically(
            profiles = snapshot.profiles,
            items = snapshot.items,
            actors = snapshot.favoriteActors,
            tombstones = snapshot.tombstones,
            cinemaKunye = snapshot.cinemaKunye,
            metadata = snapshot.metadata,
            replaceAll = true
        )
        dao.getAllProfiles().size == snapshot.profiles.size &&
            dao.countAllSavedItems() == snapshot.items.size
    } catch (_: Exception) {
        false
    }

    private fun key(profileId: String, mediaType: String, mediaId: String) =
        "$profileId|$mediaType|$mediaId"

    private fun asBackupFailure(error: Throwable, fallback: BackupFailureCode, message: String): BackupFailure {
        // runCatching also catches CancellationException; swallow it would keep a
        // cancelled import alive and surface a misleading error to the user.
        if (error is CancellationException) throw error
        if (error is BackupFailure) return error
        return when (error) {
            is JSONException -> BackupFailure(BackupFailureCode.INVALID_DOCUMENT, message, error)
            else -> BackupFailure(fallback, error.message?.takeIf { it.isNotBlank() } ?: message, error)
        }
    }

    private fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
}
