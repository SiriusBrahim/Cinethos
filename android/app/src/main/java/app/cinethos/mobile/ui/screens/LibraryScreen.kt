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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import app.cinethos.mobile.ui.model.LibraryFilter
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.filterLibrary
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
    onActions: (MediaUi) -> Unit = {}
) {
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var mediaType by remember { mutableStateOf<String?>(null) }
    val filtered = remember(items, filter, mediaType) {
        filterLibrary(items, filter, mediaType)
    }

    Column(
        modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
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
            Spacer(Modifier.height(Space.lg))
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
