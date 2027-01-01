package app.cinethos.mobile.feature.search

import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.CinethosStatusKind
import app.cinethos.mobile.CinethosStatusPanel
import app.cinethos.mobile.LocalCinethosPalette
import app.cinethos.mobile.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SearchScreen(
    onBack: () -> Unit,
    onResultClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf("Tümü") }
    var sortByRating by rememberSaveable { mutableStateOf(true) }
    val types = listOf("Tümü", "Filmler", "Diziler", "Kişiler", "Listeler")
    val sampleResults = listOf(
        Triple("Oppenheimer", "2023 · Film", "Filmler"),
        Triple("Interstellar", "2014 · Film", "Filmler"),
        Triple("Dune: Part Two", "2024 · Film", "Filmler"),
        Triple("Severance", "2022 · Dizi", "Diziler"),
        Triple("Dark", "2017 · Dizi", "Diziler"),
        Triple("Florence Pugh", "Oyuncu · Kişi", "Kişiler"),
        Triple("Christopher Nolan", "Yönetmen · Kişi", "Kişiler"),
        Triple("Nolan Seçkisi", "12 yapım · Liste", "Listeler")
    )
    val genreSuggestions = mapOf(
        "Bilim Kurgu" to setOf("Interstellar", "Dune: Part Two", "Severance", "Dark"),
        "Gerilim" to setOf("Severance", "Dark")
    )
    val filteredResults = sampleResults.filter {
        (selectedType == "Tümü" || it.third == selectedType) &&
            (query.isBlank() || it.first.contains(query, ignoreCase = true) ||
                it.second.contains(query, ignoreCase = true) ||
                genreSuggestions[query.trim()]?.contains(it.first) == true)
    }
    val matchScores = mapOf(
        "Oppenheimer" to 98, "Interstellar" to 96, "Dune: Part Two" to 94,
        "Severance" to 93, "Dark" to 91, "Florence Pugh" to 88,
        "Christopher Nolan" to 97, "Nolan Seçkisi" to 95
    )
    val results = if (sortByRating) {
        filteredResults.sortedByDescending { matchScores[it.first] ?: 0 }
    } else {
        filteredResults.sortedBy { it.first.lowercase(java.util.Locale.forLanguageTag("tr-TR")) }
    }

    val clearSearchLabel = stringResource(R.string.a11y_clear_search)
    val sortMatchLabel = stringResource(R.string.search_sort_match_desc)
    val sortAlphaLabel = stringResource(R.string.search_sort_alpha_asc)
    val sortLabel = stringResource(R.string.a11y_sort_order, if (sortByRating) sortMatchLabel else sortAlphaLabel)
    CinethosResponsiveRoot(
        modifier = modifier.background(LocalCinethosPalette.current.background).imePadding().testTag("screen-search"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { _ ->
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = LocalCinethosPalette.current.accent)
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Film, dizi, oyuncu veya liste ara", color = LocalCinethosPalette.current.textSecondary) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = LocalCinethosPalette.current.accent) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            Box(
                                Modifier.size(48.dp)
                                    .semantics { contentDescription = clearSearchLabel }
                                    .clickable(role = Role.Button) { query = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("×", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.TitleLarge)
                            }
                        }
                    },
                    shape = CinethosShapes.Large
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    types.forEach { type ->
                        Box(
                            Modifier.clip(CinethosShapes.Pill)
                                .background(if (selectedType == type) LocalCinethosPalette.current.accent.copy(alpha = .16f) else LocalCinethosPalette.current.surface)
                                .border(1.dp, if (selectedType == type) LocalCinethosPalette.current.accent.copy(alpha = .55f) else LocalCinethosPalette.current.divider, CinethosShapes.Pill)
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics { this.selected = selectedType == type }
                                .clickable(role = Role.Button) { selectedType = type }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(type, color = if (selectedType == type) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (query.isBlank() && selectedType == "Tümü") {
                    Text("ÖNERİLER", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(9.dp))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Bilim Kurgu", "Gerilim", "Christopher Nolan").forEach { suggestion ->
                            Box(
                                Modifier.clip(CinethosShapes.Pill)
                                    .background(LocalCinethosPalette.current.surface)
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(role = Role.Button) { query = suggestion }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(suggestion, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(CinethosSpacing.SectionGap))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (query.isBlank()) "ÖNE ÇIKAN SONUÇLAR" else "ARAMA SONUÇLARI",
                            color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold
                        )
                        Text("${results.size} örnek sonuç", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
                    }
                    Text(
                        text = if (sortByRating) sortMatchLabel else sortAlphaLabel,
                        color = LocalCinethosPalette.current.accent, style = CinethosTypography.LabelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = sortLabel }
                            .clickable(role = Role.Button) { sortByRating = !sortByRating }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        when {
            isLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                CinethosStatusPanel(
                    CinethosStatusKind.LOADING, "Aranıyor",
                    "Eşleşen film, dizi ve kişiler bulunuyor.",
                    Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
            errorMessage != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                CinethosStatusPanel(
                    CinethosStatusKind.ERROR, "Arama tamamlanamadı", errorMessage,
                    Modifier.fillMaxWidth().padding(vertical = 12.dp), "Yeniden Dene", onRetry
                )
            }
            results.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                CinethosStatusPanel(
                    CinethosStatusKind.EMPTY, "Sonuç bulunamadı",
                    "Farklı bir kelime veya içerik türü deneyebilirsin.",
                    Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            }
            else -> items(results, key = { it.first }) { item ->
                val isPersonResult = item.third == "Kişiler"
                Column(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onResultClick(item.first, item.third) }.padding(bottom = 8.dp),
                    horizontalAlignment = if (isPersonResult) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Box(
                        Modifier.then(
                            if (isPersonResult) Modifier.size(88.dp).clip(CircleShape)
                            else Modifier.fillMaxWidth().height(145.dp).clip(CinethosShapes.Small)
                        ).background(Brush.linearGradient(listOf(LocalCinethosPalette.current.accentMuted, LocalCinethosPalette.current.surface, LocalCinethosPalette.current.backgroundElevated))),
                        contentAlignment = if (isPersonResult) Alignment.Center else Alignment.BottomStart
                    ) {
                        Text(
                            if (isPersonResult) item.first.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
                            else "CINETHOS",
                            color = LocalCinethosPalette.current.textPrimary.copy(alpha = .92f),
                            style = if (isPersonResult) CinethosTypography.Monogram else CinethosTypography.Caption,
                            fontWeight = FontWeight.Bold,
                            modifier = if (isPersonResult) Modifier else Modifier.padding(8.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.first, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold)
                    Text(item.second, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Sonuç görselleri ve gerçek arama kataloğu sonraki entegrasyon aşamasında bağlanacak.",
                color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }
    }
}

internal data class SearchDestination(val title: String, val type: String)

@Composable
internal fun SearchResultDetailScreen(
    destination: SearchDestination,
    onMediaClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPerson = destination.type == "Kişiler"
    val description = when (destination.title) {
        "Florence Pugh" -> "Oyuncu · Öne çıkan yapımlar"
        "Christopher Nolan" -> "Yönetmen · Film seçkisi"
        "Nolan Seçkisi" -> "Christopher Nolan filmlerinden örnek liste"
        else -> if (isPerson) "Kişi profili · Örnek içerik" else "Kullanıcı listesi · Örnek içerik"
    }
    val media = when (destination.title) {
        "Florence Pugh" -> listOf("Midsommar", "Little Women", "Oppenheimer")
        "Christopher Nolan" -> listOf("Oppenheimer", "Interstellar", "Inception", "The Prestige", "Dunkirk")
        "Nolan Seçkisi" -> listOf("Oppenheimer", "Interstellar", "Inception", "The Prestige", "Dunkirk", "Memento")
        else -> emptyList()
    }
    CinethosResponsiveRoot(
        modifier = modifier.background(LocalCinethosPalette.current.background).testTag("screen-search-result"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { _ ->
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 14.dp)
    ) {
        Text(description, color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
        Spacer(Modifier.height(18.dp))
        Text(if (isPerson) "ÖNE ÇIKAN YAPIMLAR" else "LİSTEDEKİ YAPIMLAR",
            color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (media.isEmpty()) {
            CinethosStatusPanel(CinethosStatusKind.EMPTY, "İçerik bulunamadı",
                "Bu örnek hedef için henüz gösterilecek yapım yok.", Modifier.fillMaxWidth())
        } else {
            media.forEachIndexed { index, title ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CinethosShapes.SmallCard)
                        .background(LocalCinethosPalette.current.cardSurface).clickable(role = Role.Button) { onMediaClick(title) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((index + 1).toString(), color = LocalCinethosPalette.current.accent, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Film ayrıntısını aç", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.a11y_open), tint = LocalCinethosPalette.current.textSecondary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Text("Bu ekran tasarım aşamasında örnek verilerle çalışır; kişi bilgileri ve liste kataloğu daha sonra bağlanacak.",
            color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption, modifier = Modifier.padding(top = 14.dp, bottom = 20.dp))
    }
    }
}
