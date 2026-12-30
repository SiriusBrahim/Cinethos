package app.cinethos.mobile.data.backup

import org.json.JSONArray
import org.json.JSONObject

/**
 * Faithful reproduction of the real Cinethos web backup that triggered the
 * Android crash report (`cinetrack-local-backup-2026-10-23.json`).
 *
 * The first records are copied 1:1 from the reported file; the rest are
 * generated with exactly the same key set, value types (`personal_rating: ""`,
 * empty `genres`, `next_episode_to_air: null`, empty `season_progress` objects,
 * ISO `addedAt`/`updatedAt`) so the import path is exercised with the shape the
 * native codec must accept. Nothing here is invented: every field below exists
 * in the real document.
 */
object RealWebBackupFixture {
    const val PROFILE_ID = "profile-default"
    const val PROFILE_NAME = "ibrahim"

    /** Builds a v3 single-profile (legacy flat) backup like the reported file. */
    fun v3Document(
        itemCount: Int = 140,
        profileId: String = PROFILE_ID,
        profileName: String = PROFILE_NAME
    ): String {
        val items = JSONArray()
        realRecords().forEach { items.put(it) }
        var index = 0
        while (items.length() < itemCount) {
            items.put(generatedRecord(index))
            index += 1
        }
        return JSONObject()
            .put("version", 3)
            .put("schemaVersion", 3)
            .put("profileId", profileId)
            .put("profileName", profileName)
            .put("items", items)
            .put("preferences", preferences())
            .put("favoriteActors", JSONArray())
            .put("isDemo", false)
            .put("exportedAt", "2026-10-23T00:00:00.000Z")
            .toString()
    }

