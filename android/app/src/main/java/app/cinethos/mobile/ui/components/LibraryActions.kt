package app.cinethos.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.Touch

/**
 * Web sürümündeki `MediaCard` hızlı işlemleri: her karttan dört liste durumu
 * ve iki olumsuz tercih. Seçim anında kalıcı yazılır; "sadece görsel" bir buton
 * yoktur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryActionsSheet(
    item: MediaUi,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onStatus: (String) -> Unit,
    onSpecialStatus: (String?) -> Unit,
    onRemove: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onAdvanceEpisode: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("library_actions_sheet")
    ) {
        LibraryActionList(
            item = item,
            isSaved = isSaved,
            onDismiss = onDismiss,
            onStatus = onStatus,
            onSpecialStatus = onSpecialStatus,
            onRemove = onRemove,
            onEdit = onEdit,
            onAdvanceEpisode = onAdvanceEpisode
        )
    }
}

/**
 * Sheet'in gövdesi. Ayrı composable olması, modal animasyonundan bağımsız
 * olarak test edilebilmesini sağlar.
 */
@Composable
fun LibraryActionList(
    item: MediaUi,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onStatus: (String) -> Unit,
    onSpecialStatus: (String?) -> Unit,
    onRemove: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onAdvanceEpisode: (() -> Unit)? = null
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.lg, vertical = Space.sm)
            .testTag("library_action_list")
    ) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(item.typeLabel, item.displayYear).joinToString(" · ") +
                    if (isSaved) " · Kütüphanede ${WatchStatus.label(item.effectiveStatus)}" else " · Kütüphanede değil",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Space.md))

            ActionRow(
                symbol = "＋",
                label = WatchStatus.label(WatchStatus.WATCHLIST),
                selected = isSaved && item.effectiveStatus == WatchStatus.WATCHLIST,
                testTag = "action_watchlist"
            ) {
                onStatus(WatchStatus.WATCHLIST)
                onDismiss()
            }
            ActionRow(
                symbol = "▶",
                label = WatchStatus.label(WatchStatus.WATCHING),
                selected = isSaved && item.effectiveStatus == WatchStatus.WATCHING,
                testTag = "action_watching"
            ) {
                onStatus(WatchStatus.WATCHING)
                onDismiss()
            }
            ActionRow(
                symbol = "✓",
                label = WatchStatus.label(WatchStatus.COMPLETED),
                selected = isSaved && item.effectiveStatus == WatchStatus.COMPLETED,
                testTag = "action_completed"
            ) {
                onStatus(WatchStatus.COMPLETED)
                onDismiss()
            }
            if (isSaved && item.mediaType == "tv" && onAdvanceEpisode != null) {
                ActionRow(
                    symbol = "＋",
                    label = "+1 bölüm",
                    selected = false,
                    testTag = "action_advance_episode"
                ) {
                    onAdvanceEpisode()
                    onDismiss()
                }
            }
            ActionRow(
                symbol = "⊘",
                label = if (item.specialStatus == WatchStatus.DISLIKED) {
                    "İlgilenmiyorum'u kaldır"
                } else {
                    "İlgilenmiyorum"
                },
                selected = item.specialStatus == WatchStatus.DISLIKED,
                testTag = "action_dislike"
            ) {
                onSpecialStatus(
                    if (item.specialStatus == WatchStatus.DISLIKED) null else WatchStatus.DISLIKED
                )
                onDismiss()
            }
            ActionRow(
                symbol = "◌",
                label = if (item.specialStatus == WatchStatus.HIDDEN) "Gizlemeyi kaldır" else "Gizle",
                selected = item.specialStatus == WatchStatus.HIDDEN,
                testTag = "action_hide"
            ) {
                onSpecialStatus(
                    if (item.specialStatus == WatchStatus.HIDDEN) null else WatchStatus.HIDDEN
                )
                onDismiss()
            }
            if (isSaved && onEdit != null) {
                ActionRow(
                    symbol = "✎",
                    label = "Düzenle",
                    selected = false,
                    testTag = "action_edit"
                ) {
                    onEdit()
                    onDismiss()
                }
            }
            if (isSaved && onRemove != null) {
                Spacer(Modifier.height(Space.xs))
                TextButton(
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_remove")
                ) {
                    Text("Kütüphaneden çıkar", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(Space.md))
    }
}

@Composable
private fun ActionRow(
    symbol: String,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        ) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Text(symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(Space.md))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Text(
                "Seçili",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** Profil ekranındaki oran çubukları. */
@Composable
fun MetricBar(
    label: String,
    value: String,
    ratio: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(vertical = Space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    RoundedCornerShape(3.dp)
                )
        ) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                    .height(6.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
            )
        }
    }
}

/** Liste dağılımını tek şeritte gösterir (izlenecek/izleniyor/izlendi). */
@Composable
fun DistributionBar(
    segments: List<Triple<String, Int, androidx.compose.ui.graphics.Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second }.coerceAtLeast(1)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(5.dp))
        ) {
            segments.forEach { (_, count, color) ->
                if (count > 0) {
                    Box(
                        Modifier
                            .weight(count.toFloat() / total)
                            .height(10.dp)
                            .background(color)
                    )
                }
            }
        }
        Spacer(Modifier.height(Space.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            segments.forEach { (label, count, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(color, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "$label $count",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Kart üzerindeki hızlı işlem düğmesi (durum simgesi). */
@Composable
fun QuickActionButton(
    symbol: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        modifier = modifier.size(Touch.minimum),
        shape = CircleShape,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.58f)
        },
        contentColor = if (highlighted) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            androidx.compose.ui.graphics.Color.White
        }
    ) {
        Box(
            modifier = Modifier
                .clickable(onClickLabel = contentDescription, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
