package app.cinethos.mobile.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared responsive breakpoints and content width limits. */
object CinethosLayout {
    val CompactMaxWidth = 599.dp
    val MediumMaxWidth = 839.dp
    val MaxContentWidth = 1120.dp
    val DetailMaxWidth = 960.dp
    val SettingsMaxWidth = 880.dp
    val GridMinCellWidth = 156.dp
    val DialogMaxWidth = 560.dp
}

enum class CinethosWindowClass { Compact, Medium, Expanded }

@Immutable
data class CinethosLayoutInfo(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val fontScale: Float,
    val windowClass: CinethosWindowClass,
    val isLandscape: Boolean
) {
    val isCompact: Boolean get() = windowClass == CinethosWindowClass.Compact
    val isAtLeastMedium: Boolean get() = windowClass != CinethosWindowClass.Compact
    val isExpanded: Boolean get() = windowClass == CinethosWindowClass.Expanded
    val screenHorizontalPadding: Dp get() = if (isCompact) 16.dp else 24.dp
    val recommendedColumns: Int
        get() = when (windowClass) {
            CinethosWindowClass.Compact -> 1
            CinethosWindowClass.Medium -> 2
            CinethosWindowClass.Expanded -> 3
        }
}

fun resolveCinethosLayoutInfo(width: Dp, height: Dp, fontScale: Float): CinethosLayoutInfo {
    val windowClass = when {
        width <= CinethosLayout.CompactMaxWidth -> CinethosWindowClass.Compact
        width <= CinethosLayout.MediumMaxWidth -> CinethosWindowClass.Medium
        else -> CinethosWindowClass.Expanded
    }
    return CinethosLayoutInfo(
        maxWidth = width,
        maxHeight = height,
        fontScale = fontScale,
        windowClass = windowClass,
        isLandscape = width > height
    )
}

@Composable
fun rememberCinethosLayoutInfo(maxWidth: Dp, maxHeight: Dp): CinethosLayoutInfo {
    val fontScale = LocalDensity.current.fontScale
    return remember(maxWidth, maxHeight, fontScale) {
        resolveCinethosLayoutInfo(maxWidth, maxHeight, fontScale)
    }
}

/**
 * Centers screen content on tablets and landscape screens without changing
 * the phone layout. Screens read [CinethosLayoutInfo] to switch to multi-column
 * arrangements where a balanced wide layout is useful.
 */
@Composable
fun CinethosResponsiveRoot(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = CinethosLayout.MaxContentWidth,
    content: @Composable (CinethosLayoutInfo) -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val info = rememberCinethosLayoutInfo(maxWidth, maxHeight)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .align(Alignment.TopCenter)
        ) {
            content(info)
        }
    }
}
