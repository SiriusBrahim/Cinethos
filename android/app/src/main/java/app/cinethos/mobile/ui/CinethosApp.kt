package app.cinethos.mobile.ui

import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cinethos.mobile.AppContainer
import app.cinethos.mobile.CinethosApplication
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.repository.CinethosLocalRepository
import app.cinethos.mobile.domain.model.MediaSummary
import app.cinethos.mobile.feature.backup.BackupScreen
import app.cinethos.mobile.feature.backup.BackupViewModel
import app.cinethos.mobile.feature.catalog.CatalogScreen as TmdbCatalogScreen
import app.cinethos.mobile.feature.catalog.CatalogTab
import app.cinethos.mobile.feature.catalog.CatalogViewModel
import app.cinethos.mobile.feature.catalog.DetailsViewModel
import app.cinethos.mobile.feature.catalog.MediaDetailsScreen
import kotlinx.coroutines.launch
import org.json.JSONObject

private data class Destination(val route: String, val label: String, val symbol: String)

private val destinations = listOf(
    Destination("home", "Ana sayfa", "⌂"),
    Destination("catalog", "Kütüphane", "▦"),
    Destination("discover", "Keşfet", "◎"),
    Destination("backup", "Yedek", "⇅"),
    Destination("profile", "Profiller", "●")
)

private val statusLabels = mapOf(
    "watchlist" to "İzleyeceğim",
    "watching" to "İzliyorum",
    "completed" to "İzledim",
    "disliked" to "İlgilenmiyorum",
    "hidden" to "Gizlendi"
)

