package app.cinethos.mobile.taste

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


// 5. PREVIEW KÜMESİ
// ============================================================================

@Composable
internal fun TastePreviewWrapper(content: @Composable () -> Unit) {
    val palette = CinethosTastePalette()
    CompositionLocalProvider(LocalTastePalette provides palette) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.accent,
                background = palette.background,
                surface = palette.backgroundElevated,
                onPrimary = palette.background,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary
            ),
            content = content
        )
    }
}

@Preview(name = "Taste Default", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteDefaultPreview() {
    TastePreviewWrapper {
        val vm = remember { CinethosTasteViewModel() }
        CinethosTasteRoute(viewModel = vm)
    }
}

@Preview(name = "Taste Experiment", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteExperimentPreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
                signatureScore = 83,
                signatureTraits = SampleTasteData.defaultTraits,
                sampleTitles = SampleTasteData.sampleTitles,
                selectedTier = TasteMatchTier.EXPERIMENT
            )
        )
    }
}

@Preview(name = "Taste Empty Tier", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteEmptyTierPreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Bilim Kurgu Odaklı Atmosfer Kâşifi",
                signatureScore = 83,
                signatureTraits = SampleTasteData.defaultTraits,
                sampleTitles = SampleTasteData.sampleTitles.filter { it.matchPercent >= 55 },
                selectedTier = TasteMatchTier.EXPERIMENT
            )
        )
    }
}

@Preview(name = "Taste Empty Profile", showBackground = false, widthDp = 412, heightDp = 915)
@Composable
fun CinethosTasteEmptyProfilePreview() {
    TastePreviewWrapper {
        CinethosTasteScreen(
            state = TasteUiState(
                personaTitle = "Esnek Sinema Kâşifi",
                signatureScore = 54,
                signatureTraits = emptyList(),
                sampleTitles = emptyList(),
                selectedTier = TasteMatchTier.SIGNATURE
            )
        )
    }
}
