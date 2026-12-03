package app.cinethos.mobile.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.domain.model.CastMember
import app.cinethos.mobile.domain.model.MediaDetails
import app.cinethos.mobile.domain.model.MediaSummary
import coil.compose.AsyncImage

@Composable
fun CatalogScreen(
    state: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onTabSelected: (CatalogTab) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (MediaSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("Keşfet", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    label = { Text("Film veya dizi ara") },
                    singleLine = true,
                    enabled = state.configured,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(8.dp))
                Button(onClick = onSubmit, enabled = state.configured && state.query.isNotBlank()) {
                    Text("Ara")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatalogTab.entries.forEach { tab ->
                    FilterChip(
                        selected = state.tab == tab,
                        onClick = { onTabSelected(tab) },
                        label = { Text(tab.label) },
                        enabled = state.configured && (tab != CatalogTab.SEARCH || state.query.isNotBlank())
                    )
                }
            }
        }

        if (!state.configured) {
            MessageBlock(
                title = "TMDB yapılandırılmadı",
                body = "Uzak arama ve keşif kapalı. Yerel katalog, yedekleme ve profiller çalışmaya devam ediyor. " +
                    "Anahtar eklemek için docs/ANDROID_NATIVE_TMDB_SETUP.md dosyasına bakın."
            )
            return
        }

        state.error?.let { message ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRetry) { Text("Yeniden dene") }
            }
        }

        if (state.loading && state.items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("Katalog yükleniyor…", style = MaterialTheme.typography.bodySmall)
            }
            return
        }

        if (state.empty) {
            MessageBlock(
                title = "Sonuç yok",
                body = if (state.tab == CatalogTab.SEARCH) {
                    "Bu arama için sonuç bulunamadı. Farklı bir başlık deneyin."
                } else {
                    "Katalog boş görünüyor. Bağlantıyı kontrol edip yeniden deneyin."
                }
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.items, key = { "${it.mediaType}:${it.id}" }) { media ->
                MediaRow(media, onClick = { onOpen(media) })
            }
            if (state.canLoadMore) {
                item {
                    OutlinedButton(
                        onClick = onLoadMore,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.loadingMore
                    ) {
                        Text(if (state.loadingMore) "Yükleniyor…" else "Daha fazla yükle")
                    }
                }
            }
        }
        if (state.loadingMore) {
            androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MediaRow(media: MediaSummary, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(
                model = media.posterUrl,
                contentDescription = media.title,
                placeholder = ColorPainter(Color(0xFF22252C)),
                error = ColorPainter(Color(0xFF22252C)),
                modifier = Modifier
                    .size(width = 68.dp, height = 100.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(media.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                Text(
                    buildString {
                        append(if (media.mediaType == "movie") "Film" else "Dizi")
                        media.year?.let { append(" · $it") }
                        media.voteAverage?.let { append(" · ⭐ ${"%.1f".format(it)}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (media.overview.isNotBlank()) {
                    Text(
                        media.overview,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MediaDetailsScreen(
    state: DetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Geri") }

        if (state.loading) {
            CircularProgressIndicator()
            return@Column
        }

        if (state.fromCache) {
            Text(
                "Çevrimdışı: bu detay önbellekten gösteriliyor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val details: MediaDetails? = state.details
        if (details == null) {
            MessageBlock(
                title = "Detay yüklenemedi",
                body = state.error ?: "Bilinmeyen hata."
            )
            OutlinedButton(onClick = onRetry) { Text("Yeniden dene") }
        } else {
            AsyncImage(
                model = details.posterUrl,
                contentDescription = details.title,
                placeholder = ColorPainter(Color(0xFF22252C)),
                error = ColorPainter(Color(0xFF22252C)),
                modifier = Modifier
                    .size(width = 160.dp, height = 240.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(details.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                buildString {
                    append(if (details.mediaType == "movie") "Film" else "Dizi")
                    details.year?.let { append(" · $it") }
                    details.runtimeMinutes?.let { append(" · ${it} dk") }
                    details.seasonCount?.let { append(" · ${it} sezon") }
                    details.voteAverage?.let { append(" · ⭐ ${"%.1f".format(it)}") }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (details.genres.isNotEmpty()) {
                Text(details.genres.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            if (details.overview.isNotBlank()) {
                Text(details.overview, style = MaterialTheme.typography.bodyMedium)
            }
            if (details.cast.isNotEmpty()) {
                Text("Oyuncular", style = MaterialTheme.typography.titleMedium)
                Text(
                    details.cast.joinToString(", ") { castLabel(it) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (details.similar.isNotEmpty()) {
                Text("Benzer içerikler", style = MaterialTheme.typography.titleMedium)
                details.similar.take(6).forEach { similar ->
                    Text(
                        buildString {
                            append(similar.title)
                            similar.year?.let { append(" ($it)") }
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun castLabel(member: CastMember): String =
    if (member.character.isNullOrBlank()) member.name else "${member.name} (${member.character})"

@Composable
private fun MessageBlock(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
