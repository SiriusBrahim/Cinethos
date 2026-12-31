package app.cinethos.mobile.ui.store

import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.domain.library.ItemPreferences
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.toLibraryPayload
import kotlinx.coroutines.flow.Flow

/**
 * Presentation-facing boundary for local profiles/items. Screens depend on this
 * interface, not Room, so UI tests can provide deterministic fakes.
 */
interface LocalStore {
    fun observeProfiles(): Flow<List<ProfileEntity>>
    fun observeItems(profileId: String): Flow<List<SavedItemEntity>>
    /** Kanonik aktif profil kimliği; yedek geri yükleme sonrası da güncellenir. */
    fun observeActiveProfileId(): Flow<String?> = kotlinx.coroutines.flow.flowOf(null)
    /** A3: aktif profil yalnızca Room metadata kaydından okunur (suspend). */
    suspend fun activeProfileId(): String?
    suspend fun ensureDefaultProfile(): ProfileEntity
    suspend fun selectProfile(profileId: String)
    suspend fun createProfile(name: String): ProfileEntity
    suspend fun getItem(profileId: String, mediaType: String, mediaId: String): SavedItemEntity?
    suspend fun setWatchStatus(item: SavedItemEntity, status: String)
    suspend fun setSpecialStatus(item: SavedItemEntity, status: String?)
    suspend fun setRating(item: SavedItemEntity, rating: Double?)

    /** Faz 4 daraltılmış dilim: bir TV kaydını bir bölüm ilerletir. */
    suspend fun advanceEpisode(item: SavedItemEntity): SavedItemEntity?
    suspend fun getSpecialStatuses(profileId: String): Map<String, String>

    /** Gizleme ve ilgilenmeme bayrakları birbirinden bağımsızdır. */
    suspend fun getSpecialPreferences(profileId: String): Map<String, ItemPreferences>

    /** Arama/keşif sonucunu doğrudan seçilen listeye yazar (gerçek DB işlemi). */
    suspend fun saveRemote(item: MediaUi, profileId: String, status: String): SavedItemEntity

    /** Kaydı kütüphaneden çıkarır. */
    suspend fun removeItem(item: SavedItemEntity): Boolean

    /** Kullanıcıya gösterilecek olası çift kayıtlar (salt okuma). */
    suspend fun duplicateCandidates(profileId: String): List<DuplicateCandidate>

    /** Kullanıcı onaylı çift kayıt birleştirmesi; onay yoksa çağrılmaz. */
    suspend fun mergeDuplicate(
        profileId: String,
        keepMediaType: String,
        keepMediaId: String,
        dropMediaType: String,
        dropMediaId: String
    ): SavedItemEntity?
}

class RepositoryLocalStore(
    private val repository: CinethosLocalRepository
) : LocalStore {
    override fun observeProfiles(): Flow<List<ProfileEntity>> = repository.observeProfiles()
    override fun observeItems(profileId: String): Flow<List<SavedItemEntity>> =
        repository.observeItems(profileId)
    override fun observeActiveProfileId(): Flow<String?> = repository.observeActiveProfileId()

    override suspend fun activeProfileId(): String? = repository.activeProfileId()

    override suspend fun ensureDefaultProfile(): ProfileEntity = repository.ensureDefaultProfile()

    override suspend fun selectProfile(profileId: String) = repository.selectProfile(profileId)

    override suspend fun createProfile(name: String): ProfileEntity = repository.createProfile(name)

    override suspend fun getItem(profileId: String, mediaType: String, mediaId: String): SavedItemEntity? =
        repository.getItem(profileId, mediaType, mediaId)

    override suspend fun setWatchStatus(item: SavedItemEntity, status: String) =
        repository.setWatchStatus(item, status)

    override suspend fun setSpecialStatus(item: SavedItemEntity, status: String?) =
        repository.setSpecialStatus(item, status)

    override suspend fun setRating(item: SavedItemEntity, rating: Double?) =
        repository.setRating(item, rating)

    override suspend fun advanceEpisode(item: SavedItemEntity): SavedItemEntity? =
        repository.advanceEpisode(item)

    override suspend fun getSpecialStatuses(profileId: String): Map<String, String> =
        repository.getSpecialStatuses(profileId)

    override suspend fun getSpecialPreferences(profileId: String): Map<String, ItemPreferences> =
        repository.getSpecialPreferences(profileId)

    override suspend fun saveRemote(item: MediaUi, profileId: String, status: String): SavedItemEntity =
        repository.saveItem(
            profileId = profileId,
            mediaType = item.mediaType,
            mediaId = item.mediaId,
            title = item.title,
            status = status,
            payloadJson = item.toLibraryPayload()
        )

    override suspend fun removeItem(item: SavedItemEntity): Boolean =
        repository.removeItem(item.profileId, item.mediaType, item.mediaId)

    override suspend fun duplicateCandidates(profileId: String): List<DuplicateCandidate> =
        repository.duplicateCandidates(profileId)

    override suspend fun mergeDuplicate(
        profileId: String,
        keepMediaType: String,
        keepMediaId: String,
        dropMediaType: String,
        dropMediaId: String
    ): SavedItemEntity? = repository.mergeDuplicate(
        profileId, keepMediaType, keepMediaId, dropMediaType, dropMediaId
    )
}
