package app.cinethos.mobile.ui.model

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.domain.library.EffectiveItemStateResolver
import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.domain.library.ItemPreferences
import app.cinethos.mobile.domain.library.ItemTimestamps
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSeason
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * UI-facing media model. Room entities and JSON payloads never leak into
 * composables; this mapper is the single place where legacy backup fields are
 * interpreted for presentation.
 *
 * Faz 2 kart sözleşmesi: kişisel puan, türler, yayın tarihi/yılı, runtime ve
 * dizi sezon/bölüm ilerlemesi alanları gerçek payload'dan gelir; alan yoksa
 * `null`/boş kalır ve kartta gösterilmez (uydurma değer üretilmez).
 */
data class CastUi(
    val name: String,
    val character: String?
)

data class CrewUi(
    val name: String,
    val job: String?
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
    val genreIds: List<Int> = emptyList(),
    /** `release_date` / `first_air_date` (YYYY-MM-DD). Yoksa null. */
    val airDate: String? = null,
    /** Dizinin toplam bölüm sayısı (payload `number_of_episodes`). */
    val numberOfEpisodes: Int? = null,
    /** İzlenen bölüm sayısı; `season_progress` toplamından türetilir. */
    val episodesWatched: Int? = null,
    /** Sezon numarası → izlenen bölüm sayısı (payload `season_progress`). */
    val seasonProgress: Map<Int, Int> = emptyMap(),
    /**
     * Sezon → izlenmiş bölüm numaraları (payload `watched_episodes`). Web
     * yedeğinden gelen kayıtlarda bulunur; boşsa alan yoktur ve üretilmez.
     */
    val watchedEpisodes: Map<Int, List<Int>> = emptyMap(),
    /** Aktif sezon (payload `current_season`). */
    val currentSeason: Int? = null,
    /** Kullanıcının el ile eklediği içerik (payload `custom`). */
    val isCustom: Boolean = false,
    /**
     * Faz 4 sıralama sözleşmesi: kaydın ilk eklenme anı (epoch ms). Payload
     * `addedAt`/`added_at`/`firstAddedAt` alanlarından gelir; yoksa null.
     */
    val addedAtMs: Long? = null,
    /** Son etkileşim anı (A4 zaman damgalarının en yenisi); yoksa null. */
    val activityAtMs: Long? = null,
    /** Yönetmen/yazar gibi ekip üyeleri (TMDB `credits.crew`). */
    val crew: List<CrewUi> = emptyList(),
    /** TMDB detay künyesi; yoksa boş kalır ve arayüzde gösterilmez. */
    val countries: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val productionCompanies: List<String> = emptyList(),
    val createdBy: List<String> = emptyList(),
    val lastAirDate: String? = null,
    val seasons: List<MediaSeason> = emptyList()
) {
    /** Yönetmen adları; TMDB `crew` içinden türetilir. */
    val directorNames: List<String>
        get() = crew.filter { it.job.equals("Director", ignoreCase = true) }
            .map { it.name }
            .filter { it.isNotBlank() }
            .distinct()
    val isMovie: Boolean get() = mediaType == "movie"
    val typeLabel: String get() = if (isMovie) "Film" else "Dizi"
    val effectiveStatus: String get() = specialStatus ?: watchStatus

    /** Gizleme/ilgilenmeme bayrakları; etkin durum çözümleyicisiyle aynı kaynak. */
    val itemPreferences: ItemPreferences
        get() = ItemPreferences(
            hidden = specialStatus == WatchStatus.HIDDEN,
            disliked = specialStatus == WatchStatus.DISLIKED
        )

    /** HTML `item-effective-state` sonucu (kütüphanede olması + tercihler). */
    fun effectiveState(inLibrary: Boolean = true): app.cinethos.mobile.domain.library.EffectiveItemStateResult =
        EffectiveItemStateResolver.resolve(inLibrary, itemPreferences)
    val posterUrl: String? get() = tmdbImageUrl(posterPath, "w342")
    val backdropUrl: String? get() = tmdbImageUrl(backdropPath, "w780")
    val displayYear: String? get() = year?.takeIf { it.isNotBlank() }
    val scoreText: String? get() = voteAverage?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.1f", it) }

    /** Kişisel puan; 0 ve altı "puan verilmedi" sayılır (web ile aynı). */
    val personalRatingText: String?
        get() = personalRating?.takeIf { it > 0 }?.let {
            "${if (it % 1.0 == 0.0) it.toInt().toString() else String.format(java.util.Locale.US, "%.1f", it)}/10"
        }

    /** İlk iki tür; veri yoksa null. */
    val genreText: String?
        get() = genres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(2)
            .takeIf { it.isNotEmpty() }?.joinToString(", ")

    /** Film süresi; veri yoksa null. */
    val runtimeText: String?
        get() = runtimeMinutes?.takeIf { it > 0 }?.let { "$it dk" }

    /** "2014" veya dizi için "2014" (tek yıl biliniyorsa). */
    val dateLabel: String?
        get() = displayYear ?: airDate?.take(4)?.takeIf { it.length == 4 }

    /** Dizi ilerlemesi yalnızca gerçek veri varsa üretilir. */
    val hasEpisodeProgress: Boolean
        get() = !isMovie && (episodesWatched ?: 0) > 0

    /** İzlenen/toplam bölüm; toplam bilinmiyorsa yalnızca izlenen döner. */
    val progressLabel: String?
        get() {
            if (!hasEpisodeProgress) return null
            val watched = episodesWatched ?: 0
            val season = currentSeason?.takeIf { it > 0 }
            val seasonText = season?.let { "S$it · " } ?: ""
            val total = numberOfEpisodes?.takeIf { it > 0 }
            return if (total != null) {
                "$seasonText$watched/$total bölüm · %${progressPercent ?: 0}"
            } else {
                "${seasonText}$watched bölüm"
            }
        }

    val progressPercent: Int?
        get() {
            val watched = episodesWatched ?: return null
            val total = numberOfEpisodes?.takeIf { it > 0 } ?: return null
            return ((watched.toDouble() / total) * 100).toInt().coerceIn(0, 100)
        }
}

