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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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

private data class NavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem("Anasayfa", Icons.Filled.Home, Icons.Outlined.Home),
    NavItem("Keşfet", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavItem("Zevkim", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem("Kütüphane", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    NavItem("Profil", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.rgb(9, 11, 16)
        window.navigationBarColor = android.graphics.Color.rgb(9, 11, 16)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = CinethosColors.Accent,
                    secondary = CinethosColors.AccentMuted,
                    background = CinethosColors.Background,
                    surface = CinethosColors.Surface,
                    onPrimary = CinethosColors.Background,
                    onBackground = CinethosColors.TextPrimary,
                    onSurface = CinethosColors.TextPrimary,
                    onSurfaceVariant = CinethosColors.TextSecondary
                )
            ) {
                EmptyHomeScreen()
            }
        }
    }
}

@Composable
private fun EmptyHomeScreen() {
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
        AuxiliaryPage.SERIES -> "Seriler ve evrenler"
        AuxiliaryPage.STATS -> "İzleme istatistikleri"
        AuxiliaryPage.OPERATIONS -> "İşlem merkezi"
        AuxiliaryPage.SETTINGS -> "Ayarlar"
        AuxiliaryPage.ABOUT -> "Hakkında"
        null -> if (selectedDestination == 4 && selectedMediaTitle == null && !isSearchOpen) "Profil" else ""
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
                modifier = Modifier.width(310.dp),
                drawerContainerColor = CinethosColors.BackgroundElevated,
                drawerContentColor = CinethosColors.TextPrimary,
                drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
            ) {
                CinethosSidebarContent(
                    selectedItem = selectedDrawerItem,
                    profileDisplayName = profileDisplayName,
                    profileHandle = profileHandle,
                    onItemClick = { item ->
                        if (item == "Profil") {
                            selectedDestination = 4
                            selectedAuxPage = null
                        } else {
                            val destination = AuxiliaryPage.fromSidebarLabel(item)
                            if (destination != null) {
                                pageTransitionDirection = 1
                                selectedAuxPage = destination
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
                    .background(CinethosColors.Background)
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
                                        onMediaClick = { mediaId -> selectedMediaTitle = when (mediaId) { "lib_1" -> "Dune: Part Two"; "lib_2" -> "Severance"; "lib_3" -> "Arrival"; "lib_4" -> "Dark"; "lib_5" -> "Incendies"; "lib_6" -> "Blade Runner 2049"; else -> mediaId }; isSearchOpen = false },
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
private fun SearchPrototype(onBack: () -> Unit, onResultClick: (String, String) -> Unit, modifier: Modifier = Modifier, isLoading: Boolean = false, errorMessage: String? = null, onRetry: () -> Unit = {}) {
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
            (query.isBlank() || it.first.contains(query, ignoreCase = true) || it.second.contains(query, ignoreCase = true) || genreSuggestions[query.trim()]?.contains(it.first) == true)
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

    val columnCount = if (LocalConfiguration.current.screenWidthDp < 360) 2 else 3
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CinethosColors.Background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = CinethosColors.Accent)
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Film, dizi, oyuncu veya liste ara", color = CinethosColors.TextTertiary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = CinethosColors.Accent) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Box(Modifier.size(48.dp).clickable { query = "" }, contentAlignment = Alignment.Center) { Text("×", color = CinethosColors.TextSecondary, fontSize = 22.sp) }
                }
            },
            shape = RoundedCornerShape(15.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            types.forEach { type ->
                Box(
                    Modifier.clip(RoundedCornerShape(30.dp))
                        .background(if (selectedType == type) CinethosColors.Accent.copy(alpha = .16f) else CinethosColors.Surface)
                        .border(1.dp, if (selectedType == type) CinethosColors.Accent.copy(alpha = .55f) else CinethosColors.CardBorder, RoundedCornerShape(30.dp))
                        .clickable { selectedType = type }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(type, color = if (selectedType == type) CinethosColors.Accent else CinethosColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (query.isBlank() && selectedType == "Tümü") {
            Text("ÖNERİLER", color = CinethosColors.TextTertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bilim Kurgu", "Gerilim", "Christopher Nolan").forEach { suggestion ->
                    Box(Modifier.clip(RoundedCornerShape(30.dp)).background(CinethosColors.Surface).clickable { query = suggestion }.padding(horizontal = 11.dp, vertical = 8.dp)) {
                        Text(suggestion, color = CinethosColors.TextSecondary, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (query.isBlank()) "ÖNE ÇIKAN SONUÇLAR" else "ARAMA SONUÇLARI", color = CinethosColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(results.size.toString() + " örnek sonuç", color = CinethosColors.TextSecondary, fontSize = 11.sp)
            }
            Text(if (sortByRating) "En uyumlu ↓" else "Alfabetik ↑", color = CinethosColors.Accent, fontSize = 11.sp,
                modifier = Modifier.clickable { sortByRating = !sortByRating }.padding(6.dp))
        }
        Spacer(Modifier.height(13.dp))
        when {
            isLoading -> CinethosStatusPanel(CinethosStatusKind.LOADING, "Aranıyor", "Eşleşen film, dizi ve kişiler bulunuyor.", Modifier.fillMaxWidth().padding(vertical = 12.dp))
            errorMessage != null -> CinethosStatusPanel(CinethosStatusKind.ERROR, "Arama tamamlanamadı", errorMessage, Modifier.fillMaxWidth().padding(vertical = 12.dp), "Yeniden Dene", onRetry)
            results.isEmpty() -> CinethosStatusPanel(CinethosStatusKind.EMPTY, "Sonuç bulunamadı", "Farklı bir kelime veya içerik türü deneyebilirsin.", Modifier.fillMaxWidth().padding(vertical = 12.dp))
            else -> {
            results.chunked(columnCount).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowItems.forEach { item ->
                        val isPersonResult = item.third == "Kişiler"
                        Column(
                            Modifier.weight(1f).clickable { onResultClick(item.first, item.third) }.padding(bottom = 12.dp),
                            horizontalAlignment = if (isPersonResult) Alignment.CenterHorizontally else Alignment.Start
                        ) {
                            Box(
                                Modifier.then(if (isPersonResult) Modifier.size(88.dp).clip(CircleShape) else Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(11.dp)))
                                    .background(Brush.linearGradient(listOf(Color(0xFF51436E), Color(0xFF1A2231), Color(0xFF11151E)))),
                                contentAlignment = if (isPersonResult) Alignment.Center else Alignment.BottomStart
                            ) {
                                Text(
                                    if (isPersonResult) item.first.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("") else "CINETHOS",
                                    color = Color.White.copy(alpha = .85f),
                                    fontSize = if (isPersonResult) 24.sp else 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = if (isPersonResult) Modifier else Modifier.padding(8.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.first, color = CinethosColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(item.second, color = CinethosColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                    repeat(columnCount - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text("Sonuç görselleri ve gerçek arama kataloğu sonraki entegrasyon aşamasında bağlanacak.", color = CinethosColors.TextSecondary, fontSize = 10.sp)
            }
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
        modifier = modifier.fillMaxSize().background(CinethosColors.Background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(description, color = CinethosColors.TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Text(if (isPerson) "ÖNE ÇIKAN YAPIMLAR" else "LİSTEDEKİ YAPIMLAR",
            color = CinethosColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (media.isEmpty()) {
            CinethosStatusPanel(CinethosStatusKind.EMPTY, "İçerik bulunamadı",
                "Bu örnek hedef için henüz gösterilecek yapım yok.", Modifier.fillMaxWidth())
        } else {
            media.forEachIndexed { index, title ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(CinethosColors.CardSurface).clickable { onMediaClick(title) }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((index + 1).toString(), color = CinethosColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Film ayrıntısını aç", color = CinethosColors.TextSecondary, fontSize = 11.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Aç", tint = CinethosColors.TextTertiary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Text("Bu ekran tasarım aşamasında örnek verilerle çalışır; kişi bilgileri ve liste kataloğu daha sonra bağlanacak.",
            color = CinethosColors.TextTertiary, fontSize = 10.sp, modifier = Modifier.padding(top = 14.dp, bottom = 20.dp))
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
            color = CinethosColors.TextPrimary,
            fontSize = if (compact) 21.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp
        )
    }
}

@Composable
private fun PageTopBar(title: String, onBackClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = CinethosColors.TextPrimary, modifier = Modifier.size(22.dp))
        }
        Text(title, color = CinethosColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.35).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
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
                color = CinethosColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.55).sp
            )
        }
        IconButton(onClick = onSearchClick, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Ara",
                tint = CinethosColors.TextPrimary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}


private val sidebarMainItems = listOf("Seriler ve evrenler", "İzleme istatistikleri")
private val sidebarBottomItems = listOf("İşlem merkezi", "Ayarlar", "Hakkında")

@Composable
private fun CinethosSidebarContent(selectedItem: String, profileDisplayName: String, profileHandle: String, onItemClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CinethosBrandMark()
            Spacer(Modifier.width(12.dp))
            Text("Cinethos", color = CinethosColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        Spacer(Modifier.height(24.dp))
        DrawerProfileCard(
            userName = profileDisplayName,
            archiveSubtitle = "Sinema Arşivi",
            levelSummary = profileHandle,
            isSelected = selectedItem == "Profil",
            onClick = { onItemClick("Profil") }
        )
        Spacer(Modifier.height(24.dp))
        sidebarMainItems.forEach { item ->
            MinimalSidebarRow(item, selectedItem == item) { onItemClick(item) }
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.weight(1f))
        sidebarBottomItems.forEach { item ->
            MinimalSidebarRow(item, selectedItem == item) { onItemClick(item) }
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
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.52f
        val cy = h * 0.50f

        val outerR = minOf(w, h) * 0.45f
        val innerR = outerR * 0.55f
        val midR = (outerR + innerR) / 2f
        val bandW = outerR - innerR

        val startDeg = 38f
        val sweepDeg = 284f
        val endDeg = startDeg + sweepDeg

        // C film strip
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFD2C4FF),
                    Color(0xFF8C72E5),
                    Color(0xFF4A378C),
                    Color(0xFF8C72E5)
                ),
                start = Offset(cx - outerR, cy - outerR),
                end = Offset(cx + outerR * 0.6f, cy + outerR)
            ),
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = false,
            topLeft = Offset(cx - midR, cy - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = bandW, cap = StrokeCap.Butt)
        )

        // Film frame dividers
        listOf(78f, 130f, 180f, 230f, 282f).forEach { deg ->
            val rad = (deg * PI / 180.0).toFloat()
            drawLine(
                color = Color(0xFF281E4D).copy(alpha = 0.7f),
                start = Offset(cx + cos(rad) * innerR, cy + sin(rad) * innerR),
                end = Offset(cx + cos(rad) * outerR, cy + sin(rad) * outerR),
                strokeWidth = 1.4.dp.toPx()
            )
        }

        // Double-row perforations
        val outerTrackR = innerR + bandW * 0.80f
        val innerTrackR = innerR + bandW * 0.20f
        val holeW = bandW * 0.22f
        val holeH = bandW * 0.10f
        val cornerR = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())

        var angle = startDeg + 9f
        while (angle <= endDeg - 9f) {
            val rad = (angle * PI / 180.0).toFloat()
            val ox = cx + cos(rad) * outerTrackR
            val oy = cy + sin(rad) * outerTrackR
            rotate(degrees = angle + 90f, pivot = Offset(ox, oy)) {
                drawRoundRect(
                    color = Color(0xFF0A0C12),
                    topLeft = Offset(ox - holeW / 2f, oy - holeH / 2f),
                    size = Size(holeW, holeH),
                    cornerRadius = cornerR
                )
            }
            val ix = cx + cos(rad) * innerTrackR
            val iy = cy + sin(rad) * innerTrackR
            rotate(degrees = angle + 90f, pivot = Offset(ix, iy)) {
                drawRoundRect(
                    color = Color(0xFF0A0C12),
                    topLeft = Offset(ix - holeW / 2f, iy - holeH / 2f),
                    size = Size(holeW, holeH),
                    cornerRadius = cornerR
                )
            }
            angle += 14f
        }

        // Lens housing
        val lensOuterR = innerR * 0.92f
        val lensStepR = lensOuterR * 0.84f

        drawCircle(
            color = Color.Black.copy(alpha = 0.5f),
            radius = lensOuterR + 1.2.dp.toPx(),
            center = Offset(cx + 1.dp.toPx(), cy + 1.4.dp.toPx())
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF6B7280),
                    Color(0xFF2B2F3D),
                    Color(0xFF1A1D28)
                ),
                start = Offset(cx - lensOuterR, cy - lensOuterR),
                end = Offset(cx + lensOuterR, cy + lensOuterR)
            ),
            radius = lensOuterR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF9CA3AF).copy(alpha = 0.8f),
            radius = lensOuterR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF1A1D28),
            radius = lensStepR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFFC5B6F2).copy(alpha = 0.4f),
            radius = lensStepR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        // Seven overlapping aperture blades
        val bladeCount = 7
        val bladeOuterR = lensStepR * 0.86f
        val apertureR = lensStepR * 0.34f
        val step = (2.0 * PI / bladeCount).toFloat()
        val twist = step * 0.46f

        val lensRect = Rect(
            cx - bladeOuterR,
            cy - bladeOuterR,
            cx + bladeOuterR,
            cy + bladeOuterR
        )

        fun innerCorner(k: Int): Offset {
            val a = k * step + twist
            return Offset(cx + cos(a) * apertureR, cy + sin(a) * apertureR)
        }

        drawCircle(
            color = Color(0xFF070A12),
            radius = bladeOuterR,
            center = Offset(cx, cy)
        )

        for (i in 0 until bladeCount) {
            val oStart = i * step
            val pOuterStart = Offset(
                cx + cos(oStart) * bladeOuterR,
                cy + sin(oStart) * bladeOuterR
            )
            val c2 = innerCorner(i + 1)
            val c1 = innerCorner(i)

            val bladePath = Path().apply {
                moveTo(pOuterStart.x, pOuterStart.y)
                arcTo(
                    rect = lensRect,
                    startAngleDegrees = (oStart * 180.0 / PI).toFloat(),
                    sweepAngleDegrees = (step * 180.0 / PI).toFloat(),
                    forceMoveTo = false
                )
                lineTo(c2.x, c2.y)
                lineTo(c1.x, c1.y)
                close()
            }

            drawPath(
                path = bladePath,
                brush = Brush.linearGradient(
                    colors = if (i % 2 == 0) {
                        listOf(Color(0xFF6B7280), Color(0xFF252A38))
                    } else {
                        listOf(Color(0xFF252A38), Color(0xFF070A12))
                    },
                    start = pOuterStart,
                    end = c1
                )
            )
            drawPath(
                path = bladePath,
                color = Color(0xFF9CA3AF).copy(alpha = 0.5f),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }

        // Central heptagonal aperture
        val holePath = Path()
        for (i in 0 until bladeCount) {
            val a = i * step + twist
            val px = cx + cos(a) * apertureR
            val py = cy + sin(a) * apertureR
            if (i == 0) holePath.moveTo(px, py) else holePath.lineTo(px, py)
        }
        holePath.close()
        drawPath(path = holePath, color = Color(0xFF070A12))
        drawPath(
            path = holePath,
            color = Color(0xFFC5B6F2).copy(alpha = 0.7f),
            style = Stroke(width = 1.dp.toPx())
        )

        // Glass reflections
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE9E2FF).copy(alpha = 0.30f),
                    Color(0xFF8C72E5).copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx - lensOuterR * 0.30f, cy - lensOuterR * 0.30f),
                radius = lensOuterR * 0.80f
            ),
            radius = lensOuterR * 0.78f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFFE9E2FF).copy(alpha = 0.6f),
            radius = lensOuterR * 0.07f,
            center = Offset(cx - apertureR * 0.5f, cy - apertureR * 0.5f)
        )
    }
}

@Composable
private fun ProfileSilhouetteAvatar(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 58.dp) {
    Box(modifier.size(size).clip(CircleShape).background(CinethosColors.Accent.copy(alpha=0.15f)), contentAlignment=Alignment.Center) {
        Box(Modifier.size(size-4.dp).clip(CircleShape).background(CinethosColors.AvatarBg).border(2.dp,CinethosColors.Accent,CircleShape), contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w=this.size.width; val h=this.size.height; val cx=w*0.5f; val sil=CinethosColors.AvatarSilhouette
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
    Box(modifier.size(48.dp).clip(CircleShape).background(CinethosColors.CardSurface.copy(alpha=0.55f))
        .clickable(onClick=onClick).semantics { contentDescription="Arşiv panelini aç" }, contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(22.dp)) {
            val w=size.width; val h=size.height; val stroke=1.6.dp.toPx()
            listOf(0.30f,0.70f).forEach { y ->
                drawLine(CinethosColors.TextPrimary,Offset(w*0.16f,h*y),Offset(w*0.84f,h*y),stroke,StrokeCap.Round)
            }
            val hole=2.6.dp.toPx()
            listOf(0.30f,0.50f,0.70f).forEach { x ->
                drawRoundRect(CinethosColors.Accent,Offset(w*x-hole/2,h*0.5f-hole/2),Size(hole,hole),CornerRadius(0.8.dp.toPx(),0.8.dp.toPx()))
            }
        }
    }
}

@Composable
private fun DrawerProfileCard(userName: String, archiveSubtitle: String, levelSummary: String, isSelected: Boolean, onClick: () -> Unit) {
    val shape=RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().clip(shape)
        .background(if(isSelected) CinethosColors.Accent.copy(alpha=0.1f) else CinethosColors.CardSurface)
        .border(1.dp,if(isSelected) CinethosColors.Accent.copy(alpha=0.5f) else CinethosColors.CardBorder,shape)
        .semantics { role=Role.Tab; selected=isSelected }.clickable(onClick=onClick)
        .padding(horizontal=16.dp,vertical=16.dp), verticalAlignment=Alignment.CenterVertically) {
        ProfileSilhouetteAvatar()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(userName,color=CinethosColors.TextPrimary,fontSize=17.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(archiveSubtitle,color=CinethosColors.TextSecondary,fontSize=13.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(levelSummary,color=CinethosColors.TextTertiary,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MinimalSidebarRow(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .background(if(isSelected) CinethosColors.Accent.copy(alpha=0.12f) else Color.Transparent)
        .semantics { role=Role.Tab; selected=isSelected }.clickable(onClick=onClick)
        .padding(horizontal=14.dp,vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
        Text(title,color=if(isSelected) CinethosColors.Accent else CinethosColors.TextSecondary,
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
                    spotColor = CinethosColors.Accent.copy(alpha = 0.22f)
                )
                .clip(outerShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF1A202E).copy(alpha = 0.90f),
                            Color(0xFF10141D).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            CinethosColors.CardBorder.copy(alpha = 0.35f),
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
                                    "Alt gezinmeyi genişlet, seçili sekme: ${navItems[safeSelectedIndex].label}"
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
                            .background(CinethosColors.Accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = navItems[safeSelectedIndex].selectedIcon,
                            contentDescription = if (isVisible) null else navItems[safeSelectedIndex].label,
                            tint = CinethosColors.Accent,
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
                                        CinethosColors.Accent.copy(alpha = 0.22f),
                                        CinethosColors.AccentMuted.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.20f),
                                        CinethosColors.Accent.copy(alpha = 0.08f)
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
                                        contentDescription = item.label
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
                                                .background(CinethosColors.Accent)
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
