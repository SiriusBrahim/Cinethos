package app.cinethos.mobile

import app.cinethos.mobile.explore.CinethosExploreRoute
import app.cinethos.mobile.explore.ExploreCuratedShelf
import app.cinethos.mobile.explore.ExploreShelfListScreen
import app.cinethos.mobile.taste.CinethosTasteRoute
import app.cinethos.mobile.CinethosLibraryRoute
import app.cinethos.mobile.CinethosProfileRoute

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
import androidx.activity.compose.BackHandler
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

private data class NavItem(val labelRes: Int, val selectedIcon: ImageVector, val unselectedIcon: ImageVector)

private enum class SidebarDestination(val labelRes: Int, val page: AuxiliaryPage? = null) {
    PROFILE(R.string.nav_profile),
    SERIES(R.string.sidebar_series, AuxiliaryPage.SERIES),
    STATS(R.string.sidebar_stats, AuxiliaryPage.STATS),
    OPERATIONS(R.string.sidebar_operations, AuxiliaryPage.OPERATIONS),
    SETTINGS(R.string.sidebar_settings, AuxiliaryPage.SETTINGS),
    ABOUT(R.string.sidebar_about, AuxiliaryPage.ABOUT)
}

private val navItems = listOf(
    NavItem(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavItem(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavItem(R.string.nav_taste, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem(R.string.nav_library, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    NavItem(R.string.nav_profile, Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
)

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

    BackHandler(
        enabled = selectedMediaTitle != null || selectedSearchDestination != null || selectedExploreShelf != null || selectedHomeCollection != null || selectedAuxPage != null || isSearchOpen || drawerState.isOpen
    ) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            selectedMediaTitle != null -> selectedMediaTitle = null
            selectedSearchDestination != null -> selectedSearchDestination = null
            selectedExploreShelf != null -> selectedExploreShelf = null
            selectedHomeCollection != null -> selectedHomeCollection = null
            selectedAuxPage != null -> {
                pageTransitionDirection = -1
                selectedAuxPage = null
            }
            isSearchOpen -> isSearchOpen = false
        }
    }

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
                            isSearchOpen -> SearchPrototype(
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
                val isPrimaryNavigation = selectedMediaTitle == null && selectedSearchDestination == null && selectedExploreShelf == null && selectedHomeCollection == null && selectedAuxPage == null && !isSearchOpen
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

@Composable
private fun SearchPrototype(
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

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        modifier = modifier.fillMaxWidth().background(LocalCinethosPalette.current.background).imePadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = LocalCinethosPalette.current.accent)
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
                            Box(Modifier.size(48.dp).clickable { query = "" }, contentAlignment = Alignment.Center) {
                                Text("×", color = LocalCinethosPalette.current.textSecondary, fontSize = 22.sp)
                            }
                        }
                    },
                    shape = RoundedCornerShape(15.dp)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    types.forEach { type ->
                        Box(
                            Modifier.clip(RoundedCornerShape(30.dp))
                                .background(if (selectedType == type) LocalCinethosPalette.current.accent.copy(alpha = .16f) else LocalCinethosPalette.current.surface)
                                .border(1.dp, if (selectedType == type) LocalCinethosPalette.current.accent.copy(alpha = .55f) else LocalCinethosPalette.current.divider, RoundedCornerShape(30.dp))
                                .heightIn(min = 48.dp)
                                .clickable { selectedType = type }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(type, color = if (selectedType == type) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (query.isBlank() && selectedType == "Tümü") {
                    Text("ÖNERİLER", color = LocalCinethosPalette.current.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Bilim Kurgu", "Gerilim", "Christopher Nolan").forEach { suggestion ->
                            Box(
                                Modifier.clip(RoundedCornerShape(30.dp))
                                    .background(LocalCinethosPalette.current.surface)
                                    .heightIn(min = 48.dp)
                                    .clickable { query = suggestion }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(suggestion, color = LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (query.isBlank()) "ÖNE ÇIKAN SONUÇLAR" else "ARAMA SONUÇLARI",
                            color = LocalCinethosPalette.current.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold
                        )
                        Text("${results.size} örnek sonuç", color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
                    }
                    Text(
                        if (sortByRating) "En uyumlu ↓" else "Alfabetik ↑",
                        color = LocalCinethosPalette.current.accent, fontSize = 12.sp,
                        modifier = Modifier.heightIn(min = 48.dp).clickable { sortByRating = !sortByRating }.padding(horizontal = 8.dp, vertical = 12.dp)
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
                    Modifier.fillMaxWidth().clickable { onResultClick(item.first, item.third) }.padding(bottom = 8.dp),
                    horizontalAlignment = if (isPersonResult) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    Box(
                        Modifier.then(
                            if (isPersonResult) Modifier.size(88.dp).clip(CircleShape)
                            else Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(11.dp))
                        ).background(Brush.linearGradient(listOf(LocalCinethosPalette.current.accentMuted, LocalCinethosPalette.current.surface, LocalCinethosPalette.current.backgroundElevated))),
                        contentAlignment = if (isPersonResult) Alignment.Center else Alignment.BottomStart
                    ) {
                        Text(
                            if (isPersonResult) item.first.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
                            else "CINETHOS",
                            color = LocalCinethosPalette.current.textPrimary.copy(alpha = .92f),
                            fontSize = if (isPersonResult) 24.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = if (isPersonResult) Modifier else Modifier.padding(8.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.first, color = LocalCinethosPalette.current.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(item.second, color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp, maxLines = 2)
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Sonuç görselleri ve gerçek arama kataloğu sonraki entegrasyon aşamasında bağlanacak.",
                color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }
}

private data class SearchDestination(val title: String, val type: String)

@Composable
private fun SearchResultDetailScreen(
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
    Column(
        modifier = modifier.fillMaxSize().background(LocalCinethosPalette.current.background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(description, color = LocalCinethosPalette.current.textSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Text(if (isPerson) "ÖNE ÇIKAN YAPIMLAR" else "LİSTEDEKİ YAPIMLAR",
            color = LocalCinethosPalette.current.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (media.isEmpty()) {
            CinethosStatusPanel(CinethosStatusKind.EMPTY, "İçerik bulunamadı",
                "Bu örnek hedef için henüz gösterilecek yapım yok.", Modifier.fillMaxWidth())
        } else {
            media.forEachIndexed { index, title ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(LocalCinethosPalette.current.cardSurface).clickable { onMediaClick(title) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((index + 1).toString(), color = LocalCinethosPalette.current.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = LocalCinethosPalette.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Film ayrıntısını aç", color = LocalCinethosPalette.current.textSecondary, fontSize = 11.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Aç", tint = LocalCinethosPalette.current.textSecondary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Text("Bu ekran tasarım aşamasında örnek verilerle çalışır; kişi bilgileri ve liste kataloğu daha sonra bağlanacak.",
            color = LocalCinethosPalette.current.textSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 14.dp, bottom = 20.dp))
    }
}

@Composable
private fun CinethosWordmark(compact: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 0.dp)
    ) {
        CinethosBrandMark(size = if (compact) 28.dp else 42.dp)
        Text(
            text = "Cinethos",
            color = LocalCinethosPalette.current.textPrimary,
            fontSize = if (compact) 21.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp
        )
    }
}

@Composable
private fun PageTopBar(title: String, onBackClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = LocalCinethosPalette.current.textPrimary, modifier = Modifier.size(22.dp))
        }
        Text(title, color = LocalCinethosPalette.current.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.35).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
    }
}
@Composable
private fun TopBar(onMenuClick: () -> Unit, onSearchClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .padding(horizontal = 14.dp)
    ) {
        MinimalDrawerButton(
            onClick = onMenuClick,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CinethosBrandMark(size = 30.dp)
            Text(
                text = "Cinethos",
                color = LocalCinethosPalette.current.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.55).sp
            )
        }
        IconButton(onClick = onSearchClick, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Ara",
                tint = LocalCinethosPalette.current.textPrimary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}


private val sidebarMainItems = listOf(SidebarDestination.SERIES, SidebarDestination.STATS)
private val sidebarBottomItems = listOf(SidebarDestination.OPERATIONS, SidebarDestination.SETTINGS, SidebarDestination.ABOUT)

@Composable
private fun CinethosSidebarContent(selectedItem: SidebarDestination?, profileDisplayName: String, profileHandle: String, onItemClick: (SidebarDestination) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CinethosBrandMark()
            Spacer(Modifier.width(12.dp))
            Text("Cinethos", color = LocalCinethosPalette.current.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        Spacer(Modifier.height(24.dp))
        DrawerProfileCard(
            userName = profileDisplayName,
            archiveSubtitle = stringResource(R.string.sidebar_archive_subtitle),
            levelSummary = profileHandle,
            isSelected = selectedItem == SidebarDestination.PROFILE,
            onClick = { onItemClick(SidebarDestination.PROFILE) }
        )
        Spacer(Modifier.height(24.dp))
        sidebarMainItems.forEach { item ->
            MinimalSidebarRow(stringResource(item.labelRes), selectedItem == item) { onItemClick(item) }
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.weight(1f))
        sidebarBottomItems.forEach { item ->
            MinimalSidebarRow(stringResource(item.labelRes), selectedItem == item) { onItemClick(item) }
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun CinethosBrandMark(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 42.dp
) {
    Image(
        painter = painterResource(id = R.drawable.cinethos_mark),
        contentDescription = "Cinethos",
        modifier = modifier.size(size)
    )
}

@Composable
private fun ProfileSilhouetteAvatar(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 58.dp) {
    val palette = LocalCinethosPalette.current
    Box(modifier.size(size).clip(CircleShape).background(palette.accent.copy(alpha=0.15f)), contentAlignment=Alignment.Center) {
        Box(Modifier.size(size-4.dp).clip(CircleShape).background(palette.surfaceRaised).border(2.dp,palette.accent,CircleShape), contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w=this.size.width; val h=this.size.height; val cx=w*0.5f; val sil=palette.textSecondary
                drawCircle(sil,w*0.16f,Offset(cx,h*0.38f))
                val body=Path().apply {
                    moveTo(w*0.18f,h*0.95f); cubicTo(w*0.18f,h*0.65f,w*0.35f,h*0.58f,cx,h*0.58f)
                    cubicTo(w*0.65f,h*0.58f,w*0.82f,h*0.65f,w*0.82f,h*0.95f); close()
                }
                drawPath(body,sil)
            }
        }
    }
}

@Composable
private fun MinimalDrawerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalCinethosPalette.current
    Box(modifier.size(48.dp).clip(CircleShape).background(palette.cardSurface.copy(alpha=0.55f))
        .clickable(onClick=onClick).semantics { contentDescription="Navigasyon menüsünü aç" }, contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(22.dp)) {
            val w=size.width; val h=size.height; val stroke=1.6.dp.toPx()
            listOf(0.30f,0.70f).forEach { y ->
                drawLine(palette.textPrimary,Offset(w*0.16f,h*y),Offset(w*0.84f,h*y),stroke,StrokeCap.Round)
            }
            val hole=2.6.dp.toPx()
            listOf(0.30f,0.50f,0.70f).forEach { x ->
                drawRoundRect(palette.accent,Offset(w*x-hole/2,h*0.5f-hole/2),Size(hole,hole),CornerRadius(0.8.dp.toPx(),0.8.dp.toPx()))
            }
        }
    }
}

@Composable
private fun DrawerProfileCard(userName: String, archiveSubtitle: String, levelSummary: String, isSelected: Boolean, onClick: () -> Unit) {
    val shape=RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().clip(shape)
        .background(if(isSelected) LocalCinethosPalette.current.accent.copy(alpha=0.1f) else LocalCinethosPalette.current.cardSurface)
        .border(1.dp,if(isSelected) LocalCinethosPalette.current.accent.copy(alpha=0.5f) else LocalCinethosPalette.current.divider,shape)
        .semantics { role=Role.Tab; selected=isSelected }.clickable(onClick=onClick)
        .padding(horizontal=16.dp,vertical=16.dp), verticalAlignment=Alignment.CenterVertically) {
        ProfileSilhouetteAvatar()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(userName,color=LocalCinethosPalette.current.textPrimary,fontSize=17.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(archiveSubtitle,color=LocalCinethosPalette.current.textSecondary,fontSize=13.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(levelSummary,color=LocalCinethosPalette.current.textSecondary,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MinimalSidebarRow(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .background(if(isSelected) LocalCinethosPalette.current.accent.copy(alpha=0.12f) else Color.Transparent)
        .semantics { role=Role.Tab; selected=isSelected }.clickable(onClick=onClick)
        .padding(horizontal=14.dp,vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
        Text(title,color=if(isSelected) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary,
            fontSize=15.sp,fontWeight=if(isSelected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun BottomBar(
    selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit,
    isVisible: Boolean = true,
    onCompactClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeSelectedIndex = selectedIndex.coerceIn(navItems.indices)
    val selectedLabel = stringResource(navItems[safeSelectedIndex].labelRes)
    val outerShape = CircleShape
    val barHeight = 56.dp
    val compactSize = 56.dp
    val edgeInset = 6.dp

    val visibilityProgress by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "bottomBarVisibility"
    )
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f),
        label = "activePillPosition"
    )

    // Layout footprint remains stable while only the visible surface contracts.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        val fullWidth = maxWidth
        val surfaceWidth = if (isVisible) fullWidth else compactSize
        val animatedSurfaceWidth by animateDpAsState(
            targetValue = surfaceWidth,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
            label = "bottomBarSurfaceWidth"
        )

        val usableWidth = (fullWidth - edgeInset * 2).coerceAtLeast(1.dp)
        val tabWidth = usableWidth / navItems.size
        val pillWidth = (tabWidth - 4.dp).coerceAtLeast(36.dp)
        val pillOffsetX = edgeInset +
            tabWidth * animatedIndex +
            (tabWidth - pillWidth) / 2

        Box(
            modifier = Modifier
                .width(animatedSurfaceWidth)
                .height(barHeight)
                .shadow(
                    elevation = 16.dp,
                    shape = outerShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = LocalCinethosPalette.current.accent.copy(alpha = 0.22f)
                )
                .clip(outerShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            LocalCinethosPalette.current.surfaceRaised.copy(alpha = 0.96f),
                            LocalCinethosPalette.current.backgroundElevated.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            LocalCinethosPalette.current.divider.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.25f)
                        )
                    ),
                    shape = outerShape
                )
                .then(
                    if (!isVisible) {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCompactClick
                            )
                            .semantics {
                                contentDescription =
                                    selectedLabel
                                role = Role.Tab
                                selected = true
                            }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Compact mode: a true 56.dp circle with a centered 23.dp selected icon.
            if (visibilityProgress < 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - visibilityProgress },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LocalCinethosPalette.current.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = navItems[safeSelectedIndex].selectedIcon,
                            contentDescription = if (isVisible) null else selectedLabel,
                            tint = LocalCinethosPalette.current.accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // Expanded glass capsule.
            if (visibilityProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = visibilityProgress }
                ) {
                    // All measurements stay in Dp; this avoids redundant pixel conversions.
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffsetX)
                            .padding(vertical = 6.dp)
                            .width(pillWidth)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        LocalCinethosPalette.current.accent.copy(alpha = 0.22f),
                                        LocalCinethosPalette.current.accentMuted.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.20f),
                                        LocalCinethosPalette.current.accent.copy(alpha = 0.08f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = edgeInset),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val itemLabel = stringResource(item.labelRes)
                            val isSelected = safeSelectedIndex == index
                            val currentSelected by rememberUpdatedState(safeSelectedIndex)
                            val bounceScale = remember { Animatable(1f) }

                            LaunchedEffect(index) {
                                snapshotFlow { currentSelected == index }
                                    .distinctUntilChanged()
                                    .drop(1)
                                    .filter { it }
                                    .collect {
                                        bounceScale.snapTo(0.90f)
                                        bounceScale.animateTo(
                                            1.08f,
                                            spring(dampingRatio = 0.58f, stiffness = 520f)
                                        )
                                        bounceScale.animateTo(
                                            1f,
                                            spring(dampingRatio = 0.72f, stiffness = 400f)
                                        )
                                    }
                            }

                            val iconTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    Color(0xFFEDE7FF)
                                } else {
                                    Color(0xFF7D8597)
                                },
                                animationSpec = tween(160, easing = FastOutSlowInEasing),
                                label = "navIconTint"
                            )
                            val selectionScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.06f else 0.96f,
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                label = "navIconScale"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics {
                                        contentDescription = itemLabel
                                        selected = isSelected
                                        role = Role.Tab
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onDestinationSelected(index) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) {
                                            item.selectedIcon
                                        } else {
                                            item.unselectedIcon
                                        },
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                val scale = selectionScale * bounceScale.value
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                    )
                                    if (isSelected) {
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(3.5.dp)
                                                .clip(CircleShape)
                                                .background(LocalCinethosPalette.current.accent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
