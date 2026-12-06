package app.cinethos.mobile.ui

import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.state.LibraryEdit
import app.cinethos.mobile.ui.state.OptimisticLibraryEdits
import app.cinethos.mobile.ui.state.withLibraryEdit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
}
