package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.MediaPosterGrid
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.ui.model.LibraryFilter
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.filterLibrary
import app.cinethos.mobile.ui.model.sortLibrary
import app.cinethos.mobile.ui.theme.Space

@Composable
fun LibraryScreen(
    items: List<MediaUi>,
    onOpenItem: (MediaUi) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDiscover: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg,
    catalogConfigured: Boolean = false,
    onActions: (MediaUi) -> Unit = {},
    onAddCustom: () -> Unit = {},
    duplicateCandidates: List<DuplicateCandidate> = emptyList(),
    onMergeDuplicate: (DuplicateCandidate) -> Unit = {},
    onDismissDuplicate: (DuplicateCandidate) -> Unit = {}
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var mediaType by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(LibrarySort.DEFAULT) }
    val filtered = remember(items, filter, mediaType, sort) {
        val base = filterLibrary(items, filter, mediaType)
        // Yaklaşanlar her zaman yayın tarihine göre artan kalır; seçili
        // sıralama onları etkilemez (HTML ile aynı).
        if (filter == LibraryFilter.UPCOMING) base else sortLibrary(base, sort)
    }

    Column(
        modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Kütüphanem", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (items.isEmpty()) {
                            "Yerel kayıtların burada toplanır."
                        } else {
                            "${items.size} yapım · ${items.count { it.specialStatus == null }} görünür kayıt"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onAddCustom,
                    modifier = Modifier.testTag("library_add_custom")
                ) { Text("＋ Özel içerik") }
            }
            Spacer(Modifier.height(Space.lg))
            if (duplicateCandidates.isNotEmpty()) {
                DuplicateMergePanel(
                    candidates = duplicateCandidates,
                    onMerge = onMergeDuplicate,
                    onDismiss = onDismissDuplicate
                )
                Spacer(Modifier.height(Space.lg))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterPill("Tümü", mediaType == null, onClick = { mediaType = null })
                FilterPill("Film", mediaType == "movie", onClick = { mediaType = "movie" })
                FilterPill("Dizi", mediaType == "tv", onClick = { mediaType = "tv" })
            }
            Spacer(Modifier.height(Space.sm))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                contentPadding = PaddingValues(vertical = Space.xs)
            ) {
                items(LibraryFilter.entries, key = { it.name }) { entry ->
                    FilterPill(
                        label = entry.label,
                        selected = filter == entry,
                        onClick = { filter = entry }
                    )
                }
            }
            Spacer(Modifier.height(Space.sm))
            Text(
                "Sırala",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                contentPadding = PaddingValues(vertical = Space.xs),
                modifier = Modifier.testTag("library_sort_row")
            ) {
                items(LibrarySort.entries, key = { it.name }) { entry ->
                    FilterPill(
                        label = entry.label,
                        selected = sort == entry,
                        onClick = { sort = entry },
                        modifier = Modifier.testTag("library_sort_${entry.name.lowercase()}")
                    )
                }
            }
            if (filter == LibraryFilter.UPCOMING) {
                Text(
                    "Yaklaşanlar yayın tarihine göre sıralanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            items.isEmpty() -> StatePanel(
                title = "Kütüphanen henüz boş",
                message = "Cinethos yerel öncelikli çalışır. Mevcut bir Cinethos yedeğini geri yükleyerek profillerini ve izleme kayıtlarını bu cihaza taşıyabilirsin.",
                symbol = "▤",
                primaryLabel = "Yedekten içe aktar",
                onPrimary = onOpenBackup,
                secondaryLabel = if (catalogConfigured) "Keşfet" else null,
                onSecondary = onOpenDiscover,
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .testTag("library_empty")
            )

            filtered.isEmpty() -> StatePanel(
                title = "Bu filtrede kayıt yok",
                message = "Seçili tür ve durum kombinasyonunda bir yapım bulunmuyor. Filtreleri sıfırlayarak tüm kütüphaneni görebilirsin.",
                symbol = "⌕",
                primaryLabel = "Filtreleri sıfırla",
                onPrimary = {
                    filter = LibraryFilter.ALL
                    mediaType = null
                },
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .testTag("library_filtered_empty")
            )

            else -> {
                Text(
                    "${filtered.size} kayıt",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.xs)
                )
                MediaPosterGrid(
                    items = filtered,
                    onOpen = onOpenItem,
                    onActions = onActions,
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = Space.sm,
                        bottom = Space.xxl
                    ),
                    modifier = Modifier.testTag("library_grid")
                )
            }
        }
    }
}

/**
 * Web `DuplicateMergePanel` karşılığı: olası çift kayıtları kaynak/hedef
 * bilgisiyle gösterir. Birleştirme yalnızca "Birleştir" düğmesiyle ve
 * [onMerge] üzerinden kullanıcı onayıyla başlar; "Yoksay" hiçbir veri yazmaz.
 */
@Composable
private fun DuplicateMergePanel(
    candidates: List<DuplicateCandidate>,
    onMerge: (DuplicateCandidate) -> Unit,
    onDismiss: (DuplicateCandidate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("duplicate_merge_panel"),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(
            "Olası Çift Kayıt Algılandı (${candidates.size})",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            "Farklı ID veya başlıkla kaydedilmiş aynı yapımlar bulundu. Onayınla puan, durum ve ilerleme kayıpsız birleştirilir.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        candidates.take(5).forEach { candidate ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("duplicate_pair_${candidate.pairId}"),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Text(
                    "${candidate.primary.title} (#${candidate.primary.mediaId}) ↔ " +
                        "${candidate.secondary.title} (#${candidate.secondary.mediaId})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    candidate.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Button(
                        onClick = { onMerge(candidate) },
                        modifier = Modifier.testTag("duplicate_merge_action_${candidate.pairId}")
                    ) { Text("Birleştir") }
                    TextButton(
                        onClick = { onDismiss(candidate) },
                        modifier = Modifier.testTag("duplicate_dismiss_action_${candidate.pairId}")
                    ) { Text("Yoksay") }
                }
            }
        }
    }
}
