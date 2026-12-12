package app.cinethos.mobile

import android.os.Bundle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BookmarkBorder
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalDensity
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
private object CinethosColors {
    val Background = Color(0xFF090B10)
    val BackgroundElevated = Color(0xFF111620)
    val Surface = Color(0xFF191F2B)
    val SurfaceRaised = Color(0xFF202735)
    val Accent = Color(0xFFB8A0FF)
    val AccentMuted = Color(0xFF8C7BCE)
    val TextPrimary = Color(0xFFF4F3F8)
    val TextSecondary = Color(0xFF9298A8)
    val Divider = Color(0xFF282E3A)
}

private data class NavItem(val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem("Anasayfa", Icons.Outlined.Home),
    NavItem("Keşfet", Icons.Outlined.Explore),
    NavItem("Ara", Icons.Outlined.Search),
    NavItem("Kütüphane", Icons.Outlined.BookmarkBorder),
    NavItem("Profil", Icons.Outlined.AccountCircle)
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
    var selectedDestination by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = CinethosColors.BackgroundElevated,
                drawerContentColor = CinethosColors.TextPrimary,
                drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    CinethosWordmark(compact = true)
                    Spacer(Modifier.height(30.dp))
                    DrawerProfileCard()
                    Spacer(Modifier.height(24.dp))
                    listOf("Zevkim", "İlişki Keşfi", "Seriler ve Evrenler", "İzleme İstatistikleri", "İşlem Merkezi").forEach { item ->
                        DrawerTextItem(title = item, onClick = { scope.launch { drawerState.close() } })
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(CinethosColors.Divider))
                    Spacer(Modifier.height(12.dp))
                    listOf("Yedekleme", "Ayarlar", "Hakkında").forEach { item ->
                        DrawerTextItem(title = item, onClick = { scope.launch { drawerState.close() } })
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Cinethos · Android",
                        color = CinethosColors.TextSecondary.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CinethosColors.Background)
                .statusBarsPadding()
        ) {
            TopBar(
                onMenuClick = { scope.launch { drawerState.open() } }
            )

            // İlk A1 adımında ana içerik özellikle boş bırakılmıştır.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            BottomBar(
                selectedIndex = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 34.dp)
            )
        }
    }
}

@Composable
private fun CinethosWordmark(compact: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 0.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.cinethos_mark),
            contentDescription = null,
            modifier = Modifier.size(if (compact) 28.dp else 42.dp)
        )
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
private fun TopBar(onMenuClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .padding(horizontal = 14.dp)
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.align(Alignment.CenterStart).size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = "Daha fazla menüsünü aç",
                tint = CinethosColors.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Row(
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.cinethos_mark),
                contentDescription = null,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "Cinethos",
                color = CinethosColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.55).sp
            )
        }
    }
}


@Composable
private fun DrawerProfileCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CinethosColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(CinethosColors.SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                tint = CinethosColors.AccentMuted,
                modifier = Modifier.size(30.dp)
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text("Sinema Arşivin", color = CinethosColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Kişisel sinema alanın", color = CinethosColors.TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun DrawerTextItem(title: String, onClick: () -> Unit) {
    Text(
        text = title,
        color = CinethosColors.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp)
    )
}

