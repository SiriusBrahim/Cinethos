package app.cinethos.mobile.core.network

/**
 * TMDB configuration.
 *
 * Values come from Gradle properties / environment at build time
 * (`local.properties` or `~/.gradle/gradle.properties`), never from the
 * repository. TMDB v3 API keys are client-visible by design once an APK is
 * shipped, so the read token is preferred and a note in
 * `docs/ANDROID_NATIVE_TMDB_SETUP.md` explains the proxy option for anyone who
 * needs a truly private credential.
 */
data class TmdbConfig(
    val apiKey: String,
    val readToken: String,
    val baseUrl: String,
    val imageBaseUrl: String
) {
    val isConfigured: Boolean get() = readToken.isNotBlank() || apiKey.isNotBlank()

    fun posterUrl(path: String?, size: String = "w500"): String? {
        if (path.isNullOrBlank()) return null
        val base = imageBaseUrl.trimEnd('/')
        return "$base/$size/${path.trimStart('/')}"
    }

    companion object {
        fun fromBuildConfig(): TmdbConfig = TmdbConfig(
            apiKey = BuildConfigFields.tmdbApiKey(),
            readToken = BuildConfigFields.tmdbReadToken(),
            baseUrl = BuildConfigFields.tmdbBaseUrl(),
            imageBaseUrl = BuildConfigFields.tmdbImageBaseUrl()
        )
    }
}

/**
 * Small indirection so unit tests never touch [app.cinethos.mobile.BuildConfig]
 * and cannot accidentally assert on a developer's local key.
 */
object BuildConfigFields {
    fun tmdbApiKey(): String = app.cinethos.mobile.BuildConfig.TMDB_API_KEY
    fun tmdbReadToken(): String = app.cinethos.mobile.BuildConfig.TMDB_READ_TOKEN
    fun tmdbBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_BASE_URL
    fun tmdbImageBaseUrl(): String = app.cinethos.mobile.BuildConfig.TMDB_IMAGE_BASE_URL
}
