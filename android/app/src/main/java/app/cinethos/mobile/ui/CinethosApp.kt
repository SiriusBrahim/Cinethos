package app.cinethos.mobile.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cinethos.mobile.core.coroutines.runSuspendCatching
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.domain.library.DuplicateCandidate
import app.cinethos.mobile.domain.library.DuplicateDetector
import app.cinethos.mobile.ui.components.BrandMark
import app.cinethos.mobile.ui.components.CinethosTopBar
import app.cinethos.mobile.ui.components.CustomItemDialog
import app.cinethos.mobile.ui.components.LibraryActionsSheet
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.DetailsLoadState
import app.cinethos.mobile.ui.contract.SeasonLoadState
import app.cinethos.mobile.ui.contract.UnavailableBackupGateway
import app.cinethos.mobile.ui.contract.toPreviewMediaUi
import app.cinethos.mobile.ui.contract.UnconfiguredCatalogGateway
import app.cinethos.mobile.ui.model.CustomItemDraft
import app.cinethos.mobile.ui.model.LibraryIndex
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.buildLibraryIndex
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.model.withDetails
import app.cinethos.mobile.ui.model.withLibraryState
import app.cinethos.mobile.ui.navigation.AppLayout
import app.cinethos.mobile.ui.navigation.BackPressExitHandler
import app.cinethos.mobile.ui.navigation.Routes
import app.cinethos.mobile.ui.navigation.TopLevelDestination
import app.cinethos.mobile.ui.screens.BackupScreen
import app.cinethos.mobile.ui.screens.DetailScreen
import app.cinethos.mobile.ui.screens.DiscoverScreen
import app.cinethos.mobile.ui.screens.HomeScreen
import app.cinethos.mobile.ui.screens.LibraryScreen
import app.cinethos.mobile.ui.screens.MoreScreen
import app.cinethos.mobile.ui.screens.ProfileScreen
import app.cinethos.mobile.ui.screens.SearchScreen
import app.cinethos.mobile.ui.screens.SettingsScreen
import app.cinethos.mobile.ui.state.DiscoverSessionState
import app.cinethos.mobile.ui.store.SharedPreferencesDiscoverPreferences
import app.cinethos.mobile.ui.state.LibraryEdit
import app.cinethos.mobile.ui.state.OptimisticLibraryEdits
import app.cinethos.mobile.ui.state.libraryEditKey
import app.cinethos.mobile.ui.state.withLibraryEdit
import app.cinethos.mobile.ui.store.LocalStore
import app.cinethos.mobile.ui.viewmodel.DiscoverViewModel
import app.cinethos.mobile.ui.viewmodel.LibraryViewModel
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.net.URLDecoder

