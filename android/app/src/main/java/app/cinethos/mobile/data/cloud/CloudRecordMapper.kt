package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.data.local.entity.FavoriteActorEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import app.cinethos.mobile.ui.model.WatchStatus
import org.json.JSONArray
import org.json.JSONObject

/**
 * Maps Room rows to deterministic cloud records and back. Cloud is only a
 * transport copy; Room remains the local source of truth.
 */
object CloudRecordMapper {
    private val PROFILE_ID = Regex("^[A-Za-z0-9_-]{1,100}$")
    private val MEDIA_KEY = Regex("^(movie|tv):[^\\s:]{1,180}$")
    private val WATCH_STATUSES = setOf("watchlist", "watching", "completed")

    fun recordId(profileId: String, kind: String, key: String): String = "$profileId:$kind:$key"

    fun buildLocalRecords(
        profiles: List<ProfileEntity>,
        itemsByProfile: Map<String, List<SavedItemEntity>>,
        actorsByProfile: Map<String, List<FavoriteActorEntity>>,
        tombstonesByProfile: Map<String, List<TombstoneEntity>>,
        base: Map<String, CloudRecord>,
        deviceId: String,
        nowIso: String
    ): List<CloudRecord> {
        val records = mutableListOf<CloudRecord>()
        for (profile in profiles.sortedBy { it.profileId }) {
            if (!PROFILE_ID.matches(profile.profileId)) continue
            val profileKey = "preferences"
            val profileId = recordId(profile.profileId, "profile", profileKey)
            val profilePayload = profilePayload(profile, actorsByProfile[profile.profileId].orEmpty())
            val profileBase = base[profileId]
            val profileChanged = profileBase == null || !payloadEquivalent(profileBase.payload, profilePayload)
            val profileUpdatedAt = when {
                profileBase == null -> profile.createdAt.takeIf { it.isNotBlank() } ?: nowIso
                profileChanged -> nowIso
                else -> profileBase.updatedAt
            }
            val profileRevision = when {
                profileBase == null -> 1
                profileChanged -> profileBase.revision + 1
                else -> profileBase.revision
            }
            records += CloudRecord(
                id = profileId,
                profileId = profile.profileId,
                kind = "profile",
                key = profileKey,
                revision = profileRevision,
                updatedAt = profileUpdatedAt,
                deletedAt = null,
                deviceId = deviceId,
                payload = profilePayload
            )

            val tombstones = tombstonesByProfile[profile.profileId].orEmpty().associateBy { it.mediaKey }
            val items = itemsByProfile[profile.profileId].orEmpty().associateBy { "${it.mediaType}:${it.mediaId}" }
            val keys = (items.keys + tombstones.keys).sorted()
            for (key in keys) {
                if (!MEDIA_KEY.matches(key)) continue
                val tombstone = tombstones[key]
                val item = items[key]
                val id = recordId(profile.profileId, "item", key)
                val recordBase = base[id]
                val tombstoneActive = tombstone != null && (
                    item == null || timestampAtLeast(tombstone.deletedAt, item.updatedAt)
                )
                val payload = if (tombstoneActive) null else item?.let { itemPayload(it) }
                val deletedAt = if (tombstoneActive) tombstone?.deletedAt else null
                val localUpdatedAt = if (tombstoneActive) {
                    tombstone?.deletedAt.orEmpty()
                } else {
                    item?.updatedAt?.takeIf { it.isNotBlank() } ?: nowIso
                }
                val contentChanged = recordBase == null ||
                    (recordBase.deletedAt ?: "") != (deletedAt ?: "") ||
                    !payloadEquivalent(recordBase.payload, payload)
                val updatedAt = when {
                    recordBase == null -> localUpdatedAt
                    contentChanged -> localUpdatedAt
                    else -> recordBase.updatedAt
                }
                val revision = when {
                    recordBase == null -> 1
                    contentChanged -> recordBase.revision + 1
                    else -> recordBase.revision
                }
                records += CloudRecord(
                    id = id,
                    profileId = profile.profileId,
                    kind = "item",
                    key = key,
                    revision = revision,
                    updatedAt = updatedAt,
                    deletedAt = deletedAt,
                    deviceId = deviceId,
                    payload = payload
                )
            }
        }
        return records
    }

    fun profilePayload(profile: ProfileEntity, actors: List<FavoriteActorEntity>): JSONObject {
        val preferences = runCatching { JSONObject(profile.preferencesJson) }.getOrDefault(JSONObject())
        val actorArray = JSONArray()
        actors.sortedBy { it.actorId }.forEach { actor ->
            val payload = runCatching { JSONObject(actor.payloadJson) }.getOrDefault(JSONObject())
            payload.put("id", actor.actorId)
            payload.put("name", actor.name)
            actorArray.put(payload)
        }
        return JSONObject()
            .put("id", profile.profileId)
            .put("name", profile.name)
            .put("createdAt", profile.createdAt)
            .put("preferences", preferences)
            .put("favoriteActors", actorArray)
            .put("isDemo", profile.isDemo)
            .put("sourceSchemaVersion", profile.sourceSchemaVersion)
    }

    fun itemPayload(item: SavedItemEntity): JSONObject {
        val payload = runCatching { JSONObject(item.payloadJson) }.getOrDefault(JSONObject())
        payload.put("id", item.mediaId.toLongOrNull() ?: item.mediaId)
        payload.put("media_type", item.mediaType)
        payload.put("title", item.title)
        payload.put("status", item.status)
        if (item.personalRating != null || !payload.has("personal_rating")) {
            payload.put("personal_rating", item.personalRating ?: JSONObject.NULL)
        }
        item.updatedAt?.takeIf { it.isNotBlank() }?.let { payload.put("updatedAt", it) }
        return payload
    }

