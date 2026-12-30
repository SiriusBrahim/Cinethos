package app.cinethos.mobile.domain.catalog

/**
 * TMDB tür kimliklerinin Türkçe adları.
 *
 * Keşfet filtresi istemci tarafında çalışır (HTML `matchesSelectedGenre` gibi):
 * yüklenen kayıtların `genre_ids` alanı bu adlarla eşleştirilir. Ek bir TMDB
 * isteği gerekmez; bilinmeyen kimlik listelenmez.
 */
object TmdbGenres {

    private val movieGenres = mapOf(
        28 to "Aksiyon",
        12 to "Macera",
        16 to "Animasyon",
        35 to "Komedi",
        80 to "Suç",
        99 to "Belgesel",
        18 to "Dram",
        10751 to "Aile",
        14 to "Fantastik",
        36 to "Tarih",
        27 to "Korku",
        10402 to "Müzik",
        9648 to "Gizem",
        10749 to "Romantik",
        878 to "Bilim Kurgu",
        10770 to "TV Film",
        53 to "Gerilim",
        10752 to "Savaş",
        37 to "Vahşi Batı"
    )

    private val tvGenres = mapOf(
        10759 to "Aksiyon & Macera",
        16 to "Animasyon",
        35 to "Komedi",
        80 to "Suç",
        99 to "Belgesel",
        18 to "Dram",
        10751 to "Aile",
        10762 to "Çocuk",
        9648 to "Gizem",
        10763 to "Haber",
        10764 to "Reality",
        10765 to "Bilim Kurgu & Fantastik",
        10766 to "Pembe Dizi",
        10767 to "Talk",
        10768 to "Savaş & Politika",
        37 to "Vahşi Batı"
    )

    fun label(genreId: Int, mediaType: String?): String? =
        if (mediaType == "tv") tvGenres[genreId] ?: movieGenres[genreId]
        else movieGenres[genreId] ?: tvGenres[genreId]
}
