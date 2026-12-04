package app.cinethos.mobile.ui.model

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * UI-facing media model. Room entities and JSON payloads never leak into
 * composables; this mapper is the single place where legacy backup fields are
 * interpreted for presentation.
 */
data class CastUi(
    val name: String,
    val character: String?
)

data class MediaUi(
    val key: String,
    val profileId: String,
    val mediaType: String,
    val mediaId: String,
    val title: String,
    val originalTitle: String?,
    val year: String?,
    val overview: String,
    val tagline: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double?,
    val genres: List<String>,
    val cast: List<CastUi>,
    val runtimeMinutes: Int?,
    val seasonCount: Int?,
    val watchStatus: String,
    val personalRating: Double?,
    val specialStatus: String?,
    val updatedAt: String?,
    val releaseStatus: String?,
    /**
     * TMDB tür kimlikleri. Zevk/öneri motoru bunları okur; web yedeğinde de
     * `genre_ids` olarak saklanır, bu yüzden kayıt formatı değişmez.
     */
    val genreIds: List<Int> = emptyList()
) {
    val isMovie: Boolean get() = mediaType == "movie"
    val typeLabel: String get() = if (isMovie) "Film" else "Dizi"
    val effectiveStatus: String get() = specialStatus ?: watchStatus
    val posterUrl: String? get() = tmdbImageUrl(posterPath, "w342")
    val backdropUrl: String? get() = tmdbImageUrl(backdropPath, "w780")
    val displayYear: String? get() = year?.takeIf { it.isNotBlank() }
    val scoreText: String? get() = voteAverage?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.1f", it) }
}

fun tmdbImageUrl(path: String?, size: String): String? {
    val clean = path?.trim().orEmpty()
    if (clean.isEmpty()) return null
    if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
    val suffix = if (clean.startsWith("/")) clean else "/$clean"
    return "https://image.tmdb.org/t/p/$size$suffix"
}

fun SavedItemEntity.toMediaUi(specialStatus: String? = null): MediaUi {
    val payload = runCatching { JSONObject(payloadJson) }.getOrDefault(JSONObject())
    val titleValue = payload.firstString("title", "name") ?: title.ifBlank { "Başlıksız içerik" }
    val yearValue = payload.firstString("release_date", "first_air_date", "year", "releaseYear")
        ?.take(4)
        ?.takeIf { it.length == 4 }
    val genres = payload.firstArray("genres", "genre_names").toNames()
    val castArray = payload.optJSONObject("credits")?.optJSONArray("cast")
        ?: payload.optJSONArray("cast")
    val cast = buildList {
        if (castArray != null) {
            for (index in 0 until minOf(castArray.length(), 12)) {
                val person = castArray.optJSONObject(index) ?: continue
                val name = person.optString("name").trim()
                if (name.isNotEmpty()) {
                    add(CastUi(name, person.optString("character").ifBlank { null }))
                }
            }
        }
    }
    return MediaUi(
        key = "$mediaType:$mediaId",
        profileId = profileId,
        mediaType = mediaType,
        mediaId = mediaId,
        title = titleValue,
        originalTitle = payload.firstString("original_title", "original_name"),
        year = yearValue,
        overview = payload.optString("overview").trim(),
        tagline = payload.optString("tagline").trim().ifBlank { null },
        posterPath = payload.firstString("poster_path", "posterPath", "poster"),
        backdropPath = payload.firstString("backdrop_path", "backdropPath"),
        voteAverage = payload.optDouble("vote_average", 0.0).takeIf { it > 0 },
        genres = genres,
        cast = cast,
        runtimeMinutes = payload.optInt("runtime", 0).takeIf { it > 0 },
        seasonCount = payload.optInt("number_of_seasons", 0).takeIf { it > 0 },
        watchStatus = status,
        personalRating = personalRating,
        specialStatus = specialStatus,
        updatedAt = updatedAt,
        releaseStatus = payload.optString("release_status").ifBlank { null },
        genreIds = payload.optJSONArray("genre_ids")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.optInt(index, 0)
                    if (value > 0) add(value)
                }
            }
        }.orEmpty()
    )
}

private fun JSONObject.firstString(vararg keys: String): String? {
    for (key in keys) {
        val value = optString(key).trim()
        if (value.isNotEmpty() && value != "null") return value
    }
    return null
}

private fun JSONObject.firstArray(vararg keys: String): JSONArray? {
    for (key in keys) {
        optJSONArray(key)?.let { return it }
    }
    return null
}

private fun JSONArray?.toNames(): List<String> {
    if (this == null) return emptyList()
    val result = linkedSetOf<String>()
    for (index in 0 until length()) {
        // TMDB sends either {"id":28,"name":"Aksiyon"} or a plain string.
        val name = when (val value = opt(index)) {
            is JSONObject -> value.optString("name").trim()
            is String -> value.trim()
            null, JSONObject.NULL -> ""
            else -> value.toString().trim()
        }
        if (name.isNotBlank()) result.add(name)
    }
    return result.toList()
}

object WatchStatus {
    const val WATCHLIST = "watchlist"
    const val WATCHING = "watching"
    const val COMPLETED = "completed"
    const val HIDDEN = "hidden"
    const val DISLIKED = "disliked"

    fun label(status: String?): String = when (status) {
        WATCHLIST -> "İzleyeceğim"
        WATCHING -> "İzliyorum"
        COMPLETED -> "İzledim"
        HIDDEN -> "Gizlenen"
        DISLIKED -> "İlgilenmiyorum"
        else -> "Durum yok"
    }

    val trackable = listOf(WATCHLIST, WATCHING, COMPLETED)
}

enum class LibraryFilter(val label: String) {
    ALL("Tümü"),
    WATCHLIST("İzleyeceğim"),
    WATCHING("İzliyorum"),
    COMPLETED("İzledim"),
    HIDDEN("Gizlenen"),
    DISLIKED("İlgilenmiyorum")
}

fun filterLibrary(
    items: List<MediaUi>,
    filter: LibraryFilter,
    mediaType: String? = null
): List<MediaUi> = items
    .asSequence()
    .filter { mediaType == null || it.mediaType == mediaType }
    .filter { item ->
        when (filter) {
            LibraryFilter.ALL -> true
            LibraryFilter.HIDDEN -> item.specialStatus == WatchStatus.HIDDEN
            LibraryFilter.DISLIKED -> item.specialStatus == WatchStatus.DISLIKED
            else -> item.specialStatus == null && item.watchStatus == filter.name.lowercase()
        }
    }
    .sortedWith(compareByDescending<MediaUi> { it.updatedAt.orEmpty() }.thenBy { it.title.lowercase() })
    .toList()

fun searchLocal(items: List<MediaUi>, query: String): List<MediaUi> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    return items.filter { item ->
        item.title.contains(needle, ignoreCase = true) ||
            item.originalTitle?.contains(needle, ignoreCase = true) == true ||
            item.mediaId == needle
    }
}
