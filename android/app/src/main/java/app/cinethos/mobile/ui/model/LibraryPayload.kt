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
    payload.put("release_date", if (isMovie) year?.let { "$it-01-01" } ?: "" else "")
    payload.put("first_air_date", if (isMovie) "" else year?.let { "$it-01-01" } ?: "")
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
    payload.put("cast", JSONArray().also { array ->
        cast.take(12).forEach { person ->
            array.put(
                JSONObject()
                    .put("name", person.name)
                    .put("character", person.character ?: "")
            )
        }
    })
    payload.put("source", "android")
    return payload.toString()
}

/** Gizle/ilgilenmiyorum durumunu değiştirmek için gereken minimal anahtar. */
fun MediaUi.toLibraryKey(): String = "$mediaType:$mediaId"
