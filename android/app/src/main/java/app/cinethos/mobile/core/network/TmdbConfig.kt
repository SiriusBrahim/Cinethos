package app.cinethos.mobile.core.network

/**
 * TMDB configuration.
 *
 * Normal builds do not compile a TMDB key into the APK and there is no build
 * option to embed one. Proxy mode keeps the key server-side.
 * Supported modes:
 *  - proxy mode: `TMDB_BASE_URL` points at a server-side proxy that injects the
 *    credential (`TMDB_PROXY_MODE=true` at build time),
 *  - nothing configured: [isConfigured] is false and the UI shows the honest
 *    "TMDB bağlı değil" state.
 * The client never accepts or sends a TMDB credential.
 *
 * Decision record: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`.
 */
data class TmdbConfig(
    val baseUrl: String = "",
    val imageBaseUrl: String = "",
    val keylessProxy: Boolean = false
) {
    val isConfigured: Boolean
        get() = keylessProxy && baseUrl.isNotBlank()

    fun posterUrl(path: String?, size: String = "w500"): String? {
        if (path.isNullOrBlank()) return null
        val base = imageBaseUrl.trimEnd('/')
        return "$base/$size/${path.trimStart('/')}"
    }

    companion object {
        fun fromBuildConfig(): TmdbConfig = TmdbConfig(
            baseUrl = BuildConfigFields.tmdbBaseUrl(),
            imageBaseUrl = BuildConfigFields.tmdbImageBaseUrl(),
            keylessProxy = BuildConfigFields.tmdbProxyMode()
        )
    }
}

/**
 * Small indirection so unit tests never touch [app.cinethos.mobile.BuildConfig].
 * BuildConfig carries only non-secret values: base URLs and the proxy flag.
 */
object BuildConfigFields {
    fun tmdbBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_BASE_URL
    fun tmdbImageBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_IMAGE_BASE_URL
    fun tmdbProxyMode(): Boolean = app.cinethos.mobile.BuildConfig.TMDB_PROXY_MODE
}
