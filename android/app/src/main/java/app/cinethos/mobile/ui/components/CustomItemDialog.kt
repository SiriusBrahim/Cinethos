package app.cinethos.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.model.CustomItemDraft
import app.cinethos.mobile.ui.model.CustomItemError
import app.cinethos.mobile.ui.model.CustomItemField
import app.cinethos.mobile.ui.model.WatchStatus
import app.cinethos.mobile.ui.theme.Space

/**
 * HTML `AddCustomModal` karşılığı (native Compose).
 *
 * Doğrulama [CustomItemDraft.validate] içindedir; dialog/form yalnızca sonucu
 * gösterir ve geçerli taslağı üst katmana iletir. Hata durumunda hiçbir şey
 * yazılmaz; "İptal" hiçbir veri değiştirmez.
 */
@Composable
fun CustomItemDialog(
    initial: CustomItemDraft = CustomItemDraft(),
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (CustomItemDraft) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("custom_item_dialog"),
        title = { Text(if (isEditing) "Özel içeriği düzenle" else "Özel içerik ekle") },
        text = {
            CustomItemForm(
                initial = initial,
                isEditing = isEditing,
                onCancel = onDismiss,
                onSave = onSave,
                modifier = Modifier.heightIn(max = 460.dp)
            )
        },
        confirmButton = {},
        dismissButton = {}
    )
}

/**
 * Diyalogdan bağımsız form gövdesi: modal animasyonu olmadan test edilebilir
 * ve aynı alanlar başka bir kabukta (ör. tam ekran) yeniden kullanılabilir.
 */
@Composable
fun CustomItemForm(
    initial: CustomItemDraft = CustomItemDraft(),
    isEditing: Boolean = false,
    onCancel: () -> Unit,
    onSave: (CustomItemDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var errors by remember { mutableStateOf(emptyList<CustomItemError>()) }

    fun errorFor(field: CustomItemField): String? =
        errors.firstOrNull { it.field == field }?.message

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .testTag("custom_item_form"),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(
            "TMDB kataloğunda bulamadığın içeriği kendi listenize ekleyin.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = draft.title,
            onValueChange = { draft = draft.copy(title = it.take(120)) },
            label = { Text("Başlık") },
            singleLine = true,
            isError = errorFor(CustomItemField.TITLE) != null,
            supportingText = errorFor(CustomItemField.TITLE)?.let { { Text(it) } },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_title_field")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            FilterPill(
                "Film",
                draft.mediaType == "movie",
                onClick = { draft = draft.copy(mediaType = "movie") },
                modifier = Modifier.testTag("custom_type_movie")
            )
            FilterPill(
                "Dizi",
                draft.mediaType == "tv",
                onClick = { draft = draft.copy(mediaType = "tv") },
                modifier = Modifier.testTag("custom_type_tv")
            )
        }
        OutlinedTextField(
            value = draft.year,
            onValueChange = { draft = draft.copy(year = it.filter(Char::isDigit).take(4)) },
            label = { Text("Yıl (isteğe bağlı)") },
            singleLine = true,
            isError = errorFor(CustomItemField.YEAR) != null,
            supportingText = errorFor(CustomItemField.YEAR)?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_year_field")
        )
        OutlinedTextField(
            value = draft.rating,
            onValueChange = { draft = draft.copy(rating = it.take(4)) },
            label = { Text("TMDB puanı (0–10, isteğe bağlı)") },
            singleLine = true,
            isError = errorFor(CustomItemField.RATING) != null,
            supportingText = errorFor(CustomItemField.RATING)?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_rating_field")
        )
        OutlinedTextField(
            value = draft.posterUrl,
            onValueChange = { draft = draft.copy(posterUrl = it.trim()) },
            label = { Text("Poster adresi (https, isteğe bağlı)") },
            singleLine = true,
            isError = errorFor(CustomItemField.POSTER) != null,
            supportingText = errorFor(CustomItemField.POSTER)?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_poster_field")
        )
        Text("İzleme durumu", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            WatchStatus.trackable.forEach { status ->
                FilterPill(
                    WatchStatus.label(status),
                    draft.status == status,
                    onClick = { draft = draft.copy(status = status) },
                    modifier = Modifier.testTag("custom_status_$status")
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = Space.sm),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("custom_item_cancel")
            ) { Text("İptal") }
            TextButton(
                onClick = {
                    val validation = draft.validate()
                    errors = validation
                    if (validation.isEmpty()) onSave(draft)
                },
                modifier = Modifier.testTag("custom_item_save")
            ) { Text(if (isEditing) "Kaydet" else "Listeme ekle") }
        }
    }
}