    /** Validates record shape before a remote record may touch Room. */
    fun validate(record: CloudRecord) {
        require(PROFILE_ID.matches(record.profileId)) { "INVALID_CLOUD_PROFILE" }
        require(record.id == recordId(record.profileId, record.kind, record.key)) { "INVALID_CLOUD_RECORD_ID" }
        require(record.kind in setOf("profile", "item")) { "INVALID_CLOUD_KIND" }
        if (record.kind == "profile") {
            require(record.key == "preferences") { "INVALID_CLOUD_PROFILE_KEY" }
        } else {
            require(MEDIA_KEY.matches(record.key)) { "INVALID_CLOUD_ITEM_KEY" }
        }
    }

    fun profileFromRecord(record: CloudRecord): ProfileEntity {
        validate(record)
        require(record.kind == "profile") { "INVALID_CLOUD_KIND" }
        if (!record.deletedAt.isNullOrBlank()) {
            throw IllegalArgumentException("Profil kaydı tombstone olarak uygulanamaz.")
        }
        val payload = record.payload ?: JSONObject()
        val preferences = payload.optJSONObject("preferences") ?: JSONObject()
        return ProfileEntity(
            profileId = record.profileId,
            name = payload.optString("name", "").trim().ifBlank { "Profilim" }.take(40),
            createdAt = payload.optString("createdAt", "").take(40),
            preferencesJson = preferences.toString(),
            isDemo = payload.optBoolean("isDemo", false),
            sourceSchemaVersion = payload.optInt("sourceSchemaVersion", 3).let { if (it in 1..3) it else 3 }
        )
    }

    fun actorsFromProfileRecord(record: CloudRecord, existing: List<FavoriteActorEntity>): List<FavoriteActorEntity>? {
        val array = record.payload?.optJSONArray("favoriteActors") ?: return null
        val actors = mutableListOf<FavoriteActorEntity>()
        for (index in 0 until array.length()) {
            val actor = array.optJSONObject(index) ?: continue
            val id = actor.optLong("id", Long.MIN_VALUE)
            if (id == Long.MIN_VALUE) continue
            val name = actor.optString("name", "").trim().take(120)
            if (name.isBlank()) continue
            actors += FavoriteActorEntity(record.profileId, id, name, actor.toString())
        }
        return actors
    }

    fun itemFromRecord(record: CloudRecord): SavedItemEntity {
        validate(record)
        require(record.kind == "item" && record.deletedAt.isNullOrBlank()) { "INVALID_CLOUD_ITEM" }
        val separator = record.key.indexOf(':')
        val mediaType = record.key.substring(0, separator)
        val mediaId = record.key.substring(separator + 1)
        val payload = record.payload ?: JSONObject()
        val title = payload.optString("title", "").trim().ifBlank { payload.optString("name", "").trim() }
            .ifBlank { "Başlıksız içerik" }.take(180)
        val rawStatus = payload.optString("status", WatchStatus.WATCHLIST).ifBlank { WatchStatus.WATCHLIST }
        val status = if (rawStatus in WATCH_STATUSES) rawStatus else WatchStatus.WATCHLIST
        val rating = if (payload.has("personal_rating") && !payload.isNull("personal_rating")) {
            payload.optDouble("personal_rating").takeIf { !it.isNaN() && it in 0.0..10.0 }
        } else null
        val updatedAt = record.updatedAt.takeIf { it.isNotBlank() }
        payload.put("id", mediaId.toLongOrNull() ?: mediaId)
        payload.put("media_type", mediaType)
        payload.put("title", title)
        payload.put("status", status)
        payload.put("personal_rating", rating ?: JSONObject.NULL)
        updatedAt?.let { payload.put("updatedAt", it) }
        return SavedItemEntity(
            profileId = record.profileId,
            mediaType = mediaType,
            mediaId = mediaId,
            title = title,
            status = status,
            personalRating = rating,
            updatedAt = updatedAt,
            payloadJson = payload.toString()
        )
    }

    fun tombstoneFromRecord(record: CloudRecord): TombstoneEntity {
        validate(record)
        require(record.kind == "item" && !record.deletedAt.isNullOrBlank()) { "INVALID_CLOUD_TOMBSTONE" }
        return TombstoneEntity(
            profileId = record.profileId,
            mediaKey = record.key,
            deletedAt = record.deletedAt!!
        )
    }

    fun mediaKeyOf(record: CloudRecord): Pair<String, String>? {
        if (record.kind != "item") return null
        val separator = record.key.indexOf(':')
        if (separator <= 0) return null
        return record.key.substring(0, separator) to record.key.substring(separator + 1)
    }

    private fun payloadEquivalent(a: JSONObject?, b: JSONObject?): Boolean {
        if (a == null || b == null) return a == null && b == null
        return CloudSyncPlanner.stableStringify(a) == CloudSyncPlanner.stableStringify(b)
    }

    private fun timestampAtLeast(candidate: String?, reference: String?): Boolean {
        if (candidate.isNullOrBlank()) return false
        if (reference.isNullOrBlank()) return true
        val candidateMs = app.cinethos.mobile.core.time.IsoTime.parseIso(candidate)
        val referenceMs = app.cinethos.mobile.core.time.IsoTime.parseIso(reference)
        return if (candidateMs != null && referenceMs != null) candidateMs >= referenceMs else candidate >= reference
    }
}
