package app.cinethos.mobile.data.migration

/**
 * A1 — eski WebView okuma sonucu.
 *
 * Boş veri ile okuma hatası birbirinden ayrılır; zaman aşımı ve iptal
 * "başarılı boş" olarak yorumlanmaz ve göç tekrar denenebilir.
 */
sealed interface LegacyWebStorageReadResult {
    val data: Map<String, String>
        get() = emptyMap()

    /** Başarılı okuma ve en az bir anahtar. */
    data class SuccessWithData(override val data: Map<String, String>) :
        LegacyWebStorageReadResult

    /** Başarılı okuma, gerçekten boş depo. */
    object SuccessEmpty : LegacyWebStorageReadResult

    /** Okuma sırasında hata. */
    data class ReadFailed(val cause: Throwable? = null) : LegacyWebStorageReadResult

    /** 10 saniyelik zaman aşımı. */
    object Timeout : LegacyWebStorageReadResult

    /** Coroutine iptali. */
    object Cancelled : LegacyWebStorageReadResult
}