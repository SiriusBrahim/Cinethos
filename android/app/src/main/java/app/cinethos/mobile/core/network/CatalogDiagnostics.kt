package app.cinethos.mobile.core.network

/**
 * Privacy-safe catalog diagnostic event.
 *
 * Only allowlisted fields are carried: a random request id, an endpoint class
 * (never the raw path or query), HTTP status, proxy source, error code and
 * duration. URLs, query values, titles, tokens, user ids and e-mail addresses
 * have no field and must never be added.
 */
data class CatalogDiagnosticEvent(
    val requestId: String,
    val endpointClass: String,
    val status: Int?,
    val source: String?,
    val errorCode: String?,
    val durationMs: Long,
    val rateLimited: Boolean
) {
    /** Flat, string/number-only representation for a local or external sink. */
    fun toSafeFields(): Map<String, Any?> = linkedMapOf(
        "requestId" to requestId,
        "endpointClass" to endpointClass,
        "status" to status,
        "source" to source,
        "errorCode" to errorCode,
        "durationMs" to durationMs.coerceAtLeast(0),
        "rateLimited" to rateLimited
    )
}

fun interface CatalogDiagnosticsSink {
    fun record(event: CatalogDiagnosticEvent)
}

/** Default sink: no logging, no external service, no disk write. */
object NoOpCatalogDiagnosticsSink : CatalogDiagnosticsSink {
    override fun record(event: CatalogDiagnosticEvent) = Unit
}

/**
 * Maps a TMDB path to a bounded endpoint class. Unknown paths collapse to
 * "other" so arbitrary path content can never reach diagnostics.
 */
fun classifyCatalogEndpoint(path: String): String {
    val clean = path.trim().trimStart('/').substringBefore('?').substringBefore('#')
    return when {
        clean.startsWith("discover/") -> "discover"
        clean.startsWith("search/") -> "search"
        clean.startsWith("trending/") -> "trending"
        Regex("^(?:movie|tv)/\\d+$").matches(clean) -> "details"
        Regex("^(?:movie|tv)/\\d+/(?:similar|recommendations)$").matches(clean) -> "related"
        clean == "genre/movie/list" || clean == "genre/tv/list" -> "genres"
        clean.startsWith("person/") -> "person"
        clean.startsWith("collection/") -> "collection"
        clean.matches(Regex("^tv/\\d+/season/\\d+$")) -> "season"
        else -> "other"
    }
}
