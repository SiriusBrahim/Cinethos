package app.cinethos.mobile.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.core.coroutines.runSuspendCatching
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.SettingRow
import app.cinethos.mobile.ui.contract.BackupGateway
import app.cinethos.mobile.ui.contract.BackupPreview
import app.cinethos.mobile.ui.contract.BackupRestoreMode
import app.cinethos.mobile.ui.theme.Space
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(
    gateway: BackupGateway,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var pendingUri by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(BackupRestoreMode.MERGE) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }

    fun inspect(uri: String, restoreMode: BackupRestoreMode = mode) {
        pendingUri = uri
        preview = null
        error = null
        message = null
        scope.launch {
            busy = true
            runSuspendCatching { gateway.inspect(uri, restoreMode) }
                .onSuccess { preview = it }
                .onFailure { error = it.message ?: "Yedek dosyası okunamadı." }
            busy = false
        }
    }

    fun restore() {
        val uri = pendingUri ?: return
        scope.launch {
            busy = true
            error = null
            message = null
            runSuspendCatching { gateway.restore(uri, mode) }
                .onSuccess {
                    message = "${it.message} (${it.profileCount} profil, ${it.itemCount} kayıt)"
                    preview = null
                    pendingUri = null
                }
                .onFailure { error = it.message ?: "Yedek geri yüklenemedi." }
            busy = false
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedFileName = uri.lastPathSegment?.substringAfterLast('/')
            inspect(uri.toString())
        }
    }

    val createLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                message = null
                runSuspendCatching { gateway.export(uri.toString()) }
                    .onSuccess {
                        message = "${it.message} (${it.profileCount} profil, ${it.itemCount} kayıt)"
                    }
                    .onFailure { error = it.message ?: "Yedek oluşturulamadı." }
                busy = false
            }
        }
    }

    val suggestedName = remember {
        "cinethos-yedek-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.json"
    }

    LazyColumn(
        modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("backup_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                Text("Veri ve yedekleme", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "İzleme kayıtlarını, puanlarını, favori oyuncularını ve tercihlerini tek bir JSON dosyasında taşı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!gateway.isAvailable) {
            item {
                NoticeCard(
                    title = "Yedekleme altyapısı etkin değil",
                    message = "Bu derlemede dosya aktarımı bağlı değil. Yerel verilerin korunur; altyapı bağlandığında bu ekran çalışmaya başlar.",
                    modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.md)
                )
            }
        }

        item {
            SectionHeader(
                title = "Dışa aktar",
                subtitle = "Tutarlı bir Room anlık görüntüsünden v4 JSON yedeği üretilir.",
                modifier = Modifier.padding(horizontal = Space.lg)
            )
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = Space.lg),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.padding(Space.lg)) {
                    Text(
                        "Yedek dosyası; profilleri, kayıtları, favori oyuncuları ve tombstone bilgisini içerir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Space.md))
                    Button(
                        onClick = { createLauncher.launch(suggestedName) },
                        enabled = gateway.isAvailable && !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_export_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.padding(horizontal = Space.xs))
                        }
                        Text("JSON yedeği oluştur")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "İçe aktar",
                subtitle = "Doğrulama tamamlanmadan hiçbir kayıt değiştirilmez.",
                modifier = Modifier.padding(horizontal = Space.lg)
            )
        }
        item {
            Column(Modifier.padding(horizontal = Space.lg)) {
                OutlinedButton(
                    onClick = { openLauncher.launch(arrayOf("application/json", "text/plain")) },
                    enabled = gateway.isAvailable && !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("backup_import_button"),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Yedek dosyası seç") }

                selectedFileName?.let {
                    Text(
                        "Seçilen dosya: $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Space.xs)
                    )
                }

                Spacer(Modifier.height(Space.md))
                Text("Geri yükleme modu", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Birleştir mevcut kayıtları korur; tümünü değiştir yalnızca yedekteki profilin verilerini değiştirir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Space.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    BackupRestoreMode.entries.forEach { entry ->
                        FilterPill(
                            label = entry.label,
                            selected = mode == entry,
                            onClick = {
                                mode = entry
                                // Çakışma raporu moda bağlıdır (yalnız MERGE).
                                pendingUri?.let { inspect(it, entry) }
                            }
                        )
                    }
                }
            }
        }

        preview?.let { current ->
            item {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = Space.lg, vertical = Space.md)
                        .fillMaxWidth()
                        .testTag("backup_preview"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(Space.lg)) {
                        Text("Yedek önizlemesi", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(Space.sm))
                        PreviewRow("Yedek sürümü", "v${current.schemaVersion}")
                        PreviewRow("Profil", current.profileCount.toString())
                        PreviewRow("Kayıt", current.itemCount.toString())
                        if (current.favoriteActorCount > 0) {
                            PreviewRow("Favori oyuncu", current.favoriteActorCount.toString())
                        }
                        if (current.tombstoneCount > 0) {
                            PreviewRow("Silme işareti", current.tombstoneCount.toString())
                        }
                        current.activeProfileName?.let { PreviewRow("Aktif profil", it) }
                        current.exportedAt?.let { PreviewRow("Dışa aktarma", it.take(10)) }
                        if (current.conflicts.isNotEmpty()) {
                            Spacer(Modifier.height(Space.sm))
                            Text(
                                "Çakışmalar (${current.conflicts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("backup_conflicts")
                            )
                            Text(
                                "Yedekte bu kayıtlar için yerel kayıttan daha yeni silme işareti var. " +
                                    "Yerel kayıtlar korunur; yedekteki silme işaretleri uygulanmaz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            current.conflicts.take(5).forEach { conflict ->
                                Text(
                                    "${conflict.profileName ?: "Profil"} · ${conflict.mediaKey} · " +
                                        "yerel: ${conflict.localUpdatedAt ?: "—"} · " +
                                        "yedek silme: ${conflict.tombstoneDeletedAt}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(Modifier.height(Space.md))
                        Button(
                            onClick = {
                                if (mode == BackupRestoreMode.REPLACE_ALL) {
                                    confirmReplace = true
                                } else {
                                    restore()
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("backup_restore_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                if (mode == BackupRestoreMode.REPLACE_ALL) {
                                    "Tümünü değiştirerek geri yükle"
                                } else {
                                    "Birleştirerek geri yükle"
                                }
                            )
                        }
                    }
                }
            }
        }

        if (busy) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(Space.lg),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "  İşleniyor…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        error?.let {
            item {
                ErrorPanel(
                    message = it,
                    modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm)
                )
            }
        }

        message?.let {
            item {
                NoticeCard(
                    title = "Tamamlandı",
                    message = it,
                    modifier = Modifier
                        .padding(horizontal = Space.lg, vertical = Space.sm)
                        .testTag("backup_success")
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.md),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column {
                    SettingRow(
                        title = "CSV / Excel",
                        subtitle = "Tam ilişkisel yedek değildir; yalnızca tablo dışa aktarımı için kullanılır.",
                        trailing = { Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(
                        title = "Bozuk dosya koruması",
                        subtitle = "Geçersiz veya desteklenmeyen yedek mevcut veriye dokunmaz.",
                        trailing = { Text("✓", color = MaterialTheme.colorScheme.secondary) }
                    )
                }
            }
        }
    }

    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmReplace = false },
            modifier = Modifier.testTag("backup_confirm_dialog"),
            title = { Text("Yedekteki profil değiştirilsin mi?") },
            text = {
                Text(
                    "Yedekteki profilin mevcut kayıtları, favorileri ve silme işaretleri kaldırılıp yedekteki veriler yazılır. Önceki sürümden kalan diğer profiller korunur. Bu işlem geri alınamaz. Devam etmeden önce mevcut verinin yedeğini alman önerilir."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReplace = false
                        restore()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Değiştir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}
