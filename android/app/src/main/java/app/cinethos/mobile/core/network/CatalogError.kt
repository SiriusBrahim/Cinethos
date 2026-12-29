package app.cinethos.mobile.core.network

/**
 * User-presentable remote catalog failures. Every message is safe to show and
 * never contains a request URL, query string or credential.
 */
sealed class CatalogError(val userMessage: String) {
    data object NotConfigured : CatalogError(
        "TMDB yapılandırılmadı. Uzak arama ve keşif kapalı; yerel katalog çalışmaya devam ediyor."
    )

    data object Unauthorized : CatalogError(
        "TMDB kimlik bilgisi reddedildi. Ayarlardaki anahtarı kontrol edin."
    )

    data object NotFound : CatalogError("İçerik TMDB'de bulunamadı.")

    data class RateLimited(val retryAfterSeconds: Int?) : CatalogError(
        if (retryAfterSeconds != null) {
            "TMDB istek sınırı aşıldı. $retryAfterSeconds saniye sonra yeniden deneyin."
        } else {
            "TMDB istek sınırı aşıldı. Kısa bir süre sonra yeniden deneyin."
        }
    )

    data class Server(val status: Int) : CatalogError(
        "TMDB şu anda yanıt veremiyor (HTTP $status). Yerel kayıtlar kullanılabilir."
    )

    data class Network(val offline: Boolean = false) : CatalogError(
        if (offline) "Ağ bağlantısı yok. Önbelleğe alınmış katalog gösteriliyor."
        else "Ağ isteği tamamlanamadı. Bağlantıyı kontrol edin."
    )

    data object Parse : CatalogError("TMDB yanıtı okunamadı. Daha sonra yeniden deneyin.")

    /** Proxy 2xx döndü ama canlı kaynak başlığı yok (ör. SSO login sayfası). */
    data class UnexpectedSource(val source: String?) : CatalogError(
        "TMDB proxy yanıtı canlı kaynak bilgisi taşımıyor. Proxy adresini ve erişim korumasını kontrol edin."
    )
}

class CatalogException(val error: CatalogError, cause: Throwable? = null) : Exception(error.userMessage, cause)

/** Result of one catalog request; cache hits are marked, never disguised as live. */
sealed class CatalogResult<out T> {
    data class Success<T>(
        val data: T,
        val fromCache: Boolean = false,
        val staleReason: CatalogError? = null
    ) : CatalogResult<T>()

    data class Failure(val error: CatalogError) : CatalogResult<Nothing>()
}
