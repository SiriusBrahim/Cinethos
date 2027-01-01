package app.cinethos.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cinethos.mobile.about.rememberReducedMotion
import kotlin.math.roundToInt

// ============================================================================
// 1. TEMA & MODELLER
// ============================================================================

@Immutable
data class OpsCenterPalette(
    val background: Color = Color(0xFF0A0C12),
    val backgroundElevated: Color = Color(0xFF121722),
    val cardSurface: Color = Color(0xFF141824),
    val surface: Color = Color(0xFF1C2332),
    val accent: Color = Color(0xFFB8A0FF),
    val neonCore: Color = Color(0xFFC4B0FF),
    val successGreen: Color = Color(0xFF4ADE80),
    val warningOrange: Color = Color(0xFFF59E0B),
    val errorRed: Color = Color(0xFFF87171),
    val textPrimary: Color = Color(0xFFF4F3F8),
    val textSecondary: Color = Color(0xFF9298A8),
    val borderSubtle: Color = Color(0xFF232B3E)
)

val LocalOpsCenterPalette = staticCompositionLocalOf { OpsCenterPalette() }

private fun CinethosPalette.toOpsCenterPalette() = OpsCenterPalette(
    background = background,
    backgroundElevated = backgroundElevated,
    cardSurface = cardSurface,
    surface = surface,
    accent = accent,
    neonCore = accent,
    successGreen = success,
    warningOrange = warning,
    errorRed = error,
    textPrimary = textPrimary,
    textSecondary = textSecondary,
    borderSubtle = divider
)


enum class OpsSection(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    HUB("İşlem Merkezi", "Arka plan görevleri ve sistem sağlığı", "5 Modül"),
    QUEUE("Görev Kuyruğu", "Kütüphane, puan ve profil işlemleri", "3 Görev"),
    CONTENT("İçerik İşleme", "İndeksleme ve semantik analiz", "Aktif"),
    SYNC("Senkronizasyon", "Yerel / uzak veri eşitleme ve çakışmalar", "1 Çakışma"),
    BACKUP("Veri Aktarımı ve Yedekleme", "Dışa/içe aktarma ve arşiv doğrulama", "Hazır"),
    SYSTEM("Sistem ve Önbellek", "Önbellek, geçmiş ve modül sağlığı", "Sağlıklı")
}

enum class ExportFileFormat(val label: String, val extension: String) {
    JSON("JSON", ".json"), CSV("CSV", ".csv")
}

enum class TaskState(val label: String) {
    PENDING("Bekliyor"),
    RUNNING("Çalışıyor"),
    PAUSED("Duraklatıldı"),
    FAILED("Başarısız"),
    DONE("Tamamlandı")
}

@Immutable
private data class OpsSectionCardItem(
    val section: OpsSection,
    val icon: ImageVector,
    val badge: String
)

@Immutable
data class QueueTask(
    val id: String,
    val title: String,
    val category: String,
    val detail: String,
    val state: TaskState
)

@Immutable
data class ProcessingJob(
    val id: String,
    val title: String,
    val subtitle: String,
    val progress: Float,
    val isPaused: Boolean = false
)

@Immutable
data class ModuleHealthItem(
    val name: String,
    val statusText: String,
    val isHealthy: Boolean
)

@Immutable
data class OpsHistoryRecord(
    val id: String,
    val title: String,
    val timestamp: String,
    val isSuccess: Boolean
)

