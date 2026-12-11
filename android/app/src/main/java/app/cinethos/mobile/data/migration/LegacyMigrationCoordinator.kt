package app.cinethos.mobile.data.migration

import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import java.io.File

/**
 * A1 — eski WebView verisinin güvenli göçü.
 *
 * Kurallar:
 *  - yalnızca native veritabanı boşken çalışır (mevcut kayıtların üzerine yazmaz),
 *  - her zaman MERGE kullanır; REPLACE_ALL kullanıcı verisini silebilir,
 *  - ham localStorage dökümü içe aktarmadan önce diske yazılır (kurtarma),
 *  - sonuç `document_metadata` içine yazılır; başarılı göç ikinci kez çalışmaz,
 *  - başarısız göç kaydedilmez; sonraki açılışta yeniden denenir.
 */
class LegacyMigrationCoordinator(
    private val dao: CinethosDao,
    private val backupRepository: CinethosBackupRepository,
    private val filesDir: File,
    private val readLocalStorage: suspend () -> Map<String, String>
) {
    enum class Outcome {
        IMPORTED,
        SKIPPED_DONE,
        SKIPPED_EXISTING_DATA,
        NOTHING_TO_IMPORT,
        FAILED
    }

    data class Result(val outcome: Outcome, val detail: String = "")

    suspend fun run(force: Boolean = false): Result {
        val state = dao.getMetadata(STATE_KEY)?.trim()
        if (!force && state == STATE_DONE) return Result(Outcome.SKIPPED_DONE)
        if (!force && state == STATE_SKIPPED) return Result(Outcome.SKIPPED_DONE, "daha önce atlandı")

        if (hasNativeData()) {
            mark(STATE_SKIPPED, "mevcut native veri var")
            return Result(Outcome.SKIPPED_EXISTING_DATA)
        }

        val storage = runCatching { readLocalStorage() }.getOrElse { error ->
            return Result(Outcome.FAILED, error.message ?: "eski depo okunamadı")
        }
        val json = LegacyWebStorageSnapshot.toBackupJson(storage)
            ?: run {
                mark(STATE_SKIPPED, "eski veri bulunamadı")
                return Result(Outcome.NOTHING_TO_IMPORT)
            }

        runCatching {
            val dir = File(filesDir, RECOVERY_DIR)
            dir.mkdirs()
            File(dir, RECOVERY_FILE).writeText(LegacyWebStorageSnapshot.dump(storage))
        }

        return runCatching {
            val imported = backupRepository.importJson(json, CinethosBackupRepository.ImportMode.MERGE)
            mark(STATE_DONE, "items=${imported.itemCount}")
            Result(Outcome.IMPORTED, "items=${imported.itemCount}")
        }.getOrElse { error ->
            Result(Outcome.FAILED, error.message ?: "içe aktarma başarısız")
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

    private companion object {
        const val STATE_KEY = "legacyWebMigration.v1"
        const val DETAIL_KEY = "legacyWebMigration.detail"
        const val STATE_DONE = "done"
        const val STATE_SKIPPED = "skipped"
        const val RECOVERY_DIR = "legacy"
        const val RECOVERY_FILE = "legacy-web-storage.json"
    }
}