/** TMDB detay yanıtını ekrandaki kayda işler; özet alanları korunur. */
fun MediaUi.withDetails(details: MediaDetails): MediaUi = copy(
    title = details.title.ifBlank { title },
    year = details.year?.toString() ?: year,
    overview = details.overview.ifBlank { overview },
    posterPath = details.posterUrl ?: posterPath,
    backdropPath = details.backdropUrl ?: backdropPath,
    voteAverage = details.voteAverage ?: voteAverage,
    genres = details.genres.ifEmpty { genres },
    cast = details.cast.map { CastUi(it.name, it.character) }.ifEmpty { cast },
    crew = details.crew.map { CrewUi(it.name, it.job) }.ifEmpty { crew },
    runtimeMinutes = details.runtimeMinutes ?: runtimeMinutes,
    seasonCount = details.seasonCount ?: seasonCount,
    numberOfEpisodes = details.numberOfEpisodes ?: numberOfEpisodes,
    originalTitle = details.originalTitle ?: originalTitle,
    tagline = details.tagline ?: tagline,
    releaseStatus = details.status ?: releaseStatus,
    airDate = details.firstAirDate
        ?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
        ?: airDate,
    countries = details.countries.ifEmpty { countries },
    languages = details.languages.ifEmpty { languages },
    productionCompanies = details.productionCompanies.ifEmpty { productionCompanies },
    createdBy = details.createdBy.ifEmpty { createdBy },
    lastAirDate = details.lastAirDate ?: lastAirDate,
    seasons = details.seasons.ifEmpty { seasons }
)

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
    val crewArray = payload.optJSONObject("credits")?.optJSONArray("crew")
        ?: payload.optJSONArray("crew")
    val crew = buildList {
        if (crewArray != null) {
            for (index in 0 until minOf(crewArray.length(), 15)) {
                val person = crewArray.optJSONObject(index) ?: continue
                val name = person.optString("name").trim()
                if (name.isNotEmpty()) {
                    add(CrewUi(name, person.optString("job").ifBlank { null }))
                }
            }
        }
    }
    val seasonProgress = payload.optJSONObject("season_progress").toSeasonCounts()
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
        posterPath = payload.firstString("poster_path", "posterPath", "poster", "poster_url"),
        backdropPath = payload.firstString("backdrop_path", "backdropPath"),
        voteAverage = payload.optDouble("vote_average", 0.0).takeIf { it > 0 },
        genres = genres,
        cast = cast,
        crew = crew,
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
        }.orEmpty(),
        airDate = payload.firstString("release_date", "first_air_date")
            ?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) },
        numberOfEpisodes = payload.optInt("number_of_episodes", 0).takeIf { it > 0 },
        episodesWatched = seasonProgress.values.sum().takeIf { it > 0 },
        seasonProgress = seasonProgress,
        watchedEpisodes = payload.optJSONObject("watched_episodes").toWatchedEpisodeMarks(),
        currentSeason = payload.optInt("current_season", 0).takeIf { it > 0 }
            ?: seasonProgress.keys.maxOrNull(),
        isCustom = payload.optBoolean("custom", false),
        countries = payload.firstArray("production_countries_names", "countries").toNames(),
        languages = payload.firstArray("spoken_languages_names", "languages").toNames(),
        productionCompanies = payload.firstArray("production_companies_names", "production_companies").toNames(),
        createdBy = payload.firstArray("created_by_names", "created_by").toNames(),
        lastAirDate = payload.firstString("last_air_date")
            ?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) },
        addedAtMs = ItemTimestamps.addedMs(this),
        activityAtMs = ItemTimestamps.effectiveMs(this)
    )
}

