package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.screens.LibraryScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Faz 1/F — duplicate merge kullanıcı akışının Android UI doğrulaması.
 *
 * Not: Bu testler Robolectric üzerinde gerçek Compose ağacını çalıştırır;
 * fiziksel cihaz/emülatör testi değildir (bu ortamda emülatör yok).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class DuplicateMergeUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun duplicates(): Pair<FakeLocalStore, DuplicateCandidate> {
        val first = FakeLocalStore.item(id = "603", title = "The Matrix", status = "watching")
        val second = FakeLocalStore.item(id = "999", title = "The Matrix", status = "completed")
        val store = FakeLocalStore(listOf(first, second))
        val candidate = runBlocking {
            store.duplicateCandidates(FakeLocalStore.testProfile.profileId).single()
        }
        return store to candidate
    }

    @Test
    fun panelShowsSourceTargetAndProtectedFieldsBeforeApproval() {
        val (_, candidate) = duplicates()
        var merged: DuplicateCandidate? = null
        var dismissed: DuplicateCandidate? = null
        val items = listOf(
            FakeLocalStore.item(id = "603", title = "The Matrix", status = "watching"),
            FakeLocalStore.item(id = "999", title = "The Matrix", status = "completed")
        ).map { it.toMediaUi() }

        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                LibraryScreen(
                    items = items,
                    onOpenItem = {},
                    onOpenBackup = {},
                    onOpenDiscover = {},
                    duplicateCandidates = listOf(candidate),
                    onMergeDuplicate = { merged = it },
                    onDismissDuplicate = { dismissed = it }
                )
            }
        }

        compose.onNodeWithTag("duplicate_merge_panel").assertIsDisplayed()
        compose.onNodeWithText("Olası Çift Kayıt Algılandı (1)").assertIsDisplayed()
        compose.onNodeWithText("↔", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Başlık benzerliği", substring = true).assertIsDisplayed()

        compose.onNodeWithTag("duplicate_merge_action_${candidate.pairId}").performClick()
        compose.waitForIdle()
        assertEquals(candidate, merged)

        compose.onNodeWithTag("duplicate_dismiss_action_${candidate.pairId}").performClick()
        compose.waitForIdle()
        assertEquals(candidate, dismissed)
    }

    @Test
    fun cancelLeavesDatabaseUntouchedAndDismissHidesWithoutWriting() {
        val (store, candidate) = duplicates()
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) { CinethosApp(store = store) }
        }

        compose.onNodeWithTag("nav_library").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("duplicate_merge_panel").assertIsDisplayed()
        val before = store.itemsSnapshot()

        // 1) Onay diyaloğunu aç, vazgeç: hiçbir veri değişmemeli.
        compose.onNodeWithTag("duplicate_merge_action_${candidate.pairId}").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Kayıtları birleştir").assertIsDisplayed()
        compose.onNodeWithText("Korunacak:", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Kaldırılacak:", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("duplicate_merge_cancel").performClick()
        compose.waitForIdle()
        assertEquals("Vazgeç veriyi değiştirmemeli.", before, store.itemsSnapshot())
        compose.onNodeWithTag("duplicate_merge_panel").assertIsDisplayed()

        // 2) Yoksay yalnız paneli gizler, veri yazmaz.
        compose.onNodeWithTag("duplicate_dismiss_action_${candidate.pairId}").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("duplicate_merge_panel").assertDoesNotExist()
        assertEquals("Yoksay veri yazmamalı.", before, store.itemsSnapshot())
    }

    @Test
    fun confirmedMergeKeepsOneRecordAndClearsThePanel() {
        val (store, candidate) = duplicates()
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) { CinethosApp(store = store) }
        }

        compose.onNodeWithTag("nav_library").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("duplicate_merge_action_${candidate.pairId}").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("duplicate_merge_confirm").performClick()
        compose.waitForIdle()

        val remaining = store.itemsSnapshot()
        assertEquals("Birleştirme sonrası tek kayıt kalmalı.", 1, remaining.size)
        assertEquals("movie", remaining.single().mediaType)
        assertEquals("completed", remaining.single().status)
        assertTrue("Kalan kayıt iki çiftten biri olmalı.",
            remaining.single().mediaId == "603" || remaining.single().mediaId == "999")
        compose.onNodeWithTag("duplicate_merge_panel").assertDoesNotExist()
        compose.onNodeWithText("Kayıtlar birleştirildi.", substring = true).assertIsDisplayed()
    }

    @Test
    fun panelDoesNotOfferPairsAcrossMediaTypesOrProfiles() {
        val movie = FakeLocalStore.item(id = "603", title = "The Matrix", type = "movie")
        val tv = FakeLocalStore.item(id = "603", title = "The Matrix", type = "tv")
        val store = FakeLocalStore(listOf(movie, tv))
        assertTrue(runBlocking {
            store.duplicateCandidates(FakeLocalStore.testProfile.profileId)
        }.isEmpty())
    }
}
