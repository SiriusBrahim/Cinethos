package app.cinethos.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

internal enum class CinethosStatusKind { LOADING, EMPTY, ERROR }

@Composable
internal fun CinethosStatusPanel(
    kind: CinethosStatusKind,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalCinethosPalette.current
    val icon = when (kind) {
        CinethosStatusKind.LOADING -> Icons.Rounded.MovieCreation
        CinethosStatusKind.EMPTY -> Icons.Rounded.SearchOff
        CinethosStatusKind.ERROR -> Icons.Rounded.ErrorOutline
    }
    val accent = when (kind) { CinethosStatusKind.ERROR -> palette.error; CinethosStatusKind.EMPTY -> palette.accentMuted; CinethosStatusKind.LOADING -> palette.accent }
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.divider, RoundedCornerShape(18.dp))
            .padding(horizontal = 22.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (kind == CinethosStatusKind.LOADING) {
                CircularProgressIndicator(modifier = Modifier.size(25.dp), color = accent, strokeWidth = 2.2.dp)
            } else {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(27.dp))
            }
        }
        Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(message, color = palette.textSecondary, fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, color = accent, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
internal fun CinethosAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackTitle: String = contentDescription.orEmpty(),
    fallbackTop: Color = Color(0xFF51436E),
    fallbackBottom: Color = Color(0xFF151B29)
) {
    if (model == null || (model is String && model.isBlank())) {
        CinethosImageFallback(fallbackTitle, modifier, fallbackTop, fallbackBottom)
    } else {
        SubcomposeAsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            loading = {
                CinethosImageFallback(fallbackTitle, Modifier.fillMaxSize(), fallbackTop, fallbackBottom)
            },
            error = {
                CinethosImageFallback(fallbackTitle, Modifier.fillMaxSize(), fallbackTop, fallbackBottom)
            }
        )
    }
}

@Composable
internal fun CinethosImageFallback(
    title: String,
    modifier: Modifier = Modifier,
    top: Color = Color(0xFF51436E),
    bottom: Color = Color(0xFF151B29)
) {
    val initials = title.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(top, bottom))),
        contentAlignment = Alignment.Center
    ) {
        if (initials.isNotBlank()) {
            Text(
                text = initials,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