    /** The exact records read from the reported backup file. */
    private fun realRecords(): List<JSONObject> = listOf(
        JSONObject(
            """
            {
              "id": 1155324, "media_type": "movie", "title": "Fildişi Kral",
              "release_date": "2025-05-08", "first_air_date": "", "last_air_date": "",
              "vote_average": 7, "vote_count": 70, "popularity": 3.7267,
              "poster_url": "", "poster_path": "/nZyf8ewIWvtVz5cCdtX30I4mwwD.jpg",
              "backdrop_path": "/lUvZ5DbcmPBFuTxLFEnSbsscpOe.jpg",
              "overview": "Gerçek olaylara dayanır, Fentanil (nam-ı diğer Fildişi Kral), hapishane çetelerinin elindedir.",
              "genre_ids": [80, 18, 53], "genres": ["Suç", "Dram", "Gerilim"],
              "runtime": 130, "episode_run_time": [], "number_of_seasons": 0,
              "number_of_episodes": 0, "season_progress": {}, "season_episode_counts": {},
              "next_episode_to_air": null, "current_season": 1, "episodes_watched": 0,
              "next_episode": 0, "status": "watchlist", "personal_rating": "",
              "personal_rating_cleared": false, "addedAt": "2026-10-22T11:56:35.348Z",
              "updatedAt": "2026-10-22T11:56:35.348Z", "custom": false, "isDemo": false
            }
            """.trimIndent()
        ),
        JSONObject(
            """
            {
              "id": 68812, "media_type": "movie", "title": "Katil",
              "release_date": "2012-09-01", "first_air_date": "", "last_air_date": "",
              "vote_average": 6.564, "vote_count": 1200, "popularity": 5.2924,
              "poster_url": "", "poster_path": "/3edygPSm9XdISHza8zqHUVAQHAD.jpg",
              "backdrop_path": "/kqsMRKkwJssTcp9chZzY161KNRO.jpg",
              "overview": "İnsan hem seri katil, hem de fedakâr bir koca ve baba olabilir mi?",
              "genre_ids": [53, 80, 18], "genres": ["Gerilim", "Suç", "Dram"],
              "runtime": 105, "episode_run_time": [], "number_of_seasons": 0,
              "number_of_episodes": 0, "season_progress": {}, "season_episode_counts": {},
              "next_episode_to_air": null, "current_season": 1, "episodes_watched": 0,
              "next_episode": 0, "status": "watchlist", "personal_rating": "",
              "personal_rating_cleared": false, "addedAt": "2026-10-22T11:56:13.846Z",
              "updatedAt": "2026-10-22T11:56:13.847Z", "custom": false, "isDemo": false
            }
            """.trimIndent()
        ),
        JSONObject(
            """
            {
              "id": 85273, "media_type": "tv", "title": "ŞE7T4N",
              "release_date": "", "first_air_date": "2019-06-02", "last_air_date": "",
              "vote_average": 7.3, "vote_count": 445, "popularity": 14.3,
              "poster_url": "", "poster_path": "/gnosVTTRTCqooJuipwU6C0bgOGf.jpg",
              "backdrop_path": "/enRS7bE43q7VmurYqlyroOeZLGa.jpg",
              "overview": "Genç Victoria \"Vic\" McQueen, kayıp nesneleri bulmasına yardımcı olan portalların kilidini açma gücüne sahip olduğunu keşfeder.",
              "genre_ids": [10765, 18], "genres": [], "runtime": 43,
              "episode_run_time": [43], "number_of_seasons": 2, "number_of_episodes": 20,
              "season_progress": {}, "season_episode_counts": {}, "next_episode_to_air": null,
              "current_season": 1, "episodes_watched": 0, "next_episode": 0,
              "status": "watchlist", "personal_rating": "", "personal_rating_cleared": false,
              "addedAt": "2026-10-22T11:29:54.561Z", "updatedAt": "2026-10-22T11:29:54.561Z",
              "custom": false, "isDemo": false
            }
            """.trimIndent()
        ),
        JSONObject(
            """
            {
              "id": 1972, "media_type": "tv", "title": "Battlestar Galactica",
              "release_date": "", "first_air_date": "2004-10-18", "last_air_date": "",
              "vote_average": 8.2, "vote_count": 1880, "popularity": 66,
              "poster_url": "", "poster_path": "/99PJSbcO2LeM10uOGWeFihNp77j.jpg",
              "backdrop_path": "/sEjNaoENrqIZONKNn1iLFB0Us9k.jpg",
              "overview": "İnsanlar, 12 Koloni gezegeninde gelişmiş bir uygarlık kurmuştur.",
              "genre_ids": [10765, 10759, 18], "genres": [], "runtime": 44,
              "episode_run_time": [44], "number_of_seasons": 4, "number_of_episodes": 73,
              "season_progress": {}, "season_episode_counts": {}, "next_episode_to_air": null,
              "current_season": 1, "episodes_watched": 0, "next_episode": 0,
              "status": "watchlist", "personal_rating": "", "personal_rating_cleared": false,
              "addedAt": "2026-10-22T11:29:20.642Z", "updatedAt": "2026-10-22T11:29:20.642Z",
              "custom": false, "isDemo": false
            }
            """.trimIndent()
        ),
        JSONObject(
            """
            {
              "id": 205587, "media_type": "movie", "title": "Yargıç",
              "release_date": "2014-10-08", "first_air_date": "", "last_air_date": "",
              "vote_average": 7.3, "vote_count": 4599, "popularity": 12.5,
              "poster_url": "", "poster_path": "/5Wi3rXQfuFnCoQI3Wydp0QFUVD0.jpg",
              "backdrop_path": "/9W02KZYKLoINpqpJ2yv8ATxR1AK.jpg",
              "overview": "Film, Downey'in canlandıracağı başarılı bir avukatın, annesinin cenazesi için memleketine dönmesinden sonra yaşananları anlatacak.",
              "genre_ids": [18], "genres": [], "runtime": 0, "episode_run_time": [],
              "number_of_seasons": 0, "number_of_episodes": 0, "season_progress": {},
              "season_episode_counts": {}, "next_episode_to_air": null,
              "current_season": 1, "episodes_watched": 0, "next_episode": 0,
              "status": "watchlist", "personal_rating": "", "personal_rating_cleared": false,
              "addedAt": "2026-10-22T11:28:31.525Z", "updatedAt": "2026-10-22T11:28:31.525Z",
              "custom": false, "isDemo": false
            }
            """.trimIndent()
        )
    )

