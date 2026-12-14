package app.cinethos.mobile.core.network

/**
 * TMDB configuration.
 *
 * Normal builds do not compile a TMDB key into the APK. A temporary debug-only
 * direct mode can opt in to TMDB_DIRECT_API_KEY; proxy mode keeps the key server-side.
 * Supported modes:
 *  - proxy mode: `TMDB_BASE_URL` points at a server-side proxy that injects the
 *    credential (`TMDB_PROXY_MODE=true` at build time),
 *  - nothing configured: [isConfigured] is false and the UI shows the honest
 *    "TMDB bağlı değil" state.
 * A key may also be passed programmatically in tests. The direct BuildConfig
 * field is empty unless the explicit Gradle opt-in is enabled.
 *
 * Decision record: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`.
 */
data class TmdbConfig(
    val apiKey: String = "",
    val readToken: String = "",
    val baseUrl: String,
    val imageBaseUrl: String,
    val keylessProxy: Boolean = false
) {
    val isConfigured: Boolean
        get() = readToken.isNotBlank() || apiKey.isNotBlank() || (keylessProxy && baseUrl.isNotBlank())

    fun posterUrl(path: String?, size: String = "w500"): String? {
        if (path.isNullOrBlank()) return null
        val base = imageBaseUrl.trimEnd('/')
        return "$base/$size/${path.trimStart('/')}"
    }

    companion object {
        fun fromBuildConfig(): TmdbConfig = TmdbConfig(
            apiKey = BuildConfigFields.tmdbDirectApiKey(),
            readToken = "",
            baseUrl = BuildConfigFields.tmdbBaseUrl(),
            imageBaseUrl = BuildConfigFields.tmdbImageBaseUrl(),
            keylessProxy = BuildConfigFields.tmdbProxyMode()
        )
    }
}

/**
 * Small indirection so unit tests never touch [app.cinethos.mobile.BuildConfig].
 * The direct API key is intentionally empty in standard builds; only the
 * temporary debug build opt-in can populate it.
 */
object BuildConfigFields {
    fun tmdbBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_BASE_URL
    fun tmdbDirectApiKey(): String = app.cinethos.mobile.BuildConfig.TMDB_DIRECT_API_KEY
    fun tmdbImageBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_IMAGE_BASE_URL
    fun tmdbProxyMode(): Boolean = app.cinethos.mobile.BuildConfig.TMDB_PROXY_MODE
}
