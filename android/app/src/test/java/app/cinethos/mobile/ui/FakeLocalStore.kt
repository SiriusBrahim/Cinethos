package app.cinethos.mobile.ui

import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.domain.library.DuplicateDetector
import app.cinethos.mobile.domain.library.ItemPreferences
import app.cinethos.mobile.ui.store.LocalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLocalStore(
    initialItems: List<SavedItemEntity> = emptyList(),
    initialProfiles: List<ProfileEntity> = listOf(testProfile)
) : LocalStore {
    private val profilesFlow = MutableStateFlow(initialProfiles)
    private val itemsFlow = MutableStateFlow(initialItems)
    private val specialFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    private val preferencesFlow = MutableStateFlow<Map<String, ItemPreferences>>(emptyMap())
    private val activeFlow = MutableStateFlow<String?>(initialProfiles.firstOrNull()?.profileId)
    private var activeId: String? = initialProfiles.firstOrNull()?.profileId

    /** Testlerin gerçek durumu okuması için (yalnız test yardımcısı). */
    fun itemsSnapshot(): List<SavedItemEntity> = itemsFlow.value

    override fun observeProfiles(): Flow<List<ProfileEntity>> = profilesFlow

    override fun observeItems(profileId: String): Flow<List<SavedItemEntity>> =
        itemsFlow.map { items -> items.filter { it.profileId == profileId } }

    override fun observeActiveProfileId(): Flow<String?> = activeFlow

    /**
     * UI testi yardımcısı: yedek geri yüklemesinin Room'a yazdığı sonucu
     * taklit eder. Profiller, kayıtlar ve aktif profil birlikte değişir.
     */
    fun simulateRestore(
        restoredProfile: ProfileEntity,
        restoredItems: List<SavedItemEntity>,
        keepExistingProfiles: Boolean = true
    ) {
        val base = if (keepExistingProfiles) profilesFlow.value else emptyList()
        profilesFlow.value = (base.filterNot { it.profileId == restoredProfile.profileId }) + restoredProfile
        itemsFlow.value = itemsFlow.value.filterNot { item ->
            restoredItems.any {
                it.profileId == item.profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId
            }
        } + restoredItems
        activeFlow.value = restoredProfile.profileId
        activeId = restoredProfile.profileId
    }

    override suspend fun activeProfileId(): String? = activeId

    override suspend fun ensureDefaultProfile(): ProfileEntity {
        val existing = profilesFlow.value.firstOrNull()
        if (existing != null) return existing
        profilesFlow.value = listOf(testProfile)
        activeId = testProfile.profileId
        activeFlow.value = testProfile.profileId
        return testProfile
    }

    override suspend fun selectProfile(profileId: String) {
        require(profilesFlow.value.any { it.profileId == profileId })
        activeId = profileId
        activeFlow.value = profileId
    }

    override suspend fun createProfile(name: String): ProfileEntity {
        val created = testProfile.copy(
            profileId = "PROFILE-${profilesFlow.value.size + 1}",
            name = name.trim()
        )
        profilesFlow.value = profilesFlow.value + created
        return created
    }

    override suspend fun getItem(
        profileId: String,
        mediaType: String,
        mediaId: String
    ): SavedItemEntity? = itemsFlow.value.firstOrNull {
        it.profileId == profileId && it.mediaType == mediaType && it.mediaId == mediaId
    }

    override suspend fun setWatchStatus(item: SavedItemEntity, status: String) {
        itemsFlow.value = itemsFlow.value.map {
            if (it.profileId == item.profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId) {
                it.copy(status = status)
            } else {
                it
            }
        }
    }

    override suspend fun setSpecialStatus(item: SavedItemEntity, status: String?) {
        val key = "${item.mediaType}:${item.mediaId}"
        // Gizleme ve ilgilenmeme bağımsızdır; yalnızca istenen bayrak değişir.
        val current = preferencesFlow.value[key] ?: ItemPreferences.NONE
        val next = when (status) {
            app.cinethos.mobile.data.repository.CinethosLocalRepository.SPECIAL_DISLIKED ->
                current.copy(disliked = true)
            app.cinethos.mobile.data.repository.CinethosLocalRepository.SPECIAL_HIDDEN ->
                current.copy(hidden = true)
            else -> ItemPreferences.NONE
        }
        preferencesFlow.value = preferencesFlow.value.toMutableMap().apply {
            if (next == ItemPreferences.NONE) remove(key) else put(key, next)
        }
        specialFlow.value = preferencesFlow.value.mapNotNull { (mediaKey, prefs) ->
            prefs.effectivePreference?.let { mediaKey to it }
        }.toMap()
    }

    override suspend fun setRating(item: SavedItemEntity, rating: Double?) {
        itemsFlow.value = itemsFlow.value.map {
            if (it.profileId == item.profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId) {
                it.copy(personalRating = rating)
            } else {
                it
            }
        }
    }

    // UI testleri bu yolu tetiklemez; gerçek kural domain ve repository testinde
    // doğrulanır. Sahte depo satırı değiştirmeden döndürür.
    override suspend fun advanceEpisode(item: SavedItemEntity): SavedItemEntity? = item

    override suspend fun getSpecialStatuses(profileId: String): Map<String, String> =
        specialFlow.value

    override suspend fun getSpecialPreferences(profileId: String): Map<String, ItemPreferences> =
        preferencesFlow.value

    override suspend fun saveRemote(
        item: app.cinethos.mobile.ui.model.MediaUi,
        profileId: String,
        status: String
    ): SavedItemEntity {
        val existing = itemsFlow.value.firstOrNull {
            it.profileId == profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId
        }
        val entity = SavedItemEntity(
            profileId = profileId,
            mediaType = item.mediaType,
            mediaId = item.mediaId,
            title = item.title,
            status = status,
            personalRating = existing?.personalRating,
            updatedAt = "2026-12-04T00:00:00.000Z",
            payloadJson = item.payloadJsonForTest()
        )
        itemsFlow.value = itemsFlow.value.filterNot {
            it.profileId == profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId
        } + entity
        return entity
    }

    override suspend fun removeItem(item: SavedItemEntity): Boolean {
        val before = itemsFlow.value
        itemsFlow.value = before.filterNot {
            it.profileId == item.profileId && it.mediaType == item.mediaType && it.mediaId == item.mediaId
        }
        return itemsFlow.value.size != before.size
    }

    override suspend fun duplicateCandidates(profileId: String): List<DuplicateCandidate> =
        DuplicateDetector.detect(itemsFlow.value.filter { it.profileId == profileId })

    override suspend fun mergeDuplicate(
        profileId: String,
        keepMediaType: String,
        keepMediaId: String,
        dropMediaType: String,
        dropMediaId: String
    ): SavedItemEntity? {
        if (keepMediaType != dropMediaType || keepMediaId == dropMediaId) return null
        val keep = itemsFlow.value.firstOrNull {
            it.profileId == profileId && it.mediaType == keepMediaType && it.mediaId == keepMediaId
        } ?: return null
        val drop = itemsFlow.value.firstOrNull {
            it.profileId == profileId && it.mediaType == dropMediaType && it.mediaId == dropMediaId
        } ?: return null
        val merged = DuplicateDetector.merge(keep, drop, "2026-12-05T00:00:00.000Z")
        itemsFlow.value = itemsFlow.value.filterNot {
            it.profileId == profileId && it.mediaType == dropMediaType && it.mediaId == dropMediaId
        }.map { if (it == keep) merged else it }
        return merged
    }

    private fun app.cinethos.mobile.ui.model.MediaUi.payloadJsonForTest(): String =
        """{"id":"$mediaId","media_type":"$mediaType","title":"$title","status":"$watchStatus"}"""

    companion object {
        val testProfile = ProfileEntity(
            profileId = "PROFILE-TEST",
            name = "Test Profili",
            createdAt = "2026-01-01T00:00:00.000Z",
            preferencesJson = "{}",
            isDemo = false,
            sourceSchemaVersion = 3
        )

        fun item(
            id: String = "603",
            title: String = "The Matrix",
            status: String = "watchlist",
            type: String = "movie"
        ) = SavedItemEntity(
            profileId = testProfile.profileId,
            mediaType = type,
            mediaId = id,
            title = title,
            status = status,
            personalRating = null,
            updatedAt = "2026-11-29T10:00:00.000Z",
            payloadJson = """
                {"title":"$title","release_date":"1999-03-31","overview":"Gerçeklik ve seçim üzerine bir bilim kurgu.","vote_average":8.2}
            """.trimIndent()
        )
    }
}
