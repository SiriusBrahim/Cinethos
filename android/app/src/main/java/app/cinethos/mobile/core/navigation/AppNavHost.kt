package app.cinethos.mobile.core.navigation

import app.cinethos.mobile.*
import app.cinethos.mobile.explore.CinethosExploreRoute
import app.cinethos.mobile.explore.ExploreCuratedShelf
import app.cinethos.mobile.explore.ExploreShelfListScreen
import app.cinethos.mobile.taste.CinethosTasteRoute
import app.cinethos.mobile.CinethosLibraryRoute
import app.cinethos.mobile.CinethosProfileRoute
import app.cinethos.mobile.core.designsystem.components.BottomBar
import app.cinethos.mobile.core.designsystem.components.PageTopBar
import app.cinethos.mobile.core.designsystem.components.TopBar
import app.cinethos.mobile.core.designsystem.components.CinethosSidebarContent
import app.cinethos.mobile.core.designsystem.components.SidebarDestination

import android.os.Bundle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.cinethos.mobile.feature.search.SearchDestination
import app.cinethos.mobile.feature.search.SearchResultDetailScreen
import app.cinethos.mobile.feature.search.SearchScreen
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.launch


@Composable
internal fun AppNavHost(
    themeSettings: CinethosThemeSettings,
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit,
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val drawerWidth = when {
        screenWidthDp >= 840 -> 420.dp
        screenWidthDp >= 600 -> 360.dp
        else -> 310.dp
    }
    val selectedDestinationState = rememberSaveable { mutableStateOf(PrimaryDestination.HOME) }
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(currentBackStackEntry?.destination?.route) {
        currentBackStackEntry?.destination?.route?.let { route ->
            if (PrimaryDestination.values().any { it.route == route }) {
                selectedDestinationState.value = PrimaryDestination.fromRoute(route)
            }
        }
    }
    var selectedDestination by selectedDestinationState
    val isBottomBarVisibleState = rememberSaveable { mutableStateOf(true) }
    var isBottomBarVisible by isBottomBarVisibleState
    val bottomBarScrollThreshold = with(LocalDensity.current) { 6.dp.toPx() }
    val bottomBarScrollConnection = remember(bottomBarScrollThreshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val verticalDelta = consumed.y
                when {
                    verticalDelta < -bottomBarScrollThreshold -> isBottomBarVisible = false
                    verticalDelta > bottomBarScrollThreshold -> isBottomBarVisible = true
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val isSearchOpenState = remember { mutableStateOf(false) }
    val isSearchOpen = currentBackStackEntry?.destination?.route == SearchNavigationRoutes.SEARCH
    val isSearchResultOpen = currentBackStackEntry?.destination?.route == SearchNavigationRoutes.SEARCH_RESULT_PATTERN
    val isMediaDetailOpen = currentBackStackEntry?.destination?.route == MediaNavigationRoutes.DETAIL_PATTERN
    val isHomeCollectionOpen = currentBackStackEntry?.destination?.route == HomeCollectionNavigationRoutes.COLLECTION_PATTERN
    val isExploreShelfOpen = currentBackStackEntry?.destination?.route == ExploreShelfNavigationRoutes.SHELF_PATTERN
    val isAuxiliaryPageOpen = currentBackStackEntry?.destination?.route == AuxiliaryNavigationRoutes.PAGE_PATTERN
    val isUniverseDetailOpen = currentBackStackEntry?.destination?.route == AuxiliaryNavigationRoutes.UNIVERSE_DETAIL_PATTERN
    val currentAuxiliaryPage = AuxiliaryNavigationRoutes.fromRouteValue(currentBackStackEntry?.arguments?.getString(AuxiliaryNavigationRoutes.PAGE_ARGUMENT))
        ?: if (isUniverseDetailOpen) AuxiliaryNavigationRoutes.fromRouteValue(navController.previousBackStackEntry?.arguments?.getString(AuxiliaryNavigationRoutes.PAGE_ARGUMENT)) else null
    val openMedia: (String) -> Unit = { title ->
        navController.navigate(MediaNavigationRoutes.detail(title))
    }
    val selectedExploreShelfState = remember { mutableStateOf<ExploreCuratedShelf?>(null) }
    var selectedExploreShelf by selectedExploreShelfState
    val openExploreShelf: (ExploreCuratedShelf) -> Unit = { shelf ->
        selectedExploreShelf = shelf
        navController.navigate(ExploreShelfNavigationRoutes.shelf(shelf.id))
    }
    val selectedSearchDestinationState = remember { mutableStateOf<SearchDestination?>(null) }
    var profileDisplayName by rememberSaveable { mutableStateOf("Sinema Tutkunu") }
    var profileHandle by rememberSaveable { mutableStateOf("@cinema.tutkunu") }
    var profileBio by rememberSaveable { mutableStateOf("Atmosferi güçlü hikâyeler, zihin açan bilim kurgu ve unutulmaz karakterler.") }
    // +1: yeni sidebar sayfası sağdan girer; -1: geri dönüş soldan gelir.
    val pageTransitionDirectionState = remember { mutableStateOf(1) }
    var pageTransitionDirection by pageTransitionDirectionState
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navigationActions = remember { NavigationActions(selectedDestinationState, isSearchOpenState, selectedSearchDestinationState, isBottomBarVisibleState) }
    val navigateToPrimary: (PrimaryDestination) -> Unit = { destination ->
        selectedExploreShelf = null
        navigationActions.selectPrimaryDestination(destination)
        navController.navigate(destination.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val selectedDrawerItem = when (currentAuxiliaryPage) {
        AuxiliaryPage.SERIES -> SidebarDestination.SERIES
        AuxiliaryPage.STATS -> SidebarDestination.STATS
        AuxiliaryPage.OPERATIONS -> SidebarDestination.OPERATIONS
        AuxiliaryPage.SETTINGS -> SidebarDestination.SETTINGS
        AuxiliaryPage.ABOUT -> SidebarDestination.ABOUT
        null -> if (selectedDestination == PrimaryDestination.PROFILE && !isSearchOpen && !isMediaDetailOpen && !isAuxiliaryPageOpen && !isUniverseDetailOpen) SidebarDestination.PROFILE else null
    }

    MainNavigationBackHandler(
        isDrawerOpen = drawerState.isOpen,
        onCloseDrawer = { scope.launch { drawerState.close() } },
        hasSelectedMedia = isMediaDetailOpen,
        onCloseMedia = { navController.popBackStack() },
        hasSelectedSearchDestination = isSearchResultOpen,
        onCloseSearchDestination = { navController.popBackStack() },
        hasSelectedExploreShelf = isExploreShelfOpen,
        onCloseExploreShelf = { navController.popBackStack() },
        hasSelectedHomeCollection = isHomeCollectionOpen,
        onCloseHomeCollection = { navController.popBackStack() },
        hasSelectedUniverseDetail = isUniverseDetailOpen,
        onCloseUniverseDetail = { pageTransitionDirection = -1; navController.popBackStack() },
        hasSelectedAuxiliaryPage = isAuxiliaryPageOpen,
        onCloseAuxiliaryPage = { pageTransitionDirection = -1; navController.popBackStack() },
        isSearchOpen = isSearchOpen,
        onCloseSearch = { navController.popBackStack() }
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = LocalCinethosPalette.current.backgroundElevated,
                drawerContentColor = LocalCinethosPalette.current.textPrimary,
                drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
            ) {
                CinethosSidebarContent(
                    selectedItem = selectedDrawerItem,
                    profileDisplayName = profileDisplayName,
                    profileHandle = profileHandle,
                    onItemClick = { destination ->
                        when (destination) {
                            SidebarDestination.PROFILE -> navigateToPrimary(PrimaryDestination.PROFILE)
                            else -> destination.page?.let { page -> pageTransitionDirection = 1; navController.navigate(AuxiliaryNavigationRoutes.page(page)) }
                        }
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.fillMaxHeight()
                )
            }
        },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalCinethosPalette.current.background)
                    .statusBarsPadding()
                    .nestedScroll(bottomBarScrollConnection)
            ) {
                AnimatedContent(
                    targetState = isAuxiliaryPageOpen || isUniverseDetailOpen,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        if (pageTransitionDirection >= 0) {
                            (slideInHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> fullWidth }
                            ) + fadeIn(animationSpec = tween(220))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> -fullWidth }
                                ) + fadeOut(animationSpec = tween(180)))
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> -fullWidth }
                            ) + fadeIn(animationSpec = tween(220))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> fullWidth }
                                ) + fadeOut(animationSpec = tween(180)))
                        }
                    },
                    label = "sidebarPageNavigation"
                ) { _ ->
                    Column(Modifier.fillMaxSize()) {
                        val activeRoute = AppRoute.Primary(selectedDestination)

                        when (val route = activeRoute) {
                            is AppRoute.SearchResult -> {
                                PageTopBar(title = route.destination.title, onBackClick = { navController.popBackStack() })
                                SearchResultDetailScreen(
                                    destination = route.destination,
                                    onMediaClick = openMedia,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            AppRoute.Search -> SearchScreen(
                                onBack = { navController.popBackStack() },
                                onResultClick = { title, type ->
                                    if (type == "Filmler" || type == "Diziler") {
                                        navController.popBackStack()
                                        openMedia(title)
                                    } else {
                                        navController.navigate(SearchNavigationRoutes.searchResult(title, type))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            is AppRoute.MediaDetail -> {
                                CinethosDetailScreen(
                                    viewModel = remember(route.title) {
                                        CinethosDetailViewModel(
                                            initialDetail = sampleDetailForTitle(route.title),
                                            sharedBridge = CinethosSharedMediaStateBridge
                                        )
                                    },
                                    onBackClick = { navController.popBackStack() },
                                    onRelatedClick = openMedia,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            is AppRoute.HomeCollection -> {
                                PageTopBar(title = route.page.title, onBackClick = { navController.popBackStack() })
                                CinethosHomeCollectionScreen(
                                    page = route.page,
                                    onBack = { navController.popBackStack() },
                                    onMediaClick = openMedia,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            is AppRoute.Primary -> {
                                PrimaryNavigationHost(
                                    navController = navController,
                                    modifier = Modifier.weight(1f),
                                    exploreShelfContent = { shelfId ->
                                        val shelf = selectedExploreShelf?.takeIf { it.id == shelfId }
                                        if (shelf != null) {
                                            Column(Modifier.fillMaxSize()) {
                                                PageTopBar(title = shelf.title, onBackClick = { navController.popBackStack() })
                                                ExploreShelfListScreen(
                                                    shelf = shelf,
                                                    onMediaClick = openMedia,
                                                    onMore = { navigateToPrimary(PrimaryDestination.TASTE) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    },
                                    auxiliaryContent = { page ->
                                        CinethosAuxiliaryRoute(
                                            page = page,
                                            onBack = { pageTransitionDirection = -1; navController.popBackStack() },
                                            onOpenUniverse = { title ->
                                                navController.navigate(AuxiliaryNavigationRoutes.universe(title))
                                            },
                                            onMediaClick = openMedia,
                                            profileDisplayName = profileDisplayName,
                                            profileHandle = profileHandle,
                                            profileBio = profileBio,
                                            onProfilePreviewUpdated = { name, handle, bio ->
                                                profileDisplayName = name
                                                profileHandle = handle
                                                profileBio = bio
                                            },
                                            themeSettings = themeSettings,
                                            onAppearanceModeChange = onAppearanceModeChange,
                                            onAccentPaletteChange = onAccentPaletteChange,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    },
                                    universeDetailContent = { title ->
                                        CinethosUniverseDetailRoute(
                                            universeTitle = title,
                                            onBack = { navController.popBackStack() },
                                            onMediaClick = openMedia,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    },
                                    homeCollectionContent = { page ->
                                        CinethosHomeCollectionScreen(
                                            page = page,
                                            onBack = { navController.popBackStack() },
                                            onMediaClick = openMedia,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    },
                                    mediaContent = { title ->
                                        CinethosDetailScreen(
                                            viewModel = remember(title) {
                                                CinethosDetailViewModel(
                                                    initialDetail = sampleDetailForTitle(title),
                                                    sharedBridge = CinethosSharedMediaStateBridge
                                                )
                                            },
                                            onBackClick = { navController.popBackStack() },
                                            onRelatedClick = openMedia,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    },
                                    searchContent = {
                                    SearchScreen(
                                        onBack = { navController.popBackStack() },
                                        onResultClick = { title, type ->
                                            if (type == "Filmler" || type == "Diziler") {
                                                navController.popBackStack()
                                                openMedia(title)
                                            } else {
                                                navController.navigate(SearchNavigationRoutes.searchResult(title, type))
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                },
                                searchResultContent = { destination ->
                                    Column(Modifier.fillMaxSize()) {
                                        PageTopBar(title = destination.title, onBackClick = { navController.popBackStack() })
                                        SearchResultDetailScreen(
                                            destination = destination,
                                            onMediaClick = openMedia,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                },
                                    content = { primaryDestination ->
                                    Column(Modifier.fillMaxSize()) {
                                        TopBar(
                                            onMenuClick = { scope.launch { drawerState.open() } },
                                            onSearchClick = { navController.navigate(SearchNavigationRoutes.SEARCH) { launchSingleTop = true } }
                                        )
                                        when (primaryDestination) {
                                            PrimaryDestination.EXPLORE -> CinethosExploreRoute(
                                                onMediaClick = openMedia,
                                                onMoreClick = openExploreShelf,
                                                onNavigateToTaste = { navigateToPrimary(PrimaryDestination.TASTE) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            PrimaryDestination.TASTE -> CinethosTasteRoute(
                                                onMediaClick = openMedia,
                                                onOpenProfile = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.weight(1f)
                                            )
                                            PrimaryDestination.LIBRARY -> CinethosLibraryRoute(
                                                onMediaClick = openMedia,
                                                onOpenTasteExplore = { navigateToPrimary(PrimaryDestination.TASTE) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            PrimaryDestination.PROFILE -> CinethosProfileRoute(
                                                onMediaClick = openMedia,
                                                profileDisplayName = profileDisplayName,
                                                profileUsername = profileHandle,
                                                profileBio = profileBio,
                                                onOpenSettings = {
                                                    run { pageTransitionDirection = 1; navController.navigate(AuxiliaryNavigationRoutes.page(AuxiliaryPage.SETTINGS)) }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            PrimaryDestination.HOME -> CinethosHomeScreen(
                                                onSearchClick = { navController.navigate(SearchNavigationRoutes.SEARCH) { launchSingleTop = true } },
                                                onSeeAllRecommendedClick = { navController.navigate(HomeCollectionNavigationRoutes.collection(HomeCollectionPage.PERSONALIZED)) },
                                                onSeeAllContinueWatchingClick = { navController.navigate(HomeCollectionNavigationRoutes.collection(HomeCollectionPage.CONTINUE)) },
                                                onSeeAllUniversesClick = { navController.navigate(HomeCollectionNavigationRoutes.collection(HomeCollectionPage.UNIVERSES)) },
                                                onSeeAllRecentlyAddedClick = { navController.navigate(HomeCollectionNavigationRoutes.collection(HomeCollectionPage.RECENT)) },
                                                onLuckyResultClick = openMedia,
                                                onMediaClick = openMedia,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    }
                                )
                            }
                        }
                    }
                }
                val isPrimaryNavigation = isPrimaryNavigationDestination(
                    hasSelectedMedia = isMediaDetailOpen,
                    hasSelectedSearchDestination = isSearchResultOpen,
                    hasSelectedExploreShelf = isExploreShelfOpen,
                    hasSelectedHomeCollection = isHomeCollectionOpen,
                    hasSelectedAuxiliaryPage = isAuxiliaryPageOpen || isUniverseDetailOpen,
                    isSearchOpen = isSearchOpen
                )
                AnimatedVisibility(visible = isPrimaryNavigation) {
                    BottomBar(
                    selectedIndex = selectedDestination.index,
                    onDestinationSelected = {
                        navigateToPrimary(PrimaryDestination.fromIndex(it))
                    },
                    isVisible = isBottomBarVisible, onCompactClick = { isBottomBarVisible = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)
                    )
                }
            }
        }
    )
}
