package app.cinethos.mobile.data.local.backup

import app.cinethos.mobile.data.local.entity.CinemaKunyeEntity
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.domain.library.MediaKeys
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.Normalizer

/**
 * Strict JSON codec for the web application's local backup contract.
 *
 * Supports legacy flat backups v1-v3 and multi-profile v4 backups. Every
 * profile is decoded independently so import can preserve profile boundaries.
 * Full SavedItem/FavoriteActor/CinemaKunye payloads are retained as JSON so
 * fields unknown to the current native schema survive a round trip.
 */
object CinethosBackupCodec {
    const val LATEST_BACKUP_VERSION = 4
    const val CURRENT_SCHEMA_VERSION = 3
    const val MAX_BYTES = 25 * 1024 * 1024
    const val MAX_PROFILES = 20
    const val MAX_ITEMS_PER_PROFILE = 25_000
    const val MAX_FAVORITE_ACTORS = 100
    const val MAX_TOMBSTONES = 2_000

    data class ProfileBundle(
        val profile: ProfileEntity,
        val items: List<SavedItemEntity>,
        val favoriteActors: List<FavoriteActorEntity>,
        val tombstones: List<TombstoneEntity>
    )

    data class DecodedBackup(
        val backupVersion: Int,
        val schemaVersion: Int,
        val engineVersion: String,
        val activeProfileId: String,
        val profiles: List<ProfileBundle>,
        val cinemaKunye: List<CinemaKunyeEntity>,
        val cinemaKunyeUpdatedAt: String,
        val metadata: List<DocumentMetadataEntity>,
        val exportedAt: String,
        /** v4 veya `profiles` dizisi içeren belge; false ise eski düz tek profil yedeği. */
        val fullDocument: Boolean
    )

    fun decode(text: String): DecodedBackup = decodeInternal(text, allowMultipleProfiles = true)

    /**
     * Decodes legacy WebView migration snapshots losslessly. Old snapshots can
     * contain several profiles; they are preserved, never merged into one.
     * This is not a user backup import path.
     */
    fun decodeLegacyMigration(text: String): DecodedBackup = decodeInternal(text, allowMultipleProfiles = true)

    private fun decodeInternal(text: String, allowMultipleProfiles: Boolean): DecodedBackup {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) {
            "Yedek dosyası 25 MiB sınırını aşıyor."
        }
        val root = try {
            JSONObject(text)
        } catch (error: JSONException) {
            throw IllegalArgumentException("Yedek dosyası geçerli JSON değil.", error)
        }
        val version = root.opt("version")
        require(version is Number && version.toDouble() == version.toInt().toDouble() && version.toInt() >= 1) {
            "Cinethos yedeğinin sürüm bilgisi geçersiz."
        }
        val backupVersion = version.toInt()
        require(backupVersion <= LATEST_BACKUP_VERSION) {
            "Bu yedek daha yeni bir Cinethos sürümüyle oluşturulmuş (v" + backupVersion + ")."
        }

        val rawProfiles = if (root.has("profiles") && root.opt("profiles") is JSONArray) {
            root.getJSONArray("profiles")
        } else {
            JSONArray()
        }
        if (backupVersion >= 4) {
            require(rawProfiles.length() > 0) { "v4 yedeğinde profiles listesi zorunludur." }
        }
        val fullDocument = rawProfiles.length() > 0
        if (!fullDocument) require(root.opt("items") is JSONArray) {
            "Eski sürüm yedeğinde items listesi bulunamadı."
        }
        val profilesArray = if (fullDocument) rawProfiles else JSONArray().put(
            JSONObject()
                .put("id", root.optString("profileId", "PROFILE-DEFAULT"))
                .put("name", root.optString("profileName", "Profilim"))
                .put("createdAt", root.optString("createdAt", ""))
                .put("preferences", root.optJSONObject("preferences") ?: JSONObject())
                .put("items", root.optJSONArray("items") ?: JSONArray())
                .put("favoriteActors", root.optJSONArray("favoriteActors") ?: JSONArray())
                .put("deleted_keys", root.optJSONObject("deleted_keys") ?: JSONObject())
                .put("isDemo", root.optBoolean("isDemo", false))
        )
        if (allowMultipleProfiles) {
            require(profilesArray.length() in 1..MAX_PROFILES) {
                "Eski veri 1-$MAX_PROFILES arasında profil içermelidir."
            }
        } else {
            require(profilesArray.length() == 1) {
                "Bu yedek birden fazla profil içeriyor. Bu uygulama sürümü yalnızca tek profilli yedekleri içe aktarabilir. Mevcut verileriniz değiştirilmedi."
            }
        }

