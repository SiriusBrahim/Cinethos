package app.cinethos.mobile.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository

@Composable
fun BackupScreen(viewModel: BackupViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val destructiveDialog by viewModel.destructiveDialog.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.export(it.toString()) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val name = it.lastPathSegment?.substringAfterLast('/') ?: "cinethos-backup.json"
            viewModel.inspect(it.toString(), name)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Yedekleme", style = MaterialTheme.typography.headlineMedium)
        Text(
            "JSON tam yedek: tüm profiller, izleme listeleri, puanlar, tercihler, favori oyuncular, " +
                "sinema künyesi ve silme işaretleri. Dosya Android dosya seçici ile yazılır ve okunur.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { exportLauncher.launch(viewModel.suggestedFileName) },
                enabled = state !is BackupUiState.Busy,
                modifier = Modifier.weight(1f)
            ) { Text("Dışa aktar") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                enabled = state !is BackupUiState.Busy,
                modifier = Modifier.weight(1f)
            ) { Text("Geri yükle") }
        }

        when (val current = state) {
            BackupUiState.Idle -> Unit

            is BackupUiState.Busy -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(current.message, style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            is BackupUiState.Preview -> PreviewCard(
                preview = current.preview,
                mode = current.mode,
                onModeChange = viewModel::changeMode,
                onConfirm = viewModel::requestImport,
                onCancel = viewModel::reset
            )

            is BackupUiState.Exported -> ResultCard("Yedek yazıldı") {
                Text("Dosya: ${current.summary.fileName}")
                Text("${current.summary.profileCount} profil, ${current.summary.itemCount} kayıt")
            }

            is BackupUiState.Imported -> ResultCard("İçe aktarma tamamlandı") {
                Text("Mod: ${current.summary.mode.name}")
                Text("${current.summary.profileCount} profil, ${current.summary.itemCount} kayıt yazıldı")
                if (current.summary.favoriteActorCount > 0) {
                    Text("${current.summary.favoriteActorCount} favori oyuncu")
                }
                if (current.summary.tombstoneCount > 0) {
                    Text("${current.summary.tombstoneCount} silme işareti")
                }
                Text("Aktif profil: ${current.summary.activeProfileId}")
            }

            is BackupUiState.Failed -> ResultCard("İşlem tamamlanmadı") {
                Text(current.message, color = MaterialTheme.colorScheme.error)
                Text(
                    "Cihazdaki mevcut veriler değiştirilmedi veya önceki hâline geri alındı.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = viewModel::reset) { Text("Kapat") }
            }
        }
    }

    if (destructiveDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDestructiveDialog,
            title = { Text("Tüm yerel veriler değiştirilecek") },
            text = {
                Text(
                    "REPLACE_ALL seçildi: cihazdaki mevcut profiller ve kayıtlar silinip yedekteki " +
                        "içerik yazılacak. İşlem tek bir veritabanı işlemi içinde yapılır; hata olursa " +
                        "önceki veriler geri yüklenir. Devam edilsin mi?"
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDestructiveImport) { Text("Sil ve yükle") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDestructiveDialog) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun PreviewCard(
    preview: JsonBackupService.FilePreview,
    mode: CinethosBackupRepository.ImportMode,
    onModeChange: (CinethosBackupRepository.ImportMode) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Dosya önizlemesi", style = MaterialTheme.typography.titleMedium)
            Text(preview.fileName, style = MaterialTheme.typography.bodySmall)
            Text("Yedek sürümü: v${preview.version} · Aktif profil: ${preview.activeProfileId}")
            Spacer(Modifier.height(4.dp))
            Text(
                "Yedekte: ${preview.profileCount} profil, ${preview.itemCount} kayıt, " +
                    "${preview.favoriteActorCount} favori oyuncu, ${preview.tombstoneCount} silme işareti"
            )
            Text("Cihazda: ${preview.currentProfileCount} profil, ${preview.currentItemCount} kayıt")
            Spacer(Modifier.height(4.dp))
            Text(
                "Etki: +${preview.added} yeni, ${preview.updated} güncellenecek, " +
                    "${preview.unchanged} değişmeyecek, ${preview.removed} silinecek",
                fontWeight = FontWeight.Medium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == CinethosBackupRepository.ImportMode.MERGE,
                    onClick = { onModeChange(CinethosBackupRepository.ImportMode.MERGE) },
                    label = { Text("MERGE — birleştir") }
                )
                FilterChip(
                    selected = mode == CinethosBackupRepository.ImportMode.REPLACE_ALL,
                    onClick = { onModeChange(CinethosBackupRepository.ImportMode.REPLACE_ALL) },
                    label = { Text("REPLACE_ALL") }
                )
            }
            Text(
                if (mode == CinethosBackupRepository.ImportMode.MERGE) {
                    "MERGE: dosyadaki kayıtlar eklenir/güncellenir; dosyada olmayan yerel kayıtlar korunur."
                } else {
                    "REPLACE_ALL: yerel profiller ve kayıtlar silinir, yedek olduğu gibi yazılır. Onay istenir."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onConfirm) {
                    Text(
                        if (mode == CinethosBackupRepository.ImportMode.REPLACE_ALL) "Sil ve yükle"
                        else "İçe aktar"
                    )
                }
                TextButton(onClick = onCancel) { Text("Vazgeç") }
            }
        }
    }
}

@Composable
private fun ResultCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
