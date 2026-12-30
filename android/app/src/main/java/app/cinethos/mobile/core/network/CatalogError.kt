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
        "TMDB proxy'si isteği reddetti. Proxy yapılandırmasını kontrol edin."
    )

    /** Proxy canlı TMDB yerine demo verisi döndürdü; canlı katalog sayılmaz. */
    data object DemoData : CatalogError(
        "TMDB proxy'si demo verisi döndürdü; bu canlı katalog değil. Sunucuda TMDB anahtarı tanımlanmalı."
    )

    /** Proxy TMDB'ye ulaşamadı ve yalnız bayat önbelleği döndürdü; canlı sayılmaz. */
    data object StaleCache : CatalogError(
        "TMDB proxy'si canlı veriye ulaşamadı ve bayat önbellek döndürdü. Bağlantıyı kontrol edip yeniden deneyin."
    )

    /** Proxy 3xx ile SSO/erişim korumasına yönlendirdi; API yanıtı alınamadı. */
    data object AccessProtected : CatalogError(
        "TMDB proxy erişim korumalı (SSO/Deployment Protection). Proxy adresi herkese açık API için yapılandırılmalı."
    )

    data object NotFound : CatalogError("İçerik TMDB'de bulunamadı.")

    data class RateLimited(val retryAfterSeconds: Int?) : CatalogError(
        if (retryAfterSeconds != null) {
            "TMDB istek sınırı aşıldı. $retryAfterSeconds saniye sonra yeniden deneyin."
        } else {
            "TMDB istek sınırı aşıldı. Kısa bir süre sonra yeniden deneyin."
        }
    )

    /** Proxy 2xx döndü ama canlı kaynak başlığı yok (ör. SSO login sayfası). */
    data class UnexpectedSource(val source: String?) : CatalogError(
        "TMDB proxy yanıtı canlı kaynak bilgisi taşımıyor. Proxy adresini ve erişim korumasını kontrol edin."
    )

    data class Server(val status: Int) : CatalogError(
        "TMDB şu anda yanıt veremiyor (HTTP $status). Yerel kayıtlar kullanılabilir."
    )

    /** Diğer 4xx yanıtları; 5xx sunucu hatasından ve kimlik hatalarından ayrıdır. */
    data class Client(val status: Int) : CatalogError(
        "TMDB isteği reddedildi (HTTP $status). İstenen içerik veya sorgu geçersiz."
    )

    data class Network(val offline: Boolean = false) : CatalogError(
        if (offline) "Ağ bağlantısı yok. Önbelleğe alınmış katalog gösteriliyor."
        else "Ağ isteği tamamlanamadı. Bağlantıyı kontrol edin."
    )

    /** Bağlantı var ama istek zaman aşımına uğradı; ağ yokluğundan ayrıdır. */
    data object Timeout : CatalogError(
        "TMDB isteği zaman aşımına uğradı. Bağlantıyı kontrol edip yeniden deneyin."
    )

    data object Parse : CatalogError("TMDB yanıtı okunamadı. Daha sonra yeniden deneyin.")

    /** Yanıt gövdesi istemcinin güvenli sınırını aştı; gövde belleğe alınmadı. */
    data object ResponseTooLarge : CatalogError(
        "TMDB yanıtı güvenli boyut sınırını aştı. Daha sonra yeniden deneyin."
    )

    /** Kararlı, PII içermeyen tanılama kodu. */
    val code: String
        get() = when (this) {
            NotConfigured -> "not_configured"
            Unauthorized -> "unauthorized"
            DemoData -> "demo_data"
            StaleCache -> "stale_cache"
            AccessProtected -> "access_protected"
            NotFound -> "not_found"
            is RateLimited -> "rate_limited"
            is Server -> "server_error"
            is Client -> "client_error"
            is Network -> if (offline) "offline" else "network_error"
            Timeout -> "timeout"
            Parse -> "parse_error"
            ResponseTooLarge -> "response_too_large"
            is UnexpectedSource -> "unexpected_source"
        }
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