        val profiles = mutableListOf<ProfileBundle>()
        val seenIds = mutableSetOf<String>()
        for (profileIndex in 0 until profilesArray.length()) {
            val rawProfile = profilesArray.optJSONObject(profileIndex)
                ?: throw IllegalArgumentException((profileIndex + 1).toString() + ". profil nesne değil.")
            val profileId = canonicalProfileId(rawProfile.opt("id"))
                ?: throw IllegalArgumentException((profileIndex + 1).toString() + ". profil kimliği geçersiz.")
            require(seenIds.add(profileId)) { "Yedekte yinelenen profil kimliği var: " + profileId }
            val rawItems = rawProfile.opt("items")
            require(rawItems == null || rawItems is JSONArray) { profileId + " profilinin items alanı dizi değil." }
            val itemArray = rawItems as? JSONArray ?: JSONArray()
            require(itemArray.length() <= MAX_ITEMS_PER_PROFILE) {
                profileId + " profili kayıt sınırını (" + MAX_ITEMS_PER_PROFILE + ") aşıyor."
            }

            val profileItems = mutableListOf<SavedItemEntity>()
            val seenItemKeys = mutableSetOf<String>()
            for (itemIndex in 0 until itemArray.length()) {
                val item = itemArray.optJSONObject(itemIndex)
                    ?: throw IllegalArgumentException(profileId + " profilinde geçersiz kayıt nesnesi.")
                val mediaType = item.optString("media_type", "")
                require(mediaType == "movie" || mediaType == "tv") {
                    profileId + " profilinde desteklenmeyen medya türü var."
                }
                val rawId = item.opt("id")
                val mediaId = when (rawId) {
                    is Number -> {
                        require(rawId.toDouble() > 0 && rawId.toDouble() <= 9_007_199_254_740_991.0 && rawId.toDouble() % 1.0 == 0.0)
                        rawId.toLong().toString()
                    }
                    is String -> rawId
                    else -> throw IllegalArgumentException(profileId + " profilinde medya kimliği geçersiz.")
                }
                require(mediaId.matches(Regex("([1-9][0-9]{0,11}|custom-[A-Za-z0-9_-]{1,80})"))) {
                    profileId + " profilinde medya kimliği geçersiz."
                }
                val itemKey = mediaType + ":" + mediaId
                require(seenItemKeys.add(itemKey)) {
                    profileId + " profilinde yinelenen medya kaydı var: " + itemKey
                }
                val title = item.optString("title", item.optString("name", ""))
                val status = item.optString("status", "watchlist")
                require(status in setOf("watching", "watchlist", "completed")) {
                    profileId + " profilinde geçersiz kayıt durumu var."
                }
                val rating = if (item.has("personal_rating") && !item.isNull("personal_rating")) {
                    item.optDouble("personal_rating").takeIf { it.isFinite() }
                } else null
                profileItems += SavedItemEntity(
                    profileId = profileId,
                    mediaType = mediaType,
                    mediaId = mediaId,
                    title = title,
                    status = status,
                    personalRating = rating,
                    updatedAt = item.optString("updatedAt").takeIf { it.isNotBlank() },
                    payloadJson = item.toString()
                )
            }

            val preferences = canonicalPreferences(rawProfile.optJSONObject("preferences"))
            val profile = ProfileEntity(
                profileId = profileId,
                name = rawProfile.optString("name", "Profilim").trim().ifBlank { "Profilim" }.take(40),
                createdAt = rawProfile.optString("createdAt", "").take(40),
                preferencesJson = preferences.toString(),
                isDemo = rawProfile.optBoolean("isDemo", false),
                sourceSchemaVersion = documentSchemaVersion(root, backupVersion)
            )

            val actors = mutableListOf<FavoriteActorEntity>()
            val actorArray = rawProfile.optJSONArray("favoriteActors") ?: JSONArray()
            val seenActorIds = mutableSetOf<Long>()
            for (actorIndex in 0 until minOf(actorArray.length(), MAX_FAVORITE_ACTORS)) {
                val actor = actorArray.optJSONObject(actorIndex) ?: continue
                val actorId = actor.optLong("id", -1L)
                val actorName = actor.optString("name", "").trim()
                if (actorId <= 0L || actorId > 9_007_199_254_740_991L || actorName.isBlank() || !seenActorIds.add(actorId)) continue
                actors += FavoriteActorEntity(profileId, actorId, actorName.take(100), actor.toString())
            }

            val tombstones = mutableListOf<TombstoneEntity>()
            val deleted = rawProfile.optJSONObject("deleted_keys") ?: JSONObject()
            // HTML `normalizeProfile`: aynı profilde canlı kaydı olan `deleted_keys`
            // girdisi düşürülür; kayıt ve tombstone aynı anda yaşamaz.
            val liveKeys = profileItems.mapTo(mutableSetOf()) { it.mediaType + ":" + it.mediaId }
            val deletedKeys = deleted.keys()
            while (deletedKeys.hasNext() && tombstones.size < MAX_TOMBSTONES) {
                val rawKey = deletedKeys.next()
                val timestamp = deleted.optString(rawKey, "")
                // HTML `parseMediaKey`: eski tire ayracı da kanonik `type:id`e çevrilir.
                val key = MediaKeys.canonicalize(rawKey) ?: continue
                if (timestamp.isBlank()) continue
                if (key in liveKeys) continue
                tombstones += TombstoneEntity(profileId, key, timestamp)
            }
            profiles += ProfileBundle(profile, profileItems, actors, tombstones)
        }

