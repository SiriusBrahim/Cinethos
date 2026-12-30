package app.cinethos.mobile.domain.library

import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Web `src/core/duplicate-detector.ts` sözleşmesinin native karşılığı.
 *
 * Aynı yapımın farklı kimliklerle (custom kayıt + TMDB kaydı, yerelleşmiş
 * başlık vb.) iki kez kaydedilmesini tespit eder. Hiçbir veri burada yazılmaz:
 * yalnızca kullanıcıya gösterilecek önizleme üretilir. Birleştirme kararı
 * kullanıcı onayına bağlıdır ([DuplicateDetector.merge]).
 *
 * Farklı film/dizi (movie/tv) çiftleri, aynı TMDB kimliği ve bir serinin farklı
 * parçaları ("X 2" ↔ "X 3") hiçbir zaman çift sayılmaz.
 */
data class DuplicateCandidate(
    val pairId: String,
    val mediaType: String,
    val primary: SavedItemEntity,
    val secondary: SavedItemEntity,
    val titleSimilarity: Double,
    val combinedScore: Int,
    val reason: String
) {
    val primaryKey: String get() = primary.mediaType + ":" + primary.mediaId
    val secondaryKey: String get() = secondary.mediaType + ":" + secondary.mediaId
}

object DuplicateDetector {
    private const val TITLE_FLOOR = 0.65

    private val EDITION_SUFFIX = Regex(
        "\\b(extended|remastered|uncut|director\\s*s?\\s*cut|special\\s*edition|anniversary\\s*edition|imax|4k|dublaj|altyazili|altyazılı)\\b",
        RegexOption.IGNORE_CASE
    )
    private val LEADING_ARTICLE = Regex("^(the|a|an|bir|le|la|les|el|los|las|der|die|das)\\s+", RegexOption.IGNORE_CASE)
    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val COMBINING = Regex("\\p{M}+")
    private val PART_PHRASE = Regex("^(.*?)\\s+(?:part|bölüm|bolum|kısım|kisim)\\s*(?:[:-]?\\s*)([\\p{L}\\d]{1,12})\\s*$", RegexOption.IGNORE_CASE)
    private val TRAILING_ROMAN = Regex("^(.*?)\\s+(i{1,3}|iv|v|vi|vii|viii|ix|x)$", RegexOption.IGNORE_CASE)
    private val TRAILING_ARABIC = Regex("^(.*?)\\s+(\\d{1,2}\\s*d|\\d{1,2})$", RegexOption.IGNORE_CASE)
    private val COLON_SUBTITLE = Regex("^(.{2,}?)\\s*:\\s*(.{1,})\\s*$")
    private val SUBTITLE_PART = Regex("^(?:part|bölüm|bolum|kısım|kisim|episode|epizod)\\s*(?:[:-]?\\s*)([\\p{L}\\d]{1,12})\\s*$", RegexOption.IGNORE_CASE)

    private val ROMAN = mapOf(
        "i" to 1, "ii" to 2, "iii" to 3, "iv" to 4, "v" to 5,
        "vi" to 6, "vii" to 7, "viii" to 8, "ix" to 9, "x" to 10
    )
    private val NUMBER_WORDS = mapOf(
        "bir" to 1, "iki" to 2, "uc" to 3, "üç" to 3, "dort" to 4, "dört" to 4,
        "bes" to 5, "beş" to 5, "alti" to 6, "altı" to 6, "yedi" to 7,
        "sekiz" to 8, "dokuz" to 9, "on" to 10, "one" to 1, "two" to 2,
        "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7,
        "eight" to 8, "nine" to 9, "ten" to 10
    )

    private val TURKISH = Locale.forLanguageTag("tr-TR")

