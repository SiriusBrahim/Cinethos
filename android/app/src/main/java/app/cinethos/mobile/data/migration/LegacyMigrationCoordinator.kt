package app.cinethos.mobile.data.migration

import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import android.os.Build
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
        val recoveryFile = File(filesDir, "$RECOVERY_DIR/$RECOVERY_FILE")
        normalizeRecoveryLeftovers(recoveryFile)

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
        // Profilin kendisi kullanıcı verisidir; izleme listesi boş olsa bile
        // native veritabanı boş sayılmaz.
        if (dao.getAllProfiles().isNotEmpty()) return true
        if (dao.getAllSavedItems().isNotEmpty()) return true
        if (dao.getAllTombstones().isNotEmpty()) return true
        if (dao.getAllFavoriteActors().isNotEmpty()) return true
        if (dao.getAllCinemaKunye().isNotEmpty()) return true
        // Yedek kapsamındaki belge üst verisi kullanıcı verisidir; göç
        // durum anahtarları bu kontrole sayılmaz.
        return dao.getAllMetadata().any { metadata ->
            metadata.key != STATE_KEY && metadata.key != DETAIL_KEY
        }
    }

    private suspend fun mark(value: String, detail: String) {
        dao.putMetadata(listOf(DocumentMetadataEntity(STATE_KEY, value)))
        dao.putMetadata(listOf(DocumentMetadataEntity(DETAIL_KEY, detail)))
    }

    /**
     * Süreç ölümüyle yarıda kalmış .tmp/.previous artıklarını tanımlı biçimde
     * ele alır:
     *  - .tmp geçici bir artıktır, güvenilmez kabul edilip silinir;
     *  - hedef dosya varsa ve .previous de varsa .previous bayattır, silinir;
     *  - hedef dosya yoksa ve .previous varsa .previous son iyi kopya olarak
     *    geri yüklenir (veri kaybı önlenir).
     */
    internal fun normalizeRecoveryLeftovers(target: File) {
        val parent = target.parentFile ?: return
        val tmp = File(parent, target.name + ".tmp")
        val backup = File(parent, target.name + ".previous")
        runCatching { tmp.delete() }
        if (target.exists().not() && backup.exists()) {
            // Hedef yoksa .previous son iyi kopyadır; geri yükle.
            runCatching { backup.renameTo(target) }
        }
        // Hedef varken .previous bayat olabilir; burada silinmez; atomicWrite
        // commit aşamasında yönetir.
    }

    internal fun atomicWrite(target: File, content: String): Boolean {
        val parent = target.parentFile ?: return false
        if (!parent.exists() && !parent.mkdirs()) return false
        if (!parent.isDirectory) return false

        val bytes = content.toByteArray(Charsets.UTF_8)
        val tmp = File(parent, target.name + ".tmp")
        val backup = File(parent, target.name + ".previous")

        // Geçici dosya işlemsel bir artıktır; başlangıçta yalnızca .tmp
        // temizlenir. .previous (önceki kurtarma kopyası) koşulsuz silinmez;
        // süreç ölümüyle yarıda kalmışsa tek geçerli kopya olabilir.
        runCatching { tmp.delete() }

        return try {
            FileOutputStream(tmp).use { stream ->
                stream.write(bytes)
                stream.flush()
                stream.fd.sync()
            }
            if (!tmp.isFile || tmp.length() != bytes.size.toLong()) {
                runCatching { tmp.delete() }
                return false
            }
            if (tmp.readBytes().contentEquals(bytes).not()) {
                runCatching { tmp.delete() }
                return false
            }

            // Commit aşaması: .tmp doğrulandıktan sonra eski hedefi koru.
            val hadTarget = target.exists()
            if (hadTarget) {
                // Hedef geçerliyse eski .previous artık bayattır; ancak bu
                // silme commit aşamasındadır, başlangıçta koşulsuz yapılmaz.
                if (backup.exists()) runCatching { backup.delete() }
                if (!target.renameTo(backup)) {
                    runCatching { tmp.delete() }
                    return false
                }
            }
            // Hedef yok ama .previous varsa (süreç ölümü artığı) korunur;
            // üzerine yazılmaz.

            val moved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    java.nio.file.Files.move(
                        tmp.toPath(),
                        target.toPath(),
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING
                    )
                    true
                } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                    tmp.renameTo(target)
                } catch (_: Exception) {
                    false
                }
            } else {
                tmp.renameTo(target)
            }

            if (!moved || !target.isFile) {
                // Geri yükleme: eski hedef korunur.
                if (hadTarget) runCatching { backup.renameTo(target) }
                runCatching { tmp.delete() }
                return false
            }
            if (target.length() != bytes.size.toLong() || !target.readBytes().contentEquals(bytes)) {
                runCatching { target.delete() }
                if (hadTarget) runCatching { backup.renameTo(target) }
                runCatching { tmp.delete() }
                return false
            }

            // Başarı: eski kurtarma kopyası artık gereksiz.
            runCatching { backup.delete() }
            runCatching { tmp.delete() }
            true
        } catch (error: Exception) {
            runCatching { tmp.delete() }
            if (target.exists().not() && backup.exists()) runCatching { backup.renameTo(target) }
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