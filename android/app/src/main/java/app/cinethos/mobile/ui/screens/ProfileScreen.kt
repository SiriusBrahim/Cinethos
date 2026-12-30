package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.domain.profile.ProfileStats
import app.cinethos.mobile.domain.profile.computeProfileStats
import app.cinethos.mobile.domain.profile.formatWatchTime
import app.cinethos.mobile.ui.components.DistributionBar
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.MetricBar
import app.cinethos.mobile.ui.components.PosterRail
import app.cinethos.mobile.ui.components.ProfileAvatar
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.SettingRow
import app.cinethos.mobile.ui.components.StatTile
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.launch

/**
 * Profil ekranı — web `ProfileStatsTab` + `TasteProfileDashboard` karşılığı.
 *
 * Ham "N kayıt" satırı yerine gerçek ölçümler gösterilir: film/dizi dağılımı,
 * liste durumları, izleme süresi, tür ve oyuncu tercihleri, puanlama alışkanlığı
 * ve son etkinlik. Tüm sayılar [computeProfileStats] tarafından aktif profilin
 * kayıtlarından üretilir; hiçbir değer sabit veya tahmini değildir.
 */
@Composable
fun ProfileScreen(
    profiles: List<ProfileEntity>,
    activeProfileId: String?,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    catalogConfigured: Boolean,
    itemCount: Int,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: suspend (String) -> Result<Unit>,
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg,
    items: List<MediaUi> = emptyList(),
    onOpenItem: (MediaUi) -> Unit = {},
    onActions: (MediaUi) -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val activeProfile = profiles.firstOrNull { it.profileId == activeProfileId }
        ?: profiles.firstOrNull()
    val stats = remember(items) { computeProfileStats(items) }
    val total = if (stats.hasAnything) stats.total else itemCount

    LazyColumn(
        modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                Text("Profil", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "İzleme listelerin, puanların ve tercihlerin profile özeldir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeProfile != null) {
            item {
                ProfileHero(
                    name = activeProfile.name,
                    stats = stats,
                    total = total,
                    modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)
                )
            }
        }

        if (stats.hasAnything) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = Space.sm)
                        .testTag("profile_stat_tiles"),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    StatTile("Film", stats.movieCount.toString(), Modifier.weight(1f))
                    StatTile("Dizi", stats.tvCount.toString(), Modifier.weight(1f))
                    StatTile("İzledim", stats.completed.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = Space.sm),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    StatTile("İzliyorum", stats.watching.toString(), Modifier.weight(1f))
                    StatTile("İzleyeceğim", stats.watchlist.toString(), Modifier.weight(1f))
                    StatTile("Tamamlama", "%${stats.completionRate}", Modifier.weight(1f))
                }
            }

            item {
                Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                    SectionHeader(
                        title = "İzleme özeti",
                        subtitle = "Tahmini izleme süresi: ${formatWatchTime(stats.estimatedMinutes)} · " +
                            "${stats.ratedCountLabel()}",
                        modifier = Modifier.padding(top = 0.dp)
                    )
                    DistributionBar(
                        segments = listOf(
                            Triple(
                                WatchStatus.label(WatchStatus.COMPLETED),
                                stats.distribution.completed,
                                MaterialTheme.colorScheme.primary
                            ),
                            Triple(
                                WatchStatus.label(WatchStatus.WATCHING),
                                stats.distribution.watching,
                                MaterialTheme.colorScheme.secondary
                            ),
                            Triple(
                                WatchStatus.label(WatchStatus.WATCHLIST),
                                stats.distribution.watchlist,
                                MaterialTheme.colorScheme.tertiary
                            )
                        ),
                        modifier = Modifier.testTag("profile_distribution")
                    )
                    if (stats.hidden + stats.disliked > 0) {
                        Spacer(Modifier.height(Space.sm))
                        Text(
                            "Gizlenen ${stats.hidden} · İlgilenilmeyen ${stats.disliked} — " +
                                "bu kayıtlar önerilerden ve istatistiklerden çıkarılır.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (stats.topGenres.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                        SectionHeader(
                            title = "Tür tercihleri",
                            subtitle = "İzleme durumuna göre ağırlıklı",
                            modifier = Modifier.padding(top = 0.dp)
                        )
                        stats.topGenres.forEach { genre ->
                            MetricBar(
                                label = genre.label,
                                value = "%${(genre.ratio * 100).toInt()}",
                                ratio = genre.ratio.toFloat()
                            )
                        }
                    }
                }
            }

            if (stats.topActors.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                        SectionHeader(
                            title = "Oyuncu tercihleri",
                            subtitle = "En sık izlenen isimler",
                            modifier = Modifier.padding(top = 0.dp)
                        )
                        stats.topActors.forEach { actor ->
                            MetricBar(
                                label = actor.label,
                                value = "%${(actor.ratio * 100).toInt()}",
                                ratio = actor.ratio.toFloat()
                            )
                        }
                    }
                }
            }

            item {
                Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                    SectionHeader(
                        title = "Puanlama alışkanlıkları",
                        subtitle = stats.rating.average?.let {
                            "Ortalama %.1f/10 · en yüksek %.0f · en düşük %.0f"
                                .format(it, stats.rating.highest ?: 0.0, stats.rating.lowest ?: 0.0)
                        } ?: "Henüz puan vermedin",
                        modifier = Modifier.padding(top = 0.dp)
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .testTag("profile_rating_histogram"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val maxCount = (stats.rating.histogram.maxOrNull() ?: 0).coerceAtLeast(1)
                        stats.rating.histogram.forEachIndexed { index, count ->
                            Column(
                                Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height((6 + (54 * count / maxCount)).dp)
                                        .background(
                                            if (count > 0) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            RoundedCornerShape(4.dp)
                                        )
                                )
                                Text(
                                    "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (stats.tasteSignals.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                        SectionHeader(
                            title = "Zevk profili",
                            subtitle = "Önerilerin bu sinyallerle hesaplanır",
                            modifier = Modifier.padding(top = 0.dp)
                        )
                        stats.tasteSignals.forEach { signal ->
                            MetricBar(
                                label = signal.label,
                                value = signal.detail,
                                ratio = signal.score.toFloat()
                            )
                        }
                    }
                }
            }

            if (stats.activity.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Son etkinlik",
                        subtitle = "En son güncellenen kayıtlar",
                        modifier = Modifier.padding(horizontal = horizontalPadding)
                    )
                }
                item {
                    PosterRail(
                        items = stats.activity,
                        onOpen = onOpenItem,
                        horizontalPadding = horizontalPadding,
                        onActions = onActions
                    )
                }
            }
        } else {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = Space.md),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(Space.lg)) {
                        Text("Profilin henüz boş", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            "İlk kayıtları eklediğinde tür tercihleri, puanlama alışkanlıkların ve zevk profilin burada hesaplanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenBackup) { Text("Yedekten içe aktar") }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Profiller",
                subtitle = "${profiles.size} yerel profil",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }

        items(profiles, key = { it.profileId }) { profile ->
            val selected = profile.profileId == activeProfileId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 3.dp)
                    .clickable { onSelectProfile(profile.profileId) }
                    .testTag("profile_row_${profile.profileId}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            ) {
                Row(
                    Modifier.padding(horizontal = Space.md, vertical = Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(profile.name, active = selected)
                    Spacer(Modifier.width(Space.md))
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected) {
                        Text(
                            "Aktif",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = Space.md)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) { Text("＋ Yeni profil oluştur") }
        }

        item {
            SectionHeader(
                title = "Görünüm",
                subtitle = "Tema tüm ekranlara anında uygulanır.",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }
        item {
            Column(Modifier.padding(horizontal = horizontalPadding)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterPill(
                            label = mode.label,
                            selected = themeMode == mode,
                            onClick = { onThemeMode(mode) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Uygulama",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column {
                    SettingRow(
                        title = "Veri ve yedekleme",
                        subtitle = "JSON yedeği al, geri yükle veya birleştir",
                        onClick = onOpenBackup,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
                    )
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(
                        title = "Uygulama ayarları",
                        subtitle = if (catalogConfigured) "Katalog bağlı" else "TMDB yapılandırılmadı",
                        onClick = onOpenSettings,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
                    )
                }
            }
        }

        item {
            Text(
                "Cinethos yerel öncelikli çalışır. Profiller bu cihazda saklanır; bulut hesabı isteğe bağlıdır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.lg)
            )
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = onCreateProfile
        )
    }
}

@Composable
private fun ProfileHero(
    name: String,
    stats: ProfileStats,
    total: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            Modifier.padding(Space.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(name, active = true, size = 56.dp)
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (stats.hasAnything) {
                        "$total kayıt · ${stats.movieCount} film · ${stats.tvCount} dizi"
                    } else {
                        "$total kayıt · aktif profil"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (stats.rating.ratedCount > 0) {
                    Text(
                        "Ortalama puan %.1f/10".format(stats.rating.average ?: 0.0),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    "Aktif",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun ProfileStats.ratedCountLabel(): String = when (rating.ratedCount) {
    0 -> "henüz puan yok"
    1 -> "1 puanlı kayıt"
    else -> "${rating.ratedCount} puanlı kayıt"
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        modifier = Modifier.testTag("create_profile_dialog"),
        title = { Text("Yeni profil") },
        text = {
            Column {
                Text(
                    "Her profilin kendi izleme listesi, puanları ve gizleme tercihleri olur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text("Profil adı") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_field")
                )
                error?.let {
                    Spacer(Modifier.height(Space.xs))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && !submitting,
                onClick = {
                    submitting = true
                    scope.launch {
                        onCreate(name)
                            .onSuccess {
                                submitting = false
                                onDismiss()
                            }
                            .onFailure {
                                submitting = false
                                error = it.message ?: "Profil oluşturulamadı."
                            }
                    }
                }
            ) { Text(if (submitting) "Oluşturuluyor…" else "Oluştur") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Vazgeç") }
        }
    )
}
