package app.cinethos.mobile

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
import app.cinethos.mobile.core.navigation.MainNavigationBackHandler
import app.cinethos.mobile.core.navigation.isPrimaryNavigationDestination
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
import kotlinx.coroutines.launch

// Cinethos Design System v0.1 — semantic color tokens.
internal object CinethosColors {
    val Background = Color(0xFF0A0C12)
    val BackgroundElevated = Color(0xFF121722)
    val CardSurface = Color(0xFF141824)
    val CardBorder = Color(0xFF232B3E)
    val Surface = Color(0xFF1C2332)
    val SurfaceRaised = Color(0xFF1C2332)
    val Accent = Color(0xFFB8A0FF)
    val AccentMuted = Color(0xFF9D7BFF)
    val TextPrimary = Color(0xFFF4F3F8)
    val TextSecondary = Color(0xFF9298A8)
    val TextTertiary = Color(0xFF9298A8)
    val Divider = Color(0xFF232B3E)
    val AvatarBg = Color(0xFFE2E4E9)
    val AvatarSilhouette = Color(0xFF272C35)
    val IrisBladeLight = Color(0xFF374151)
    val IrisBladeDark = Color(0xFF1F2937)
    val IrisCore = Color(0xFF0F172A)
    val IrisRing = Color(0xFF9CA3AF)
    val CStripTop = Color(0xFFE0D4FF)
    val CStripMid = Color(0xFF9D7BFF)
    val CStripBot = Color(0xFF5E35B1)
    val CInnerLine = Color(0xFF4C1D95)
}

class MainActivity : ComponentActivity() {
    private fun hideNavigationBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavigationBar()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.rgb(9, 11, 16)
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
        hideNavigationBar()