@Composable
fun CinethosApp(
    store: LocalStore,
    catalog: CatalogGateway = UnconfiguredCatalogGateway,
    backup: BackupGateway = UnavailableBackupGateway(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {}
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    // NavHost may dispose DiscoverScreen while DetailScreen is on top. Keep its
    // recommendation session and LazyGridState above NavHost so Back restores
    // the exact loaded pages and visible card position.
    val discoverSessionState = remember { DiscoverSessionState() }
    val discoverGridState = rememberLazyGridState()
    // "Listemdekileri Gizle" tercihi profilde saklanır (HTML `ui-prefs`).
    val appContext = LocalContext.current.applicationContext
    val discoverPreferences = remember {
        SharedPreferencesDiscoverPreferences(appContext)
    }
    val profiles by store.observeProfiles().collectAsState(initial = emptyList())
    // A3/P1.2: aktif profil yalnızca Room metadata satırından akış olarak okunur.
    // Yedek geri yükleme aktif profili değiştirdiğinde ekranlar yeniden
    // başlatma gerekmeden yeni profile ve verilerine geçer.
    val storedActiveProfileId by store.observeActiveProfileId().collectAsState(initial = null)
    val activeProfileId = storedActiveProfileId?.takeIf { id -> profiles.any { it.profileId == id } }
    val activeProfile = profiles.firstOrNull { it.profileId == activeProfileId }

    val savedFlow = remember(activeProfileId) {
        store.observeItems(activeProfileId.orEmpty())
    }
    val saved by savedFlow.collectAsState(initial = emptyList())
    var specialStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // Faz 2/G: iyimser katman. Yazma sürerken UI seçili durumu hemen gösterir;
    // hata olursa katman kalkar ve Room Flow'un gerçek değeri geri gelir.
    val optimisticEdits = remember { OptimisticLibraryEdits(scope) }
    val pendingEdits by optimisticEdits.edits.collectAsState()
    val media = remember(saved, specialStatuses, pendingEdits) {
        saved.map { it.toMediaUi(specialStatuses["${it.mediaType}:${it.mediaId}"]) }
            .mapNotNull { item ->
                val editKey = libraryEditKey(item.profileId, item.key)
                val edit = pendingEdits[editKey]
                if (edit is LibraryEdit.Removed) null
                else item.withLibraryEdit(edit)
            }
    }
    val libraryIndex = remember(media) { buildLibraryIndex(media) }
    val mediaByKey = remember(media) { media.associateBy { it.key } }
    val remoteCache = remember { mutableStateMapOf<String, MediaUi>() }
    var addingKey by remember { mutableStateOf<String?>(null) }
    var actionItem by remember { mutableStateOf<MediaUi?>(null) }
    var dismissedDuplicates by remember(activeProfileId) { mutableStateOf(setOf<String>()) }
    var pendingDuplicateMerge by remember { mutableStateOf<DuplicateCandidate?>(null) }
    // null = kapalı; dolu taslak = ekleme/düzenleme formu açık.
    var customDraft by remember { mutableStateOf<CustomItemDraft?>(null) }
    val duplicateCandidates = remember(saved, dismissedDuplicates) {
        DuplicateDetector.detect(saved).filterNot { it.pairId in dismissedDuplicates }
    }
    val exitHandler = remember { BackPressExitHandler() }
    val hostActivity = LocalContext.current as? Activity

    LaunchedEffect(profiles, storedActiveProfileId) {
        if (profiles.isEmpty()) {
            runSuspendCatching { store.ensureDefaultProfile() }
                .onFailure { snackbar.showSnackbar(it.message ?: "Profil hazırlanamadı.") }
            return@LaunchedEffect
        }
        val current = storedActiveProfileId
        if (current == null || profiles.none { it.profileId == current }) {
            val fallback = runSuspendCatching { store.activeProfileId() }.getOrNull()
                ?.takeIf { id -> profiles.any { it.profileId == id } }
                ?: profiles.first().profileId
            runSuspendCatching { store.selectProfile(fallback) }
                .onFailure { snackbar.showSnackbar(it.message ?: "Profil seçilemedi.") }
        }
    }

    LaunchedEffect(activeProfileId, profiles) {
        val profileId = activeProfileId ?: return@LaunchedEffect
        specialStatuses = runSuspendCatching { store.getSpecialStatuses(profileId) }.getOrDefault(emptyMap())
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val isTopLevel = Routes.isTopLevel(route)
    val isDetail = route == Routes.DETAIL
    val secondaryTitle = when (route) {
        Routes.SEARCH -> "Ara"
        Routes.SETTINGS -> "Ayarlar"
        Routes.BACKUP -> "Yedekleme"
        else -> null
    }

    fun navigateTopLevel(destination: TopLevelDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDetail(item: MediaUi) {
        val annotated = item.withLibraryState(libraryIndex)
        if (mediaByKey[annotated.key] == null) remoteCache[annotated.key] = annotated
        navController.navigate(Routes.detail(annotated.mediaType, annotated.mediaId))
    }

    fun report(block: suspend () -> Unit) {
        scope.launch {
            runSuspendCatching { block() }
                .onFailure { snackbar.showSnackbar(it.message ?: "İşlem tamamlanamadı.") }
        }
    }

    fun savedEntityFor(item: MediaUi): SavedItemEntity? {
        val resolved = libraryIndex.resolve(item.mediaType, item.mediaId, item.title)
        val type = resolved?.mediaType ?: item.mediaType
        val id = resolved?.mediaId ?: item.mediaId
        return saved.firstOrNull { it.mediaType == type && it.mediaId == id }
    }

    fun showFailure(message: String?) {
        scope.launch { snackbar.showSnackbar(message ?: "İşlem tamamlanamadı.") }
    }

    fun applyStatus(item: MediaUi, status: String) {
        val profileId = activeProfileId
        if (profileId == null) {
            showFailure("Önce bir profil seç.")
            return
        }
        val existing = savedEntityFor(item)
        if (existing != null) {
            val key = libraryEditKey(existing.profileId, "${existing.mediaType}:${existing.mediaId}")
            optimisticEdits.submit(
                key = key,
                edit = LibraryEdit.Status(status),
                onFailure = { showFailure(it.message ?: "Liste durumu güncellenemedi.") },
                onSuccess = { scope.launch { snackbar.showSnackbar("${item.title} · ${WatchStatus.label(status)}") } }
            ) { store.setWatchStatus(existing, status) }
            return
        }
        addingKey = item.key
        optimisticEdits.submit(
            key = libraryEditKey(profileId, item.key),
            edit = LibraryEdit.Status(status),
            onFailure = { error ->
                addingKey = null
                showFailure(error.message ?: "Listeye eklenemedi.")
            },
            onSuccess = {
                addingKey = null
                scope.launch { snackbar.showSnackbar("${item.title} · ${WatchStatus.label(status)}") }
            }
        ) {
            // Gateway Result döndürür; hata fırlatarak ortak geri alma yoluna girer.
            catalog.addToLibrary(item, profileId, status).getOrThrow()
        }
    }

    fun applySpecial(item: MediaUi, status: String?) {
        val existing = savedEntityFor(item)
        if (existing != null) {
            val key = libraryEditKey(existing.profileId, "${existing.mediaType}:${existing.mediaId}")
            optimisticEdits.submit(
                key = key,
                edit = LibraryEdit.Special(status),
                onFailure = { showFailure(it.message ?: "Tercih kaydedilemedi.") }
            ) { store.setSpecialStatus(existing, status) }
            return
        }
        if (status == null) return
        // Web kaydı silmez; gizle/ilgilenmeme tercihi kütüphane kaydından ayrıdır.
        // Android tercihi gösterebilmek için satırı korur, ancak yazma iki
        // adımlıdır: ikinci adım başarısız olursa satır geri alınır ve UI eski
        // durumuna döner (kısmi veri bırakılmaz).
        val profileId = activeProfileId ?: return
        optimisticEdits.submit(
            key = libraryEditKey(profileId, item.key),
            edit = LibraryEdit.Special(status),
            onFailure = { showFailure(it.message ?: "Tercih kaydedilemedi.") }
        ) {
            val savedItem = store.saveRemote(item, profileId, WatchStatus.WATCHLIST)
            try {
                store.setSpecialStatus(savedItem, status)
            } catch (error: Throwable) {
                runSuspendCatching { store.removeItem(savedItem) }
                throw error
            }
        }
    }

    fun remove(item: MediaUi) {
        val existing = savedEntityFor(item) ?: return
        val key = libraryEditKey(existing.profileId, "${existing.mediaType}:${existing.mediaId}")
        optimisticEdits.submit(
            key = key,
            edit = LibraryEdit.Removed,
            onFailure = { showFailure(it.message ?: "Kayıt kaldırılamadı.") }
        ) { store.removeItem(existing) }
    }

    fun saveCustom(draft: CustomItemDraft) {
        val profileId = activeProfileId ?: return
        val existingItem = draft.mediaId?.let { id -> media.firstOrNull { it.mediaId == id && it.mediaType == draft.mediaType } }
        val ui = draft.toMediaUi(profileId = profileId, existing = existingItem)
        optimisticEdits.submit(
            key = libraryEditKey(profileId, ui.key),
            edit = LibraryEdit.Status(draft.status),
            onFailure = { showFailure(it.message ?: "Özel içerik kaydedilemedi.") },
            onSuccess = {
                scope.launch {
                    snackbar.showSnackbar(
                        if (existingItem != null) "${ui.title} güncellendi." else "${ui.title} listeye eklendi."
                    )
                }
            }
        ) {
            store.saveRemote(ui, profileId, draft.status)
            Unit
        }
    }

    fun advanceEpisode(item: MediaUi) {
        val existing = savedEntityFor(item) ?: return
        report {
            val updated = store.advanceEpisode(existing)
            snackbar.showSnackbar(
                when {
                    updated == null -> "${item.title} · İlerletilecek bölüm bulunamadı."
                    updated == existing -> "${item.title} · Dizi son bölümünde; sayaç değişmedi."
                    updated.status == WatchStatus.COMPLETED && existing.status != WatchStatus.COMPLETED ->
                        "${item.title} · Son bölüm izlendi, dizi tamamlandı."
                    else -> "${item.title} · 1 bölüm ilerlendi."
                }
            )
        }
    }

    fun openActions(item: MediaUi) {
        actionItem = item.withLibraryState(libraryIndex)
    }

    // Back on the home tab must not quit on the first press.
    BackHandler(enabled = route == Routes.HOME) {
        when (val outcome = exitHandler.onBack()) {
            BackPressExitHandler.Outcome.EXIT -> {
                hostActivity?.finish()
            }
            else -> {
                val message = exitHandler.message(outcome)
                scope.launch { snackbar.showSnackbar(message) }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = AppLayout.useNavigationRail(maxWidth)
        Row(Modifier.fillMaxSize()) {
            if (wide && isTopLevel) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .testTag("navigation_rail"),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    header = {
                        BrandMark(Modifier.padding(vertical = Space.md))
                    }
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = route == destination.route,
                            onClick = { navigateTopLevel(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) },
                            modifier = Modifier.testTag("nav_${destination.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("app_shell"),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    if (!isDetail) {
                        CinethosTopBar(
                            title = secondaryTitle,
                            onBack = if (!isTopLevel) {
                                { navController.popBackStack() }
                            } else {
                                null
                            },
                            actions = {
                                if (isTopLevel) {
                                    IconButton(
                                        onClick = { navController.navigate(Routes.SEARCH) },
                                        modifier = Modifier.testTag("search_action")
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = "Ara")
                                    }
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!wide && isTopLevel) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp,
                            modifier = Modifier.testTag("bottom_navigation")
                        ) {
                            TopLevelDestination.entries.forEach { destination ->
                                NavigationBarItem(
                                    selected = route == destination.route,
                                    onClick = { navigateTopLevel(destination) },
                                    icon = { Icon(destination.icon, contentDescription = null) },
                                    label = { Text(destination.label) },
                                    modifier = Modifier.testTag("nav_${destination.route}")
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            profileName = activeProfile?.name ?: "Profilim",
                            items = media,
                            catalogConfigured = catalog.isConfigured,
                            onOpenItem = ::openDetail,
                            onOpenLibrary = { navigateTopLevel(TopLevelDestination.LIBRARY) },
                            onOpenDiscover = { navigateTopLevel(TopLevelDestination.DISCOVER) },
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            onOpenProfile = { navigateTopLevel(TopLevelDestination.PROFILE) },
                            onActions = ::openActions
                        )
                    }

                    composable(Routes.DISCOVER) {
                        DiscoverScreen(
                            catalog = catalog,
                            onOpenItem = ::openDetail,
                            onOpenLibrary = { navigateTopLevel(TopLevelDestination.LIBRARY) },
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            profileId = activeProfileId,
                            libraryIndex = libraryIndex,
                            onActions = ::openActions,
                            sessionState = discoverSessionState,
                            gridState = discoverGridState,
                            preferences = discoverPreferences,
                            stateModel = viewModel<DiscoverViewModel>()
                        )
                    }

                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            items = media,
                            onOpenItem = ::openDetail,
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            onOpenDiscover = { navigateTopLevel(TopLevelDestination.DISCOVER) },
                            catalogConfigured = catalog.isConfigured,
                            onActions = ::openActions,
                            onAddCustom = { customDraft = CustomItemDraft() },
                            duplicateCandidates = duplicateCandidates,
                            onMergeDuplicate = { pendingDuplicateMerge = it },
                            onDismissDuplicate = { candidate ->
                                dismissedDuplicates = dismissedDuplicates + candidate.pairId
                            },
                            state = viewModel<LibraryViewModel>()
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            profiles = profiles,
                            activeProfileId = activeProfileId,
                            themeMode = themeMode,
                            onThemeMode = onThemeModeChange,
                            catalogConfigured = catalog.isConfigured,
                            itemCount = media.size,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            items = media,
                            onOpenItem = ::openDetail,
                            onActions = ::openActions
                        )
                    }

                    composable(Routes.MORE) {
                        MoreScreen(
                            onOpenRoute = { target ->
                                if (target == Routes.PROFILE) {
                                    navigateTopLevel(TopLevelDestination.PROFILE)
                                } else {
                                    navController.navigate(target)
                                }
                            }
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            items = media,
                            catalog = catalog,
                            onOpenLocal = ::openDetail,
                            onOpenRemote = ::openDetail,
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            modifier = Modifier.navigationBarsPadding(),
                            libraryIndex = libraryIndex,
                            onActions = ::openActions
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            themeMode = themeMode,
                            onThemeMode = onThemeModeChange,
                            profileCount = profiles.size,
                            itemCount = media.size,
                            catalogConfigured = catalog.isConfigured,
                            onOpenBackup = { navController.navigate(Routes.BACKUP) }
                        )
                    }

                    composable(Routes.BACKUP) {
                        BackupScreen(gateway = backup)
                    }

                    composable(
                        route = Routes.DETAIL,
                        arguments = listOf(
                            navArgument(Routes.DETAIL_ARG_TYPE) { type = NavType.StringType },
                            navArgument(Routes.DETAIL_ARG_ID) { type = NavType.StringType }
                        )
                    ) { entry ->
                        val mediaType = URLDecoder.decode(
                            entry.arguments?.getString(Routes.DETAIL_ARG_TYPE).orEmpty(),
                            "UTF-8"
                        )
                        val mediaId = URLDecoder.decode(
                            entry.arguments?.getString(Routes.DETAIL_ARG_ID).orEmpty(),
                            "UTF-8"
                        )
                        val entity = saved.firstOrNull {
                            it.mediaType == mediaType && it.mediaId == mediaId
                        }
                        val item = entity?.toMediaUi(specialStatuses["${entity.mediaType}:${entity.mediaId}"])
                            ?: remoteCache["$mediaType:$mediaId"]
                        val close = {
                            if (!navController.popBackStack()) {
                                navigateTopLevel(TopLevelDestination.HOME)
                            }
                        }
                        if (item == null) {
                            StatePanel(
                                title = "Yapım bulunamadı",
                                message = "Bu kayıt bu profilde artık bulunmuyor. Kütüphanene dönüp yeniden deneyebilirsin.",
                                symbol = "?",
                                primaryLabel = "Geri dön",
                                onPrimary = close,
                                modifier = Modifier.padding(Space.lg)
                            )
                        } else {
                            val detailId = mediaId.toLongOrNull()
                            var detailState by remember(item.key, catalog) {
                                mutableStateOf<DetailsLoadState>(DetailsLoadState.Idle)
                            }
                            var detailRetry by remember(item.key) { mutableStateOf(0) }
                            LaunchedEffect(item.key, catalog, detailRetry) {
                                if (!catalog.isConfigured || detailId == null) {
                                    detailState = DetailsLoadState.NotConfigured
                                    return@LaunchedEffect
                                }
                                detailState = DetailsLoadState.Loading
                                detailState = runSuspendCatching { catalog.details(mediaType, detailId) }
                                    .getOrElse {
                                        DetailsLoadState.Error(
                                            it.message ?: "TMDB detayları alınamadı. Yeniden deneyin."
                                        )
                                    }
                            }
                            val detailsContent = detailState as? DetailsLoadState.Content
                            val detailData = detailsContent?.details
                            val displayItem = if (detailData != null) {
                                item.withDetails(detailData)
                            } else {
                                item
                            }
                            val related = detailData?.similar.orEmpty()
                                .filter { it.mediaType != mediaType || it.id.toString() != mediaId }
                                .distinctBy { "${it.mediaType}:${it.id}" }
                                .take(10)
                                .map { it.toPreviewMediaUi().withLibraryState(libraryIndex) }
                            val recommended = detailData?.recommended.orEmpty()
                                .filter { it.mediaType != mediaType || it.id.toString() != mediaId }
                                .distinctBy { "${it.mediaType}:${it.id}" }
                                .take(10)
                                .map { it.toPreviewMediaUi().withLibraryState(libraryIndex) }
                            val seasonList = detailData?.seasons.orEmpty()
                            var selectedSeasonNumber by remember(item.key) {
                                mutableStateOf<Int?>(null)
                            }
                            LaunchedEffect(seasonList) {
                                if (selectedSeasonNumber == null) {
                                    selectedSeasonNumber = seasonList
                                        .firstOrNull { it.seasonNumber > 0 }?.seasonNumber
                                        ?: seasonList.firstOrNull()?.seasonNumber
                                }
                            }
                            var seasonState by remember(item.key) {
                                mutableStateOf<SeasonLoadState>(SeasonLoadState.Idle)
                            }
                            var seasonRetry by remember(item.key) { mutableStateOf(0) }
                            LaunchedEffect(item.key, selectedSeasonNumber, detailId, mediaType, catalog, seasonRetry) {
                                val seasonNumber = selectedSeasonNumber
                                if (mediaType != "tv" || detailId == null || seasonNumber == null || !catalog.isConfigured) {
                                    seasonState = SeasonLoadState.Idle
                                    return@LaunchedEffect
                                }
                                seasonState = SeasonLoadState.Loading
                                seasonState = runSuspendCatching {
                                    catalog.season(detailId, seasonNumber)
                                }.getOrElse {
                                    SeasonLoadState.Error(
                                        it.message ?: "Bölümler yüklenemedi. Yeniden deneyin."
                                    )
                                }
                            }
                            val seasonContent = seasonState as? SeasonLoadState.Content
                            DetailScreen(
                                item = displayItem.withLibraryState(libraryIndex),
                                isSaved = entity != null,
                                addingToLibrary = addingKey == item.key,
                                onBack = close,
                                onStatus = { status -> applyStatus(displayItem, status) },
                                onSpecialStatus = { status -> applySpecial(displayItem, status) },
                                onRating = { rating ->
                                    entity?.let { update -> report { store.setRating(update, rating) } }
                                },
                                onAddToLibrary = {
                                    applyStatus(displayItem, WatchStatus.WATCHLIST)
                                },
                                related = related,
                                onOpenRelated = ::openDetail,
                                recommended = recommended,
                                onOpenRecommended = ::openDetail,
                                detailsLoading = detailState is DetailsLoadState.Loading,
                                detailError = when (val state = detailState) {
                                    is DetailsLoadState.Error -> state.message
                                    DetailsLoadState.Offline ->
                                        "Ağ bağlantısı yok; TMDB detayları alınamadı."
                                    else -> null
                                },
                                detailsFromCache = detailsContent?.fromCache == true,
                                onRetryDetails = if (catalog.isConfigured) {
                                    { detailRetry += 1 }
                                } else {
                                    null
                                },
                                seasons = seasonList,
                                selectedSeasonNumber = selectedSeasonNumber,
                                onSelectSeason = { selectedSeasonNumber = it },
                                seasonDetails = seasonContent?.season,
                                seasonLoading = seasonState is SeasonLoadState.Loading,
                                seasonError = when (val state = seasonState) {
                                    is SeasonLoadState.Error -> state.message
                                    SeasonLoadState.Offline ->
                                        "Bölümler çevrimdışı alınamadı; önbellekte kayıt yok."
                                    else -> null
                                },
                                seasonFromCache = seasonContent?.fromCache == true,
                                onRetrySeason = if (catalog.isConfigured && selectedSeasonNumber != null) {
                                    { seasonRetry += 1 }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDuplicateMerge?.let { candidate ->
        AlertDialog(
            onDismissRequest = { pendingDuplicateMerge = null },
            title = { Text("Kayıtları birleştir") },
            text = {
                Column {
                    Text(
                        "Korunacak: ${candidate.primary.title} " +
                            "(#${candidate.primary.mediaId} · ${candidate.primary.status})"
                    )
                    Text(
                        "Kaldırılacak: ${candidate.secondary.title} " +
                            "(#${candidate.secondary.mediaId} · ${candidate.secondary.status})"
                    )
                    Text(
                        "Puan, en yüksek izleme durumu, sezon ilerlemesi, tarihler ve özel alanlar korunur. " +
                            "Kaldırılan anahtar tombstone olarak saklanır."
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDuplicateMerge = null
                        val profileId = activeProfileId ?: return@TextButton
                        report {
                            val merged = store.mergeDuplicate(
                                profileId,
                                candidate.primary.mediaType,
                                candidate.primary.mediaId,
                                candidate.secondary.mediaType,
                                candidate.secondary.mediaId
                            )
                            snackbar.showSnackbar(
                                if (merged != null) "Kayıtlar birleştirildi."
                                else "Birleştirilecek kayıt bulunamadı."
                            )
                        }
                    },
                    modifier = Modifier.testTag("duplicate_merge_confirm")
                ) { Text("Birleştir") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDuplicateMerge = null },
                    modifier = Modifier.testTag("duplicate_merge_cancel")
                ) { Text("Vazgeç") }
            }
        )
    }

    actionItem?.let { item ->
        LibraryActionsSheet(
            item = item,
            isSaved = libraryIndex.resolve(item.mediaType, item.mediaId, item.title) != null,
            onDismiss = { actionItem = null },
            onStatus = { status -> applyStatus(item, status) },
            onSpecialStatus = { status -> applySpecial(item, status) },
            onRemove = { remove(item) },
            onEdit = if (item.isCustom) {
                { customDraft = CustomItemDraft.from(item) }
            } else {
                null
            },
            onAdvanceEpisode = { advanceEpisode(item) }
        )
    }

    customDraft?.let { draft ->
        CustomItemDialog(
            initial = draft,
            isEditing = draft.mediaId != null,
            onDismiss = { customDraft = null },
            onSave = { updated ->
                customDraft = null
                saveCustom(updated)
            }
        )
    }
}