@Composable
private fun BottomBar(
    selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val outerShape = CircleShape
    val innerShape = CircleShape
    val density = LocalDensity.current

    val barHeight = 48.dp
    val activeLiftPx = with(density) { (-4).dp.toPx() }

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f),
        label = "activePillPosition"
    )
    val visibilityProgress by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "barVisibility"
    )
    val slideOffsetYPx = with(density) { (1f - visibilityProgress) * 44.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .graphicsLayer {
                translationY = slideOffsetYPx
                alpha = visibilityProgress
            }
            .shadow(elevation = 8.dp, shape = outerShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF1C2332).copy(alpha = 0.68f),
                        Color(0xFF121722).copy(alpha = 0.56f)
                    )
                ),
                shape = outerShape
            )
            .border(1.dp, Color(0xFF3A4358), outerShape)
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val edgeInsetPx = with(density) { 5.dp.toPx() }
        val usableWidthPx = (totalWidthPx - 2f * edgeInsetPx).coerceAtLeast(1f)
        val tabWidthPx = usableWidthPx / navItems.size
        val minPillWidthPx = with(density) { 28.dp.toPx() }
        val pillInsetPx = with(density) { 6.dp.toPx() }

        val pillWidthPx = (tabWidthPx - pillInsetPx).coerceAtLeast(minPillWidthPx)
        val centerOffsetPx = (tabWidthPx - pillWidthPx) / 2f
        val pillOffsetPx = edgeInsetPx + tabWidthPx * animatedIndex + centerOffsetPx

        val edgeInset = with(density) { edgeInsetPx.toDp() }
        val tabWidth = with(density) { tabWidthPx.toDp() }
        val pillWidth = with(density) { pillWidthPx.toDp() }
        val pillOffsetX = with(density) { pillOffsetPx.toDp() }

        Box(
            modifier = Modifier
                .padding(vertical = 4.dp)
                .offset(x = pillOffsetX)
                .width(pillWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 6.dp,
                    shape = innerShape,
                    ambientColor = Color(0xFFB8A0FF),
                    spotColor = Color(0xFFB8A0FF)
                )
                .clip(innerShape)
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFB8A0FF).copy(alpha = 0.36f),
                            0.60f to Color(0xFF8C7BCE).copy(alpha = 0.16f),
                            1.0f to Color.Transparent
                        )
                    )
                )
                .border(1.dp, Color(0xFFD2C2FF).copy(alpha = 0.28f), innerShape)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = edgeInset),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                val currentSelected by rememberUpdatedState(selectedIndex)
                val bounceScale = remember { Animatable(1f) }

                LaunchedEffect(index) {
                    snapshotFlow { currentSelected == index }
                        .distinctUntilChanged()
                        .drop(1)
                        .filter { it }
                        .collect {
                            bounceScale.snapTo(0.92f)
                            bounceScale.animateTo(
                                1.12f,
                                spring(dampingRatio = 0.58f, stiffness = 540f)
                            )
                            bounceScale.animateTo(
                                1f,
                                spring(dampingRatio = 0.72f, stiffness = 420f)
                            )
                        }
                }

                val iconTint by animateColorAsState(
                    if (isSelected) Color(0xFFE6DEFF) else Color(0xFF9298A8),
                    tween(140, easing = FastOutSlowInEasing),
                    label = "navIconTint"
                )
                val selectionScale by animateFloatAsState(
                    if (isSelected) 1.04f else 0.86f,
                    tween(180, easing = FastOutSlowInEasing),
                    label = "navIconScale"
                )
                val iconLiftProgress by animateFloatAsState(
                    if (isSelected) 1f else 0f,
                    spring(dampingRatio = 0.9f, stiffness = 380f),
                    label = "navIconLift"
                )
                val itemAlpha by animateFloatAsState(
                    if (isSelected) 1f else 0.88f,
                    tween(140, easing = FastOutSlowInEasing),
                    label = "navItemAlpha"
                )
                val labelAlpha by animateFloatAsState(
                    if (isSelected) 1f else 0f,
                    spring(dampingRatio = 0.9f, stiffness = 380f),
                    label = "navLabelAlpha"
                )
                val labelScale by animateFloatAsState(
                    if (isSelected) 1f else 0.86f,
                    spring(dampingRatio = 0.9f, stiffness = 380f),
                    label = "navLabelScale"
                )

                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .widthIn(min = 48.dp)
                        .height(barHeight)
                        .alpha(itemAlpha)
                        .semantics {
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
                    val combinedScale = selectionScale * bounceScale.value
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                translationY = activeLiftPx * iconLiftProgress
                                scaleX = combinedScale
                                scaleY = combinedScale
                            }
                    )

                    Text(
                        text = item.label,
                        color = Color(0xFFE6DEFF),
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        letterSpacing = (-0.2).sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .widthIn(max = tabWidth - 8.dp)
                            .graphicsLayer {
                                translationY = activeLiftPx * 0.45f * iconLiftProgress
                                alpha = labelAlpha
                                scaleX = labelScale
                                scaleY = labelScale
                            }
                    )
                }
            }
        }
    }
}
