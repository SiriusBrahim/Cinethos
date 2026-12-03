package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.ProfileAvatar
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SettingRow
import app.cinethos.mobile.ui.components.StatusPill
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun ProfileScreen(
    profiles: List<ProfileEntity>,
    activeProfileId: String?,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    catalogConfigured: Boolean,
    itemCount: Int,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: suspend (String) -> Result<Unit>,
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.lg
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val activeProfile = profiles.firstOrNull { it.profileId == activeProfileId }
        ?: profiles.firstOrNull()

    LazyColumn(
        modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = horizontalPadding, vertical = Space.md)) {
                Text("Profil", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "İzleme listelerin, puanların ve tercihlerin profile özeldir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeProfile != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = Space.md),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        Modifier.padding(Space.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(activeProfile.name, active = true, size = 56.dp)
                        Spacer(Modifier.width(Space.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                activeProfile.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$itemCount kayıt · aktif profil",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                "Aktif",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Profiller",
                subtitle = "${profiles.size} yerel profil",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }

        items(profiles, key = { it.profileId }) { profile ->
            val selected = profile.profileId == activeProfileId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 3.dp)
                    .clickable { onSelectProfile(profile.profileId) }
                    .testTag("profile_row_${profile.profileId}"),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            ) {
                Row(
                    Modifier.padding(horizontal = Space.md, vertical = Space.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(profile.name, active = selected)
                    Spacer(Modifier.width(Space.md))
                    Text(
                        profile.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected) {
                        Text(
                            "Aktif",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = Space.md)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) { Text("＋ Yeni profil oluştur") }
        }

        item {
            SectionHeader(
                title = "Görünüm",
                subtitle = "Tema tüm ekranlara anında uygulanır.",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }
        item {
            Column(Modifier.padding(horizontal = horizontalPadding)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterPill(
                            label = mode.label,
                            selected = themeMode == mode,
                            onClick = { onThemeMode(mode) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Uygulama",
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = horizontalPadding),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column {
                    SettingRow(
                        title = "Veri ve yedekleme",
                        subtitle = "JSON yedeği al, geri yükle veya birleştir",
                        onClick = onOpenBackup,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
                    )
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(
                        title = "Uygulama ayarları",
                        subtitle = if (catalogConfigured) "Katalog bağlı" else "TMDB yapılandırılmadı",
                        onClick = onOpenSettings,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
                    )
                }
            }
        }

        item {
            Text(
                "Cinethos yerel öncelikli çalışır. Profiller bu cihazda saklanır; bulut hesabı isteğe bağlıdır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = Space.lg)
            )
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = onCreateProfile
        )
    }
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        modifier = Modifier.testTag("create_profile_dialog"),
        title = { Text("Yeni profil") },
        text = {
            Column {
                Text(
                    "Her profilin kendi izleme listesi, puanları ve gizleme tercihleri olur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text("Profil adı") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_field")
                )
                error?.let {
                    Spacer(Modifier.height(Space.xs))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && !submitting,
                onClick = {
                    submitting = true
                    scope.launch {
                        onCreate(name)
                            .onSuccess {
                                submitting = false
                                onDismiss()
                            }
                            .onFailure {
                                submitting = false
                                error = it.message ?: "Profil oluşturulamadı."
                            }
                    }
                }
            ) { Text(if (submitting) "Oluşturuluyor…" else "Oluştur") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) { Text("Vazgeç") }
        }
    )
}
