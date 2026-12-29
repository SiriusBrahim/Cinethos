package app.cinethos.mobile.ui.model

import app.cinethos.mobile.core.network.TmdbConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Poster ve arka plan URL sözleşmesi; boş veya eksik yolda URL üretilmez. */
class MediaImageUrlTest {
    @Test
    fun blankOrMissingPathProducesNoUrl() {
        assertNull(tmdbImageUrl(null, "w342"))
        assertNull(tmdbImageUrl("", "w342"))
        assertNull(tmdbImageUrl("   ", "w342"))
    }

    @Test
    fun relativePathIsMappedToTheRequestedSize() {
        assertEquals(
            "https://image.tmdb.org/t/p/w342/abc.jpg",
            tmdbImageUrl("/abc.jpg", "w342")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w780/abc.jpg",
            tmdbImageUrl("abc.jpg", "w780")
        )
    }

    @Test
    fun absoluteUrlIsKeptAsIs() {
        val url = "https://image.tmdb.org/t/p/w500/abc.jpg"
        assertEquals(url, tmdbImageUrl(url, "w342"))
    }

    @Test
    fun configMapsPosterAndBackdropSizes() {
        val config = TmdbConfig(
            apiKey = "",
            readToken = "",
            baseUrl = "",
            imageBaseUrl = "https://image.tmdb.org/t/p/",
            keylessProxy = false
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w500/abc.jpg",
            config.posterUrl("/abc.jpg")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w780/abc.jpg",
            config.posterUrl("/abc.jpg", size = "w780")
        )
        assertNull(config.posterUrl(null))
    }
}
