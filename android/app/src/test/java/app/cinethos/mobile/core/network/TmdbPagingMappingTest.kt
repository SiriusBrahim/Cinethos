package app.cinethos.mobile.core.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pure mapping tests: TMDB payload shape -> stable domain contract. */
class TmdbPagingMappingTest {
    private val config = TmdbConfig(
        apiKey = "test-key",
        readToken = "",
        baseUrl = "https://example.invalid/3/",
        imageBaseUrl = "https://image.example/t/p/"
    )
    private val mapper = TmdbMapper(config)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun `search page maps movie and tv with years and poster urls`() {
        val dto = json.decodeFromString(
            TmdbPageDto.serializer(),
            """
            {
              "page": 2,
              "total_pages": 5,
              "total_results": 120,
              "results": [
                {"id": 550, "media_type": "movie", "title": "Dövüş Kulübü", "release_date": "1999-10-15",
                 "overview": "Anlatıcı...", "poster_path": "/abc.jpg", "vote_average": 8.4, "vote_count": 25000,
                 "popularity": 61.2, "genre_ids": [18, 53]},
                {"id": 1399, "media_type": "tv", "name": "Taht Oyunları", "first_air_date": "2011-04-17",
                 "poster_path": null, "vote_average": 8.4, "genre_ids": [10765]},
                {"id": 99, "media_type": "person", "name": "Bir Kişi"}
              ]
            }
            """.trimIndent()
        )

        val page = mapper.page(dto)
        assertEquals(2, page.page)
        assertEquals(5, page.totalPages)
        assertEquals(2, page.items.size)
        val movie = page.items.first()
        assertEquals(550L, movie.id)
        assertEquals("movie", movie.mediaType)
        assertEquals(1999, movie.year)
        assertEquals("https://image.example/t/p/w500/abc.jpg", movie.posterUrl)
        val series = page.items.last()
        assertEquals("tv", series.mediaType)
        assertEquals(2011, series.year)
        assertNull(series.posterUrl)
    }

    @Test
    fun `discover without media_type falls back to the requested type`() {
        val dto = json.decodeFromString(
            TmdbPageDto.serializer(),
            """{"page":1,"total_pages":1,"total_results":1,"results":[{"id":7,"title":"Film","release_date":"2021-01-01"}]}"""
        )
        val page = mapper.page(dto, fallbackMediaType = "movie")
        assertEquals("movie", page.items.single().mediaType)
        assertEquals("Film", page.items.single().title)
    }

    @Test
    fun `last page is detected from total_pages`() {
        val dto = json.decodeFromString(
            TmdbPageDto.serializer(),
            """{"page":3,"total_pages":3,"total_results":60,"results":[]}"""
        )
        val page = mapper.page(dto, fallbackMediaType = "tv")
        assertEquals(3, page.page)
        assertEquals(3, page.totalPages)
        assertEquals(0, page.items.size)
    }

    @Test
    fun `details map genres cast and similar items`() {
        val dto = json.decodeFromString(
            TmdbDetailsDto.serializer(),
            """
            {
              "id": 550, "title": "Dövüş Kulübü", "release_date": "1999-10-15", "runtime": 139,
              "poster_path": "/p.jpg", "backdrop_path": "/b.jpg", "vote_average": 8.4, "vote_count": 25000,
              "genres": [{"id": 18, "name": "Dram"}],
              "credits": {"cast": [{"id": 1, "name": "Oyuncu", "character": "Rol", "order": 0}], "crew": []},
              "similar": {"page": 1, "total_pages": 1, "results": [{"id": 2, "title": "Benzer", "release_date": "2001-01-01"}]},
              "recommendations": {"page": 1, "total_pages": 1, "results": [{"id": 3, "title": "Önerilen", "release_date": "2002-02-02"}]}
            }
            """.trimIndent()
        )
        val details = mapper.details(dto, "movie")
        assertEquals("Dövüş Kulübü", details.title)
        assertEquals(1999, details.year)
        assertEquals(139, details.runtimeMinutes)
        assertEquals(listOf("Dram"), details.genres)
        assertEquals("Oyuncu", details.cast.single().name)
        assertEquals("Benzer", details.similar.single().title)
        assertEquals("movie", details.similar.single().mediaType)
        assertEquals("Önerilen", details.recommended.single().title)
        assertEquals(
            "https://image.example/t/p/w780/b.jpg",
            details.backdropUrl
        )
    }
}