        val requestedActive = canonicalProfileId(root.opt("activeProfileId"))
        val activeProfileId = profiles.firstOrNull { it.profile.profileId == requestedActive }
            ?.profile?.profileId ?: profiles.first().profile.profileId

        val kunyeDoc = root.optJSONObject("cinemaKunye")
            ?: root.optJSONObject("sinemaKunyesi")
            ?: JSONObject()
        val entries = mutableListOf<CinemaKunyeEntity>()
        val seenKunyeIds = mutableSetOf<String>()
        val rawEntries = kunyeDoc.opt("entries")
        if (rawEntries is JSONObject) {
            val keys = rawEntries.keys()
            while (keys.hasNext()) {
                val fallbackKey = keys.next()
                val entry = rawEntries.optJSONObject(fallbackKey) ?: continue
                // The JSON object key is the canonical storage key; the payload's
                // contentId can remain the unsuffixed title/year id after a media-type collision.
                val contentId = fallbackKey
                val title = entry.optString("title", "").trim()
                if (title.isBlank()) continue
                require(seenKunyeIds.add(contentId)) { "CinemaKunye içinde yinelenen contentId var: " + contentId }
                val mediaType = if (entry.optString("mediaType") == "tv") "tv" else "movie"
                val year = if (entry.has("year") && !entry.isNull("year")) entry.optInt("year").takeIf { it in 1888..2099 } else null
                val tmdbId = if (entry.has("tmdbId") && !entry.isNull("tmdbId")) entry.optLong("tmdbId").takeIf { it > 0 && it <= 9_007_199_254_740_991L } else null
                entries += CinemaKunyeEntity(
                    contentId = contentId,
                    title = title.take(160),
                    year = year,
                    mediaType = mediaType,
                    tmdbId = tmdbId,
                    updatedAt = entry.optString("updatedAt", ""),
                    payloadJson = entry.toString()
                )
            }
        } else if (rawEntries is JSONArray) {
            for (index in 0 until rawEntries.length()) {
                val entry = rawEntries.optJSONObject(index) ?: continue
                val contentId = entry.optString("contentId", "")
                val title = entry.optString("title", "").trim()
                if (contentId.isBlank() || title.isBlank()) continue
                require(seenKunyeIds.add(contentId)) { "CinemaKunye içinde yinelenen contentId var: " + contentId }
                val mediaType = if (entry.optString("mediaType") == "tv") "tv" else "movie"
                entries += CinemaKunyeEntity(
                    contentId, title.take(160),
                    if (entry.has("year") && !entry.isNull("year")) entry.optInt("year").takeIf { it in 1888..2099 } else null,
                    mediaType,
                    if (entry.has("tmdbId") && !entry.isNull("tmdbId")) entry.optLong("tmdbId").takeIf { it > 0 && it <= 9_007_199_254_740_991L } else null,
                    entry.optString("updatedAt", ""),
                    entry.toString()
                )
            }
        }

