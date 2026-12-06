package app.cinethos.mobile.ui.model

import java.util.Locale
import java.util.UUID

/**
 * Kullanıcının el ile eklediği içerik (HTML `AddCustomModal` sözleşmesi).
 *
 * Doğrulama kuralları web ile aynıdır:
 *  - başlık zorunlu (kırpılmış, en fazla 120 karakter),
 *  - poster adresi verilmişse **HTTPS** olmalı,
 *  - yıl 1888–2100 aralığında olmalı,
 *  - puan 0–10 aralığında olmalı.
 *
 * Alanlar serbest metin olarak taşınır; boş alan "veri yok" demektir ve
 * karta uydurma değer yazılmaz.
 */
data class CustomItemDraft(
    val title: String = "",
    val mediaType: String = "movie",
    val year: String = "",
    val rating: String = "",
    val posterUrl: String = "",
    val status: String = WatchStatus.WATCHLIST,
    /** Düzenlemede korunan kimlik; yeni kayıtta null. */
    val mediaId: String? = null
) {
    fun validate(): List<CustomItemError> {
        val errors = mutableListOf<CustomItemError>()
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            errors += CustomItemError(CustomItemField.TITLE, "Başlık zorunludur.")
        } else if (cleanTitle.length > 120) {
            errors += CustomItemError(CustomItemField.TITLE, "Başlık en fazla 120 karakter olabilir.")
        }
        if (year.isNotBlank()) {
            val parsed = year.trim().toIntOrNull()
            if (parsed == null || parsed !in 1888..2100) {
                errors += CustomItemError(CustomItemField.YEAR, "Yıl 1888–2100 arasında olmalıdır.")
            }
        }
        if (rating.isNotBlank()) {
            val parsed = rating.trim().replace(',', '.').toDoubleOrNull()
            if (parsed == null || parsed !in 0.0..10.0) {
                errors += CustomItemError(CustomItemField.RATING, "Puan 0–10 arasında olmalıdır.")
            }
        }
        val poster = posterUrl.trim()
        if (poster.isNotEmpty()) {
            if (!poster.startsWith("https://", ignoreCase = true) || poster.length < 9) {
                errors += CustomItemError(
                    CustomItemField.POSTER,
                    "Poster adresi HTTPS olmalıdır."
                )
            }
        }
        if (mediaType != "movie" && mediaType != "tv") {
            errors += CustomItemError(CustomItemField.TYPE, "İçerik türü Film veya Dizi olmalıdır.")
        }
        if (status !in WatchStatus.trackable) {
            errors += CustomItemError(CustomItemField.STATUS, "Geçersiz izleme durumu.")
        }
        return errors
    }

    fun isValid(): Boolean = validate().isEmpty()

    /**
     * Kaydı yazar. Düzenlemede [existing] verilir; kimlik, kişisel puan ve
     * gizleme/ilgilenmeme tercihleri korunur.
     */
    fun toMediaUi(
        profileId: String,
        existing: MediaUi? = null,
        idFactory: () -> String = { "custom-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(5)}" }
    ): MediaUi {
        val cleanTitle = title.trim()
        val id = existing?.mediaId ?: mediaId ?: idFactory()
        val cleanYear = year.trim().takeIf { candidate ->
            candidate.toIntOrNull()?.let { it in 1888..2100 } == true
        }
        return MediaUi(
            key = "$mediaType:$id",
            profileId = profileId,
            mediaType = mediaType,
            mediaId = id,
            title = cleanTitle,
            originalTitle = existing?.originalTitle,
            year = cleanYear,
            overview = existing?.overview.orEmpty(),
            tagline = existing?.tagline,
            posterPath = posterUrl.trim().ifBlank { null },
            backdropPath = existing?.backdropPath,
            voteAverage = rating.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..10.0 },
            genres = existing?.genres.orEmpty(),
            cast = existing?.cast.orEmpty(),
            runtimeMinutes = existing?.runtimeMinutes,
            seasonCount = existing?.seasonCount,
            watchStatus = status,
            personalRating = existing?.personalRating,
            specialStatus = existing?.specialStatus,
            updatedAt = existing?.updatedAt,
            releaseStatus = existing?.releaseStatus,
            genreIds = existing?.genreIds.orEmpty(),
            airDate = cleanYear?.let { String.format(Locale.US, "%s-01-01", it) },
            numberOfEpisodes = existing?.numberOfEpisodes,
            episodesWatched = existing?.episodesWatched,
            seasonProgress = existing?.seasonProgress.orEmpty(),
            currentSeason = existing?.currentSeason,
            isCustom = true
        )
    }

    companion object {
        /** Mevcut özel kaydı düzenleme formuna dönüştürür. */
        fun from(item: MediaUi): CustomItemDraft = CustomItemDraft(
            title = item.title,
            mediaType = item.mediaType,
            year = item.displayYear.orEmpty(),
            rating = item.voteAverage?.takeIf { it > 0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
            }.orEmpty(),
            posterUrl = item.posterPath.orEmpty(),
            status = item.watchStatus.ifBlank { WatchStatus.WATCHLIST },
            mediaId = item.mediaId
        )
    }
}

enum class CustomItemField {
    TITLE,
    TYPE,
    YEAR,
    RATING,
    POSTER,
    STATUS
}

data class CustomItemError(val field: CustomItemField, val message: String)
