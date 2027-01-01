package app.cinethos.mobile.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import app.cinethos.mobile.ui.contract.CatalogFilter
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.CatalogLoadState
import app.cinethos.mobile.ui.contract.CatalogMediaType
import app.cinethos.mobile.ui.contract.RecommendationItem
import app.cinethos.mobile.ui.contract.RecommendationLoadState
import app.cinethos.mobile.ui.contract.SearchLoadState
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.state.DiscoverSessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P1-3 / A14 — Keşfet orkestrasyonu ViewModel üzerinden deterministik koşar.
 *
 * Kanıtlanan sözleşmeler:
 *  - aynı istek anahtarı ağ geçidine iki kez gitmez,
 *  - "Sana Özel" birikimi aynı yapımı iki kez göstermez,
 *  - kapsam değişimi geçici listeleri temizler,
 *  - süreç yeniden kurulumunda SavedStateHandle hafif durumu geri getirir,
 *    ağ/Room kaynaklı liste geri gelmez (geçici kabul edilmez).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiscoverViewModelOrchestrationTest {

    private val filters = listOf(
        CatalogFilter("popular", "Popüler"),
        CatalogFilter("top_rated", "En yüksek puan")
    )

    @Test
    fun catalogRequestsAreDeduplicatedByRequestKey() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway()

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        assertEquals("Aynı istek anahtarı ikinci kez ağ geçidine gitmemeli.", 1, gateway.discoverCalls)

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 1)
        assertEquals("Yenileme anahtarı yeni istek üretmeli.", 2, gateway.discoverCalls)

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.TV, "popular", null, 1)
        assertEquals("Tür değişimi yeni istek üretmeli.", 3, gateway.discoverCalls)
    }

    @Test
    fun notConfiguredCatalogAndRecommendationsCanRetryWhenConfigurationAppears() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway(isConfigured = false)

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        assertTrue(session.catalogState.value is CatalogLoadState.NotConfigured)
        assertEquals(0, gateway.discoverCalls)
        assertEquals(0, gateway.forYouCalls)

        gateway.isConfigured = true
        gateway.catalogResult = CatalogLoadState.Content(listOf(media("31")), 1, false)
        gateway.forYouResults += RecommendationLoadState.Content(listOf(item("32")), exhausted = true)

        // Aynı istek anahtarıyla tekrar çağrı artık yapılandırma hazır olduğu
        // için çalışmalı; NotConfigured daha önce tamamlanmış sayılmamalı.
        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)

        assertEquals(1, gateway.discoverCalls)
        assertEquals(1, gateway.forYouCalls)
        assertTrue(session.catalogState.value is CatalogLoadState.Content)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Content)
    }

    @Test
    fun catalogPagesAreDeduplicatedByPageToken() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway()
        session.catalogHasMoreState.value = true

        vm.loadNextCatalogPage(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 2)
        vm.loadNextCatalogPage(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 2)
        assertEquals("Aynı sayfa anahtarı ikinci kez istenmemeli.", 1, gateway.pageCalls)
    }

    @Test
    fun forYouAccumulatesWithoutDuplicateKeys() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway()
        gateway.forYouResults += RecommendationLoadState.Content(
            listOf(item("1"), item("2")),
            exhausted = false
        )
        gateway.forYouResults += RecommendationLoadState.Content(
            listOf(item("2"), item("3")),
            exhausted = true
        )

        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 1, 20)

        assertEquals(2, gateway.forYouCalls)
        val keys = session.accumulatedRecommendationsState.value.map { it.media.key }
        assertEquals(listOf("movie:1", "movie:2", "movie:3"), keys)
        assertEquals(setOf("movie:1", "movie:2", "movie:3"), session.seenKeysState.value)
        val state = session.forYouStateState.value
        assertTrue(state is RecommendationLoadState.Content)
        assertTrue("İkinci sayfa sondu: tükendi işareti beklenir.", (state as RecommendationLoadState.Content).exhausted)
    }

    @Test
    fun scopeChangeClearsTransientSessionStateAndKeepsRestoredProgress() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        first.persistProgress(page = 3, hasMore = true, hideListedItems = true)

        val restored = DiscoverViewModel(handle)
        val session = DiscoverSessionState()
        session.catalogItemsState.value = listOf(media("1"))
        session.seenKeysState.value = setOf("movie:9")

        // İlk kapsam: süreç ölümünden gelen sayfa korunur, liste temizlenmez
        // (liste zaten bu süreçte boş başlar; burada yalnız ilerleme sınanır).
        assertFalse(restored.applyScope(session, "p1", CatalogMediaType.MOVIE, false))
        assertEquals(3, session.catalogPageState.intValue)
        assertTrue(session.catalogHasMoreState.value)
        assertTrue(session.hideListedItemsState.value)

        // Kapsam değişimi: geçici durum sıfırlanır.
        val changed = restored.applyScope(session, "p1", CatalogMediaType.TV, false)
        assertTrue(changed)
        assertEquals(1, session.catalogPageState.intValue)
        assertFalse(session.catalogHasMoreState.value)
        assertTrue("Geçici liste temizlenmeli.", session.catalogItemsState.value.isEmpty())
        assertTrue("Gösterilen anahtarlar temizlenmeli.", session.seenKeysState.value.isEmpty())
        assertNull(session.selectedGenreIdState.value)
    }

    @Test
    fun processRecreationRestoresLightStateButNotNetworkLists() = runBlocking {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        val firstSession = DiscoverSessionState()
        val gateway = CountingGateway(
            catalogResult = CatalogLoadState.Content(listOf(media("7")), page = 2, hasMore = true)
        )
        first.loadCatalog(firstSession, gateway, filters, CatalogMediaType.MOVIE, "popular", 18, 0)
        first.persist(CatalogMediaType.MOVIE, "popular", 18)
        first.persistProgress(page = 2, hasMore = true, hideListedItems = true)
        assertEquals(1, firstSession.catalogItemsState.value.size)

        // Yeni süreç: yeni ViewModel + yeni oturum nesnesi.
        val restored = DiscoverViewModel(handle)
        val restoredSession = DiscoverSessionState()
        restored.restoreSelectionInto(restoredSession)

        assertEquals("Seçim SavedStateHandle'dan geri gelmeli.", 18, restoredSession.selectedGenreIdState.value)
        assertEquals("popular", restoredSession.selectedFilterIdState.value)
        assertEquals(2, restored.restoredCatalogPage())
        assertTrue(restored.restoredHideListedItems())
        assertTrue(
            "Ağdan gelen satırlar kalıcı sayılmaz; yeni oturum boş başlar.",
            restoredSession.catalogItemsState.value.isEmpty()
        )

        restored.applyScope(restoredSession, "p1", CatalogMediaType.MOVIE, false)
        assertEquals(2, restoredSession.catalogPageState.intValue)
    }

    @Test
    fun cancelledCatalogLoadResetsLoadingStateAndAllowsRetry() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway(
            catalogResult = CatalogLoadState.Content(listOf(media("5")), page = 1, hasMore = false)
        )
        gateway.cancelNextDiscover = true

        var cancelled = false
        try {
            vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertTrue("Cancelled load must not leave Loading", session.catalogState.value is CatalogLoadState.Idle)
        assertFalse(session.catalogLoadingMoreState.value)

        // Same request key must be retryable after cancellation.
        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        assertTrue(session.catalogState.value is CatalogLoadState.Content)
        assertEquals(1, session.catalogItemsState.value.size)
    }

    @Test
    fun cancelledNextPageAndForYouCallsClearBusyFlagsAndRetry() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway(
            catalogResult = CatalogLoadState.Content(listOf(media("8")), page = 2, hasMore = true)
        )
        session.catalogHasMoreState.value = true
        gateway.cancelNextPage = true
        var pageCancelled = false
        try {
            vm.loadNextCatalogPage(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 2)
        } catch (_: CancellationException) {
            pageCancelled = true
        }
        assertTrue(pageCancelled)
        assertFalse("Cancelled page load must clear loading flag", session.catalogLoadingMoreState.value)
        vm.loadNextCatalogPage(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 2)
        assertEquals(2, session.catalogPageState.intValue)
        assertEquals(1, session.catalogItemsState.value.size)

        gateway.forYouResults += RecommendationLoadState.Content(listOf(item("3")), exhausted = true)
        gateway.cancelNextForYou = true
        var recoCancelled = false
        try {
            vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        } catch (_: CancellationException) {
            recoCancelled = true
        }
        assertTrue(recoCancelled)
        assertFalse(session.loadingMoreState.value)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Idle)
        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Content)
        assertEquals(listOf("movie:3"), session.accumulatedRecommendationsState.value.map { it.media.key })
    }

    @Test
    fun restoredTransientLoadStatesStartIdleInsteadOfStuckSpinnerOrBlankError() {
        val handle = SavedStateHandle()
        val first = DiscoverViewModel(handle)
        first.persistCatalogLoadState(CatalogLoadState.Loading)
        first.persistRecommendationLoadState(RecommendationLoadState.Loading)
        val restoredLoading = DiscoverViewModel(handle)
        assertTrue("Loading state must not survive process death", restoredLoading.restoredCatalogLoadState() is CatalogLoadState.Idle)
        assertTrue(restoredLoading.restoredRecommendationLoadState() is RecommendationLoadState.Idle)

        first.persistCatalogLoadState(CatalogLoadState.Error("geçici hata"))
        first.persistRecommendationLoadState(RecommendationLoadState.Error("geçici hata"))
        val restoredError = DiscoverViewModel(handle)
        assertTrue("Blank error state must not survive process death", restoredError.restoredCatalogLoadState() is CatalogLoadState.Idle)
        assertTrue(restoredError.restoredRecommendationLoadState() is RecommendationLoadState.Idle)

        first.persistCatalogLoadState(CatalogLoadState.NotConfigured())
        first.persistRecommendationLoadState(RecommendationLoadState.Unavailable)
        val restoredStable = DiscoverViewModel(handle)
        assertTrue(restoredStable.restoredCatalogLoadState() is CatalogLoadState.NotConfigured)
        assertEquals(RecommendationLoadState.Unavailable, restoredStable.restoredRecommendationLoadState())
    }

    @Test
    fun catalogFailureStatesClearItemsAndReachTheSession() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        val session = DiscoverSessionState()
        val gateway = CountingGateway(catalogResult = CatalogLoadState.Offline)
        session.catalogItemsState.value = listOf(media("1"))

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        assertTrue(session.catalogState.value is CatalogLoadState.Offline)
        assertTrue(session.catalogItemsState.value.isEmpty())

        gateway.catalogResult = CatalogLoadState.Error("TMDB yanıtı okunamadı")
        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 1)
        val error = session.catalogState.value as CatalogLoadState.Error
        assertEquals("TMDB yanıtı okunamadı", error.message)
        assertTrue(session.catalogItemsState.value.isEmpty())
    }

    @Test
    fun transientCatalogFailureRetriesWithBackoffAndSuccessClearsError() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        vm.retryDelay = {}
        val session = DiscoverSessionState()
        val gateway = CountingGateway(
            catalogResults = mutableListOf(
                CatalogLoadState.Offline,
                CatalogLoadState.Content(listOf(media("9")), page = 1, hasMore = false)
            )
        )

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)

        assertEquals("Geçici hata bir kez yeniden denenmeli.", 2, gateway.discoverCalls)
        assertTrue(session.catalogState.value is CatalogLoadState.Content)
        assertTrue(modelErrorCleared(vm))
        assertEquals(listOf("movie:9"), session.catalogItemsState.value.map { it.key })
    }

    @Test
    fun timeoutFailureIsRetriedAndClearedOnSuccess() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        vm.retryDelay = {}
        val session = DiscoverSessionState()
        val gateway = CountingGateway(
            catalogResults = mutableListOf(
                CatalogLoadState.Error("TMDB isteği zaman aşımına uğradı. Bağlantıyı kontrol edip yeniden deneyin."),
                CatalogLoadState.Content(listOf(media("4")), page = 1, hasMore = false)
            )
        )

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)

        assertEquals(2, gateway.discoverCalls)
        assertTrue(session.catalogState.value is CatalogLoadState.Content)
        assertTrue(modelErrorCleared(vm))
    }

    @Test
    fun failedCatalogRequestIsBoundedAndRetryableOnNextCall() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        vm.retryDelay = {}
        val session = DiscoverSessionState()
        val gateway = CountingGateway(catalogResult = CatalogLoadState.Offline)

        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)

        assertEquals("Yeniden deneme sayısı sınırlı olmalı.", 3, gateway.discoverCalls)
        assertTrue(session.catalogState.value is CatalogLoadState.Offline)

        // Aynı istek anahtarı başarısızlıktan sonra kilitlenmemeli.
        gateway.catalogResult = CatalogLoadState.Content(listOf(media("6")), page = 1, hasMore = false)
        vm.loadCatalog(session, gateway, filters, CatalogMediaType.MOVIE, "popular", null, 0)
        assertEquals(4, gateway.discoverCalls)
        assertTrue(session.catalogState.value is CatalogLoadState.Content)
    }

    @Test
    fun forYouErrorIsRetriedAndSuccessClearsErrorState() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        vm.retryDelay = {}
        val session = DiscoverSessionState()
        val gateway = CountingGateway()
        gateway.forYouResults += RecommendationLoadState.Error("Aday havuzu alınamadı. Bağlantını kontrol edip yeniden dene.")
        gateway.forYouResults += RecommendationLoadState.Content(listOf(item("1")), exhausted = true)

        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)

        assertEquals("Öneri hatası bir kez yeniden denenmeli.", 2, gateway.forYouCalls)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Content)
        assertFalse(vm.recommendationLoadStateState.value is RecommendationLoadState.Error)
    }

    @Test
    fun failedForYouRequestIsRetryableWithTheSameToken() = runBlocking {
        val vm = DiscoverViewModel(SavedStateHandle())
        vm.retryDelay = {}
        val session = DiscoverSessionState()
        val gateway = CountingGateway()
        repeat(3) { gateway.forYouResults += RecommendationLoadState.Error("geçici ağ hatası") }

        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        assertEquals(3, gateway.forYouCalls)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Error)

        gateway.forYouResults += RecommendationLoadState.Content(listOf(item("2")), exhausted = true)
        vm.loadForYou(session, gateway, "p1", CatalogMediaType.MOVIE, 0, 20)
        assertEquals("Aynı jetonla sonraki çağrı ağ geçidine gitmeli.", 4, gateway.forYouCalls)
        assertTrue(session.forYouStateState.value is RecommendationLoadState.Content)
    }

    private fun modelErrorCleared(vm: DiscoverViewModel): Boolean =
        vm.catalogLoadStateState.value !is CatalogLoadState.Error

    private fun item(id: String): RecommendationItem =
        RecommendationItem(media = media(id), score = 0.5, reasons = listOf("test"))

    private fun media(id: String, type: String = "movie"): MediaUi = MediaUi(
        key = "$type:$id",
        profileId = "",
        mediaType = type,
        mediaId = id,
        title = "Yapım $id",
        originalTitle = null,
        year = "2020",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = 7.0,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null
    )

    private class CountingGateway(
        override var isConfigured: Boolean = true,
        var catalogResult: CatalogLoadState = CatalogLoadState.Content(emptyList(), 1, false),
        val catalogResults: MutableList<CatalogLoadState> = mutableListOf()
    ) : CatalogGateway {
        var discoverCalls = 0
        var pageCalls = 0
        var forYouCalls = 0
        var cancelNextDiscover = false
        var cancelNextPage = false
        var cancelNextForYou = false
        val forYouResults = mutableListOf<RecommendationLoadState>()

        override suspend fun discover(
            type: CatalogMediaType,
            filter: CatalogFilter,
            genreId: Int?
        ): CatalogLoadState {
            discoverCalls++
            if (cancelNextDiscover) {
                cancelNextDiscover = false
                throw CancellationException("cancelled discover")
            }
            if (catalogResults.isNotEmpty()) return catalogResults.removeAt(0)
            return catalogResult
        }

        override suspend fun discoverPage(
            type: CatalogMediaType,
            filter: CatalogFilter,
            page: Int,
            genreId: Int?
        ): CatalogLoadState {
            pageCalls++
            if (cancelNextPage) {
                cancelNextPage = false
                throw CancellationException("cancelled page")
            }
            return catalogResult
        }

        override suspend fun search(query: String, type: CatalogMediaType?): SearchLoadState =
            SearchLoadState.Content(emptyList())

        override suspend fun forYou(
            profileId: String?,
            type: CatalogMediaType?,
            seen: Set<String>,
            limit: Int
        ): RecommendationLoadState {
            forYouCalls++
            if (cancelNextForYou) {
                cancelNextForYou = false
                throw CancellationException("cancelled forYou")
            }
            return if (forYouResults.isEmpty()) {
                RecommendationLoadState.Empty()
            } else {
                forYouResults.removeAt(0)
            }
        }
    }
}
