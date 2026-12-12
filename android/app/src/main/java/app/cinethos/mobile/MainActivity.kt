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
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp)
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
    val animatedPosition by androidx.compose.animation.core.animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "navigationBumpPosition"
    )

    Surface(
        modifier = modifier.height(76.dp),
        color = Color.Transparent,
        shape = RoundedCornerShape(40.dp),
        shadowElevation = 0.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val bumpCenter = with(density) {
                (maxWidth - 18.dp) * ((animatedPosition + 0.5f) / destinations.size) + 9.dp
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val topInset = 26.dp.toPx()
                val radius = 40.dp.toPx()
                val bumpHalfWidth = 38.dp.toPx()
                val bumpHeight = 24.dp.toPx()
                val center = with(density) { bumpCenter.toPx() }

                drawRoundRect(
                    color = Color(0xF2161B27),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, topInset),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height - topInset),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                )

                val bump = Path().apply {
                    moveTo(center - bumpHalfWidth, topInset)
                    cubicTo(
                        center - bumpHalfWidth * 0.48f, topInset,
                        center - bumpHalfWidth * 0.78f, topInset - bumpHeight,
                        center, 0f
                    )
                    cubicTo(
                        center + bumpHalfWidth * 0.78f, topInset - bumpHeight,
                        center + bumpHalfWidth * 0.48f, topInset,
                        center + bumpHalfWidth, topInset
                    )
                    close()
                }
                drawPath(bump, Color(0xF2161B27))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.10f),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, topInset),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height - topInset),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawPath(
                    bump,
                    Color.White.copy(alpha = 0.10f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 9.dp, end = 9.dp, top = 8.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = selectedIndex == index
                    val iconSize by animateDpAsState(
                        targetValue = if (selected) 36.dp else 25.dp,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                        label = "navigationIconSize"
                    )
                    val iconLift by animateDpAsState(
                        targetValue = if (selected) (-25).dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                        label = "navigationIconLift"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { onDestinationSelected(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.label,
                            tint = if (selected) CinethosColors.Accent else CinethosColors.TextSecondary,
                            modifier = Modifier
                                .offset(y = iconLift)
                                .size(iconSize)
                        )
                    }
                }
            }
        }
    }
}