        val metadata = mutableListOf<DocumentMetadataEntity>()
        metadata += DocumentMetadataEntity("backupVersion", backupVersion.toString())
        metadata += DocumentMetadataEntity("schemaVersion", documentSchemaVersion(root, backupVersion).toString())
        metadata += DocumentMetadataEntity("engineVersion", root.optString("engineVersion", ""))
        metadata += DocumentMetadataEntity("activeProfileId", activeProfileId)
        metadata += DocumentMetadataEntity("revision", root.opt("revision")?.toString() ?: "1")
        metadata += DocumentMetadataEntity("updatedAt", root.optString("updatedAt", ""))
        metadata += DocumentMetadataEntity("exportedAt", root.optString("exportedAt", ""))
        metadata += DocumentMetadataEntity("cinemaKunyeUpdatedAt", kunyeDoc.optString("updatedAt", ""))

        return DecodedBackup(
            backupVersion = backupVersion,
            schemaVersion = documentSchemaVersion(root, backupVersion),
            engineVersion = root.optString("engineVersion", ""),
            activeProfileId = activeProfileId,
            profiles = profiles,
            cinemaKunye = entries,
            cinemaKunyeUpdatedAt = kunyeDoc.optString("updatedAt", ""),
            metadata = metadata,
            exportedAt = root.optString("exportedAt", ""),
            fullDocument = fullDocument
        )
    }

    fun encode(
        profiles: List<ProfileBundle>,
        activeProfileId: String,
        cinemaKunye: List<CinemaKunyeEntity>,
        metadata: List<DocumentMetadataEntity>,
        nowIso: String
    ): String {
        require(profiles.isNotEmpty()) { "Dışa aktarılacak profil bulunamadı." }
        require(profiles.size <= MAX_PROFILES) { "Profil sayısı desteklenen sınırı aşıyor." }
        val active = profiles.firstOrNull { it.profile.profileId == activeProfileId } ?: profiles.first()
        val profileArray = JSONArray()
        profiles.forEach { bundle ->
            val profile = bundle.profile
            val profileJson = JSONObject()
                .put("id", profile.profileId)
                .put("name", profile.name)
                .put("createdAt", profile.createdAt)
                .put("preferences", parseObject(profile.preferencesJson))
                .put("items", JSONArray().also { array ->
                    bundle.items.forEach { array.put(encodeSavedItem(it)) }
                })
                .put("favoriteActors", JSONArray().also { array ->
                    bundle.favoriteActors.forEach { array.put(parseObject(it.payloadJson)) }
                })
                .put("isDemo", profile.isDemo)
            if (bundle.tombstones.isNotEmpty()) {
                val deleted = JSONObject()
                bundle.tombstones.forEach { deleted.put(it.mediaKey, it.deletedAt) }
                profileJson.put("deleted_keys", deleted)
            }
            profileArray.put(profileJson)
        }

        val kunyeEntries = JSONObject()
        cinemaKunye.forEach { entry ->
            kunyeEntries.put(entry.contentId, parseObject(entry.payloadJson))
        }
        val kunyeDoc = JSONObject()
            .put("schemaVersion", 1)
            .put("updatedAt", metadata.valueOf("cinemaKunyeUpdatedAt"))
            .put("entries", kunyeEntries)

        val root = JSONObject()
            .put("version", LATEST_BACKUP_VERSION)
            .put("schemaVersion", CURRENT_SCHEMA_VERSION)
            .put("engineVersion", metadata.valueOf("engineVersion"))
            .put("activeProfileId", active.profile.profileId)
            .put("profiles", profileArray)
            .put("profileId", active.profile.profileId)
            .put("profileName", active.profile.name)
            .put("items", JSONArray().also { array -> active.items.forEach { array.put(encodeSavedItem(it)) } })
            .put("preferences", parseObject(active.profile.preferencesJson))
            .put("favoriteActors", JSONArray().also { array -> active.favoriteActors.forEach { array.put(parseObject(it.payloadJson)) } })
            .put("isDemo", active.profile.isDemo)
            .put("cinemaKunye", kunyeDoc)
            .put("exportedAt", nowIso)
            .put("updatedAt", metadata.valueOf("updatedAt"))
            .put("revision", metadata.valueOf("revision").toLongOrNull() ?: 1L)
        val json = root.toString()
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) {
            "Oluşturulan yedek 25 MiB sınırını aşıyor."
        }
        return json
    }

    /**
     * HTML `normalizeDataDocument`: `schemaVersion` yoksa belge sürümü kullanılır.
     * v1/v2 yedekleri bu yüzden 1/2 olarak okunur; sabit 3 varsayılmaz.
     */
    private fun documentSchemaVersion(root: JSONObject, backupVersion: Int): Int =
        root.optInt("schemaVersion", backupVersion).takeIf { it > 0 } ?: backupVersion

    /**
     * HTML `normalizePreferences`: disliked/hidden anahtarları kanonikleştirilir,
     * geçersizler düşürülür ve son 500 kayıt tutulur. Bilinmeyen tercih alanları
     * aynen korunur (round-trip kayıpsızdır).
     */
    private fun canonicalPreferences(raw: JSONObject?): JSONObject {
        val preferences = raw?.let { JSONObject(it.toString()) } ?: JSONObject()
        for (name in arrayOf("disliked", "hidden")) {
            val source = preferences.optJSONArray(name) ?: continue
            val seen = linkedSetOf<String>()
            for (index in 0 until source.length()) {
                val key = MediaKeys.canonicalize(source.optString(index)) ?: continue
                seen.add(key)
            }
            val limited = seen.toList().takeLast(500)
            preferences.put(name, JSONArray().also { array -> limited.forEach(array::put) })
        }
        return preferences
    }

    /**
     * Room satırı yedek sözleşmesinin tek doğruluk kaynağıdır: payload'da
     * bulunmayan zorunlu alanlar (id/media_type/status/title) kolonlardan
     * tamamlanır. Böylece yerel bir kayıt, payload'ı eksik olsa bile
     * export→import döngüsünde okunabilir kalır; bilinmeyen alanlar korunur.
     */
    private fun encodeSavedItem(item: SavedItemEntity): JSONObject {
        val json = parseObject(item.payloadJson)
        json.put("id", item.mediaId.toLongOrNull() ?: item.mediaId)
        json.put("media_type", item.mediaType)
        json.put("title", item.title)
        json.put("status", item.status)
        if (item.personalRating != null || !json.has("personal_rating")) {
            json.put("personal_rating", item.personalRating ?: JSONObject.NULL)
        }
        if (!item.updatedAt.isNullOrBlank()) json.put("updatedAt", item.updatedAt)
        return json
    }

    private fun List<DocumentMetadataEntity>.valueOf(key: String): String =
        firstOrNull { it.key == key }?.value.orEmpty()

    private fun parseObject(raw: String): JSONObject = try {
        JSONObject(raw)
    } catch (_: JSONException) {
        JSONObject()
    }

    private fun canonicalProfileId(raw: Any?): String? {
        if (raw !is String) return null
        val value = raw.trim()
        if (value.isBlank() || value.length > 128 || value.contains("..") ||
            value.contains('/') || value.contains('\\') || value.any { it.code < 0x20 || it.code == 0x7f }
        ) return null
        val ascii = Normalizer.normalize(
            value.replace("İ", "i").replace("ı", "i").replace("ß", "ss").replace("ẞ", "ss")
                .replace("đ", "d").replace("Đ", "d").replace("ð", "d").replace("Ð", "d")
                .replace("þ", "th").replace("Þ", "th")
                .replace("æ", "ae").replace("Æ", "ae").replace("œ", "oe").replace("Œ", "oe")
                .replace("ø", "o").replace("Ø", "o").replace("ł", "l").replace("Ł", "l"),
            Normalizer.Form.NFKD
        ).replace(Regex("\\p{M}+"), "").uppercase()
        if (!ascii.matches(Regex("(PROFILE-[A-Z0-9_-]{1,60}|PROFIL-[A-Z0-9_-]{1,60}|P[0-9]{1,10})"))) return null
        return ascii
    }
}