@Immutable
data class OpsCenterUiState(
    val queueTasks: List<QueueTask> = listOf(
        QueueTask("q1", "Kütüphane güncellemesi", "Kütüphane", "4 yeni yapım meta verisi eklendi", TaskState.PENDING),
        QueueTask("q2", "Puan değişikliği senkronizasyonu", "Puanlama", "Dune: Part Two -> 9.5", TaskState.RUNNING),
        QueueTask("q3", "Profil istatistik telafisi", "Profil", "Yıllık izleme süresi yeniden hesaplanamadı", TaskState.FAILED)
    ),
    val processingJobs: List<ProcessingJob> = listOf(
        ProcessingJob("p1", "Eksik içerik bilgileri", "24 / 32 yapım tamamlandı", 0.75f),
        ProcessingJob("p2", "Katalog indeksleme", "Arama dizini güncelleniyor", 0.42f),
        ProcessingJob("p3", "Semantik analiz", "Öneri vektörleri oluşturuluyor", 0.60f, isPaused = true),
        ProcessingJob("p4", "Eski analizleri yeniden işleme", "Sırada bekliyor", 0.15f)
    ),
    val localRecordCount: Int = 248,
    val remoteRecordCount: Int = 245,
    val pendingConflicts: Int = 1,
    val lastSyncLabel: String = "Bugün · 21:40",
    val lastBackupLabel: String = "2 gün önce (JSON)",
    val archiveSizeLabel: String = "4.8 MB",
    val archiveVerified: Boolean = true,
    val autoBackup: Boolean = true,
    val wifiOnly: Boolean = true,
    val backupFrequency: String = "Haftalık",
    val backupHistory: List<OpsHistoryRecord> = listOf(
        OpsHistoryRecord("b1", "JSON yedeği oluşturuldu", "2 gün önce · 248 kayıt", true),
        OpsHistoryRecord("b2", "Arşiv bütünlük doğrulaması", "2 gün önce · Başarılı", true),
        OpsHistoryRecord("b3", "CSV dışa aktarma", "12 Ara · 240 kayıt", true)
    ),
    val cacheSizeLabel: String = "142 MB",
    val moduleHealth: List<ModuleHealthItem> = listOf(
        ModuleHealthItem("Görev Kuyruğu", "Çalışıyor", true),
        ModuleHealthItem("Katalog İndeksleyici", "Güncel", true),
        ModuleHealthItem("Semantik Motor", "Beklemede", true),
        ModuleHealthItem("Bulut Senkronizasyon", "1 Çakışma", false)
    ),
    val history: List<OpsHistoryRecord> = listOf(
        OpsHistoryRecord("h1", "Katalog önbelleği yenilendi", "Bugün · 18:15", true),
        OpsHistoryRecord("h2", "JSON arşiv doğrulaması tamamlandı", "Dün · 23:04", true),
        OpsHistoryRecord("h3", "Uzak veri birleştirme denemesi", "24 Ara · 14:22", false)
    )
)

// ============================================================================
// 2. PLAYGROUND UYUMLU TEMA
// ============================================================================

@Composable
fun CinethosOpsCenterTheme(
    palette: OpsCenterPalette? = null,
    content: @Composable () -> Unit
) {
    val global = LocalCinethosPalette.current
    val resolved = palette ?: global.toOpsCenterPalette()
    val colorScheme = if (global.isDark) {
        darkColorScheme(
            primary = resolved.accent,
            background = resolved.background,
            surface = resolved.backgroundElevated,
            onPrimary = global.onAccent,
            onBackground = resolved.textPrimary,
            onSurface = resolved.textPrimary
        )
    } else {
        lightColorScheme(
            primary = resolved.accent,
            background = resolved.background,
            surface = resolved.backgroundElevated,
            onPrimary = global.onAccent,
            onBackground = resolved.textPrimary,
            onSurface = resolved.textPrimary
        )
    }
    CompositionLocalProvider(LocalOpsCenterPalette provides resolved) {
        MaterialTheme(colorScheme = colorScheme) {
            Surface(modifier = Modifier.fillMaxSize(), color = resolved.background) {
                content()
            }
        }
    }
}

// ============================================================================
// 3. ANA YÖNLENDİRİCİ (Ana Sayfa + 5 Yardımcı Sayfa)
// ============================================================================

