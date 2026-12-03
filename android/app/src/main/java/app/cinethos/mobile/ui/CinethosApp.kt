package app.cinethos.mobile.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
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
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.ui.components.BrandMark
import app.cinethos.mobile.ui.components.CinethosTopBar
import app.cinethos.mobile.ui.components.StatePanel
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.CatalogGateway
import app.cinethos.mobile.ui.contract.UnavailableBackupGateway
import app.cinethos.mobile.ui.contract.UnconfiguredCatalogGateway
import app.cinethos.mobile.ui.model.MediaUi
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.model.toMediaUi
import app.cinethos.mobile.ui.navigation.Routes
import app.cinethos.mobile.ui.navigation.TopLevelDestination
import app.cinethos.mobile.ui.screens.BackupScreen
import app.cinethos.mobile.ui.screens.DetailScreen
import app.cinethos.mobile.ui.screens.DiscoverScreen
import app.cinethos.mobile.ui.screens.HomeScreen
import app.cinethos.mobile.ui.screens.LibraryScreen
import app.cinethos.mobile.ui.screens.ProfileScreen
import app.cinethos.mobile.ui.screens.SearchScreen
import app.cinethos.mobile.ui.screens.SettingsScreen
import app.cinethos.mobile.ui.store.LocalStore
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.net.URLDecoder

private const val WIDE_LAYOUT_BREAKPOINT_DP = 840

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
    val profiles by store.observeProfiles().collectAsState(initial = emptyList())
    var activeProfileId by remember { mutableStateOf(store.activeProfileId()) }
    val activeProfile = profiles.firstOrNull { it.profileId == activeProfileId }

    val savedFlow = remember(activeProfileId) {
        store.observeItems(activeProfileId.orEmpty())
    }
    val saved by savedFlow.collectAsState(initial = emptyList())
    var specialStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val media = remember(saved, specialStatuses) {
        saved.map { it.toMediaUi(specialStatuses["${it.mediaType}:${it.mediaId}"]) }
    }
    val mediaByKey = remember(media) { media.associateBy { it.key } }
    val remoteCache = remember { mutableStateMapOf<String, MediaUi>() }
    var addingKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profiles) {
        if (profiles.isEmpty()) {
            runCatching { store.ensureDefaultProfile() }
                .onSuccess { activeProfileId = it.profileId }
                .onFailure { snackbar.showSnackbar(it.message ?: "Profil hazırlanamadı.") }
        } else if (activeProfileId == null || profiles.none { it.profileId == activeProfileId }) {
            val chosen = profiles.first()
            runCatching { store.selectProfile(chosen.profileId) }
            activeProfileId = chosen.profileId
        }
    }

    LaunchedEffect(activeProfileId, saved) {
        val profileId = activeProfileId ?: return@LaunchedEffect
        specialStatuses = runCatching { store.getSpecialStatuses(profileId) }.getOrDefault(emptyMap())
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
        if (mediaByKey[item.key] == null) remoteCache[item.key] = item
        navController.navigate(Routes.detail(item.mediaType, item.mediaId))
    }

    fun report(block: suspend () -> Unit) {
        scope.launch {
            runCatching { block() }
                .onFailure { snackbar.showSnackbar(it.message ?: "İşlem tamamlanamadı.") }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WIDE_LAYOUT_BREAKPOINT_DP.dp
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
                            onOpenProfile = { navigateTopLevel(TopLevelDestination.PROFILE) }
                        )
                    }

                    composable(Routes.DISCOVER) {
                        DiscoverScreen(
                            catalog = catalog,
                            onOpenItem = ::openDetail,
                            onOpenLibrary = { navigateTopLevel(TopLevelDestination.LIBRARY) },
                            onOpenBackup = { navController.navigate(Routes.BACKUP) }
                        )
                    }

                    composable(Routes.LIBRARY) {
                        LibraryScreen(
                            items = media,
                            onOpenItem = ::openDetail,
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            onOpenDiscover = { navigateTopLevel(TopLevelDestination.DISCOVER) },
                            catalogConfigured = catalog.isConfigured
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
                            onSelectProfile = { profileId ->
                                report {
                                    store.selectProfile(profileId)
                                    activeProfileId = profileId
                                }
                            },
                            onCreateProfile = { name ->
                                runCatching {
                                    val profile = store.createProfile(name)
                                    store.selectProfile(profile.profileId)
                                    activeProfileId = profile.profileId
                                }
                            },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenBackup = { navController.navigate(Routes.BACKUP) }
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            items = media,
                            catalog = catalog,
                            onOpenLocal = ::openDetail,
                            onOpenRemote = ::openDetail,
                            onOpenBackup = { navController.navigate(Routes.BACKUP) },
                            modifier = Modifier.navigationBarsPadding()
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
                            DetailScreen(
                                item = item,
                                isSaved = entity != null,
                                addingToLibrary = addingKey == item.key,
                                onBack = close,
                                onStatus = { status ->
                                    entity?.let { update ->
                                        report { store.setWatchStatus(update, status) }
                                    }
                                },
                                onSpecialStatus = { status ->
                                    entity?.let { update ->
                                        report { store.setSpecialStatus(update, status) }
                                    }
                                },
                                onRating = { rating ->
                                    entity?.let { update ->
                                        report { store.setRating(update, rating) }
                                    }
                                },
                                onAddToLibrary = {
                                    val profileId = activeProfileId
                                    if (profileId == null) {
                                        scope.launch { snackbar.showSnackbar("Önce bir profil seç.") }
                                    } else {
                                        addingKey = item.key
                                        scope.launch {
                                            catalog.addToLibrary(item, profileId, WatchStatus.WATCHLIST)
                                                .onSuccess {
                                                    snackbar.showSnackbar("Kütüphaneye eklendi.")
                                                }
                                                .onFailure {
                                                    snackbar.showSnackbar(
                                                        it.message ?: "Kütüphaneye eklenemedi."
                                                    )
                                                }
                                            addingKey = null
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
