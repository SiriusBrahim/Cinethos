package app.cinethos.mobile.data.migration

import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import java.io.File
import java.io.FileOutputStream

/**
 * A1 — eski WebView verisinin güvenli göçü.
 *
 * Kurallar:
 *  - yalnızca native veritabanı boşken çalışır (mevcut kayıtların üzerine yazmaz),
 *  - her zaman MERGE kullanır; REPLACE_ALL kullanıcı verisini silebilir,
 *  - ham localStorage dökümü içe aktarmadan önce atomik olarak diske yazılır,
 *  - dosya yazımı başarılı doğrulanmadan Room import başlamaz,
 *  - sonuç `document_metadata` içine yazılır; başarılı göç ikinci kez çalışmaz,
 *  - başarısız göç kalıcı atlanma değildir; sonraki açılışta yeniden denenir,
 *  - eski WebView deposu silinmez.
 */
class LegacyMigrationCoordinator(
    private val dao: CinethosDao,
    private val backupRepository: CinethosBackupRepository,
    private val filesDir: File,
    private val readLocalStorage: suspend () -> LegacyWebStorageReadResult
) {
    enum class Outcome {
        IMPORTED,
        SKIPPED_DONE,
        SKIPPED_NO_LEGACY_DATA,
        SKIPPED_EXISTING_DATA,
        FAILED_RETRYABLE
    }

    data class Result(val outcome: Outcome, val detail: String = "")

    suspend fun run(force: Boolean = false): Result {
        val state = dao.getMetadata(STATE_KEY)?.trim()
        if (!force) {
            when (state) {
                STATE_DONE -> return Result(Outcome.SKIPPED_DONE)
                STATE_SKIPPED_NO_LEGACY_DATA ->
                    return Result(Outcome.SKIPPED_NO_LEGACY_DATA, "daha önce boş bulundu")
                // IN_PROGRESS, FAILED_RETRYABLE, NOT_STARTED: yeniden dene.
            }
        }

        if (hasNativeData()) {
            return Result(Outcome.SKIPPED_EXISTING_DATA, "mevcut native veri var")
        }

        mark(STATE_IN_PROGRESS, "başladı")

        val readResult = try {
            readLocalStorage()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            mark(STATE_FAILED_RETRYABLE, "iptal edildi")
            throw ce
        } catch (error: Exception) {
            mark(STATE_FAILED_RETRYABLE, error.message ?: "okuma hatası")
            return Result(Outcome.FAILED_RETRYABLE, error.message ?: "eski depo okunamadı")
        }

        when (readResult) {
            is LegacyWebStorageReadResult.SuccessEmpty -> {
                mark(STATE_SKIPPED_NO_LEGACY_DATA, "eski veri bulunamadı")
                return Result(Outcome.SKIPPED_NO_LEGACY_DATA)
            }
            is LegacyWebStorageReadResult.ReadFailed -> {
                val detail = readResult.cause?.message ?: "okuma hatası"
                mark(STATE_FAILED_RETRYABLE, detail)
                return Result(Outcome.FAILED_RETRYABLE, detail)
            }
            LegacyWebStorageReadResult.Timeout -> {
                mark(STATE_FAILED_RETRYABLE, "zaman aşımı")
                return Result(Outcome.FAILED_RETRYABLE, "zaman aşımı")
            }
            LegacyWebStorageReadResult.Cancelled -> {
                mark(STATE_FAILED_RETRYABLE, "iptal edildi")
                return Result(Outcome.FAILED_RETRYABLE, "iptal edildi")
            }
            is LegacyWebStorageReadResult.SuccessWithData -> Unit
        }

        val storage = readResult.data
        val json = LegacyWebStorageSnapshot.toBackupJson(storage)
            ?: run {
                mark(STATE_SKIPPED_NO_LEGACY_DATA, "eski veri bulunamadı")
                return Result(Outcome.SKIPPED_NO_LEGACY_DATA)
            }

        val recoveryFile = File(filesDir, "$RECOVERY_DIR/$RECOVERY_FILE")
        val writeOk = runCatching { atomicWrite(recoveryFile, LegacyWebStorageSnapshot.dump(storage)) }
            .getOrNull() ?: false
        if (!writeOk) {
            mark(STATE_FAILED_RETRYABLE, "kurtarma dosyası yazılamadı")
            return Result(Outcome.FAILED_RETRYABLE, "kurtarma dosyası yazılamadı")
        }

        return runCatching {
            val imported = backupRepository.importJson(json, CinethosBackupRepository.ImportMode.MERGE)
            mark(STATE_DONE, "items=${imported.itemCount}")
            Result(Outcome.IMPORTED, "items=${imported.itemCount}")
        }.getOrElse { error ->
            mark(STATE_FAILED_RETRYABLE, error.message ?: "içe aktarma başarısız")
            Result(Outcome.FAILED_RETRYABLE, error.message ?: "içe aktarma başarısız")
        }
    }

    private suspend fun hasNativeData(): Boolean {
        val profiles = dao.getAllProfiles()
        if (profiles.any { dao.getSavedItemsForProfile(it.profileId).isNotEmpty() }) return true
        return profiles.any { dao.getTombstones(it.profileId).isNotEmpty() }
    }

    private suspend fun mark(value: String, detail: String) {
        dao.putMetadata(listOf(DocumentMetadataEntity(STATE_KEY, value)))
        dao.putMetadata(listOf(DocumentMetadataEntity(DETAIL_KEY, detail)))
    }

    private fun atomicWrite(target: File, content: String): Boolean {
        val parent = target.parentFile ?: return false
        parent.mkdirs()
        val tmp = File(parent, target.name + ".tmp")
        return try {
            FileOutputStream(tmp).use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
                stream.fd.sync()
            }
            if (target.exists() && !target.delete()) return false
            val moved = tmp.renameTo(target)
            if (!moved) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target.isFile && target.length() > 0L
        } catch (error: Exception) {
            runCatching { tmp.delete() }
            false
        }
    }

    private companion object {
        const val STATE_KEY = "legacyWebMigration.v1"
        const val DETAIL_KEY = "legacyWebMigration.detail"
        const val STATE_DONE = "done"
        const val STATE_SKIPPED_NO_LEGACY_DATA = "skipped_no_legacy_data"
        const val STATE_IN_PROGRESS = "in_progress"
        const val STATE_FAILED_RETRYABLE = "failed_retryable"
        const val RECOVERY_DIR = "legacy"
        const val RECOVERY_FILE = "legacy-web-storage.json"
    }
}