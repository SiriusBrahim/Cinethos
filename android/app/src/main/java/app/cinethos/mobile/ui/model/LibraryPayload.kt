package app.cinethos.mobile.ui.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Bir [MediaUi]'yi web yedeğiyle uyumlu `SavedItem` JSON'una çevirir.
 *
 * Alan adları web `normalizeSavedItem` çıktısıyla birebirdir (`media_type`,
 * `release_date`, `genre_ids`, `personal_rating`, `season_progress` ...), böylece
 * Android'de eklenen kayıt web sürümüne aktarıldığında da okunur. Bilinmeyen
 * alan eklenmez ve mevcut yedek biçimi değişmez.
 */
fun MediaUi.toLibraryPayload(): String {
    val payload = JSONObject()
    payload.put("id", mediaId.toLongOrNull() ?: mediaId)
    payload.put("media_type", mediaType)
    payload.put("title", title)
    payload.put("name", title)
    val exactDate = airDate?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
    val dateValue = exactDate ?: year?.let { "$it-01-01" } ?: ""
    payload.put("release_date", if (isMovie) dateValue else "")
    payload.put("first_air_date", if (isMovie) "" else dateValue)
    payload.put("year", year ?: "")
    payload.put("overview", overview)
    payload.put("tagline", tagline ?: "")
    payload.put("poster_path", posterPath ?: "")
    payload.put("backdrop_path", backdropPath ?: "")
    payload.put("vote_average", voteAverage ?: 0.0)
    payload.put("genres", JSONArray(genres))
    payload.put("genre_ids", JSONArray(genreIds))
    payload.put("status", watchStatus.ifBlank { WatchStatus.WATCHLIST })
    payload.put("personal_rating", personalRating ?: JSONObject.NULL)
    payload.put("season_progress", JSONObject())
    // Kaydetme yolunda TMDB detay yanıtından gelen toplam bölüm sayısı yazılır.
    // Böylece Android'de eklenen dizi de son bölümde `completed` olur. Değer
    // bilinmiyorsa alan eklenmez ve mevcut yedek biçimi değişmez.
    numberOfEpisodes?.takeIf { it > 0 }?.let { payload.put("number_of_episodes", it) }
    payload.put("cast", JSONArray().also { array ->
        cast.take(12).forEach { person ->
            array.put(
                JSONObject()
                    .put("name", person.name)
                    .put("character", person.character ?: "")
            )
        }
    })
    // TMDB detay künyesi: yalnız gerçek veri varsa eklenir; mevcut alanlar ve
    // yedek biçimi bozulmaz.
    originalTitle?.trim()?.takeIf { it.isNotEmpty() && it != title }?.let { value ->
        payload.put(if (isMovie) "original_title" else "original_name", value)
    }
    tagline?.trim()?.takeIf { it.isNotEmpty() }?.let { payload.put("tagline", it) }
    if (countries.isNotEmpty()) payload.put("production_countries_names", JSONArray(countries))
    if (languages.isNotEmpty()) payload.put("spoken_languages_names", JSONArray(languages))
    if (productionCompanies.isNotEmpty()) {
        payload.put("production_companies_names", JSONArray(productionCompanies))
    }
    if (createdBy.isNotEmpty()) payload.put("created_by_names", JSONArray(createdBy))
    lastAirDate?.takeIf { it.isNotBlank() }?.let { payload.put("last_air_date", it) }
    if (crew.isNotEmpty()) {
        payload.put("crew", JSONArray().also { array ->
            crew.take(20).forEach { person ->
                array.put(
                    JSONObject()
                        .put("name", person.name)
                        .put("job", person.job ?: "")
                )
            }
        })
        crew.filter { it.job.equals("Director", ignoreCase = true) && it.name.isNotBlank() }
            .map { it.name }.distinct().takeIf { it.isNotEmpty() }?.let { directors ->
                payload.put("directors", JSONArray(directors))
            }
    }
    payload.put("source", "android")
    // HTML özel içerik sözleşmesi: `custom` bayrağı ve `poster_url` alanı.
    // Yalnızca el ile eklenen kayıtlarda yazılır; mevcut yedek biçimi değişmez.
    if (isCustom) {
        payload.put("custom", true)
        payload.put("poster_url", posterPath ?: "")
    }
    if (seasonProgress.isNotEmpty()) {
        payload.put(
            "season_progress",
            JSONObject().also { seasons ->
                seasonProgress.forEach { (season, count) -> seasons.put(season.toString(), count) }
            }
        )
    }
    return payload.toString()
}

/** Gizle/ilgilenmiyorum durumunu değiştirmek için gereken minimal anahtar. */
fun MediaUi.toLibraryKey(): String = "$mediaType:$mediaId"
