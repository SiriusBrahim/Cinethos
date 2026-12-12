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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
    val Background = Color(0xFF0C0E14)
    val BackgroundElevated = Color(0xFF1E1A20)
    val CardSurface = Color(0xFF161B24)
    val CardBorder = Color(0xFF262D3A)
    val Surface = CardSurface
    val SurfaceRaised = Color(0xFF202735)
    val Accent = Color(0xFFB19CFF)
    val AccentMuted = Color(0xFF8C7BCE)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFFD1D5DB)
    val TextTertiary = Color(0xFF9CA3AF)
    val Divider = Color(0xFF282E3A)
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
    var selectedDrawerItem by remember { mutableStateOf("Zevkim") }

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
                    onItemClick = { item ->
                        selectedDrawerItem = item
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.fillMaxHeight()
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
        MinimalDrawerButton(
            onClick = onMenuClick,
            modifier = Modifier.align(Alignment.CenterStart)
        )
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


private val sidebarMainItems = listOf("Zevkim", "Seriler ve evrenler", "Oyuncular", "İzleme istatistikleri")
private val sidebarBottomItems = listOf("İşlem merkezi", "Yedekleme", "Ayarlar", "Hakkında")

@Composable
private fun CinethosSidebarContent(selectedItem: String, onItemClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
            CinethosBrandMark()
            Text("Cinethos", color = CinethosColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        Spacer(Modifier.height(24.dp))
        DrawerProfileCard(
            userName = "Ahmet Yılmaz",
            archiveSubtitle = "Sinema Arşivi",
            levelSummary = "Cinephile · 142 izlenen",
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
private fun CinethosBrandMark(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 42.dp) {
    Canvas(modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val outer = minOf(this.size.width, this.size.height) * 0.45f
        val mid = outer * 0.85f
        val iris = outer * 0.38f
        val band = outer * 0.35f
        drawArc(CinethosColors.CInnerLine.copy(alpha = 0.6f), 45f, 270f, false,
            Offset(cx-mid-1.dp.toPx(),cy-mid-1.dp.toPx()), Size((mid+1.dp.toPx())*2,(mid+1.dp.toPx())*2),
            style=Stroke(band+2.dp.toPx(), cap=StrokeCap.Round))
        drawArc(brush=Brush.linearGradient(listOf(CinethosColors.CStripTop,CinethosColors.CStripMid,CinethosColors.CStripBot),
            Offset(cx-outer,cy-outer),Offset(cx+outer,cy+outer)), startAngle=45f,sweepAngle=270f,useCenter=false,
            topLeft=Offset(cx-mid,cy-mid),size=Size(mid*2,mid*2),style=Stroke(band,cap=StrokeCap.Round))
        listOf(60f,85f,110f,240f,265f,290f).forEach { deg ->
            rotate(deg+90f,Offset(cx,cy)) {
                val rad=(deg*PI/180.0).toFloat()
                val px=cx+cos(rad)*mid; val py=cy+sin(rad)*mid
                val hw=band*0.35f; val hh=band*0.18f
                drawRoundRect(CinethosColors.Background,Offset(px-hw/2,py-hh/2),Size(hw,hh),CornerRadius(2f,2f))
            }
        }
        drawCircle(Brush.linearGradient(listOf(CinethosColors.IrisBladeLight,CinethosColors.IrisBladeDark),
            Offset(cx-iris,cy-iris),Offset(cx+iris,cy+iris)),iris*1.15f,Offset(cx,cy))
        drawCircle(CinethosColors.IrisCore,iris*1.05f,Offset(cx,cy))
        repeat(7) { i ->
            val a=i*(2f*PI.toFloat()/7f); val b=(i+1)*(2f*PI.toFloat()/7f); val m=(a+b)/2f
            val p1=Offset(cx+cos(a)*iris,cy+sin(a)*iris)
            val p2=Offset(cx+cos(b)*iris,cy+sin(b)*iris)
            val p3=Offset(cx+cos(m+0.2f)*iris*0.25f,cy+sin(m+0.2f)*iris*0.25f)
            val path=Path().apply { moveTo(p1.x,p1.y); lineTo(p2.x,p2.y); lineTo(p3.x,p3.y); close() }
            drawPath(path,Brush.linearGradient(listOf(CinethosColors.IrisBladeLight,CinethosColors.IrisBladeDark),p1,p3))
            drawPath(path,CinethosColors.IrisRing.copy(alpha=0.4f),style=Stroke(1.dp.toPx()))
        }
        drawCircle(Color(0xFF050810),iris*0.2f,Offset(cx,cy))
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
