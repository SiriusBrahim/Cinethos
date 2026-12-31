package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.PosterRail
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.components.StatusPill
import app.cinethos.mobile.domain.model.MediaSeason
import app.cinethos.mobile.domain.model.MediaSeasonDetails
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.Touch
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
fun DetailScreen(
    item: MediaUi,
    isSaved: Boolean,
    onBack: () -> Unit,
    onStatus: (String) -> Unit,
    onSpecialStatus: (String?) -> Unit,
    onRating: (Double?) -> Unit,
    onAddToLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    related: List<MediaUi> = emptyList(),
    onOpenRelated: (MediaUi) -> Unit = {},
    addingToLibrary: Boolean = false,
    recommended: List<MediaUi> = emptyList(),
    onOpenRecommended: (MediaUi) -> Unit = {},
    detailsLoading: Boolean = false,
    detailError: String? = null,
    detailsFromCache: Boolean = false,
    onRetryDetails: (() -> Unit)? = null,
    seasons: List<MediaSeason> = emptyList(),
    selectedSeasonNumber: Int? = null,
    onSelectSeason: (Int) -> Unit = {},
    seasonDetails: MediaSeasonDetails? = null,
    seasonLoading: Boolean = false,
    seasonError: String? = null,
    seasonFromCache: Boolean = false,
    onRetrySeason: (() -> Unit)? = null
) {
    LazyColumn(
        modifier
            .fillMaxSize()
            .testTag("detail_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            DetailHero(item = item, onBack = onBack)
        }

        if (detailsLoading) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.lg, vertical = Space.md)
                        .testTag("detail_loading"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(Space.sm))
                    Text(
                        "TMDB detayları yükleniyor…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (detailError != null) {
            item {
                ErrorPanel(
                    message = detailError,
                    onRetry = onRetryDetails,
                    modifier = Modifier
                        .padding(horizontal = Space.lg)
                        .testTag("detail_error")
                )
            }
        }

        if (detailsFromCache) {
            item {
                NoticeCard(
                    title = "Önbellekten gösteriliyor",
                    message = "TMDB'ye şu anda ulaşılamadı; kayıtlı detaylar gösteriliyor.",
                    actionLabel = if (onRetryDetails != null) "Yenile" else null,
                    onAction = onRetryDetails,
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
            }
        }

        item {
            Column(Modifier.padding(horizontal = Space.lg, vertical = Space.lg)) {
                if (isSaved) {
                    Text(
                        "İzleme durumu",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(Space.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        WatchStatus.trackable.forEach { status ->
                            FilterPill(
                                label = WatchStatus.label(status),
                                selected = item.effectiveStatus == status,
                                onClick = { onStatus(status) }
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        OutlinedButton(
                            onClick = {
                                onSpecialStatus(
                                    if (item.specialStatus == WatchStatus.DISLIKED) null else WatchStatus.DISLIKED
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(Touch.minimum),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (item.specialStatus == WatchStatus.DISLIKED) "İlgilenmiyorum'u kaldır" else "İlgilenmiyorum")
                        }
                        OutlinedButton(
                            onClick = {
                                onSpecialStatus(
                                    if (item.specialStatus == WatchStatus.HIDDEN) null else WatchStatus.HIDDEN
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(Touch.minimum),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (item.specialStatus == WatchStatus.HIDDEN) "Gizlemeyi kaldır" else "Gizle")
                        }
                    }
                } else {
                    StatePanel(
                        title = "Bu yapım henüz kütüphanende değil",
                        message = "Kütüphaneye eklediğinde izleme durumunu, puanını ve gizleme tercihini bu profilde saklayabilirsin.",
                        symbol = "＋",
                        primaryLabel = if (addingToLibrary) "Ekleniyor…" else "Kütüphaneye ekle",
                        onPrimary = onAddToLibrary
                    )
                    Spacer(Modifier.height(Space.md))
                    Text(
                        "Doğrudan bir listeye ekle",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(Space.sm))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.sm),
                        modifier = Modifier.testTag("detail_quick_status")
                    ) {
                        WatchStatus.trackable.forEach { status ->
                            FilterPill(
                                label = WatchStatus.label(status),
                                selected = false,
                                onClick = { onStatus(status) }
                            )
                        }
                    }
                    Spacer(Modifier.height(Space.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        OutlinedButton(
                            onClick = { onSpecialStatus(WatchStatus.DISLIKED) },
                            modifier = Modifier
                                .weight(1f)
                                .height(Touch.minimum),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("İlgilenmiyorum") }
                        OutlinedButton(
                            onClick = { onSpecialStatus(WatchStatus.HIDDEN) },
                            modifier = Modifier
                                .weight(1f)
                                .height(Touch.minimum),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Gizle") }
                    }
                }
            }
        }

        if (isSaved) {
            item {
                Column(Modifier.padding(horizontal = Space.lg)) {
                    SectionHeader(
                        title = "Kişisel puanın",
                        subtitle = item.personalRating?.let { "${it.toInt()}/10" }
                            ?: "Henüz puanlamadın",
                        actionLabel = if (item.personalRating != null) "Temizle" else null,
                        onAction = if (item.personalRating != null) {
                            { onRating(null) }
                        } else {
                            null
                        }
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.xs),
                        contentPadding = PaddingValues(vertical = Space.xs)
                    ) {
                        items((1..10).toList()) { rating ->
                            FilterPill(
                                label = rating.toString(),
                                selected = item.personalRating?.toInt() == rating,
                                onClick = { onRating(rating.toDouble()) }
                            )
                        }
                    }
                }
            }
        }

        if (item.tagline != null) {
            item {
                Text(
                    "\"${item.tagline}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.md)
                )
            }
        }

        if (item.overview.isNotBlank()) {
            item {
                Column(Modifier.padding(horizontal = Space.lg)) {
                    SectionHeader(title = "Özet")
                    Text(
                        item.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (item.genres.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Türler",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    items(item.genres) { genre ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                genre,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (item.cast.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Oyuncular",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    items(item.cast, key = { it.name }) { person ->
                        Column(
                            Modifier.width(88.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        person.name.trim().take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            }
                            Spacer(Modifier.height(Space.xs))
                            Text(
                                person.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            person.character?.let { character ->
                                Text(
                                    character,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        val otherCrew = item.crew.filterNot { it.job.equals("Director", ignoreCase = true) }
        if (otherCrew.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Ekip",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    items(otherCrew, key = { "${it.name}:${it.job}" }) { person ->
                        Column(Modifier.width(120.dp)) {
                            Text(
                                person.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            person.job?.let { job ->
                                Text(
                                    job,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = Space.lg)) {
                SectionHeader(title = "Künye")
                MetaRow("Yapım türü", item.typeLabel)
                MetaRow("Çıkış yılı", item.displayYear ?: "Belirtilmemiş")
                if (item.isMovie) {
                    MetaRow("Süre", item.runtimeMinutes?.let { "$it dk" } ?: "Belirtilmemiş")
                } else {
                    MetaRow("Sezon", item.seasonCount?.let { "$it sezon" } ?: "Belirtilmemiş")
                }
                if (item.directorNames.isNotEmpty()) {
                    MetaRow("Yönetmen", item.directorNames.joinToString(", "))
                }
                if (item.createdBy.isNotEmpty()) {
                    MetaRow("Yaratıcı ekip", item.createdBy.joinToString(", "))
                }
                if (item.countries.isNotEmpty()) {
                    MetaRow("Ülke", item.countries.joinToString(", "))
                }
                if (item.languages.isNotEmpty()) {
                    MetaRow("Dil", item.languages.joinToString(", "))
                }
                if (item.productionCompanies.isNotEmpty()) {
                    MetaRow("Yapım şirketleri", item.productionCompanies.joinToString(", "))
                }
                item.lastAirDate?.let { MetaRow("Son yayın tarihi", it) }
                item.originalTitle?.takeIf { it != item.title }?.let {
                    MetaRow("Orijinal ad", it)
                }
                MetaRow("TMDB puanı", item.scoreText ?: "Belirtilmemiş")
                item.updatedAt?.let { MetaRow("Son güncelleme", it.take(10)) }
            }
        }

        if (!item.isMovie) {
            val seasonList = seasons.ifEmpty { item.seasons }
            if (seasonList.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Sezonlar",
                        subtitle = "Bölümleri görmek için bir sezon seç",
                        modifier = Modifier.padding(horizontal = Space.lg)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Space.lg),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        items(seasonList, key = { it.seasonNumber }) { season ->
                            FilterPill(
                                label = season.episodeCount?.let {
                                    "${season.name} · $it bölüm"
                                } ?: season.name,
                                selected = selectedSeasonNumber == season.seasonNumber,
                                onClick = { onSelectSeason(season.seasonNumber) },
                                modifier = Modifier.testTag("detail_season_${season.seasonNumber}")
                            )
                        }
                    }
                }
                if (seasonLoading) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.lg, vertical = Space.md)
                                .testTag("detail_season_loading"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(Space.sm))
                            Text(
                                "Bölümler yükleniyor…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (seasonError != null) {
                    item {
                        ErrorPanel(
                            message = seasonError,
                            onRetry = onRetrySeason,
                            modifier = Modifier
                                .padding(horizontal = Space.lg)
                                .testTag("detail_season_error")
                        )
                    }
                }
                if (seasonFromCache) {
                    item {
                        NoticeCard(
                            title = "Bölümler önbellekten gösteriliyor",
                            message = "TMDB'ye şu anda ulaşılamadı; kayıtlı sezon bilgileri gösteriliyor.",
                            modifier = Modifier.padding(horizontal = Space.lg)
                        )
                    }
                }
                val episodeList = seasonDetails?.episodes.orEmpty()
                if (seasonDetails != null && episodeList.isEmpty() && !seasonLoading) {
                    item {
                        NoticeCard(
                            title = "Bölüm bilgisi yok",
                            message = "TMDB bu sezon için bölüm listesi döndürmedi.",
                            modifier = Modifier.padding(horizontal = Space.lg)
                        )
                    }
                }
                if (episodeList.isNotEmpty()) {
                    item {
                        Column(
                            Modifier
                                .padding(horizontal = Space.lg)
                                .testTag("detail_episodes")
                        ) {
                            episodeList.forEach { episode ->
                                Column(Modifier.padding(vertical = Space.xs)) {
                                    Text(
                                        "${episode.episodeNumber}. ${episode.name}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    val meta = listOfNotNull(
                                        episode.airDate,
                                        episode.runtimeMinutes?.let { "$it dk" },
                                        episode.voteAverage?.let { "TMDB ${String.format(java.util.Locale.US, "%.1f", it)}" }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (episode.overview.isNotBlank()) {
                                        Text(
                                            episode.overview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (related.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Benzer yapımlar",
                    subtitle = "Tematik yakınlık; evren bağı değildir.",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
                PosterRail(
                    items = related,
                    onOpen = onOpenRelated,
                    horizontalPadding = Space.lg
                )
            }
        }

        if (recommended.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Önerilenler",
                    subtitle = "TMDB öneri listesi",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
                PosterRail(
                    items = recommended,
                    onOpen = onOpenRecommended,
                    horizontalPadding = Space.lg
                )
            }
        }

        item { Spacer(Modifier.navigationBarsPadding().height(Space.lg)) }
    }
}

@Composable
private fun DetailHero(item: MediaUi, onBack: () -> Unit) {
    val image = item.backdropUrl ?: item.posterUrl
    Box(
        Modifier
            .fillMaxWidth()
            .height(430.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        if (image != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(image)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.45f to Color.Transparent,
                        0.78f to Color.Black.copy(alpha = 0.72f),
                        1f to Color.Black.copy(alpha = 0.94f)
                    )
                )
        )
        Surface(
            modifier = Modifier
                .statusBarsPadding()
                .padding(Space.md)
                .size(Touch.minimum),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.5f),
            contentColor = Color.White
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Geri")
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = Space.lg, vertical = Space.xl),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(
                    item.typeLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            item.scoreText?.let { score ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color(0xFFF3D79A)
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(score, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (item.effectiveStatus.isNotBlank()) {
                StatusPill(item.effectiveStatus, compact = true)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = Space.lg)
                .padding(bottom = 76.dp)
        ) {
            Text(
                item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(
                    item.displayYear,
                    if (item.isMovie) item.runtimeMinutes?.let { "$it dk" } else item.seasonCount?.let { "$it sezon" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Space.sm),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