    /** Web `normalizeWorkTitle`: küçük harf, sadeleştirme, sürüm eki ve baş makale atma. */
    fun normalizeWorkTitle(raw: String): String {
        val lowered = raw.lowercase(TURKISH)
            .let { Normalizer.normalize(it, Normalizer.Form.NFKD) }
            .replace(COMBINING, "")
            .replace("ı", "i")
        return lowered
            .replace(EDITION_SUFFIX, " ")
            .replace(NON_WORD, " ")
            .trim()
            .replaceFirst(LEADING_ARTICLE, "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Web `computeNormalizedTitleSimilarity`: bigram tabanlı Sørensen–Dice. */
    fun titleSimilarity(a: String, b: String): Double {
        val normA = normalizeWorkTitle(a)
        val normB = normalizeWorkTitle(b)
        if (normA.isEmpty() || normB.isEmpty()) return 0.0
        if (normA == normB) return 1.0
        val bigramsA = bigrams(normA)
        val bigramsB = bigrams(normB)
        if (bigramsA.isEmpty() || bigramsB.isEmpty()) return 0.0
        val counts = HashMap<String, Int>()
        for (bg in bigramsA) counts[bg] = (counts[bg] ?: 0) + 1
        var intersection = 0
        for (bg in bigramsB) {
            val count = counts[bg] ?: 0
            if (count > 0) {
                intersection += 1
                counts[bg] = count - 1
            }
        }
        return (2.0 * intersection) / (bigramsA.size + bigramsB.size)
    }

    /**
     * Web `areDistinctSeriesParts` portu: aynı taban başlığın farklı parçaları
     * ("X 2" ↔ "X 3", "X: Düğün" ↔ "X: Buluşma") çift değildir.
     */
    fun areDistinctSeriesParts(titleA: String, titleB: String): Boolean {
        val a = partInfo(titleA)
        val b = partInfo(titleB)
        val baseEqual = normalizeWorkTitle(a.baseTitle) == normalizeWorkTitle(b.baseTitle)
        if (!baseEqual) return false
        val hasA = a.partNumber != null
        val hasB = b.partNumber != null
        if (hasA && hasB) {
            if (a.partNumber == b.partNumber) return a.is3d != b.is3d
            return true
        }
        if (hasA != hasB) return true
        val subA = a.subtitle
        val subB = b.subtitle
        if (subA != null || subB != null) return subA != subB
        return false
    }

    /**
     * Kullanıcıya gösterilecek çift kayıt önizlemesi. Veritabanına yazmaz.
     * Yalnızca aynı profil + aynı medya türü karşılaştırılır; farklı profiller
     * hiçbir zaman birbirine karışmaz.
     */
    fun detect(items: List<SavedItemEntity>): List<DuplicateCandidate> {
        if (items.size < 2) return emptyList()
        val prepared = items.map { PreparedItem(it) }
        val pairs = mutableListOf<DuplicateCandidate>()
        for (i in prepared.indices) {
            for (j in i + 1 until prepared.size) {
                val a = prepared[i]
                val b = prepared[j]
                if (a.item.profileId != b.item.profileId) continue
                if (a.item.mediaType != b.item.mediaType) continue
                if (a.item.mediaId == b.item.mediaId) continue
                if (a.year != null && b.year != null && abs(a.year - b.year) > 2) continue

                var bestSim = 0.0
                var bestPair: Pair<String, String>? = null
                for (ta in a.titles) for (tb in b.titles) {
                    val sim = if (ta.norm.isEmpty() || tb.norm.isEmpty()) 0.0 else {
                        val minLen = minOf(ta.norm.length, tb.norm.length)
                        val maxLen = maxOf(ta.norm.length, tb.norm.length)
                        if ((2.0 * minLen) / (minLen + maxLen) < TITLE_FLOOR) 0.0 else dice(ta, tb)
                    }
                    if (sim > bestSim) {
                        bestSim = sim
                        bestPair = ta.raw to tb.raw
                    }
                }
                if (bestSim < TITLE_FLOOR) continue
                if (bestPair != null && areDistinctSeriesParts(bestPair.first, bestPair.second)) continue

                val sameYear = a.year != null && a.year == b.year
                val rich = a.informative && b.informative
                val signalSim = if (rich) a.signalCosine(b) else 0.0
                val isDuplicate = bestSim >= 0.94 ||
                    (bestSim >= 0.82 && signalSim >= 0.65) ||
                    (sameYear && bestSim >= 0.72 && signalSim >= 0.84)
                if (!isDuplicate) continue

                val aPrimary = a.completenessScore() >= b.completenessScore()
                val primary = if (aPrimary) a.item else b.item
                val secondary = if (aPrimary) b.item else a.item
                val combined = Math.round((bestSim * 0.6 + signalSim * 0.4) * 100).toInt()
                val reason = buildString {
                    append("Başlık benzerliği %").append(Math.round(bestSim * 100))
                    append(if (rich) " · özellik vektörü %" + Math.round(signalSim * 100)
                    else " · özellik vektörü yetersiz (metadata eksik)")
                    if (sameYear) append(" · aynı yıl (").append(a.year).append(")")
                }
                pairs += DuplicateCandidate(
                    pairId = primary.mediaType + ":" + primary.mediaId + "__" + secondary.mediaId,
                    mediaType = primary.mediaType,
                    primary = primary,
                    secondary = secondary,
                    titleSimilarity = Math.round(bestSim * 100) / 100.0,
                    combinedScore = combined,
                    reason = reason
                )
            }
        }
        return pairs.sortedByDescending { it.combinedScore }
    }

    /**
     * Web `mergeDuplicateSavedPair` portu: kullanıcı onayı sonrası kayıpsız
     * birleştirme. Kişisel puan, en yüksek izleme durumu, sezon ilerlemesi,
     * zaman damgaları ve bilinmeyen/custom alanlar korunur.
     */
    fun merge(keep: SavedItemEntity, drop: SavedItemEntity, nowIso: String): SavedItemEntity {
        val keepJson = payload(keep)
        val dropJson = payload(drop)
        val merged = JSONObject(dropJson.toString())
        val keys = keepJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            merged.put(key, keepJson.get(key))
        }

        fun text(source: JSONObject, vararg names: String): String {
            for (name in names) {
                val value = source.optString(name, "").trim()
                if (value.isNotEmpty() && value != "null") return value
            }
            return ""
        }

        val keepStatus = keep.status
        val dropStatus = drop.status
        val status = if (statusPriority(keepStatus) >= statusPriority(dropStatus)) keepStatus else dropStatus
        val rating = keep.personalRating?.takeIf { it > 0.0 }
            ?: drop.personalRating?.takeIf { it > 0.0 }

        merged.put("id", keep.mediaId.toLongOrNull() ?: keep.mediaId)
        merged.put("media_type", keep.mediaType)
        merged.put("status", status)
        merged.put("personal_rating", rating ?: JSONObject.NULL)

        // Poster/backdrop/özet: kısa/boş alan yerine diğer kaydın dolu değeri.
        for (name in arrayOf("poster_path", "poster_url", "backdrop_path", "original_title", "original_name")) {
            if (text(keepJson, name).isEmpty() && text(dropJson, name).isNotEmpty()) {
                merged.put(name, dropJson.get(name))
            }
        }
        val keepOverview = text(keepJson, "overview")
        val dropOverview = text(dropJson, "overview")
        if (dropOverview.length > keepOverview.length) merged.put("overview", dropJson.get("overview"))
        if (keepJson.optJSONArray("cast")?.length() ?: 0 == 0 &&
            (dropJson.optJSONArray("cast")?.length() ?: 0) > 0
        ) merged.put("cast", dropJson.get("cast"))
        if (keepJson.optJSONArray("crew")?.length() ?: 0 == 0 &&
            (dropJson.optJSONArray("crew")?.length() ?: 0) > 0
        ) merged.put("crew", dropJson.get("crew"))

        merged.put("genre_ids", union(keepJson.optJSONArray("genre_ids"), dropJson.optJSONArray("genre_ids")))
        val progress = mergeMax(keepJson.optJSONObject("season_progress"), dropJson.optJSONObject("season_progress"))
        if (progress.length() > 0) merged.put("season_progress", progress)
        merged.put("episodes_watched", maxOf(keepJson.optInt("episodes_watched", 0), dropJson.optInt("episodes_watched", 0)))
        merged.put("current_season", maxOf(keepJson.optInt("current_season", 0), dropJson.optInt("current_season", 0)))

        val keepAdded = text(keepJson, "addedAt", "added_at")
        val dropAdded = text(dropJson, "addedAt", "added_at")
        val earliest = listOf(keepAdded, dropAdded).filter { it.isNotEmpty() }.minOrNull().orEmpty()
        if (earliest.isNotEmpty()) {
            merged.put("addedAt", earliest)
            merged.put("added_at", earliest)
        }
        val firstAdded = text(keepJson, "firstAddedAt").ifEmpty { text(dropJson, "firstAddedAt") }
            .ifEmpty { earliest }
        if (firstAdded.isNotEmpty()) merged.put("firstAddedAt", firstAdded)
        merged.put("updatedAt", nowIso)

        val noteA = text(keepJson, "note", "notes", "user_note")
        val noteB = text(dropJson, "note", "notes", "user_note")
        val combinedNote = when {
            noteA.isNotEmpty() && noteB.isNotEmpty() && noteA != noteB -> "$noteA | $noteB"
            noteA.isNotEmpty() -> noteA
            else -> noteB
        }
        if (combinedNote.isNotEmpty()) merged.put("note", combinedNote)

        return keep.copy(
            title = keep.title.ifBlank { drop.title },
            status = status,
            personalRating = rating,
            updatedAt = nowIso,
            payloadJson = merged.toString()
        )
    }

    private data class PreparedTitle(val raw: String, val norm: String, val bigrams: List<String>, val counts: Map<String, Int>)

    private class PreparedItem(val item: SavedItemEntity) {
        private val json: JSONObject = payload(item)
        val titles: List<PreparedTitle> = buildList {
            val seen = linkedSetOf<String>()
            for (name in arrayOf("title", "name", "original_title", "original_name")) {
                val raw = json.optString(name, "").trim()
                if (raw.isEmpty() || !seen.add(raw)) continue
                val norm = normalizeWorkTitle(raw)
                add(PreparedTitle(raw, norm, bigrams(norm), countBigrams(norm)))
            }
            if (isEmpty() && item.title.isNotBlank()) {
                val norm = normalizeWorkTitle(item.title)
                add(PreparedTitle(item.title, norm, bigrams(norm), countBigrams(norm)))
            }
        }
        val year: Int? = run {
            val date = listOf(json.optString("release_date"), json.optString("first_air_date"))
                .firstOrNull { it.length >= 4 } ?: ""
            date.take(4).toIntOrNull()?.takeIf { it in 1890..2040 }
        }
        private val signalTokens: Set<String> = buildSet {
            json.optJSONArray("genre_ids")?.let { array ->
                for (index in 0 until array.length()) {
                    val id = array.optInt(index, 0)
                    if (id > 0) add("g$id")
                }
            }
            json.optJSONArray("cast")?.let { array ->
                for (index in 0 until minOf(array.length(), 12)) {
                    val name = array.optJSONObject(index)?.optString("name", "").orEmpty().trim()
                    if (name.isNotEmpty()) add("c" + normalizeWorkTitle(name))
                }
            }
        }
        val informative: Boolean = signalTokens.isNotEmpty() ||
            json.optString("overview").trim().length > 20 ||
            json.optInt("vote_count", 0) > 0

        fun signalCosine(other: PreparedItem): Double {
            if (signalTokens.isEmpty() || other.signalTokens.isEmpty()) return 0.0
            var intersection = 0
            for (token in signalTokens) if (token in other.signalTokens) intersection += 1
            return intersection / (sqrt(signalTokens.size.toDouble()) * sqrt(other.signalTokens.size.toDouble()))
        }

        fun completenessScore(): Int {
            var score = statusPriority(item.status) * 10
            if ((item.personalRating ?: 0.0) > 0.0) score += 15
            if (!item.mediaId.startsWith("custom-")) score += 12
            if (!json.optString("poster_path").isNullOrEmpty() || !json.optString("poster_url").isNullOrEmpty()) score += 5
            if (json.optString("overview").trim().length > 20) score += 4
            if ((json.optJSONArray("cast")?.length() ?: 0) > 0) score += 4
            return score
        }
    }

    private data class PartInfo(val partNumber: Int?, val baseTitle: String, val subtitle: String?, val is3d: Boolean = false)

    private fun partInfo(title: String): PartInfo {
        val text = title.trim()
        if (text.isEmpty()) return PartInfo(null, text, null)
        PART_PHRASE.matchEntire(text)?.let { match ->
            val part = partNumber(match.groupValues[2])
            if (part != null && match.groupValues[1].trim().length >= 2) {
                return PartInfo(part, match.groupValues[1].trim(), null)
            }
        }
        TRAILING_ROMAN.matchEntire(text)?.let { match ->
            if (match.groupValues[1].trim().length >= 2) {
                return PartInfo(partNumber(match.groupValues[2]), match.groupValues[1].trim(), null)
            }
        }
        TRAILING_ARABIC.matchEntire(text)?.let { match ->
            if (match.groupValues[1].trim().length >= 2) {
                val token = match.groupValues[2].replace("\\s+".toRegex(), "")
                val is3d = token.endsWith("d", ignoreCase = true)
                val number = partNumber(token.removeSuffix("d").removeSuffix("D"))
                return PartInfo(number, match.groupValues[1].trim(), null, is3d)
            }
        }
        COLON_SUBTITLE.matchEntire(text)?.let { match ->
            if (match.groupValues[1].trim().length >= 2) {
                val base = match.groupValues[1].trim()
                val rawSub = match.groupValues[2].trim()
                val prefix = SUBTITLE_PART.matchEntire(rawSub)
                val parsed = partNumber(prefix?.groupValues?.get(1) ?: rawSub)
                if (parsed != null) return PartInfo(parsed, base, null)
                return PartInfo(null, base, rawSub.lowercase(TURKISH).trim())
            }
        }
        return PartInfo(null, text, null)
    }

    private fun partNumber(raw: String): Int? {
        val token = raw.lowercase(TURKISH)
            .let { Normalizer.normalize(it, Normalizer.Form.NFKD) }
            .replace(COMBINING, "")
            .replace("ı", "i")
            .trim()
        if (Regex("^\\d{1,2}$").matches(token)) return token.toInt()
        return ROMAN[token] ?: NUMBER_WORDS[token]
    }

    private fun bigrams(norm: String): List<String> {
        val compact = norm.replace("\\s+".toRegex(), "")
        if (compact.length < 2) return if (compact.isEmpty()) emptyList() else listOf(compact)
        return (0 until compact.length - 1).map { compact.substring(it, it + 2) }
    }

    private fun countBigrams(norm: String): Map<String, Int> {
        val counts = HashMap<String, Int>()
        for (bg in bigrams(norm)) counts[bg] = (counts[bg] ?: 0) + 1
        return counts
    }

    private fun dice(a: PreparedTitle, b: PreparedTitle): Double {
        if (a.bigrams.isEmpty() || b.bigrams.isEmpty()) return 0.0
        var intersection = 0
        val counts = HashMap(a.counts)
        for (bg in b.bigrams) {
            val count = counts[bg] ?: 0
            if (count > 0) {
                intersection += 1
                counts[bg] = count - 1
            }
        }
        return (2.0 * intersection) / (a.bigrams.size + b.bigrams.size)
    }

    private fun statusPriority(status: String): Int = when (status) {
        "completed" -> 3
        "watching" -> 2
        else -> 1
    }

    private fun payload(item: SavedItemEntity): JSONObject =
        runCatching { JSONObject(item.payloadJson) }.getOrDefault(JSONObject())

    private fun union(first: JSONArray?, second: JSONArray?): JSONArray {
        val seen = linkedSetOf<Int>()
        for (array in arrayOf(first, second)) {
            if (array == null) continue
            for (index in 0 until array.length()) {
                val value = array.optInt(index, 0)
                if (value > 0) seen.add(value)
            }
        }
        return JSONArray().also { array -> seen.forEach(array::put) }
    }

    private fun mergeMax(first: JSONObject?, second: JSONObject?): JSONObject {
        val out = JSONObject()
        val seasons = linkedSetOf<String>()
        for (source in arrayOf(first, second)) {
            if (source == null) continue
            val keys = source.keys()
            while (keys.hasNext()) seasons.add(keys.next())
        }
        for (season in seasons) {
            val a = first?.optInt(season, 0) ?: 0
            val b = second?.optInt(season, 0) ?: 0
            out.put(season, maxOf(a, b))
        }
        return out
    }
}
