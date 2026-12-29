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