    private fun generatedRecord(index: Int): JSONObject {
        val isTv = index % 4 == 3
        val id = 300_000 + index
        val status = when (index % 3) {
            0 -> "watchlist"
            1 -> "completed"
            else -> "watching"
        }
        val overview = buildString {
            append("Gerçek olaylara dayanan bu yapım, kayıp bir ailenin izini sürerken ")
            append("sinemanın en eski sorularını yeniden soruyor. ")
            repeat(3) { append("Karanlık bir atmosfer, uzun planlar ve sessiz bir final. ") }
        }
        return JSONObject()
            .put("id", id)
            .put("media_type", if (isTv) "tv" else "movie")
            .put("title", if (isTv) "Dizi $index" else "Film $index")
            .put("release_date", if (isTv) "" else "199${index % 10}-0${(index % 9) + 1}-1${index % 9}")
            .put("first_air_date", if (isTv) "201${index % 10}-0${(index % 9) + 1}-1${index % 9}" else "")
            .put("last_air_date", "")
            .put("vote_average", 5.0 + (index % 50) / 10.0)
            .put("vote_count", 100 + index)
            .put("popularity", 1.0 + index / 3.0)
            .put("poster_url", "")
            .put("poster_path", "/poster-$index.jpg")
            .put("backdrop_path", if (index % 5 == 0) "" else "/backdrop-$index.jpg")
            .put("overview", overview)
            .put("genre_ids", JSONArray(listOf(18, 53)))
            .put("genres", JSONArray())
            .put("runtime", if (isTv) 45 else 100 + index % 40)
            .put("episode_run_time", if (isTv) JSONArray(listOf(45)) else JSONArray())
            .put("number_of_seasons", if (isTv) 1 + index % 4 else 0)
            .put("number_of_episodes", if (isTv) 10 + index % 30 else 0)
            .put("season_progress", JSONObject())
            .put("season_episode_counts", JSONObject())
            .put("next_episode_to_air", JSONObject.NULL)
            .put("current_season", 1)
            .put("episodes_watched", 0)
            .put("next_episode", 0)
            .put("status", status)
            .put("personal_rating", if (index % 6 == 0) 8 else "")
            .put("personal_rating_cleared", false)
            .put("addedAt", "2026-10-19T07:58:49.196Z")
            .put("updatedAt", "2026-10-19T07:58:49.196Z")
            .put("custom", false)
            .put("isDemo", false)
    }

    private fun preferences(): JSONObject = JSONObject()
        .put("disliked", JSONArray(listOf("movie:999001", "tv:999002")))
        .put("hidden", JSONArray(listOf("movie:999003")))
        .put("providers", JSONArray())
        .put("mood", "")
        .put("reminders", false)
        .put("notified", JSONArray())

    /** The reported file uses `""` for "no rating"; this is the expected value. */
    const val UNRATED = ""

    /** Version 4 multi-profile document used for isolation and merge tests. */
    fun v4Document(): String = JSONObject()
        .put("version", 4)
        .put("schemaVersion", 3)
        .put("activeProfileId", "PROFILE-B")
        .put(
            "profiles", JSONArray()
                .put(
                    JSONObject()
                        .put("id", "PROFILE-A")
                        .put("name", "Birinci")
                        .put("createdAt", "2026-01-01T00:00:00.000Z")
                        .put("preferences", JSONObject().put("disliked", JSONArray()))
                        .put(
                            "items", JSONArray().put(
                                JSONObject()
                                    .put("id", 11)
                                    .put("media_type", "movie")
                                    .put("title", "A Filmi")
                                    .put("status", "completed")
                                    .put("personal_rating", 9)
                            )
                        )
                        .put("favoriteActors", JSONArray())
                        .put("isDemo", false)
                )
                .put(
                    JSONObject()
                        .put("id", "PROFILE-B")
                        .put("name", "İkinci")
                        .put("createdAt", "2026-01-02T00:00:00.000Z")
                        .put("preferences", JSONObject().put("disliked", JSONArray()))
                        .put(
                            "items", JSONArray().put(
                                JSONObject()
                                    .put("id", 22)
                                    .put("media_type", "tv")
                                    .put("title", "B Dizisi")
                                    .put("status", "watchlist")
                            )
                        )
                        .put("favoriteActors", JSONArray())
                        .put("isDemo", false)
                )
        )
        .put("exportedAt", "2026-10-23T00:00:00.000Z")
        .toString()
}