@Composable
fun CinethosOperationsCenter(
    initialSection: OpsSection = OpsSection.HUB,
    onExitToApp: () -> Unit = {}
) {
    val isInspection = LocalInspectionMode.current
    val reducedMotion = rememberReducedMotion()
    var activeSection by remember { mutableStateOf(initialSection) }
    var state by remember { mutableStateOf(OpsCenterUiState()) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    if (!isInspection) {
        BackHandler(enabled = activeSection != OpsSection.HUB) {
            activeSection = OpsSection.HUB
        }
    }

    CinethosResponsiveRoot(
        modifier = Modifier.fillMaxSize().testTag("screen-operations"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { _ ->
    AnimatedContent(
        targetState = activeSection,
        transitionSpec = {
            fadeIn(tween(reducedMotionDurationMillis(reducedMotion, 200))) togetherWith
                fadeOut(tween(reducedMotionDurationMillis(reducedMotion, 160)))
        },
        label = "OpsCenterNav"
    ) { section ->
        when (section) {
            OpsSection.HUB -> OperationsHubHomeScreen(
                state = state,
                onBack = onExitToApp,
                onOpenSection = { activeSection = it }
            )

            OpsSection.QUEUE -> TaskQueueScreen(
                tasks = state.queueTasks,
                onBack = { activeSection = OpsSection.HUB },
                onRetry = { id ->
                    state = state.copy(
                        queueTasks = state.queueTasks.map {
                            if (it.id == id) it.copy(state = TaskState.RUNNING) else it
                        }
                    )
                },
                onCancel = { id ->
                    state = state.copy(queueTasks = state.queueTasks.filterNot { it.id == id })
                }
            )

            OpsSection.CONTENT -> ContentProcessingScreen(
                jobs = state.processingJobs,
                onBack = { activeSection = OpsSection.HUB },
                onTogglePause = { id ->
                    state = state.copy(
                        processingJobs = state.processingJobs.map {
                            if (it.id == id) it.copy(isPaused = !it.isPaused) else it
                        }
                    )
                },
                onReprocessAll = {
                    infoMessage = "Eski analizler ve eksik içerik bilgileri yeniden işleme kuyruğuna alındı."
                }
            )

            OpsSection.SYNC -> SynchronizationScreen(
                state = state,
                onBack = { activeSection = OpsSection.HUB },
                onAction = { msg -> infoMessage = msg },
                onResolveConflicts = {
                    state = state.copy(pendingConflicts = 0, remoteRecordCount = state.localRecordCount)
                    infoMessage = "Çakışmalar birleştirildi ve yerel/uzak kayıtlar eşitlendi."
                }
            )

            OpsSection.BACKUP -> DataTransferBackupScreen(
                state = state,
                onBack = { activeSection = OpsSection.HUB },
                onCreateBackup = {
                    val record = OpsHistoryRecord("b_${java.util.UUID.randomUUID()}", "Yeni yerel yedek oluşturuldu", "Az önce · ${state.localRecordCount} kayıt", true)
                    state = state.copy(lastBackupLabel = "Az önce (JSON)", archiveVerified = true, backupHistory = listOf(record) + state.backupHistory)
                    infoMessage = "Örnek yerel yedek güncellendi (gerçek dosya yazımı yapılmadı)."
                },
                onToggleAutoBackup = { state = state.copy(autoBackup = it) },
                onToggleWifiOnly = { state = state.copy(wifiOnly = it) },
                onSelectFrequency = { state = state.copy(backupFrequency = it) },
                onExportFormat = { format ->
                    val record = OpsHistoryRecord("exp_${java.util.UUID.randomUUID()}", "${format.label} dışa aktarımı başlatıldı", "Az önce · ${state.localRecordCount} kayıt", true)
                    state = state.copy(backupHistory = listOf(record) + state.backupHistory)
                    infoMessage = "${format.label} (${format.extension}) dışa aktarma önizlemesi başlatıldı."
                },
                onAction = { label ->
                    if (label == "Arşiv doğrulama çalıştır") state = state.copy(archiveVerified = true)
                    infoMessage = "$label işlemi için örnek önizleme/onay akışı tetiklendi."
                }
            )

            OpsSection.SYSTEM -> SystemCacheScreen(
                state = state,
                onBack = { activeSection = OpsSection.HUB },
                onClearCache = {
                    state = state.copy(cacheSizeLabel = "0 MB")
                    infoMessage = "Geçici önbellek başarıyla temizlendi."
                },
                onRefreshCatalog = {
                    infoMessage = "Katalog önbelleği yenileme kuyruğuna eklendi."
                }
            )
        }
    }
    }

    infoMessage?.let { msg ->
        val dialogPalette = LocalCinethosPalette.current
        AlertDialog(
            onDismissRequest = { infoMessage = null },
            containerColor = dialogPalette.backgroundElevated,
            titleContentColor = dialogPalette.textPrimary,
            textContentColor = dialogPalette.textSecondary,
            title = { Text("İşlem Merkezi", style = CinethosTypography.TitleMedium) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { infoMessage = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Tamam", color = dialogPalette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

// ============================================================================
// 4. İŞLEM MERKEZİ ANA SAYFASI
// ============================================================================

@Composable
private fun OperationsHubHomeScreen(
    state: OpsCenterUiState,
    onBack: () -> Unit,
    onOpenSection: (OpsSection) -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    val failedCount = state.queueTasks.count { it.state == TaskState.FAILED }
    val activeJobCount = state.processingJobs.count { !it.isPaused }

    val sections = remember(failedCount, state.queueTasks.size, activeJobCount, state.pendingConflicts, state.cacheSizeLabel) {
        listOf(
            OpsSectionCardItem(
                section = OpsSection.QUEUE,
                icon = Icons.AutoMirrored.Rounded.List,
                badge = if (failedCount > 0) "$failedCount Başarısız" else "${state.queueTasks.size} Görev"
            ),
            OpsSectionCardItem(
                section = OpsSection.CONTENT,
                icon = Icons.Rounded.Refresh,
                badge = "$activeJobCount Aktif"
            ),
            OpsSectionCardItem(
                section = OpsSection.SYNC,
                icon = Icons.Rounded.Sync,
                badge = if (state.pendingConflicts > 0) "${state.pendingConflicts} Çakışma" else "Eşit"
            ),
            OpsSectionCardItem(
                section = OpsSection.BACKUP,
                icon = Icons.Rounded.CheckCircle,
                badge = "Hazır"
            ),
            OpsSectionCardItem(
                section = OpsSection.SYSTEM,
                icon = Icons.Rounded.Settings,
                badge = state.cacheSizeLabel
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OpsTopBar(
                title = "İşlem Merkezi",
                subtitle = "Görev kuyruğu, senkronizasyon ve sistem yönetimi",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.Large)
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.accent.copy(alpha = 0.16f), palette.cardSurface, palette.cardSurface)
                        )
                    )
                    .border(1.dp, palette.accent.copy(alpha = 0.35f), CinethosShapes.Large)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "SİSTEM ÖZETİ",
                    color = palette.neonCore,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = if (failedCount == 0 && state.pendingConflicts == 0) {
                        "Tüm modüller sağlıklı çalışıyor"
                    } else {
                        "Dikkat gerektiren ${failedCount + state.pendingConflicts} işlem var"
                    },
                    color = palette.textPrimary,
                    style = CinethosTypography.SectionTitle,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsMiniStat("Kuyruk", state.queueTasks.size.toString(), Modifier.weight(1f))
                    OpsMiniStat("İşleme", activeJobCount.toString(), Modifier.weight(1f))
                    OpsMiniStat("Önbellek", state.cacheSizeLabel, Modifier.weight(1f))
                }
            }
        }

        item {
            OpsSectionHeader("ANA BÖLÜMLER", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }

        items(sections, key = { it.section.name }) { item ->
            val highlight = (item.section == OpsSection.QUEUE && failedCount > 0) ||
                (item.section == OpsSection.SYNC && state.pendingConflicts > 0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .heightIn(min = 68.dp)
                    .clip(CinethosShapes.Large)
                    .background(palette.cardSurface)
                    .border(
                        1.dp,
                        if (highlight) palette.warningOrange.copy(alpha = 0.5f) else palette.borderSubtle,
                        CinethosShapes.Large
                    )
                    .clickable(role = Role.Button) { onOpenSection(item.section) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CinethosShapes.Small)
                        .background(
                            if (highlight) palette.warningOrange.copy(alpha = 0.14f)
                            else palette.accent.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (highlight) palette.warningOrange else palette.neonCore,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.section.title,
                        color = palette.textPrimary,
                        style = CinethosTypography.BodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.section.subtitle,
                        color = palette.textSecondary,
                        style = CinethosTypography.Caption
                    )
                }

                Text(
                    text = item.badge,
                    color = if (highlight) palette.warningOrange else palette.accent,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ============================================================================
// 5. BÖLÜM 1: GÖREV KUYRUĞU
// ============================================================================

@Composable
private fun TaskQueueScreen(
    tasks: List<QueueTask>,
    onBack: () -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OpsTopBar("Görev Kuyruğu", "Kütüphane, puan ve profil işlemleri", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        if (tasks.isEmpty()) {
            item {
                OpsEmptyCard("Kuyrukta bekleyen görev yok.", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                val color = when (task.state) {
                    TaskState.FAILED -> palette.errorRed
                    TaskState.RUNNING -> palette.accent
                    TaskState.DONE -> palette.successGreen
                    else -> palette.warningOrange
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                        .clip(CinethosShapes.Large)
                        .background(palette.cardSurface)
                        .border(1.dp, color.copy(alpha = 0.4f), CinethosShapes.Large)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.category.uppercase(), color = color, style = CinethosTypography.Caption, fontWeight = FontWeight.ExtraBold)
                        Text(task.state.label, color = color, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                    }
                    Text(task.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold)
                    Text(task.detail, color = palette.textSecondary, style = CinethosTypography.LabelMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (task.state == TaskState.FAILED) {
                            OpsActionChip("Yeniden Dene", Icons.Rounded.Refresh, palette.accent) { onRetry(task.id) }
                            Box(Modifier.size(8.dp))
                        }
                        OpsActionChip("İptal", Icons.Rounded.Close, palette.errorRed) { onCancel(task.id) }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. BÖLÜM 2: İÇERİK İŞLEME
// ============================================================================

@Composable
private fun ContentProcessingScreen(
    jobs: List<ProcessingJob>,
    onBack: () -> Unit,
    onTogglePause: (String) -> Unit,
    onReprocessAll: () -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OpsTopBar("İçerik İşleme", "İndeksleme ve semantik analiz ilerlemesi", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        items(jobs, key = { it.id }) { job ->
            val safe = job.progress.coerceIn(0f, 1f)
            val pct = (safe * 100f).roundToInt()
            val tone = if (job.isPaused) palette.warningOrange else palette.accent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.Large)
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(job.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("%$pct", color = tone, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold)
                }
                Text(job.subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.surface)) {
                    Box(Modifier.fillMaxWidth(safe).fillMaxHeight().clip(CircleShape).background(tone))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OpsActionChip(
                        label = if (job.isPaused) "Devam Et" else "Duraklat",
                        icon = if (job.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        tint = palette.textPrimary
                    ) { onTogglePause(job.id) }
                }
            }
        }
        item {
            Button(
                onClick = onReprocessAll,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = CinethosSpacing.ScreenHorizontal),
                shape = CinethosShapes.Medium,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.background)
            ) {
                Text("Eski analizleri yeniden işle", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// 7. BÖLÜM 3: SENKRONİZASYON
// ============================================================================

@Composable
private fun SynchronizationScreen(
    state: OpsCenterUiState,
    onBack: () -> Unit,
    onAction: (String) -> Unit,
    onResolveConflicts: () -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OpsTopBar("Senkronizasyon", "Yerel / uzak veri karşılaştırması", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OpsMiniStat("Yerel Kayıt", state.localRecordCount.toString(), Modifier.weight(1f))
                OpsMiniStat("Uzak Kayıt", state.remoteRecordCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.Large)
                    .background(palette.cardSurface)
                    .border(
                        1.dp,
                        if (state.pendingConflicts > 0) palette.warningOrange.copy(alpha = 0.55f) else palette.successGreen.copy(alpha = 0.45f),
                        CinethosShapes.Large
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (state.pendingConflicts > 0) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (state.pendingConflicts > 0) palette.warningOrange else palette.successGreen
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (state.pendingConflicts > 0) "${state.pendingConflicts} çakışma bulundu" else "Doğrulama tamamlandı",
                        color = palette.textPrimary,
                        style = CinethosTypography.BodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Son eşitleme: ${state.lastSyncLabel}", color = palette.textSecondary, style = CinethosTypography.Caption)
                }
                if (state.pendingConflicts > 0) {
                    OpsActionChip("Birleştir", Icons.Rounded.Sync, palette.warningOrange, onResolveConflicts)
                }
            }
        }
        item { OpsSectionHeader("VERİ İŞLEMLERİ", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        items(listOf("İndir (Uzak -> Yerel)", "Yükle (Yerel -> Uzak)", "Akıllı Birleştirme", "Bütünlük Doğrulama")) { action ->
            OpsListActionRow(action, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                onAction("$action işlemi başlatıldı.")
            }
        }
    }
}

// ============================================================================
// 8. BÖLÜM 4: VERİ AKTARIMI VE YEDEKLEME
// ============================================================================

@Composable
private fun DataTransferBackupScreen(
    state: OpsCenterUiState, onBack: () -> Unit, onCreateBackup: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit, onToggleWifiOnly: (Boolean) -> Unit,
    onSelectFrequency: (String) -> Unit, onExportFormat: (ExportFileFormat) -> Unit,
    onAction: (String) -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    val reducedMotion = rememberReducedMotion()
    var exportExpanded by remember { mutableStateOf(false) }
    val exportTitle = stringResource(R.string.operations_export_data)
    val exportStateDescription = stringResource(if (exportExpanded) R.string.a11y_collapse_section else R.string.a11y_expand_section, exportTitle)
    LazyColumn(Modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OpsTopBar("Veri Aktarımı ve Yedekleme", "Yerel arşiv, tercihler, aktarım ve doğrulama", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).clip(CinethosShapes.Large)
                .background(palette.cardSurface).border(1.dp, palette.borderSubtle, CinethosShapes.Large).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("YEREL ARŞİV DURUMU", color = palette.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text(if (state.archiveVerified) "Doğrulandı" else "Doğrulama bekliyor",
                        color = if (state.archiveVerified) palette.successGreen else palette.warningOrange, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsMiniStat("Son Yedek", state.lastBackupLabel, Modifier.weight(1.25f))
                    OpsMiniStat("Boyut", state.archiveSizeLabel, Modifier.weight(.85f))
                    OpsMiniStat("Kayıt", "${state.localRecordCount}", Modifier.weight(.85f))
                }
                Button(onClick = onCreateBackup, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CinethosShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.background)) {
                    Text("Yeni yedek oluştur", fontWeight = FontWeight.Bold)
                }
            }
        }
        item { OpsSectionHeader("OTOMATİK YEDEKLEME TERCİHLERİ", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).clip(CinethosShapes.Large)
                .background(palette.cardSurface).border(1.dp, palette.borderSubtle, CinethosShapes.Large).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OpsSwitchRow("Otomatik yedekleme", "Yedekleme servisi bağlandığında devreye girer.", state.autoBackup, onToggleAutoBackup)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = .7f))
                OpsSwitchRow("Yalnızca Wi-Fi", "Mobil veri kullanımını sınırlar.", state.wifiOnly, onToggleWifiOnly)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yedekleme sıklığı", color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Günlük", "Haftalık", "Aylık").forEach { freq ->
                            val selected = state.backupFrequency == freq
                            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CinethosShapes.Pill)
                                .background(if (selected) palette.accent.copy(alpha = .16f) else palette.surface)
                                .border(1.dp, if (selected) palette.accent.copy(alpha = .65f) else palette.borderSubtle, CinethosShapes.Pill)
                                .semantics { this.selected = selected }
                                .clickable(role = Role.Button) { onSelectFrequency(freq) }.padding(horizontal = 13.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(freq, color = if (selected) palette.neonCore else palette.textSecondary, style = CinethosTypography.LabelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
        item { OpsSectionHeader("AKTARIM, GERİ YÜKLEME VE DOĞRULAMA", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).clip(CinethosShapes.Large)
                .background(palette.cardSurface).border(1.dp, if (exportExpanded) palette.accent.copy(alpha = .55f) else palette.borderSubtle, CinethosShapes.Large)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp)
                    .semantics { stateDescription = exportStateDescription }
                    .clickable(role = Role.Button) { exportExpanded = !exportExpanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(exportTitle, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.operations_export_subtitle), color = palette.textSecondary, style = CinethosTypography.Caption)
                    }
                    Icon(if (exportExpanded) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                        tint = palette.accent, modifier = Modifier.size(20.dp))
                }
                AnimatedVisibility(
                    visible = exportExpanded,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
                ) {
                    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = palette.borderSubtle.copy(alpha = .7f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFileFormat.entries.forEach { format ->
                                Column(Modifier.weight(1f).sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.SmallCard).background(palette.surface)
                                    .border(1.dp, palette.accent.copy(alpha = .35f), CinethosShapes.SmallCard)
                                    .clickable(role = Role.Button) { exportExpanded = false; onExportFormat(format) }.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(format.label, color = palette.neonCore, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Bold)
                                    Text("${format.extension} · Aktarımı başlat", color = palette.textSecondary, style = CinethosTypography.Caption)
                                }
                            }
                        }
                    }
                }
            }
        }
        items(listOf("Dosyadan içe aktar", "Letterboxd verisi içe aktar", "Yedekten geri yükle", "Arşiv doğrulama çalıştır")) { action ->
            OpsListActionRow(action, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) { onAction(action) }
        }
        item { OpsSectionHeader("YEDEKLEME VE AKTARIM GEÇMİŞİ", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        items(state.backupHistory, key = { it.id }) { record ->
            Row(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal).clip(CinethosShapes.Medium).background(palette.cardSurface)
                .border(1.dp, palette.borderSubtle, CinethosShapes.Medium).padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(if (record.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, null,
                    tint = if (record.isSuccess) palette.successGreen else palette.errorRed, modifier = Modifier.size(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(record.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Medium)
                    Text(record.timestamp, color = palette.textSecondary, style = CinethosTypography.Caption)
                }
            }
        }
        item {
            Text("Örnek arayüz: Gerçek dosya oluşturma, bulut yedekleme veya geri yükleme yapılmaz; onay/önizleme akışı sonraki aşamada bağlanacaktır.",
                color = palette.textSecondary, style = CinethosTypography.Caption, modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 4.dp))
        }
    }
}

@Composable
private fun OpsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
        }
        Switch(checked, onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = palette.background,
            checkedTrackColor = palette.accent, uncheckedThumbColor = palette.textSecondary, uncheckedTrackColor = palette.surface))
    }
}

// ============================================================================
// 9. BÖLÜM 5: SİSTEM VE ÖNBELLEK
// ============================================================================

@Composable
private fun SystemCacheScreen(
    state: OpsCenterUiState,
    onBack: () -> Unit,
    onClearCache: () -> Unit,
    onRefreshCatalog: () -> Unit
) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OpsTopBar("Sistem ve Önbellek", "Önbellek, geçmiş ve modül sağlığı", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OpsMiniStat("Önbellek Boyutu", state.cacheSizeLabel, Modifier.weight(1f))
                OpsMiniStat("Modül Sağlığı", "${state.moduleHealth.count { it.isHealthy }}/${state.moduleHealth.size}", Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CinethosShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surface, contentColor = palette.textPrimary)
                ) {
                    Text("Önbelleği Temizle", style = CinethosTypography.LabelMedium)
                }
                Button(
                    onClick = onRefreshCatalog,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = CinethosShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.background)
                ) {
                    Text("Kataloğu Yenile", style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { OpsSectionHeader("MODÜL SAĞLIĞI", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        items(state.moduleHealth, key = { it.name }) { mod ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.Medium)
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Medium)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(mod.name, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    text = mod.statusText,
                    color = if (mod.isHealthy) palette.successGreen else palette.warningOrange,
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item { OpsSectionHeader("İŞLEM GEÇMİŞİ", Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        items(state.history, key = { it.id }) { record ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.Medium)
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Medium)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (record.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (record.isSuccess) palette.successGreen else palette.errorRed,
                    modifier = Modifier.size(16.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(record.title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Medium)
                    Text(record.timestamp, color = palette.textSecondary, style = CinethosTypography.Caption)
                }
            }
        }
    }
}

// ============================================================================
// 10. ORTAK BİLEŞENLER
// ============================================================================

@Composable
private fun OpsTopBar(title: String, subtitle: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CinethosShapes.Medium)
                    .background(palette.cardSurface)
                    .border(1.dp, palette.borderSubtle, CinethosShapes.Medium)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.a11y_back), tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = palette.textPrimary, style = CinethosTypography.TitleLarge)
                Text(subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
            }
        }
        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
    }
}

@Composable
private fun OpsSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(title, color = LocalCinethosPalette.current.toOpsCenterPalette().textPrimary, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp, modifier = modifier)
}

@Composable
private fun OpsMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    Column(
        modifier = modifier
            .clip(CinethosShapes.SmallCard)
            .background(palette.surface.copy(alpha = 0.7f))
            .border(1.dp, palette.borderSubtle, CinethosShapes.SmallCard)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, color = palette.textPrimary, style = CinethosTypography.CardTitle, fontWeight = FontWeight.ExtraBold)
        Text(label, color = palette.textSecondary, style = CinethosTypography.Caption)
    }
}

@Composable
private fun OpsActionChip(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CinethosShapes.Pill)
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.42f), CinethosShapes.Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Text(label, color = tint, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OpsListActionRow(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(CinethosShapes.Large)
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.Medium)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun OpsEmptyCard(message: String, modifier: Modifier = Modifier) {
    val palette = LocalCinethosPalette.current.toOpsCenterPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CinethosShapes.Large)
            .background(palette.cardSurface)
            .border(1.dp, palette.borderSubtle, CinethosShapes.Large)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.Schedule, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        Text(message, color = palette.textSecondary, style = CinethosTypography.BodyMedium)
    }
}

// ============================================================================
// 11. PLAYGROUND & PREVIEW
// ============================================================================

@Composable
fun CinethosOperationsCenterPlayground() {
    CinethosOpsCenterTheme {
        CinethosOperationsCenter()
    }
}

@Preview(name = "Operations Center Hub", showBackground = true, backgroundColor = 0xFF0A0C12, widthDp = 412, heightDp = 915)
@Composable
fun CinethosOperationsCenterPreview() {
    CinethosOperationsCenterPlayground()
}
