package app.cinethos.mobile.domain.recommendation

import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.max
import kotlin.math.min

/**
 * Builds the taste profile used by [RecommendationScoring] from the profile's
 * own saved items.
 *
 * Ported from the canonical signal rules (`getUserSignalV3`,
 * `signalDecay`, `normalizeUserRating`):
 *  - disliked items contribute -0.8 with weight 1.0 and a 730-day half-life,
 *  - rated items contribute the normalized rating, weighted by status
 *    (completed 2.5, watching 1.6, watchlist 0.35), 730-day half-life,
 *  - unrated completed/watching/watchlist contribute 0.4/0.2/0.2 with the same
 *    weights and a 365-day half-life.
 *
 * Hidden and explicitly disliked keys are removed before any aggregation, so a
 * profile can never be influenced by content it asked not to see.
 */
object TasteProfileBuilder {

    data class PreferencesSignals(
        val hidden: Set<String> = emptySet(),
        val disliked: Set<String> = emptySet(),
        val mood: String = ""
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    fun preferencesFromJson(raw: String?): PreferencesSignals {
        if (raw.isNullOrBlank()) return PreferencesSignals()
        return try {
            val root = json.parseToJsonElement(raw) as? JsonObject ?: return PreferencesSignals()
            PreferencesSignals(
                hidden = stringSet(root["hidden"]),
                disliked = stringSet(root["disliked"]),
                mood = (root["mood"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            )
        } catch (_: Exception) {
            PreferencesSignals()
        }
    }

    fun build(
        items: List<SavedItemEntity>,
        preferences: PreferencesSignals,
        nowMs: Long = System.currentTimeMillis()
    ): TasteProfileV3 {
        val excluded = preferences.hidden + preferences.disliked
        val genreAccumulator = mutableMapOf<Int, Accumulator>()
        val keywordAccumulator = mutableMapOf<String, Accumulator>()
        val actorAccumulator = mutableMapOf<Long, MutableList<Pair<Double, Set<Int>>>>()
        val directorAccumulator = mutableMapOf<Long, Accumulator>()
        val coOccurred = mutableSetOf<String>()
        val lovedTokens = mutableSetOf<String>()
        val lovedFranchises = mutableSetOf<Long>()
        val lovedItems = mutableListOf<LovedSimilarity.LovedItemFeatures>()
        var movieWeight = 0.0
        var tvWeight = 0.0

        for (entity in items) {
            if (entity.status == "hidden") continue
            if ("${entity.mediaType}:${entity.mediaId}" in excluded) continue
            val signals = ItemSignals.parse(entity) ?: continue
            if (signals.mediaKey in excluded) continue

            val contribution = contributionFor(signals, nowMs) ?: continue
            val magnitude = contribution.first * contribution.second * contribution.third
            if (magnitude == 0.0) continue

            if (signals.mediaType == "movie") movieWeight += contribution.second * contribution.third
            else if (signals.mediaType == "tv") tvWeight += contribution.second * contribution.third

            for (genre in signals.genreIds) {
                genreAccumulator.getOrPut(genre) { Accumulator() }.add(magnitude)
            }
            for (token in RecommendationScoring.extractOverviewTokens(signals.overview)) {
                keywordAccumulator.getOrPut(token) { Accumulator() }.add(magnitude * 0.5)
            }
            for (person in signals.cast) {
                actorAccumulator.getOrPut(person.id) { mutableListOf() }
                    .add(contribution.third * contribution.first * contribution.second to signals.genreIds.toSet())
            }
            signals.directorId?.let { id ->
                directorAccumulator.getOrPut(id) { Accumulator() }.add(magnitude)
            }

            if (signals.isLoved) {
                lovedTokens += RecommendationScoring.extractOverviewTokens(signals.overview).take(40)
                signals.collectionId?.let { lovedFranchises += it }
                lovedItems += LovedSimilarity.LovedItemFeatures(
                    key = signals.mediaKey,
                    id = signals.mediaId.toLongOrNull() ?: 0L,
                    mediaType = signals.mediaType,
                    title = "",
                    genreIds = signals.genreIds,
                    overviewTokens = RecommendationScoring.extractOverviewTokens(signals.overview).toSet(),
                    castIds = signals.cast.map { it.id },
                    directorIds = signals.directorId?.let { listOf(it) } ?: emptyList(),
                    collectionId = signals.collectionId,
                    year = signals.year,
                    weight = 1.0
                )
            }
            if (signals.cast.size >= 2 && contribution.first > 0) {
                val ids = signals.cast.map { it.id }.sorted()
                for (i in ids.indices) {
                    for (j in i + 1 until ids.size) coOccurred += "${ids[i]}:${ids[j]}"
                }
            }
        }

        val genres = genreAccumulator.mapValues { (_, value) -> clampSigned(value.average()) }
        val keywords = keywordAccumulator.mapValues { (_, value) -> clampSigned(value.average()) }
        val actors = actorAccumulator.mapValues { (_, entries) ->
            val personal = clampSigned(entries.sumOf { it.first } / max(1, entries.size))
            val genreScores = mutableMapOf<Int, Double>()
            for ((weighted, genreIds) in entries) {
                for (genre in genreIds) {
                    genreScores[genre] = clampSigned((genreScores[genre] ?: 0.0) + weighted / max(1, entries.size))
                }
            }
            ActorTaste(personal = personal, genreScores = genreScores)
        }
        val directors = directorAccumulator.mapValues { (_, value) -> clampSigned(value.average()) }
        val positiveGenres = genres.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { it.key }

        val totalTypeWeight = movieWeight + tvWeight
        val moviePreference = if (totalTypeWeight <= 0) 0.5 else
            RecommendationScoring.clamp01(0.5 + 0.5 * ((movieWeight - tvWeight) / (totalTypeWeight + 1e-6)))

        return TasteProfileV3(
            genres = genres,
            keywords = keywords,
            mediaPreferenceMovie = moviePreference,
            mediaPreferenceTv = 1 - moviePreference,
            actors = actors,
            directors = directors,
            positiveGenreIds = positiveGenres.take(6),
            lovedOverviewTokens = lovedTokens.take(400).toSet(),
            lovedFranchiseIds = lovedFranchises,
            lovedItems = lovedItems,
            coOccurredPairs = coOccurred,
            mood = preferences.mood
        )
    }

    /** (signal, weight, decay) or null when the item carries no signal. */
    private fun contributionFor(signals: ItemSignals, nowMs: Long): Triple<Double, Double, Double>? {
        val date = signals.signalDateMs
        if (signals.isDisliked) {
            return Triple(-0.8, 1.0, RecommendationScoring.signalDecay(date, 730, nowMs))
        }
        val rating = signals.rating
        if (rating != null && rating >= 1) {
            val signal = RecommendationScoring.normalizeUserRating(rating)
            val weight = when (signals.status) {
                "completed" -> 2.5
                "watching" -> 1.6
                "watchlist" -> 0.35
                else -> 1.0
            }
            return Triple(signal, weight, RecommendationScoring.signalDecay(date, 730, nowMs))
        }
        return when (signals.status) {
            "completed" -> Triple(0.4, 2.5, RecommendationScoring.signalDecay(date, 365, nowMs))
            "watching" -> Triple(0.2, 1.6, RecommendationScoring.signalDecay(date, 365, nowMs))
            "watchlist" -> Triple(0.2, 0.35, RecommendationScoring.signalDecay(date, 365, nowMs))
            else -> null
        }
    }

    private fun stringSet(element: kotlinx.serialization.json.JsonElement?): Set<String> {
        val array = element as? JsonArray ?: return emptySet()
        return array.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            .filter { it.matches(Regex("^(movie|tv):[^\\s]+$")) }
            .toSet()
    }

    private fun clampSigned(value: Double): Double = max(-1.0, min(1.0, value))

    private class Accumulator {
        private var sum = 0.0
        private var count = 0

        fun add(value: Double) {
            sum += value
            count += 1
        }

        fun average(): Double = if (count == 0) 0.0 else sum / count
    }

    /** Fields the taste engine reads out of a saved item's retained JSON payload. */
    data class ItemSignals(
        val mediaType: String,
        val mediaId: String,
        val status: String,
        val isDisliked: Boolean,
        val rating: Double?,
        val overview: String,
        val genreIds: List<Int>,
        val cast: List<CastSignal>,
        val directorId: Long?,
        val collectionId: Long?,
        val year: Int?,
        val signalDateMs: Long?
    ) {
        val mediaKey: String get() = "$mediaType:$mediaId"
        /**
         * Yalnız tamamlanmış ve iyi puanlanmış (veya puansız) yapımlar "sevilen"
         * sayılır. Tamamlanmış ama düşük puanlı bir yapım sevilen benzerlik
         * sinyalini ve franchise/token havuzunu kirletmez.
         */
        val isLoved: Boolean
            get() = status == "completed" && (rating == null || rating >= 8.0)

        companion object {
            fun parse(entity: SavedItemEntity): ItemSignals? {
                val payload = try {
                    json.parseToJsonElement(entity.payloadJson) as? JsonObject
                } catch (_: Exception) {
                    null
                } ?: JsonObject(emptyMap())

                val isDisliked = entity.status == "disliked" ||
                    (payload["isDisliked"] as? JsonPrimitive)?.booleanOrNull == true
                val rating = (payload["personal_rating"] as? JsonPrimitive)?.contentOrNull
                    ?.replace(',', '.')?.toDoubleOrNull()
                val mediaType = entity.mediaType

                val genreIds = (payload["genre_ids"] as? JsonArray).orEmpty()
                    .mapNotNull { (it as? JsonPrimitive)?.intOrNull }

                val cast = (payload["cast"] as? JsonArray).orEmpty().mapNotNull { entry ->
                    val object0 = entry as? JsonObject ?: return@mapNotNull null
                    val id = (object0["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                    if (id <= 0) return@mapNotNull null
                    CastSignal(id = id, order = (object0["order"] as? JsonPrimitive)?.intOrNull)
                }

                val directorId = (payload["crew"] as? JsonArray).orEmpty()
                    .mapNotNull { it as? JsonObject }
                    .firstOrNull {
                        ((it["job"] as? JsonPrimitive)?.contentOrNull == "Director" ||
                            (it["job"] as? JsonPrimitive)?.contentOrNull == "Creator")
                    }
                    ?.let { (it["id"] as? JsonPrimitive)?.longOrNull }

                val collectionId = ((payload["belongs_to_collection"] as? JsonObject)
                    ?.get("id") as? JsonPrimitive)?.longOrNull

                val dateStr = (payload["release_date"] as? JsonPrimitive)?.contentOrNull
                    ?: (payload["first_air_date"] as? JsonPrimitive)?.contentOrNull
                val year = dateStr?.take(4)?.toIntOrNull()

                val signalDate = listOfNotNull(
                    (payload["watched_at"] as? JsonPrimitive)?.contentOrNull,
                    (payload["last_watched_at"] as? JsonPrimitive)?.contentOrNull,
                    (payload["added_at"] as? JsonPrimitive)?.contentOrNull,
                    entity.updatedAt
                ).firstOrNull { !it.isNullOrBlank() }

                return ItemSignals(
                    mediaType = mediaType,
                    mediaId = entity.mediaId,
                    status = entity.status,
                    isDisliked = isDisliked,
                    rating = rating ?: entity.personalRating,
                    overview = (payload["overview"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    genreIds = genreIds,
                    cast = cast,
                    directorId = directorId,
                    collectionId = collectionId,
                    year = year,
                    signalDateMs = IsoTime.parseIso(signalDate)
                )
            }

            private fun kotlinx.serialization.json.JsonElement?.orEmpty(): List<kotlinx.serialization.json.JsonElement> =
                (this as? JsonArray)?.toList().orEmpty()
        }
    }
}
