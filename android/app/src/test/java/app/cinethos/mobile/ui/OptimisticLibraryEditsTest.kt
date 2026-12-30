package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.state.LibraryEdit
import app.cinethos.mobile.ui.state.OptimisticLibraryEdits
import app.cinethos.mobile.ui.state.withLibraryEdit
import app.cinethos.mobile.ui.state.libraryEditKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Faz 2/G — iyimser güncelleme, geri alma ve hızlı art arda işlem sırası.
 *
 * Testler [OptimisticLibraryEdits.execute] üzerinden çalışır: `submit` yalnızca
 * bu gövdeyi kapsam içinde başlatan ince bir sarmalayıcıdır.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OptimisticLibraryEditsTest {

    private fun media() = MediaUi(
        key = "movie:603",
        profileId = "PROFILE-A",
        mediaType = "movie",
        mediaId = "603",
        title = "The Matrix",
        originalTitle = null,
        year = "1999",
        overview = "",
        tagline = null,
        posterPath = null,
        backdropPath = null,
        voteAverage = null,
        genres = emptyList(),
        cast = emptyList(),
        runtimeMinutes = null,
        seasonCount = null,
        watchStatus = "watchlist",
        personalRating = null,
        specialStatus = null,
        updatedAt = null,
        releaseStatus = null
    )

    /** `submit` sarmalayıcısı için kapsam; testler `execute` kullanır. */
    private fun newEdits() = OptimisticLibraryEdits(
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
    )

    @Test
    fun optimisticStateIsVisibleBeforeTheWriteCompletes() = runTest {
        val edits = newEdits()
        val gate = CompletableDeferred<Unit>()

        val job = launch { edits.execute("movie:603", LibraryEdit.Status("completed")) { gate.await() } }
        testScheduler.runCurrent()

        assertEquals(LibraryEdit.Status("completed"), edits.edits.value["movie:603"])
        assertEquals(
            "UI katmanı hemen yeni durumu göstermeli",
            "completed",
            media().withLibraryEdit(edits.edits.value["movie:603"]).watchStatus
        )

        gate.complete(Unit)
        job.join()
        assertNull("Başarılı yazmadan sonra Room değeri devralır", edits.edits.value["movie:603"])
        assertEquals(0, edits.pendingCount)
    }

    @Test
    fun failedWriteRollsBackTheOptimisticChange() = runTest {
        val edits = newEdits()
        var failure: Throwable? = null

        edits.execute(
            key = "movie:603",
            edit = LibraryEdit.Status("completed"),
            onFailure = { failure = it }
        ) {
            throw IllegalStateException("disk hatası")
        }

        assertNull("Hata sonrası UI eski duruma dönmeli", edits.edits.value["movie:603"])
        assertNotNull(failure)
        assertEquals("watchlist", media().withLibraryEdit(edits.edits.value["movie:603"]).watchStatus)
    }

    @Test
    fun successCallbackFailureIsNotMisreportedAsPersistenceFailure() = runTest {
        val edits = newEdits()
        var failures = 0
        val result = runCatching {
            edits.execute(
                key = "movie:603",
                edit = LibraryEdit.Status("completed"),
                onFailure = { failures++ },
                onSuccess = { throw IllegalStateException("UI callback failed after commit") }
            ) { }
        }
        assertTrue(result.isFailure)
        assertEquals(0, failures)
        assertNull(edits.edits.value["movie:603"])
    }

    @Test
    fun staleWriteDoesNotRemoveTheNewerOptimisticState() = runTest {
        val edits = newEdits()
        val firstGate = CompletableDeferred<Unit>()
        val secondGate = CompletableDeferred<Unit>()

        val first = launch { edits.execute("movie:603", LibraryEdit.Status("watchlist")) { firstGate.await() } }
        testScheduler.runCurrent()
        val second = launch { edits.execute("movie:603", LibraryEdit.Status("completed")) { secondGate.await() } }
        testScheduler.runCurrent()

        assertEquals(
            "İkinci eylem katmanı ezmeli",
            LibraryEdit.Status("completed"),
            edits.edits.value["movie:603"]
        )

        firstGate.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(
            "Eski isteğin tamamlanması yeni katmanı silmemeli",
            LibraryEdit.Status("completed"),
            edits.edits.value["movie:603"]
        )

        secondGate.complete(Unit)
        first.join()
        second.join()
        assertNull(edits.edits.value["movie:603"])
    }

    @Test
    fun writesForTheSameKeyRunSequentially() = runTest {
        val edits = newEdits()
        val order = mutableListOf<String>()
        val firstGate = CompletableDeferred<Unit>()

        val first = launch {
            edits.execute("movie:603", LibraryEdit.Status("watching")) {
                firstGate.await()
                order += "first"
            }
        }
        testScheduler.runCurrent()
        val second = launch {
            edits.execute("movie:603", LibraryEdit.Status("completed")) { order += "second" }
        }
        testScheduler.runCurrent()

        assertEquals("İkinci yazma birincinin bitmesini beklemeli", listOf<String>(), order)

        firstGate.complete(Unit)
        first.join()
        second.join()
        assertEquals(listOf("first", "second"), order)
    }

    @Test
    fun failureOfAStaleWriteDoesNotReportToTheUser() = runTest {
        val edits = newEdits()
        val firstGate = CompletableDeferred<Unit>()
        val secondGate = CompletableDeferred<Unit>()
        var failures = 0

        val first = launch {
            edits.execute("movie:603", LibraryEdit.Status("watching"), onFailure = { failures++ }) {
                firstGate.await()
                throw IllegalStateException("geç kalan hata")
            }
        }
        testScheduler.runCurrent()
        val second = launch {
            edits.execute("movie:603", LibraryEdit.Status("completed")) { secondGate.await() }
        }
        testScheduler.runCurrent()

        firstGate.complete(Unit)
        first.join()
        assertEquals("Eski isteğin hatası kullanıcıya yansımamalı", 0, failures)
        assertEquals(
            "Yeni katman korunmalı",
            LibraryEdit.Status("completed"),
            edits.edits.value["movie:603"]
        )

        secondGate.complete(Unit)
        second.join()
        assertNull(edits.edits.value["movie:603"])
    }

    @Test
    fun specialOverrideAndRemovalLayerAreApplied() = runTest {
        val edits = newEdits()
        val gate = CompletableDeferred<Unit>()

        val special = launch { edits.execute("movie:603", LibraryEdit.Special("hidden")) { gate.await() } }
        testScheduler.runCurrent()
        assertEquals("hidden", media().withLibraryEdit(edits.edits.value["movie:603"]).specialStatus)
        gate.complete(Unit)
        special.join()

        val removalGate = CompletableDeferred<Unit>()
        val removal = launch { edits.execute("movie:603", LibraryEdit.Removed) { removalGate.await() } }
        testScheduler.runCurrent()
        assertEquals(LibraryEdit.Removed, edits.edits.value["movie:603"])
        removalGate.complete(Unit)
        removal.join()
        assertNull(edits.edits.value["movie:603"])
    }
    @Test
    fun sameMediaHasIndependentOptimisticStateAcrossProfiles() = runTest {
        val edits = newEdits()
        val aKey = libraryEditKey("PROFILE-A", "movie:603")
        val bKey = libraryEditKey("PROFILE-B", "movie:603")
        val aGate = CompletableDeferred<Unit>()
        val bGate = CompletableDeferred<Unit>()
        val a = launch { edits.execute(aKey, LibraryEdit.Status("completed")) { aGate.await() } }
        testScheduler.runCurrent()
        val b = launch { edits.execute(bKey, LibraryEdit.Status("watching")) { bGate.await() } }
        testScheduler.runCurrent()
        assertEquals(LibraryEdit.Status("completed"), edits.edits.value[aKey])
        assertEquals(LibraryEdit.Status("watching"), edits.edits.value[bKey])
        aGate.complete(Unit)
        a.join()
        assertNull(edits.edits.value[aKey])
        assertEquals(LibraryEdit.Status("watching"), edits.edits.value[bKey])
        bGate.complete(Unit)
        b.join()
        assertEquals(0, edits.pendingCount)
    }

    @Test
    fun cancellationClearsOverlayWithoutCallingFailureCallback() = runTest {
        val edits = newEdits()
        val gate = CompletableDeferred<Unit>()
        var failures = 0
        val job = launch {
            edits.execute("PROFILE-A::movie:603", LibraryEdit.Status("completed"),
                onFailure = { failures++ }) { gate.await() }
        }
        testScheduler.runCurrent()
        assertEquals(1, edits.pendingCount)
        job.cancel()
        job.join()
        assertEquals(0, edits.pendingCount)
        assertEquals(0, failures)
        assertTrue(job.isCancelled)
    }

    @Test
    fun clearWhileWriteIsInFlightDoesNotAffectTheNextEdit() = runTest {
        val edits = newEdits()
        val key = "movie:603"
        val firstGate = CompletableDeferred<Unit>()
        val secondGate = CompletableDeferred<Unit>()
        var firstSuccess = 0
        var secondSuccess = 0

        val first = launch {
            edits.execute(key, LibraryEdit.Status("watching"), onSuccess = { firstSuccess++ }) {
                firstGate.await()
            }
        }
        testScheduler.runCurrent()
        edits.clear()
        assertNull(edits.edits.value[key])

        val second = launch {
            edits.execute(key, LibraryEdit.Status("completed"), onSuccess = { secondSuccess++ }) {
                secondGate.await()
            }
        }
        testScheduler.runCurrent()
        assertEquals(LibraryEdit.Status("completed"), edits.edits.value[key])

        firstGate.complete(Unit)
        first.join()
        assertEquals("Eski işlem clear sonrası yeni katmanı silmemeli",
            LibraryEdit.Status("completed"), edits.edits.value[key])
        assertEquals(0, firstSuccess)

        secondGate.complete(Unit)
        second.join()
        assertNull(edits.edits.value[key])
        assertEquals(1, secondSuccess)
        assertEquals(0, edits.pendingCount)
    }

    @Test
    fun cancellationWhileWaitingForMutexDoesNotLeaveOverlay() = runTest {
        val edits = newEdits()
        val gate = CompletableDeferred<Unit>()
        val key = "PROFILE-A::movie:603"
        val first = launch { edits.execute(key, LibraryEdit.Status("watching")) { gate.await() } }
        testScheduler.runCurrent()
        val second = launch { edits.execute(key, LibraryEdit.Status("completed")) { } }
        testScheduler.runCurrent()
        assertEquals(LibraryEdit.Status("completed"), edits.edits.value[key])
        second.cancel()
        second.join()
        assertNull(edits.edits.value[key])
        gate.complete(Unit)
        first.join()
        assertEquals(0, edits.pendingCount)
    }

}
