package app.cinethos.mobile.core.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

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
 * Production proxy configuration requires HTTPS. Plain HTTP is rejected for
 * every production build (`fromBuildConfig` never enables the test flag). The
 * only exception is [allowInsecureLoopbackForTests], used explicitly by JVM
 * unit tests with a loopback MockWebServer; even then HTTP is accepted only
 * for loopback hosts (localhost, 127.0.0.1, ::1).
 *
 * Decision record: `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md`.
 */
data class TmdbConfig(
    val baseUrl: String = "",
    val imageBaseUrl: String = "",
    val keylessProxy: Boolean = false,
    /**
     * Test-only seam. Must stay false in production code. Even when true,
     * insecure HTTP is accepted only for loopback hostnames.
     */
    val allowInsecureLoopbackForTests: Boolean = false
) {
    val isConfigured: Boolean
        get() = keylessProxy && isValidProxyBaseUrl(baseUrl, allowInsecureLoopbackForTests)

    fun posterUrl(path: String?, size: String = "w500"): String? {
        if (path.isNullOrBlank()) return null
        val base = imageBaseUrl.trimEnd('/')
        return "$base/$size/${path.trimStart('/')}"
    }

    companion object {
        /**
         * Boş veya geçersiz proxy adresi yapılandırılmış sayılmaz; böylece
         * uygulama istek atmadan kontrollü "TMDB bağlı değil" durumunu gösterir.
         *
         * Üretimde yalnız HTTPS kabul edilir. HTTP yalnız açık test bayrağıyla
         * ve yalnız loopback host için kabul edilir.
         */
        fun isValidProxyBaseUrl(
            value: String,
            allowInsecureLoopbackForTests: Boolean = false
        ): Boolean {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) return false
            val parsed = trimmed.toHttpUrlOrNull() ?: return false
            if (parsed.host.isBlank()) return false
            if (parsed.query != null || parsed.fragment != null) return false
            if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
            if (parsed.scheme == "https") return true
            if (
                parsed.scheme == "http" &&
                allowInsecureLoopbackForTests &&
                isLoopbackHost(parsed.host)
            ) return true
            return false
        }

        private fun isLoopbackHost(host: String): Boolean {
            val normalized = host.lowercase()
            return normalized == "localhost" ||
                normalized == "127.0.0.1" ||
                normalized == "::1" ||
                normalized == "[::1]"
        }

        fun fromBuildConfig(): TmdbConfig = TmdbConfig(
            baseUrl = BuildConfigFields.tmdbBaseUrl(),
            imageBaseUrl = BuildConfigFields.tmdbImageBaseUrl(),
            keylessProxy = BuildConfigFields.tmdbProxyMode()
            // allowInsecureLoopbackForTests intentionally stays false here.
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
