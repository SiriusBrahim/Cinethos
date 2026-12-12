package app.cinethos.mobile

import android.os.Bundle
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

private data class HomeDestination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    HomeDestination("Ana Sayfa", Icons.Filled.Home),
    HomeDestination("Keşfet", Icons.Filled.Explore),
    HomeDestination("Ara", Icons.Filled.Search),
    HomeDestination("Kütüphane", Icons.Filled.BookmarkBorder),
    HomeDestination("Profil", Icons.Filled.AccountCircle)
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
    modifier: Modifier = Modifier
) {
    val animatedPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "navigationCapsulePosition"
    )

    BoxWithConstraints(modifier = modifier.height(94.dp)) {
        val density = LocalDensity.current
        val barWidthPx = with(density) { maxWidth.toPx() }
        val centerX = barWidthPx * ((animatedPosition + 0.5f) / destinations.size)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val top = 12.dp.toPx()
            val bottom = height - 12.dp.toPx()
            val corner = (bottom - top) / 2f
            val centerY = height / 2f

            // Aktif sekme çevresinde kapsülün kendi dış çizgisine birleşen dairesel çıkıntı
            val bulgeRadius = 46.dp.toPx()
            val dy = (centerY - top).coerceAtLeast(0f)
            val halfChord = kotlin.math
                .sqrt((bulgeRadius * bulgeRadius - dy * dy).coerceAtLeast(0f))
                .coerceAtMost(corner * 1.15f)

            val cx = centerX.coerceIn(corner + halfChord, width - corner - halfChord)
            val leftJoin = cx - halfChord
            val rightJoin = cx + halfChord
            val control = halfChord * 0.58f
            val bulgePeakTop = (centerY - bulgeRadius).coerceAtLeast(1.dp.toPx())
            val bulgePeakBottom = (centerY + bulgeRadius).coerceAtMost(height - 1.dp.toPx())

            val unifiedCapsulePath = Path().apply {
                moveTo(corner, top)
                lineTo(leftJoin, top)

                // Üst birleşik kavisli çıkıntı
                cubicTo(
                    leftJoin + control * 0.3f, top,
                    cx - control, bulgePeakTop,
                    cx, bulgePeakTop
                )
                cubicTo(
                    cx + control, bulgePeakTop,
                    rightJoin - control * 0.3f, top,
                    rightJoin, top
                )

                lineTo(width - corner, top)
                cubicTo(
                    width - corner * 0.45f, top,
                    width, top + corner * 0.45f,
                    width, centerY
                )
                cubicTo(
                    width, bottom - corner * 0.45f,
                    width - corner * 0.45f, bottom,
                    width - corner, bottom
                )

                lineTo(rightJoin, bottom)

                // Alt birleşik kavisli çıkıntı
                cubicTo(
                    rightJoin - control * 0.3f, bottom,
                    cx + control, bulgePeakBottom,
                    cx, bulgePeakBottom
                )
                cubicTo(
                    cx - control, bulgePeakBottom,
                    leftJoin + control * 0.3f, bottom,
                    leftJoin, bottom
                )

                lineTo(corner, bottom)
                cubicTo(
                    corner * 0.45f, bottom,
                    0f, bottom - corner * 0.45f,
                    0f, centerY
                )
                cubicTo(
                    0f, top + corner * 0.45f,
                    corner * 0.45f, top,
                    corner, top
                )
                close()
            }

            drawPath(
                path = unifiedCapsulePath,
                color = CinethosColors.BackgroundElevated.copy(alpha = 0.94f)
            )
            drawPath(
                path = unifiedCapsulePath,
                color = CinethosColors.Divider,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = selectedIndex == index
                val iconSize by animateDpAsState(
                    targetValue = if (selected) 68.dp else 48.dp,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 400f),
                    label = "navigationIconSize"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onDestinationSelected(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                        tint = if (selected) CinethosColors.Accent else CinethosColors.TextSecondary,
                        modifier = Modifier.size(iconSize)
                    )
                    if (selected) {
                        Text(
                            text = destination.label,
                            color = CinethosColors.Accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
