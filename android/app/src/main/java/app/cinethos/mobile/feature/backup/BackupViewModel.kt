package app.cinethos.mobile.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.cinethos.mobile.data.backup.JsonBackupService
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data class Busy(val message: String) : BackupUiState
    data class Preview(
        val preview: JsonBackupService.FilePreview,
        val uri: String,
        val fileName: String,
        val mode: CinethosBackupRepository.ImportMode
    ) : BackupUiState

    data class Exported(val summary: JsonBackupService.ExportSummary) : BackupUiState
    data class Imported(val summary: JsonBackupService.ImportSummary) : BackupUiState
    data class Failed(val message: String) : BackupUiState
}

class BackupViewModel(
    private val service: JsonBackupService,
    private val activeProfileId: () -> String?
) : ViewModel() {

    private val _state = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    private val _destructiveDialog = MutableStateFlow(false)
    val destructiveDialog: StateFlow<Boolean> = _destructiveDialog.asStateFlow()

    val suggestedFileName: String
        get() = service.suggestedFileName(activeProfileId())

    fun export(uri: String) {
        _state.value = BackupUiState.Busy("Yedek yazılıyor…")
        viewModelScope.launch {
            service.exportTo(uri)
                .onSuccess { _state.value = BackupUiState.Exported(it) }
                .onFailure { _state.value = BackupUiState.Failed(it.message ?: "Yedek yazılamadı.") }
        }
    }

    fun inspect(uri: String, fileName: String = uri.substringAfterLast('/')) {
        _state.value = BackupUiState.Busy("Dosya doğrulanıyor…")
        viewModelScope.launch {
            service.inspect(uri, fileName, CinethosBackupRepository.ImportMode.MERGE)
                .onSuccess {
                    _state.value = BackupUiState.Preview(
                        preview = it,
                        uri = uri,
                        fileName = fileName,
                        mode = CinethosBackupRepository.ImportMode.MERGE
                    )
                }
                .onFailure { _state.value = BackupUiState.Failed(it.message ?: "Dosya okunamadı.") }
        }
    }

    fun changeMode(mode: CinethosBackupRepository.ImportMode) {
        val current = _state.value as? BackupUiState.Preview ?: return
        _state.value = BackupUiState.Busy("Önizleme güncelleniyor…")
        viewModelScope.launch {
            service.inspect(current.uri, current.fileName, mode)
                .onSuccess {
                    _state.value = BackupUiState.Preview(it, current.uri, current.fileName, mode)
                }
                .onFailure { _state.value = BackupUiState.Failed(it.message ?: "Önizleme oluşturulamadı.") }
        }
    }

    /** REPLACE_ALL must pass through this explicit confirmation. */
    fun requestImport() {
        val current = _state.value as? BackupUiState.Preview ?: return
        if (current.mode == CinethosBackupRepository.ImportMode.REPLACE_ALL) {
            _destructiveDialog.value = true
        } else {
            applyImport(current)
        }
    }

    fun confirmDestructiveImport() {
        _destructiveDialog.value = false
        val current = _state.value as? BackupUiState.Preview ?: return
        applyImport(current)
    }

    fun dismissDestructiveDialog() {
        _destructiveDialog.value = false
    }

    fun reset() {
        _state.value = BackupUiState.Idle
    }

    private fun applyImport(previewState: BackupUiState.Preview) {
        _state.value = BackupUiState.Busy("İçe aktarılıyor…")
        viewModelScope.launch {
            service.import(previewState.uri, previewState.mode, confirmed = true)
                .onSuccess { _state.value = BackupUiState.Imported(it) }
                .onFailure { _state.value = BackupUiState.Failed(it.message ?: "İçe aktarma başarısız.") }
        }
    }

    class Factory(
        private val service: JsonBackupService,
        private val activeProfileId: () -> String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BackupViewModel(service, activeProfileId) as T
    }
}