/** `{ "1": 8, "2": 3 }` veya `[]` biçimini güvenli okur. */
private fun JSONObject?.toSeasonCounts(): Map<Int, Int> {
    if (this == null) return emptyMap()
    val result = mutableMapOf<Int, Int>()
    val keys = keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val season = key.toIntOrNull()?.takeIf { it >= 1 } ?: continue
        val count = optInt(key, 0)
        if (count > 0) result[season] = count
    }
    return result.toSortedMap()
}

/** `{ "1": [1,2,3] }` biçimini güvenli okur; bozuk girdi atlanır. */
private fun JSONObject?.toWatchedEpisodeMarks(): Map<Int, List<Int>> {
    if (this == null) return emptyMap()
    val result = mutableMapOf<Int, List<Int>>()
    val keys = keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val season = key.toIntOrNull()?.takeIf { it >= 1 } ?: continue
        val array = optJSONArray(key) ?: continue
        val marks = buildList {
            for (index in 0 until array.length()) {
                val episode = array.optInt(index, 0)
                if (episode > 0) add(episode)
            }
        }.distinct().sorted()
        if (marks.isNotEmpty()) result[season] = marks
    }
    return result.toSortedMap()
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

/**
 * HTML `listStatus` sözleşmesi: dört izleme listesi + gizlenen/ilgilenilmeyen
 * ve yayın tarihi bugünden ileri olanlar ("yaklaşanlar").
 */
enum class LibraryFilter(val label: String) {
    ALL("Tümü"),
    WATCHLIST("İzleyeceğim"),
    WATCHING("İzliyorum"),
    COMPLETED("İzledim"),
    UPCOMING("Yaklaşanlar"),
    HIDDEN("Gizlenen"),
    DISLIKED("İlgilenmiyorum")
}

fun filterLibrary(
    items: List<MediaUi>,
    filter: LibraryFilter,
    mediaType: String? = null,
    today: LocalDate = LocalDate.now()
): List<MediaUi> {
    val filtered = items
        .asSequence()
        .filter { mediaType == null || it.mediaType == mediaType }
        .filter { item ->
            when (filter) {
                LibraryFilter.ALL -> true
                // Gizleme/ilgilenmeme kaydı silmez; web bu kayıtları izleme
                // listelerinde tutar ama ayrı tercih listelerinde de gösterir.
                LibraryFilter.HIDDEN -> item.specialStatus == WatchStatus.HIDDEN
                LibraryFilter.DISLIKED -> item.specialStatus == WatchStatus.DISLIKED
                LibraryFilter.UPCOMING -> item.airDate != null && item.airDate >= today.toString()
                // Watch status and special preference are independent: a completed
                // title can also be disliked/hidden and remains in both lists.
                else -> item.watchStatus == filter.name.lowercase()
            }
        }
        .toList()
    // Yaklaşanlar yayın tarihine göre artan kalır (HTML ile aynı); diğer
    // listeler varsayılan sıralama sözleşmesini kullanır.
    return if (filter == LibraryFilter.UPCOMING) {
        filtered.sortedWith(
            compareBy<MediaUi> { it.airDate.orEmpty() }.thenBy { it.title.lowercase() }
        )
    } else {
        sortLibrary(filtered, LibrarySort.DEFAULT)
    }
}

/** HTML `computeListCounts` karşılığı: tek geçişte tüm liste sayaçları. */
data class LibraryListCounts(
    val all: Int,
    val watching: Int,
    val watchlist: Int,
    val completed: Int,
    val upcoming: Int
)

fun libraryListCounts(
    items: List<MediaUi>,
    mediaType: String? = null,
    today: LocalDate = LocalDate.now()
): LibraryListCounts {
    var all = 0
    var watching = 0
    var watchlist = 0
    var completed = 0
    var upcoming = 0
    items.forEach { item ->
        if (mediaType != null && item.mediaType != mediaType) return@forEach
        all++
        when (item.watchStatus) {
            WatchStatus.WATCHING -> watching++
            WatchStatus.WATCHLIST -> watchlist++
            WatchStatus.COMPLETED -> completed++
        }
        if (item.airDate != null && item.airDate >= today.toString()) upcoming++
    }
    return LibraryListCounts(all, watching, watchlist, completed, upcoming)
}

fun searchLocal(items: List<MediaUi>, query: String): List<MediaUi> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    return items.filter { item ->
        item.title.contains(needle, ignoreCase = true) ||
            item.originalTitle?.contains(needle, ignoreCase = true) == true ||
            item.mediaId == needle
    }
}
