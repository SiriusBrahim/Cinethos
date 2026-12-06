package app.cinethos.mobile.data.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Byte-level bridge to the Storage Access Framework. Kept behind an interface so
 * import/export logic is testable without a real Android document provider.
 */
interface BackupFileGateway {
    /** Reads the whole document, refusing anything above [maxBytes]. */
    suspend fun readBytes(uri: String, maxBytes: Long): ByteArray

    suspend fun writeBytes(uri: String, bytes: ByteArray)
}

/** ContentResolver-backed implementation for SAF `content://` URIs. */
class AndroidBackupFileGateway(context: Context) : BackupFileGateway {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun readBytes(uri: String, maxBytes: Long): ByteArray = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        try {
            resolver.openAssetFileDescriptor(parsed, "r")?.use { descriptor ->
                if (descriptor.length > maxBytes) throw tooLarge(maxBytes)
            }
            val input = resolver.openInputStream(parsed)
                ?: throw BackupFailure(BackupFailureCode.READ_FAILED, "Seçilen dosya açılamadı.")
            input.use { stream ->
                val buffer = ByteArray(64 * 1024)
                val output = java.io.ByteArrayOutputStream()
                var total = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) throw tooLarge(maxBytes)
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
        } catch (error: BackupFailure) {
            throw error
        } catch (error: Exception) {
            throw BackupFailure(
                BackupFailureCode.READ_FAILED,
                "Dosya okunamadı: ${error.message ?: "bilinmeyen hata"}",
                error
            )
        }
    }

    override suspend fun writeBytes(uri: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        try {
            val stream = resolver.openOutputStream(Uri.parse(uri), "wt")
                ?: throw BackupFailure(BackupFailureCode.WRITE_FAILED, "Yazılacak dosya açılamadı.")
            stream.use { it.write(bytes) }
        } catch (error: BackupFailure) {
            throw error
        } catch (error: Exception) {
            throw BackupFailure(
                BackupFailureCode.WRITE_FAILED,
                "Yedek dosyası yazılamadı: ${error.message ?: "bilinmeyen hata"}",
                error
            )
        }
    }

    private fun tooLarge(maxBytes: Long) = BackupFailure(
        BackupFailureCode.TOO_LARGE,
        "Dosya izin verilen sınırı (${maxBytes / (1024 * 1024)} MB) aşıyor."
    )
}
