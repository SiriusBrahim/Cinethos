package app.cinethos.mobile.core.designsystem.components

import app.cinethos.mobile.CinethosPalette
import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.LocalCinethosPalette
import androidx.compose.ui.res.stringResource
import app.cinethos.mobile.R
import app.cinethos.mobile.about.rememberReducedMotion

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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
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
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch


internal data class NavItem(val labelRes: Int, val selectedIcon: ImageVector, val unselectedIcon: ImageVector)

internal val navItems = listOf(
    NavItem(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavItem(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavItem(R.string.nav_taste, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem(R.string.nav_library, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    NavItem(R.string.nav_profile, Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)
)

internal const val COMPACT_BOTTOM_BAR_PREFERRED_WIDTH_DP = 76
internal const val BOTTOM_BAR_TRANSITION_MILLIS = 240

/**
 * Compact bottom navigation keeps an expand affordance beside the selected icon
 * without exceeding the available width on narrow screens.
 */
internal fun calculateCompactBottomBarWidth(fullWidth: Dp): Dp {
    if (fullWidth <= 0.dp) return 0.dp
    return fullWidth.coerceAtMost(COMPACT_BOTTOM_BAR_PREFERRED_WIDTH_DP.dp)
}

/** Reduced-motion setting removes the collapse/expand transition delay. */
internal fun bottomBarTransitionDurationMillis(reducedMotion: Boolean): Int =
    if (reducedMotion) 0 else BOTTOM_BAR_TRANSITION_MILLIS

/** Expanded tab tints follow the active theme tokens instead of fixed hex colors. */
internal fun bottomBarIconTint(isSelected: Boolean, palette: CinethosPalette): Color =
    if (isSelected) palette.accent else palette.textSecondary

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
            style = CinethosTypography.TitleLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp
        )
    }
}


@Composable
internal fun PageTopBar(title: String, onBackClick: () -> Unit) {
    val backLabel = stringResource(R.string.a11y_back)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(CinethosSpacing.TouchTarget)) {
            Icon(Icons.Filled.ArrowBack, contentDescription = backLabel, tint = LocalCinethosPalette.current.textPrimary, modifier = Modifier.size(22.dp))
        }
        Text(
            title,
            color = LocalCinethosPalette.current.textPrimary,
            style = CinethosTypography.TitleLarge,
            letterSpacing = (-0.35).sp,
            modifier = Modifier.weight(1f).padding(start = 8.dp)
        )
    }
}

@Composable
internal fun TopBar(onMenuClick: () -> Unit, onSearchClick: () -> Unit) {
    val searchLabel = stringResource(R.string.a11y_search)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .padding(horizontal = 14.dp, vertical = 4.dp)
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
                style = CinethosTypography.TitleLarge,
                letterSpacing = (-0.55).sp
            )
        }
        IconButton(onClick = onSearchClick, modifier = Modifier.align(Alignment.CenterEnd).size(CinethosSpacing.TouchTarget)) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = searchLabel,
                tint = LocalCinethosPalette.current.textPrimary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}



@Composable
private fun MinimalDrawerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalCinethosPalette.current
    val openMenuLabel = stringResource(R.string.a11y_open_navigation_menu)
    Box(modifier.size(CinethosSpacing.TouchTarget).clip(CircleShape).background(palette.cardSurface.copy(alpha=0.55f))
        .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = openMenuLabel }, contentAlignment=Alignment.Center) {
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
internal fun BottomBar(
    selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit,
    isVisible: Boolean = true,
    onCompactClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeSelectedIndex = selectedIndex.coerceIn(navItems.indices)
    val selectedLabel = stringResource(navItems[safeSelectedIndex].labelRes)
    val expandLabel = stringResource(R.string.nav_expand)
    val collapsedStateLabel = stringResource(R.string.nav_state_collapsed)
    val expandedStateLabel = stringResource(R.string.nav_state_expanded)
    val compactDescription = stringResource(R.string.a11y_nav_compact_state, selectedLabel, expandLabel)
    val reducedMotion = rememberReducedMotion()
    val palette = LocalCinethosPalette.current
    val outerShape = CircleShape
    val barHeight = 56.dp
    val edgeInset = 6.dp

    val visibilityProgress by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(
            durationMillis = bottomBarTransitionDurationMillis(reducedMotion),
            easing = FastOutSlowInEasing
        ),
        label = "bottomBarVisibility"
    )
    val animatedIndex by animateFloatAsState(
        targetValue = safeSelectedIndex.toFloat(),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.82f, stiffness = 400f)
        },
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
        val compactWidth = calculateCompactBottomBarWidth(fullWidth)
        val surfaceWidth = if (isVisible) fullWidth else compactWidth
        // Keep the expanded tab hit area at its full measured width.
        // Animating this parent width exposed tab semantics before their click
        // targets were fully inside the clipped surface.
        val animatedSurfaceWidth = surfaceWidth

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
                            if (palette.isDark) Color.White.copy(alpha = 0.14f) else palette.divider.copy(alpha = 0.55f),
                            palette.divider.copy(alpha = 0.35f),
                            if (palette.isDark) Color.Black.copy(alpha = 0.25f) else palette.divider.copy(alpha = 0.30f)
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
                                onClickLabel = expandLabel,
                                role = Role.Button,
                                onClick = onCompactClick
                            )
                            .semantics(mergeDescendants = true) {
                                testTag = "primary-navigation-compact"
                                contentDescription = compactDescription
                                stateDescription = collapsedStateLabel
                            }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Compact mode: selected icon and an expand chevron inside a 56.dp pill.
            if (visibilityProgress < 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - visibilityProgress },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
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
                                contentDescription = null,
                                tint = LocalCinethosPalette.current.accent,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = null,
                            tint = LocalCinethosPalette.current.accent,
                            modifier = Modifier.size(16.dp)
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
                                        if (palette.isDark) Color.White.copy(alpha = 0.20f) else palette.accent.copy(alpha = 0.18f),
                                        palette.accent.copy(alpha = 0.08f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = edgeInset)
                            .semantics {
                                testTag = "primary-navigation-expanded"
                                stateDescription = expandedStateLabel
                            },
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val itemLabel = stringResource(item.labelRes)
                            val isSelected = safeSelectedIndex == index
                            val currentSelected by rememberUpdatedState(safeSelectedIndex)
                            val bounceScale = remember { Animatable(1f) }

                            LaunchedEffect(index, reducedMotion) {
                                if (reducedMotion) {
                                    bounceScale.snapTo(1f)
                                    return@LaunchedEffect
                                }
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
                                targetValue = bottomBarIconTint(isSelected, palette),
                                animationSpec = tween(
                                    durationMillis = if (reducedMotion) 0 else 160,
                                    easing = FastOutSlowInEasing
                                ),
                                label = "navIconTint"
                            )
                            val selectionScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.06f else 0.96f,
                                animationSpec = tween(
                                    durationMillis = if (reducedMotion) 0 else 180,
                                    easing = FastOutSlowInEasing
                                ),
                                label = "navIconScale"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .selectable(
                                        selected = isSelected,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onDestinationSelected(index) }
                                    )
                                    .semantics(mergeDescendants = true) {
                                        testTag = "primary-navigation-tab-$index"
                                        contentDescription = itemLabel
                                    },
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

