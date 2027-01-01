package app.cinethos.mobile.about

import app.cinethos.mobile.CinethosTypography
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.tooling.preview.Preview

enum class AboutRoute { MAIN, LICENSES, RELEASE_NOTES, TERMS, PRIVACY_DRAFT, FEEDBACK }

sealed interface AboutDialogState {
    data class Info(val title: String, val message: String) : AboutDialogState
    data class BuildCopied(val buildNumber: String) : AboutDialogState
    data class FeedbackPreview(val submission: FeedbackSubmission) : AboutDialogState
}

@Composable
fun CinethosAboutFlow(
    metadata: AboutMetadata = rememberAboutMetadata(),
    projectLinks: ProjectLinks = ProjectLinks(),
    releaseNotes: List<ReleaseNoteEntry> = remember(metadata.versionName) { defaultReleaseNotes(metadata.versionName) },
    licensesProvider: LicensesSourceProvider = LicensesSourceProvider { previewFallbackLicenses() },
    feedbackSubmitMode: FeedbackSubmitMode = FeedbackSubmitMode.PREVIEW_ONLY,
    feedbackDispatcher: FeedbackDispatcher? = null,
    initialRoute: AboutRoute = AboutRoute.MAIN,
    onExitToApp: () -> Unit = {}
) {
    val isInspection = LocalInspectionMode.current
    val reducedMotion = rememberReducedMotion()
    val inDuration = if (reducedMotion) 0 else 180
    val outDuration = if (reducedMotion) 0 else 140
    val mainListState = androidx.compose.foundation.lazy.rememberLazyListState()
    var currentRoute by remember { mutableStateOf(initialRoute) }
    var dialogState by remember { mutableStateOf<AboutDialogState?>(null) }
    val licenses = remember(licensesProvider) { licensesProvider.loadLicenses() }

    if (!isInspection) {
        BackHandler(enabled = currentRoute != AboutRoute.MAIN || dialogState != null) {
            if (dialogState != null) dialogState = null else currentRoute = AboutRoute.MAIN
        }
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { fadeIn(tween(inDuration)) togetherWith fadeOut(tween(outDuration)) },
        label = "AboutNavigation"
    ) { route ->
        when (route) {
            AboutRoute.MAIN -> CinethosAboutScreen(
                metadata = metadata, licenseCount = licenses.size, projectLinks = projectLinks,
                listState = mainListState, onBack = onExitToApp,
                onCheckUpdates = { dialogState = AboutDialogState.Info("Güncellemeler", "Güncelleme denetimi bu tasarım prototipinde etkin değil.") },
                onOpenReleaseNotes = { currentRoute = AboutRoute.RELEASE_NOTES },
                onBuildCopied = { dialogState = AboutDialogState.BuildCopied(it) },
                onLinkAction = { title, value, pending ->
                    dialogState = AboutDialogState.Info(title, if (pending) value else "Bağlantı: $value")
                },
                onNavigate = { currentRoute = it }
            )
            AboutRoute.LICENSES -> OpenSourceLicensesScreen(licenses) { currentRoute = AboutRoute.MAIN }
            AboutRoute.RELEASE_NOTES -> ReleaseNotesScreen(releaseNotes) { currentRoute = AboutRoute.MAIN }
            AboutRoute.TERMS -> TermsOfUseScreen { currentRoute = AboutRoute.MAIN }
            AboutRoute.PRIVACY_DRAFT -> PrivacyDraftDocScreen { currentRoute = AboutRoute.MAIN }
            AboutRoute.FEEDBACK -> FeedbackScreen(
                onBack = { currentRoute = AboutRoute.MAIN },
                submitMode = feedbackSubmitMode,
                dispatcher = feedbackDispatcher,
                onPreviewSubmit = { dialogState = AboutDialogState.FeedbackPreview(it) }
            )
        }
    }

    dialogState?.let { state ->
        val palette = LocalAboutPalette.current
        val (title, body) = when (state) {
            is AboutDialogState.Info -> state.title to state.message
            is AboutDialogState.BuildCopied -> "Kopyalandı" to "Build numarası panoya alındı: ${state.buildNumber}"
            is AboutDialogState.FeedbackPreview -> "Geri bildirim önizleme" to "[${state.submission.category.label}] ${state.submission.message}"
        }
        AlertDialog(
            onDismissRequest = { dialogState = null },
            properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
            containerColor = palette.backgroundElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text(title, color = palette.textPrimary, style = CinethosTypography.TitleMedium) },
            text = { Text(body, color = palette.textSecondary) },
            confirmButton = { TextButton(onClick = { dialogState = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Tamam", color = palette.accent, fontWeight = FontWeight.SemiBold) } }
        )
    }
}

@Preview(name = "About Flow", showBackground = true, backgroundColor = 0xFF0A0C12, widthDp = 412, heightDp = 915)
@Composable
fun CinethosAboutFlowPreview() {
    CinethosAboutTheme { CinethosAboutFlow() }
}