        setContent {
            val themeSettings by CinethosThemePreferences.observe(this@MainActivity)
                .collectAsState(initial = CinethosThemeSettings())
            val palette = resolveCinethosPalette(
                settings = themeSettings,
                systemIsDark = isSystemInDarkTheme()
            )
            SideEffect {
                window.statusBarColor = palette.background.toArgb()
                window.navigationBarColor = palette.background.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !palette.isDark
                insetsController.isAppearanceLightNavigationBars = !palette.isDark
            }
            CinethosTheme(palette) {
                EmptyHomeScreen(
                    themeSettings = themeSettings,
                    onAppearanceModeChange = { mode ->
                        lifecycleScope.launch {
                            CinethosThemePreferences.setAppearanceMode(this@MainActivity, mode)
                        }
                    },
                    onAccentPaletteChange = { accent ->
                        lifecycleScope.launch {
                            CinethosThemePreferences.setAccentPalette(this@MainActivity, accent)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyHomeScreen(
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
    var selectedDestination by rememberSaveable { mutableIntStateOf(0) }
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }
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
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    var selectedMediaTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedHomeCollection by remember { mutableStateOf<HomeCollectionPage?>(null) }
    var selectedExploreShelf by remember { mutableStateOf<ExploreCuratedShelf?>(null) }
    var selectedSearchDestination by remember { mutableStateOf<SearchDestination?>(null) }
    var selectedAuxPage by rememberSaveable { mutableStateOf<AuxiliaryPage?>(null) }
    var profileDisplayName by rememberSaveable { mutableStateOf("Sinema Tutkunu") }
    var profileHandle by rememberSaveable { mutableStateOf("@cinema.tutkunu") }
    var profileBio by rememberSaveable { mutableStateOf("Atmosferi güçlü hikâyeler, zihin açan bilim kurgu ve unutulmaz karakterler.") }
    // +1: yeni sidebar sayfası sağdan girer; -1: geri dönüş soldan gelir.
    var pageTransitionDirection by remember { mutableIntStateOf(1) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val selectedDrawerItem = when (selectedAuxPage) {
        AuxiliaryPage.SERIES -> SidebarDestination.SERIES
        AuxiliaryPage.STATS -> SidebarDestination.STATS
        AuxiliaryPage.OPERATIONS -> SidebarDestination.OPERATIONS
        AuxiliaryPage.SETTINGS -> SidebarDestination.SETTINGS
        AuxiliaryPage.ABOUT -> SidebarDestination.ABOUT
        null -> if (selectedDestination == 4 && selectedMediaTitle == null && !isSearchOpen) SidebarDestination.PROFILE else null
    }

    MainNavigationBackHandler(
        isDrawerOpen = drawerState.isOpen,
        onCloseDrawer = { scope.launch { drawerState.close() } },
        hasSelectedMedia = selectedMediaTitle != null,
        onCloseMedia = { selectedMediaTitle = null },
        hasSelectedSearchDestination = selectedSearchDestination != null,
        onCloseSearchDestination = { selectedSearchDestination = null },
        hasSelectedExploreShelf = selectedExploreShelf != null,
        onCloseExploreShelf = { selectedExploreShelf = null },
        hasSelectedHomeCollection = selectedHomeCollection != null,
        onCloseHomeCollection = { selectedHomeCollection = null },
        hasSelectedAuxiliaryPage = selectedAuxPage != null,
        onCloseAuxiliaryPage = {
            pageTransitionDirection = -1
            selectedAuxPage = null
        },
        isSearchOpen = isSearchOpen,
        onCloseSearch = { isSearchOpen = false }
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
                            SidebarDestination.PROFILE -> {
                                selectedDestination = 4
                                selectedAuxPage = null
                            }
                            else -> destination.page?.let { page ->
                                pageTransitionDirection = 1
                                selectedAuxPage = page
                            }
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
                    targetState = selectedAuxPage,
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
                ) { animatedAuxPage ->
                    Column(Modifier.fillMaxSize()) {
                        when {
                            selectedMediaTitle != null -> {
                                val mediaTitle = selectedMediaTitle!!
                                CinethosDetailScreen(
                                    viewModel = remember(mediaTitle) { CinethosDetailViewModel(initialDetail = sampleDetailForTitle(mediaTitle), sharedBridge = CinethosSharedMediaStateBridge) },
                                    onBackClick = { selectedMediaTitle = null },
                                    onRelatedClick = { title -> selectedMediaTitle = title },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            selectedSearchDestination != null -> {
                                val destination = selectedSearchDestination!!
                                PageTopBar(title = destination.title, onBackClick = { selectedSearchDestination = null })
                                SearchResultDetailScreen(
                                    destination = destination,
                                    onMediaClick = { title -> selectedMediaTitle = title },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            isSearchOpen -> SearchScreen(
                                onBack = { isSearchOpen = false },
                                onResultClick = { title, type ->
                                    if (type == "Filmler" || type == "Diziler") {
                                        isSearchOpen = false
                                        selectedMediaTitle = title
                                    } else {
                                        selectedSearchDestination = SearchDestination(title, type)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            animatedAuxPage != null -> {
                                CinethosAuxiliaryRoute(
                                    page = animatedAuxPage,
                                    onBack = {
                                        pageTransitionDirection = -1
                                        selectedAuxPage = null
                                    },
                                    onMediaClick = { title -> selectedMediaTitle = title },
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
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            selectedExploreShelf != null -> {
                                PageTopBar(title = selectedExploreShelf!!.title, onBackClick = { selectedExploreShelf = null })
                                ExploreShelfListScreen(
                                    shelf = selectedExploreShelf!!,
                                    onMediaClick = { id -> selectedMediaTitle = id },
                                    onMore = { selectedExploreShelf = null; selectedDestination = 2 },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            selectedHomeCollection != null -> {
                                PageTopBar(title = selectedHomeCollection!!.title, onBackClick = { selectedHomeCollection = null })
                                CinethosHomeCollectionScreen(page = selectedHomeCollection!!, onBack = { selectedHomeCollection = null }, onMediaClick = { title -> selectedMediaTitle = title }, modifier = Modifier.weight(1f))
                            }
                            else -> {
                                TopBar(onMenuClick = { scope.launch { drawerState.open() } }, onSearchClick = { isSearchOpen = true })
                                when (selectedDestination) {
                                    1 -> CinethosExploreRoute(onMediaClick = { mediaId -> selectedMediaTitle = mediaId; isSearchOpen = false }, onMoreClick = { shelf -> selectedExploreShelf = shelf }, onNavigateToTaste = { selectedDestination = 2 }, modifier = Modifier.weight(1f))
                                    2 -> CinethosTasteRoute(onMediaClick = { mediaId -> selectedMediaTitle = mediaId; isSearchOpen = false }, onOpenProfile = { scope.launch { drawerState.open() } }, modifier = Modifier.weight(1f))
                                    3 -> CinethosLibraryRoute(
                                        onMediaClick = { mediaTitle -> selectedMediaTitle = mediaTitle; isSearchOpen = false },
                                        onOpenTasteExplore = { selectedDestination = 2 }, modifier = Modifier.weight(1f)
                                    )
                                    4 -> CinethosProfileRoute(
                                        onMediaClick = { title -> selectedMediaTitle = title },
                                        profileDisplayName = profileDisplayName,
                                        profileUsername = profileHandle,
                                        profileBio = profileBio,
                                        onOpenSettings = {
                                            pageTransitionDirection = 1
                                            selectedAuxPage = AuxiliaryPage.SETTINGS
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    else -> CinethosHomeScreen(
                                        onSearchClick = { isSearchOpen = true },
                                        onSeeAllRecommendedClick = { selectedHomeCollection = HomeCollectionPage.PERSONALIZED },
                                        onSeeAllContinueWatchingClick = { selectedHomeCollection = HomeCollectionPage.CONTINUE },
                                        onSeeAllUniversesClick = { selectedHomeCollection = HomeCollectionPage.UNIVERSES },
                                        onSeeAllRecentlyAddedClick = { selectedHomeCollection = HomeCollectionPage.RECENT },
                                        onLuckyResultClick = { title -> selectedMediaTitle = title; isSearchOpen = false },
                                        onMediaClick = { title -> selectedMediaTitle = title; isSearchOpen = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
                val isPrimaryNavigation = isPrimaryNavigationDestination(
                    hasSelectedMedia = selectedMediaTitle != null,
                    hasSelectedSearchDestination = selectedSearchDestination != null,
                    hasSelectedExploreShelf = selectedExploreShelf != null,
                    hasSelectedHomeCollection = selectedHomeCollection != null,
                    hasSelectedAuxiliaryPage = selectedAuxPage != null,
                    isSearchOpen = isSearchOpen
                )
                AnimatedVisibility(visible = isPrimaryNavigation) {
                    BottomBar(
                    selectedIndex = selectedDestination,
                    onDestinationSelected = {
                        selectedDestination = it; selectedMediaTitle = null; selectedSearchDestination = null; selectedAuxPage = null; selectedHomeCollection = null; selectedExploreShelf = null; isSearchOpen = false; isBottomBarVisible = true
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
