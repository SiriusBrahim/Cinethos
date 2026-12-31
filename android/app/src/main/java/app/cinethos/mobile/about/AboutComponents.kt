package app.cinethos.mobile.about

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import app.cinethos.mobile.LocalCinethosPalette

@Immutable
data class CinethosAboutPalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val neonCore: Color = Color(0xFFC4B0FF),
    val warningOrange: Color = Color(0xFFF59E0B),
    val textPrimary: Color = Color(0xFFF4F3F8),
    val textSecondary: Color = Color(0xFF9298A8),
    val borderSubtle: Color = Color(0xFF232B3E)
)

val LocalAboutPalette = staticCompositionLocalOf { CinethosAboutPalette() }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun CinethosAboutTheme(
    palette: CinethosAboutPalette = CinethosAboutPalette(),
    content: @Composable () -> Unit
) {
    val global = LocalCinethosPalette.current
    val resolved = CinethosAboutPalette(
        background = global.background,
        backgroundElevated = global.backgroundElevated,
        cardSurface = global.cardSurface,
        surface = global.surface,
        accent = global.accent,
        neonCore = global.accent,
        warningOrange = global.warning,
        textPrimary = global.textPrimary,
        textSecondary = global.textSecondary,
        borderSubtle = global.divider
    )
    val colorScheme = if (global.isDark) {
        darkColorScheme(
            primary = resolved.accent,
            secondary = resolved.accent,
            background = resolved.background,
            surface = resolved.backgroundElevated,
            surfaceVariant = resolved.surface,
            onPrimary = resolved.background,
            onBackground = resolved.textPrimary,
            onSurface = resolved.textPrimary,
            onSurfaceVariant = resolved.textSecondary,
            outline = resolved.borderSubtle
        )
    } else {
        lightColorScheme(
            primary = resolved.accent,
            secondary = resolved.accent,
            background = resolved.background,
            surface = resolved.backgroundElevated,
            surfaceVariant = resolved.surface,
            onPrimary = Color.White,
            onBackground = resolved.textPrimary,
            onSurface = resolved.textPrimary,
            onSurfaceVariant = resolved.textSecondary,
            outline = resolved.borderSubtle
        )
    }
    CompositionLocalProvider(LocalAboutPalette provides resolved) {
        MaterialTheme(colorScheme = colorScheme) {
            Surface(Modifier.fillMaxSize(), color = resolved.background) { content() }
        }
    }
}

@Composable
fun AboutTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalAboutPalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Geri dön" },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null,
                    tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            Text(title, color = palette.textPrimary, fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
    }
}

@Composable
fun AboutSectionHeader(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val palette = LocalAboutPalette.current
    Row(modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = palette.neonCore, modifier = Modifier.size(14.dp))
        Text(title, color = palette.textPrimary, fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
    }
}

@Composable
fun AboutGroupCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 0.dp,
    verticalSpacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAboutPalette.current
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
        .background(palette.cardSurface)
        .border(1.dp, palette.borderSubtle, RoundedCornerShape(15.dp))
        .padding(contentPadding), verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content)
}

@Composable
fun AboutKeyValueRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    val palette = LocalAboutPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textSecondary, fontSize = 12.sp,
            modifier = Modifier.weight(0.82f), softWrap = true)
        Text(value, color = palette.textPrimary, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, softWrap = true,
            modifier = Modifier.weight(1.18f))
    }
}

@Composable
fun AboutActionRow(title: String, subtitle: String, badge: String?, onClick: () -> Unit) {
    val palette = LocalAboutPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp,
                lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (badge != null) StatusPill(badge, palette.warningOrange)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
            tint = palette.accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(40.dp))
        .background(color.copy(alpha = 0.14f))
        .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(40.dp))
        .padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
