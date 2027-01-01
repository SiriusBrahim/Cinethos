package app.cinethos.mobile.taste

import app.cinethos.mobile.CinethosAsyncImage
import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.R

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


// 4. ALT BİLEŞENLER
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TasteSignatureCard(
    personaTitle: String,
    signatureScore: Int,
    traits: List<String>,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val editProfileLabel = stringResource(R.string.a11y_edit_profile)
    val clampedScore = signatureScore.coerceIn(0, 100)
    val progressFraction = clampedScore / 100f
    val visibleTraits = traits.filter { it.isNotBlank() }.take(3)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CinethosShapes.Large)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.14f),
                        palette.cardSurface,
                        palette.cardSurface
                    )
                )
            )
            .border(1.dp, palette.accent.copy(alpha = 0.34f), CinethosShapes.Large)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "ZEVK İMZAN",
                    color = palette.accent,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "%$clampedScore",
                    color = palette.neonCore,
                    style = CinethosTypography.TitleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Profil Uyumu",
                    color = palette.textSecondary,
                    style = CinethosTypography.Caption
                )
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(3.dp)
                        .clip(CinethosShapes.Pill)
                        .background(palette.borderSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(CinethosShapes.Pill)
                            .background(palette.accent)
                    )
                }
            }
        }

        Text(
            text = personaTitle,
            color = palette.textPrimary,
            style = CinethosTypography.BodyLarge,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold
        )

        if (visibleTraits.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visibleTraits.forEach { trait ->
                    Box(
                        modifier = Modifier
                            .clip(CinethosShapes.Small)
                            .background(palette.surface.copy(alpha = 0.85f))
                            .border(1.dp, palette.accent.copy(alpha = 0.25f), CinethosShapes.Small)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = trait,
                            color = palette.textPrimary.copy(alpha = 0.9f),
                            style = CinethosTypography.Caption
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.65f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CinethosShapes.Small)
                .heightIn(min = 48.dp)
                .semantics {
                    contentDescription = editProfileLabel
                }
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "PROFİLİ DÜZENLE",
                    color = palette.accent,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
internal fun FormatFilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val bgColor = if (selected) accentColor.copy(alpha = 0.22f) else palette.cardSurface.copy(alpha = 0.70f)
    val borderColor = if (selected) accentColor else palette.borderSubtle.copy(alpha = 0.75f)
    val textColor = if (selected) palette.neonCore else palette.textSecondary

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CinethosShapes.Pill)
            .background(bgColor)
            .border(1.dp, borderColor, CinethosShapes.Pill)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            style = CinethosTypography.Caption,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun FilterPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CinethosShapes.Pill)
            .background(if (selected) activeColor.copy(alpha = 0.20f) else palette.cardSurface.copy(alpha = 0.75f))
            .border(
                1.dp,
                if (selected) activeColor else palette.borderSubtle.copy(alpha = 0.75f),
                CinethosShapes.Pill
            )
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) activeColor else palette.textSecondary,
            style = CinethosTypography.Caption,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun TasteCountAndSortRow(
    count: Int,
    sortBy: TasteSortOrder,
    onSelectSort: (TasteSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    var expanded by remember { mutableStateOf(false) }
    val sortSectionLabel = stringResource(R.string.taste_sort)
    val sortStateDescription = stringResource(if (expanded) R.string.a11y_collapse_section else R.string.a11y_expand_section, sortSectionLabel)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$count YAPIM",
            color = palette.textSecondary,
            style = CinethosTypography.Caption,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )

        Box {
            Row(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CinethosShapes.Small)
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Small)
                    .semantics { stateDescription = sortStateDescription }
                    .clickable(role = Role.Button) { expanded = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = sortBy.label,
                    color = palette.textPrimary,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = palette.backgroundElevated
            ) {
                TasteSortOrder.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                color = if (option == sortBy) palette.accent else palette.textPrimary,
                                style = CinethosTypography.LabelMedium,
                                fontWeight = if (option == sortBy) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectSort(option)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecommendationCard(
    item: TasteSampleTitle,
    isSaved: Boolean,
    onClick: () -> Unit,
    onMatchBadgeClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTastePalette.current
    val initialLetter = item.title.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val tier = remember(item.matchPercent) {
        TasteMatchTier.fromPercent(item.matchPercent)
    }
    val matchColor = tier?.accentColor(palette) ?: palette.accent
    val clampedMatch = item.matchPercent.coerceIn(0, 100)
    var quickMenuOpen by remember { mutableStateOf(false) }

    val metaLine = remember(item.year, item.format, item.primaryGenre) {
        val parts = buildList {
            if (item.year.isNotBlank()) add(item.year)
            if (item.format.badgeLabel.isNotBlank()) add(item.format.badgeLabel)
            if (item.primaryGenre.isNotBlank()) add(item.primaryGenre)
        }
        parts.joinToString(" · ")
    }
    val posterDescription = stringResource(R.string.a11y_poster, item.title)
    val matchDescription = stringResource(R.string.a11y_match_percent_details, clampedMatch)
    val watchlistAddDescription = stringResource(R.string.a11y_watchlist_add, item.title)
    val watchlistRemoveDescription = stringResource(R.string.a11y_watchlist_remove, item.title)
    val recommendationSummary = stringResource(R.string.a11y_recommendation_summary, item.title, metaLine, clampedMatch)
    val savedSuffix = stringResource(R.string.a11y_recommendation_saved_suffix)
    val reasonSuffix = if (item.reason != null) stringResource(R.string.a11y_recommendation_reason_suffix, item.reason) else ""
    val recommendationDescription = buildString {
        append(recommendationSummary)
        if (isSaved) append(savedSuffix)
        if (reasonSuffix.isNotEmpty()) append(reasonSuffix)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CinethosShapes.Medium)
                .background(palette.cardSurface)
                .border(1.dp, palette.borderSubtle, CinethosShapes.Medium)
                .semantics {
                    contentDescription = recommendationDescription
                }
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = { quickMenuOpen = true }
                )
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(124.dp)
                    .clip(CinethosShapes.SmallCard)
                    .background(Brush.verticalGradient(listOf(item.posterTop, item.posterBottom)))
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                        .clip(CinethosShapes.Pill)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = initialLetter,
                        color = Color.White.copy(alpha = 0.42f),
                        style = CinethosTypography.TitleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!item.posterUrl.isNullOrBlank()) {
                    CinethosAsyncImage(
                        model = item.posterUrl,
                        contentDescription = posterDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 124.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.title,
                            color = palette.textPrimary,
                            style = CinethosTypography.BodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics {
                                    contentDescription = matchDescription
                                }
                                .clickable(role = Role.Button, onClick = onMatchBadgeClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CinethosShapes.Small)
                                    .background(matchColor.copy(alpha = 0.14f))
                                    .border(1.dp, matchColor.copy(alpha = 0.45f), CinethosShapes.Small)
                                    .padding(horizontal = 6.dp, vertical = 2.5.dp)
                            ) {
                                Text(
                                    text = "%$clampedMatch",
                                    color = matchColor,
                                    style = CinethosTypography.Caption,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = metaLine,
                        color = palette.textSecondary,
                        style = CinethosTypography.Caption
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!item.reason.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(13.dp)
                            )
                            Text(
                                text = item.reason,
                                color = palette.accent,
                                style = CinethosTypography.Caption,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }

                    val bookmarkBg = if (isSaved) palette.accent.copy(alpha = 0.22f) else palette.surface.copy(alpha = 0.85f)
                    val bookmarkBorder = if (isSaved) palette.accent else palette.borderSubtle
                    val bookmarkIcon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics {
                                contentDescription = if (isSaved) watchlistRemoveDescription else watchlistAddDescription
                            }
                            .clickable(role = Role.Button, onClick = onToggleWatchlist),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CinethosShapes.Small)
                                .background(bookmarkBg)
                                .border(1.dp, bookmarkBorder, CinethosShapes.Small),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = bookmarkIcon,
                                contentDescription = null,
                                tint = if (isSaved) palette.neonCore else palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = quickMenuOpen,
            onDismissRequest = { quickMenuOpen = false },
            containerColor = palette.backgroundElevated
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isSaved) "İzleme Listesinden Çıkar" else "İzleme Listesine Ekle",
                        color = if (isSaved) palette.accent else palette.textPrimary,
                        style = CinethosTypography.LabelMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    quickMenuOpen = false
                    onToggleWatchlist()
                }
            )
        }
    }
}

@Composable
internal fun MatchBreakdownDialog(
    item: TasteSampleTitle,
    onDismiss: () -> Unit
) {
    val palette = LocalTastePalette.current
    val clampedMatch = item.matchPercent.coerceIn(0, 100)
    val tier = remember(clampedMatch) { TasteMatchTier.fromPercent(clampedMatch) }
    val tierColor = tier?.accentColor(palette) ?: palette.accent
    val factors = remember(item) {
        if (item.matchFactors.isNotEmpty()) {
            item.matchFactors
        } else {
            listOfNotNull(item.reason)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.backgroundElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val tierTitle = tier?.let { stringResource(it.titleRes()) } ?: stringResource(R.string.taste_match_analysis)
                Text(
                    text = "%$clampedMatch – $tierTitle",
                    color = tierColor,
                    style = CinethosTypography.CardTitle,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    style = CinethosTypography.SectionTitle,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                factors.forEach { factor ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = tierColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = factor,
                            color = palette.textPrimary.copy(alpha = 0.92f),
                            style = CinethosTypography.LabelMedium,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    text = "Anladım",
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

// ============================================================================
