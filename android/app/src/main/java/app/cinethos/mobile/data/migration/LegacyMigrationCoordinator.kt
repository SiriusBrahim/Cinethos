package app.cinethos.mobile.data.migration

import app.cinethos.mobile.core.coroutines.runSuspendCatching
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import app.cinethos.mobile.data.local.dao.CinethosDao
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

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
            withContext(NonCancellable) {
                runSuspendCatching { mark(STATE_FAILED_RETRYABLE, "iptal edildi") }
            }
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

        val imported = try {
            backupRepository.importLegacyMigrationJson(json)
        } catch (cancelled: CancellationException) {
            // Cancellation must propagate; keep a best-effort retry marker.
            withContext(NonCancellable) {
                runSuspendCatching { mark(STATE_FAILED_RETRYABLE, "iptal edildi") }
            }
            throw cancelled
        } catch (error: Exception) {
            mark(STATE_FAILED_RETRYABLE, error.message ?: "içe aktarma başarısız")
            return Result(Outcome.FAILED_RETRYABLE, error.message ?: "içe aktarma başarısız")
        }
        mark(STATE_DONE, "items=${imported.itemCount}")
        return Result(Outcome.IMPORTED, "items=${imported.itemCount}")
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
     *  - hedef dosya geçerliyse .previous stale kabul edilir ama yeni hedef
     *    başarıyla kurulana kadar silinmez (burada korunur);
     *  - hedef dosya yoksa veya geçersizse ve .previous geçerliyse .previous
     *    son iyi kopya olarak geri yüklenir;
     *  - geçersiz .previous silinir.
     */
    internal fun normalizeRecoveryLeftovers(target: File) {
        val lock = lockFor(target)
        lock.lock()
        try {
            normalizeRecoveryLeftoversLocked(target)
        } finally {
            lock.unlock()
        }
    }

    /**
     * Kurtarma kuralı:
     * - Geçerli hedef varsa hedef otoritedir; stale .previous ve .tmp temizlenir.
     * - Hedef yok/bozuk, .previous geçerliyse .previous hedefe taşınarak kurtarılır.
     * - Geçerli kopya yoksa bozuk artıkları içeri aktarılabilir veri sayma.
     *
     * Çağıran dosya yolu kilidini tutmalıdır.
     */
    private fun normalizeRecoveryLeftoversLocked(target: File) {
        val parent = target.parentFile ?: return
        val tmp = File(parent, target.name + ".tmp")
        val backup = File(parent, target.name + ".previous")
        val backupTmp = File(parent, target.name + ".previous.tmp")

        runCatching { tmp.delete() }
        runCatching { backupTmp.delete() }

        val targetValid = isValidRecoveryFile(target)
        val backupValid = isValidRecoveryFile(backup)

        if (targetValid) {
            // Hedef geçerliyse en son tamamlanmış atomik yazma budur.
            runCatching { backup.delete() }
            return
        }

        if (backupValid) {
            // Hedef bozuk/yok: önceki doğrulanmış kopyayı hedefe taşı.
            if (runCatching { moveReplacing(backup, target) }.getOrDefault(false)) {
                return
            }
            // Kurtarma başarısızsa .previous korunur; sonraki açılış tekrar dener.
            return
        }

        // İki kopya da geçersizse içeri aktarma yapılmamalı. Artıkları temizle.
        if (backup.exists()) runCatching { backup.delete() }
        if (target.exists() && !isValidRecoveryFile(target)) runCatching { target.delete() }
    }

    internal fun atomicWrite(target: File, content: String): Boolean {
        val parent = target.parentFile ?: return false
        // Concurrent writers can race on mkdirs(): its result is unreliable
        // when another thread created the directory, so verify existence after.
        if (!parent.isDirectory) {
            parent.mkdirs()
        }
        if (!parent.isDirectory) return false

        val lock = lockFor(target)
        lock.lock()
        return try {
            normalizeRecoveryLeftoversLocked(target)

            val bytes = content.toByteArray(Charsets.UTF_8)
            val tmp = File(parent, target.name + ".tmp")
            val backup = File(parent, target.name + ".previous")
            val backupTmp = File(parent, target.name + ".previous.tmp")

            runCatching { tmp.delete() }
            runCatching { backupTmp.delete() }

            val writeOk = runCatching {
                FileOutputStream(tmp).use { stream ->
                    stream.write(bytes)
                    stream.flush()
                    stream.fd.sync()
                }
                tmp.isFile &&
                    tmp.length() == bytes.size.toLong() &&
                    tmp.readBytes().contentEquals(bytes) &&
                    isValidRecoveryContent(tmp.readText(Charsets.UTF_8))
            }.getOrDefault(false)
            if (!writeOk) {
                runCatching { tmp.delete() }
                return false
            }

            val hadValidTarget = isValidRecoveryFile(target)
            if (hadValidTarget) {
                // Eski hedefi taşımıyoruz: kopyasını fsync edip .previous'e
                // kuruyoruz. Böylece atomik replace öncesinde hedef kaybolmaz.
                val backupCopyOk = runCatching {
                    FileOutputStream(backupTmp).use { stream ->
                        target.inputStream().use { input -> input.copyTo(stream) }
                        stream.flush()
                        stream.fd.sync()
                    }
                    backupTmp.isFile &&
                        backupTmp.length() == target.length() &&
                        backupTmp.readBytes().contentEquals(target.readBytes()) &&
                        isValidRecoveryFile(backupTmp)
                }.getOrDefault(false)

                if (!backupCopyOk || !moveReplacing(backupTmp, backup)) {
                    runCatching { tmp.delete() }
                    runCatching { backupTmp.delete() }
                    return false
                }
            }

            // Önce atomik replace denenir. Desteklenmiyorsa REPLACE_EXISTING
            // fallback kullanılır; hedefi önceden silen/taşıyan fallback yoktur.
            val moved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        Files.move(
                            tmp.toPath(),
                            target.toPath(),
                            StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING
                        )
                    } catch (_: Exception) {
                        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                } else {
                    // Eski Android sürümlerinde hedefi önceden silmeden rename dene.
                    if (!tmp.renameTo(target)) throw java.io.IOException("renameTo failed")
                }
                true
            }.getOrDefault(false)

            val targetVerified = moved &&
                target.isFile &&
                target.length() == bytes.size.toLong() &&
                target.readBytes().contentEquals(bytes) &&
                isValidRecoveryFile(target)

            if (!targetVerified) {
                // Eski hedefe dokunulmamışsa zaten yerindedir. Replace sonrası
                // bozulma olduysa doğrulanmış .previous kopyasından geri dön.
                if (hadValidTarget && isValidRecoveryFile(backup)) {
                    runCatching { moveReplacing(backup, target) }
                }
                runCatching { tmp.delete() }
                runCatching { backupTmp.delete() }
                return false
            }

            // Yeni hedefin byte ve JSON yapısı doğrulandıktan sonra yedek silinir.
            runCatching { backup.delete() }
            runCatching { tmp.delete() }
            runCatching { backupTmp.delete() }
            true
        } catch (_: Exception) {
            runCatching { normalizeRecoveryLeftoversLocked(target) }
            false
        } finally {
            lock.unlock()
        }
    }

    private fun moveReplacing(source: File, destination: File): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                Files.move(
                    source.toPath(),
                    destination.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } else {
            if (!source.renameTo(destination)) throw java.io.IOException("renameTo failed")
        }
        true
    }.getOrDefault(false)

    private fun isValidRecoveryFile(file: File): Boolean =
        file.exists() && file.isFile && file.canRead() && file.length() > 0 &&
            runCatching { isValidRecoveryContent(file.readText(Charsets.UTF_8)) }.getOrDefault(false)

    private fun isValidRecoveryContent(json: String): Boolean = runCatching {
        val root = JSONObject(json)
        if (root.has("error")) return false

        // LegacyWebStorageSnapshot.dump() persists the localStorage map itself
        // as the root object. The WebView bridge uses a { localStorage: ... }
        // envelope, so accept that shape too for recovery compatibility.
        val storage = root.optJSONObject("localStorage") ?: root
        val keys = storage.keys()
        while (keys.hasNext()) {
            if (storage.opt(keys.next()) !is String) return false
        }
        true
    }.getOrDefault(false)

    private fun lockFor(target: File): ReentrantLock =
        Companion.fileLocks.computeIfAbsent(target.absolutePath) { ReentrantLock() }

    private companion object {
        const val STATE_KEY = "legacyWebMigration.v1"
        const val DETAIL_KEY = "legacyWebMigration.detail"
        const val STATE_DONE = "done"
        const val STATE_SKIPPED_NO_LEGACY_DATA = "skipped_no_legacy_data"
        const val STATE_IN_PROGRESS = "in_progress"
        const val STATE_FAILED_RETRYABLE = "failed_retryable"
        const val RECOVERY_DIR = "legacy"
        const val RECOVERY_FILE = "legacy-web-storage.json"

        val fileLocks = ConcurrentHashMap<String, ReentrantLock>()
    }
}