@Composable
fun CinethosApp(repository: CinethosLocalRepository) {
    val scope = rememberCoroutineScope()
    val container = (LocalContext.current.applicationContext as CinethosApplication).container
    val profiles by repository.observeProfiles().collectAsState(initial = emptyList())
    var activeProfileId by remember { mutableStateOf(repository.activeProfileId()) }
    var selectedTab by remember { mutableStateOf("home") }
    var selectedItem by remember { mutableStateOf<SavedItemEntity?>(null) }
    var showCreateProfile by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profiles) {
        if (profiles.isEmpty()) {
            runCatching { repository.ensureDefaultProfile() }
        } else if (profiles.none { it.profileId == activeProfileId }) {
            val chosen = profiles.first()
            repository.selectProfile(chosen.profileId)
            activeProfileId = chosen.profileId
        }
    }

    BackHandler(enabled = selectedItem != null) { selectedItem = null }

    val activeProfile = profiles.firstOrNull { it.profileId == activeProfileId }
    val items by repository.observeItems(activeProfileId.orEmpty()).collectAsState(initial = emptyList())

    val specialStatuses = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(activeProfileId, items) {
        specialStatuses.clear()
        val profileId = activeProfileId ?: return@LaunchedEffect
        specialStatuses.putAll(repository.getSpecialStatuses(profileId))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (selectedItem == null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = selectedTab == destination.route,
                            onClick = { selectedTab = destination.route },
                            icon = { Text(destination.symbol) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
            when {
                selectedItem != null -> {
                    val item = selectedItem!!
                    ItemDetailScreen(
                        item = item,
                        specialStatus = specialStatuses["${item.mediaType}:${item.mediaId}"],
                        onBack = { selectedItem = null },
                        onStatus = { status ->
                            scope.launch {
                                repository.setWatchStatus(item, status)
                                selectedItem = repository.getItem(item.profileId, item.mediaType, item.mediaId)
                                specialStatuses.remove("${item.mediaType}:${item.mediaId}")
                            }
                        },
                        onSpecialStatus = { status ->
                            scope.launch {
                                repository.setSpecialStatus(item, status)
                                if (status == null) specialStatuses.remove("${item.mediaType}:${item.mediaId}")
                                else specialStatuses["${item.mediaType}:${item.mediaId}"] = status
                            }
                        },
                        onRating = { rating ->
                            scope.launch {
                                repository.setRating(item, rating)
                                selectedItem = repository.getItem(item.profileId, item.mediaType, item.mediaId)
                            }
                        }
                    )
                }
                selectedTab == "home" -> HomeScreen(
                    profile = activeProfile,
                    savedItems = items,
                    specialStatuses = specialStatuses,
                    onOpenCatalog = { selectedTab = "catalog" },
                    onOpenItem = { selectedItem = it }
                )
                selectedTab == "catalog" -> CatalogScreen(
                    savedItems = items,
                    specialStatuses = specialStatuses,
                    onOpenItem = { selectedItem = it }
                )
                selectedTab == "discover" -> TmdbTab(container)
                selectedTab == "backup" -> BackupTab(container)
                else -> ProfileScreen(
                    profiles = profiles,
                    activeProfileId = activeProfileId,
                    onSelect = { profile ->
                        scope.launch {
                            repository.selectProfile(profile.profileId)
                            activeProfileId = profile.profileId
                        }
                    },
                    onCreate = { showCreateProfile = true }
                )
            }
        }
    }

    if (showCreateProfile) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateProfile = false },
            title = { Text("Yeni profil") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text("Profil adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    profileError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        runCatching { repository.createProfile(name) }
                            .onSuccess {
                                repository.selectProfile(it.profileId)
                                activeProfileId = it.profileId
                                profileError = null
                                showCreateProfile = false
                            }
                            .onFailure { profileError = it.message ?: "Profil oluşturulamadı." }
                    }
                }, enabled = name.isNotBlank()) { Text("Oluştur") }
            },
            dismissButton = { TextButton(onClick = { showCreateProfile = false }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun HomeScreen(
    profile: ProfileEntity?,
    savedItems: List<SavedItemEntity>,
    specialStatuses: Map<String, String>,
    onOpenCatalog: () -> Unit,
    onOpenItem: (SavedItemEntity) -> Unit
) {
    val visibleItems = savedItems.filter { specialStatuses["${it.mediaType}:${it.mediaId}"] == null }
    val watching = visibleItems.count { it.status == "watching" }
    val planned = visibleItems.count { it.status == "watchlist" }
    val completed = visibleItems.count { it.status == "completed" }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text("CINETHOS", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Text("İzleme dünyan tek yerde.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(profile?.name?.let { "Aktif profil: $it" } ?: "Yerel profil hazırlanıyor", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard("İzliyorum", watching.toString(), Modifier.weight(1f))
            SummaryCard("Sırada", planned.toString(), Modifier.weight(1f))
            SummaryCard("İzledim", completed.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Son eklenenler", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onOpenCatalog) { Text("Tümünü gör") }
        }
        if (visibleItems.isEmpty()) {
            EmptyState("Bu profilde henüz kayıt yok.", "Katalog, bu aşamada yalnızca cihazdaki kayıtları gösterir.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleItems.take(8), key = { "${it.mediaType}:${it.mediaId}" }) { item ->
                    ItemRow(item, specialStatuses["${item.mediaType}:${item.mediaId}"], onClick = { onOpenItem(item) })
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CatalogScreen(
    savedItems: List<SavedItemEntity>,
    specialStatuses: Map<String, String>,
    onOpenItem: (SavedItemEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") }
    var statusFilter by remember { mutableStateOf("all") }
    val filtered = savedItems.filter { item ->
        val special = specialStatuses["${item.mediaType}:${item.mediaId}"]
        val matchesQuery = query.isBlank() || item.title.contains(query, true) || item.mediaId.contains(query)
        val matchesType = typeFilter == "all" || item.mediaType == typeFilter
        val effectiveStatus = special ?: item.status
        val matchesStatus = statusFilter == "all" || effectiveStatus == statusFilter
        matchesQuery && matchesType && matchesStatus
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text("Kütüphanem", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Başlık veya içerik kimliği ara") }
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(typeFilter == "all", { typeFilter = "all" }, label = { Text("Tümü") })
            FilterChip(typeFilter == "movie", { typeFilter = "movie" }, label = { Text("Film") })
            FilterChip(typeFilter == "tv", { typeFilter = "tv" }, label = { Text("Dizi") })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all", "watchlist", "watching", "completed", "disliked", "hidden").forEach { status ->
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { statusFilter = status },
                    label = { Text(if (status == "all") "Tüm durumlar" else statusLabels[status] ?: status) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            EmptyState(
                if (savedItems.isEmpty()) "Henüz yerel içerik yok." else "Bu filtreyle eşleşen kayıt bulunamadı.",
                "Uzak katalog araması ve yeni içerik keşfi N-05 aşamasında ele alınacak."
            )
        } else {
            Text("${filtered.size} kayıt", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { "${it.mediaType}:${it.mediaId}" }) { item ->
                    ItemRow(item, specialStatuses["${item.mediaType}:${item.mediaId}"], onClick = { onOpenItem(item) })
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: SavedItemEntity, specialStatus: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(item.title.ifBlank { "Başlıksız içerik" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text("${if (item.mediaType == "movie") "Film" else "Dizi"} · #${item.mediaId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(statusLabels[specialStatus ?: item.status] ?: item.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ItemDetailScreen(
    item: SavedItemEntity,
    specialStatus: String?,
    onBack: () -> Unit,
    onStatus: (String) -> Unit,
    onSpecialStatus: (String?) -> Unit,
    onRating: (Double?) -> Unit
) {
    val payload = remember(item.payloadJson) { runCatching { JSONObject(item.payloadJson) }.getOrDefault(JSONObject()) }
    val overview = payload.optString("overview", "")
    val release = payload.optString("release_date", payload.optString("first_air_date", ""))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← Kütüphaneye dön") }
        Spacer(Modifier.height(8.dp))
        Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${if (item.mediaType == "movie") "Film" else "Dizi"} · ${release.take(4).ifBlank { "Yıl belirtilmemiş" }} · ID ${item.mediaId}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        if (overview.isNotBlank()) Text(overview, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(20.dp))
        Text("İzleme durumu", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("watchlist", "watching", "completed").forEach { status ->
                OutlinedButton(onClick = { onStatus(status) }, modifier = Modifier.fillMaxWidth()) {
                    Text((if (item.status == status && specialStatus == null) "✓ " else "") + statusLabels.getValue(status))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Kişisel puan", style = MaterialTheme.typography.titleMedium)
        Text(item.personalRating?.let { "${it}/10" } ?: "Henüz puanlanmadı", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..10).forEach { rating ->
                TextButton(onClick = { onRating(rating.toDouble()) }) { Text(rating.toString()) }
            }
        }
        TextButton(onClick = { onRating(null) }) { Text("Puanı temizle") }
        Spacer(Modifier.height(12.dp))
        Text("Diğer işlemler", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { onSpecialStatus(if (specialStatus == "disliked") null else "disliked") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (specialStatus == "disliked") "İlgilenmiyorum işaretini kaldır" else "İlgilenmiyorum")
        }
        OutlinedButton(onClick = { onSpecialStatus(if (specialStatus == "hidden") null else "hidden") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (specialStatus == "hidden") "Gizlemeyi kaldır" else "Bu içeriği gizle")
        }
    }
}

@Composable
private fun ProfileScreen(
    profiles: List<ProfileEntity>,
    activeProfileId: String?,
    onSelect: (ProfileEntity) -> Unit,
    onCreate: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Profiller", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Her profilin izleme listesi ve tercihleri ayrı saklanır.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("＋ Yeni profil oluştur") }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(profiles, key = { it.profileId }) { profile ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(profile) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(profile.profileId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (profile.profileId == activeProfileId) Text("Aktif", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        else TextButton(onClick = { onSelect(profile) }) { Text("Seç") }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** N-05 — remote catalog tab; opens the TMDB detail contract in place. */
@Composable
private fun TmdbTab(container: AppContainer) {
    val viewModel: CatalogViewModel = viewModel(
        factory = CatalogViewModel.Factory(
            container.catalogRepository,
            container.tmdbConfig.isConfigured,
            CatalogTab.TRENDING
        )
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selected: MediaSummary? by remember { mutableStateOf(null) }

    val media = selected
    if (media == null) {
        TmdbCatalogScreen(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onSubmit = viewModel::submitSearch,
            onTabSelected = viewModel::selectTab,
            onRetry = viewModel::retry,
            onLoadMore = viewModel::loadMore,
            onOpen = { selected = it }
        )
    } else {
        val detailsViewModel: DetailsViewModel = viewModel(
            key = "tmdb-detail-${media.mediaType}-${media.id}",
            factory = DetailsViewModel.Factory(
                container.catalogRepository,
                media.mediaType,
                media.id,
                container.tmdbConfig.isConfigured
            )
        )
        val detailsState by detailsViewModel.state.collectAsStateWithLifecycle()
        MediaDetailsScreen(
            state = detailsState,
            onBack = { selected = null },
            onRetry = detailsViewModel::load
        )
    }
}

/** N-04 — backup tab; SAF launchers and destructive confirmation live in the screen. */
@Composable
private fun BackupTab(container: AppContainer) {
    val viewModel: BackupViewModel = viewModel(
        factory = BackupViewModel.Factory(
            container.backupService,
            { container.activeProfileId }
        )
    )
    BackupScreen(viewModel)
}
