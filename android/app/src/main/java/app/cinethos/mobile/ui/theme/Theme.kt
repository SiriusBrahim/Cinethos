package app.cinethos.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CinethosDarkColors = darkColorScheme(
    primary = Color(0xFFE2B66F),
    onPrimary = Color(0xFF241A0A),
    secondary = Color(0xFFB8C4D6),
    background = Color(0xFF0A0B0E),
    surface = Color(0xFF14161B),
    surfaceVariant = Color(0xFF22252C),
    onBackground = Color(0xFFF2F2F3),
    onSurface = Color(0xFFF2F2F3),
    onSurfaceVariant = Color(0xFFB8BBC3)
)

@Composable
fun CinethosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CinethosDarkColors,
        content = content
    )
}
