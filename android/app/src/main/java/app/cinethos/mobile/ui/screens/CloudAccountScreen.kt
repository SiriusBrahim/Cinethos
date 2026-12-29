package app.cinethos.mobile.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.data.cloud.CloudAccountGateway
import app.cinethos.mobile.data.cloud.CloudAccountSnapshot
import app.cinethos.mobile.data.cloud.CloudSyncConflict
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.ui.components.ErrorPanel
import app.cinethos.mobile.ui.components.FilterPill
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.theme.Space
import kotlinx.coroutines.launch

@Composable
fun CloudAccountScreen(
    gateway: CloudAccountGateway,
    profiles: List<ProfileEntity>,
    activeProfileId: String?,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf(CloudAccountSnapshot()) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var signUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pendingVerificationEmail by remember { mutableStateOf<String?>(null) }
    var remoteProfiles by remember { mutableStateOf<List<app.cinethos.mobile.data.cloud.CloudRemoteProfile>>(emptyList()) }
    var remoteScanned by remember { mutableStateOf(false) }

    suspend fun refresh() {
        runCatching { gateway.snapshot() }
            .onSuccess { snapshot = it; loaded = true }
            .onFailure { error = it.message ?: "Bulut durumu okunamadı."; loaded = true }
    }

    fun launchAction(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            error = null
            runCatching { block() }
                .onFailure { error = it.message ?: "İşlem tamamlanamadı." }
            refresh()
            busy = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(
        modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("cloud_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                Text("Bulut hesabı", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Supabase hesabı isteğe bağlıdır. Yerel kütüphanen Room'da kalır; bulut yalnızca senkronizasyon kopyasıdır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!loaded) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(Space.lg),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("  Durum okunuyor…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (!snapshot.configured) {
            item {
                NoticeCard(
                    title = "Bulut bağlantısı yapılandırılmadı",
                    message = "SUPABASE_URL ve SUPABASE_ANON_KEY tanımlanmadan hesap ve senkronizasyon kapalı kalır. Yerel kullanım, yedekleme ve tüm kütüphane işlemleri etkilenmez.",
                    modifier = Modifier
                        .padding(horizontal = Space.lg, vertical = Space.md)
                        .testTag("cloud_not_configured")
                )
            }
        } else if (!snapshot.signedIn) {
            item {
                SectionHeader(
                    title = if (signUpMode) "Hesap oluştur" else "Giriş yap",
                    subtitle = "E-posta ve parola doğrudan Supabase Auth'a gönderilir.",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
            }
            item {
                Row(
                    Modifier.padding(horizontal = Space.lg, vertical = Space.xs),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    FilterPill(
                        label = "Giriş",
                        selected = !signUpMode,
                        onClick = { signUpMode = false; error = null; message = null }
                    )
                    FilterPill(
                        label = "Hesap oluştur",
                        selected = signUpMode,
                        onClick = { signUpMode = true; error = null; message = null },
                        modifier = Modifier.testTag("cloud_sign_up_tab")
                    )
                }
            }
            item {
                Surface(
                    modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(Space.lg)) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it.trim(); error = null },
                            label = { Text("E-posta") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_email_field")
                        )
                        Spacer(Modifier.height(Space.sm))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it.take(128); error = null },
                            label = { Text("Parola") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_password_field")
                        )
                        Spacer(Modifier.height(Space.md))
                        Button(
                            onClick = {
                                val currentEmail = email.trim()
                                val currentPassword = password
                                launchAction {
                                    if (signUpMode) {
                                        val result = gateway.signUp(currentEmail, currentPassword)
                                        if (result.emailVerificationRequired) {
                                            pendingVerificationEmail = currentEmail
                                            message = if (result.session == null) {
                                                "Doğrulama e-postası gönderildi. E-postanı doğruladıktan sonra giriş yapabilirsin."
                                            } else {
                                                "Hesap oluşturuldu. E-posta doğrulaması tamamlanana kadar bazı işlemler sınırlı olabilir."
                                            }
                                        } else {
                                            message = "Hesap oluşturuldu ve giriş yapıldı."
                                        }
                                    } else {
                                        gateway.signIn(currentEmail, currentPassword)
                                        password = ""
                                        message = "Giriş yapıldı."
                                    }
                                }
                            },
                            enabled = !busy && email.isNotBlank() && password.length >= 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag(if (signUpMode) "cloud_sign_up_button" else "cloud_sign_in_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                when {
                                    busy -> "İşleniyor…"
                                    signUpMode -> "Hesap oluştur"
                                    else -> "Giriş yap"
                                }
                            )
                        }
                        TextButton(
                            onClick = {
                                launchAction {
                                    gateway.requestPasswordReset(email.trim())
                                    message = "E-posta adresin kayıtlıysa parola sıfırlama bağlantısı gönderildi."
                                }
                            },
                            enabled = !busy && email.isNotBlank(),
                            modifier = Modifier.testTag("cloud_reset_password_button")
                        ) { Text("Parolamı unuttum") }
                        pendingVerificationEmail?.let { pendingEmail ->
                            TextButton(
                                onClick = {
                                    launchAction {
                                        gateway.resendVerification(pendingEmail)
                                        message = "Doğrulama e-postası yeniden gönderildi."
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.testTag("cloud_resend_verification_button")
                            ) { Text("Doğrulama e-postasını yeniden gönder") }
                        }
                    }
                }
            }
        } else {
            item {
                SectionHeader(
                    title = "Oturum",
                    subtitle = "Oturum belirteçleri Android Keystore destekli şifreli depoda tutulur.",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
            }
            item {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = Space.lg)
                        .fillMaxWidth()
                        .testTag("cloud_account_status"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(Modifier.padding(Space.lg)) {
                        Text("Giriş yapıldı", style = MaterialTheme.typography.titleMedium)
                        Text(
                            snapshot.email ?: "E-posta bilgisi yok",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(Space.sm))
                        Text(
                            "Son başarılı eşitleme: ${snapshot.lastSyncAt ?: "henüz yok"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Bekleyen işlem: ${snapshot.pendingCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (snapshot.pendingCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (snapshot.conflicts.isNotEmpty()) {
                            Text(
                                "Çakışma: ${snapshot.conflicts.size} — otomatik seçim yapılmaz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("cloud_conflict_summary")
                            )
                        }
                        if (snapshot.lastError != null) {
                            Spacer(Modifier.height(Space.sm))
                            Text(
                                "Son hata: ${snapshot.lastError}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(Space.md))
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                            Button(
                                onClick = {
                                    launchAction {
                                        val report = gateway.sync()
                                        when {
                                            report.skippedBusy -> Unit
                                            report.ok && report.conflicts.isNotEmpty() ->
                                                message = "${report.pushed} gönderildi, ${report.pulled} alındı; ${report.conflicts.size} çakışma karar bekliyor."
                                            report.ok ->
                                                message = "${report.pushed} gönderildi, ${report.pulled} alındı."
                                            else -> error = report.error ?: "Eşitleme tamamlanamadı."
                                        }
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cloud_sync_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(if (busy) "Eşitleniyor…" else "Şimdi eşitle") }
                            OutlinedButton(
                                onClick = {
                                    launchAction {
                                        gateway.signOut()
                                        password = ""
                                        message = "Güvenli çıkış yapıldı. Yerel verilerin korunur."
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cloud_sign_out_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Çıkış") }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Eşitlenecek profiller",
                    subtitle = "Hesaba bağlanan profiller bu cihazdan yüklenir. Diğer yerel profiller hesaba karışmaz.",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
            }
            if (profiles.isEmpty()) {
                item {
                    NoticeCard(
                        title = "Yerel profil yok",
                        message = "Önce bir yerel profil oluştur; ardından onu bu hesaba bağlayabilirsin.",
                        modifier = Modifier.padding(horizontal = Space.lg)
                    )
                }
            } else {
                item {
                    Surface(
                        modifier = Modifier.padding(horizontal = Space.lg),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column {
                            profiles.forEachIndexed { index, profile ->
                                val linked = profile.profileId in snapshot.linkedProfileIds
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Space.lg, vertical = Space.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            profile.name + if (profile.profileId == activeProfileId) " (aktif)" else "",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            if (linked) "Hesaba bağlı" else "Yalnızca bu cihazda",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = linked,
                                        enabled = !busy,
                                        onCheckedChange = { checked ->
                                            launchAction {
                                                gateway.setProfileLinked(profile.profileId, checked)
                                                message = if (checked) "Profil hesaba bağlandı." else "Profil hesap bağlantısı kaldırıldı."
                                            }
                                        },
                                        modifier = Modifier.testTag("cloud_profile_${profile.profileId}")
                                    )
                                }
                                if (index < profiles.lastIndex) {
                                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Diğer cihazlardaki profiller",
                    subtitle = "Uzak profiller kendiliğinden içe alınmaz. İçe almak için açıkça seç.",
                    modifier = Modifier.padding(horizontal = Space.lg)
                )
            }
            item {
                Row(Modifier.padding(horizontal = Space.lg, vertical = Space.xs)) {
                    OutlinedButton(
                        onClick = {
                            launchAction {
                                remoteProfiles = gateway.discoverRemoteProfiles()
                                remoteScanned = true
                                if (remoteProfiles.isEmpty()) message = "Bu cihazda olmayan uzak profil bulunamadı."
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.testTag("cloud_discover_remote"),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Uzak profilleri tara") }
                }
            }
            if (remoteScanned && remoteProfiles.isEmpty()) {
                item {
                    NoticeCard(
                        title = "Uzak profil yok",
                        message = "Hesaba ait, bu cihazda bulunmayan bir profil yok.",
                        modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.xs)
                    )
                }
            }
            remoteProfiles.forEach { remote ->
                item(key = "remote_profile_${remote.profileId}") {
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = Space.lg, vertical = Space.xs)
                            .fillMaxWidth()
                            .testTag("cloud_remote_${remote.profileId}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            Modifier.padding(Space.lg),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(remote.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Sunucuda kayıtlı · ${remote.updatedAt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    launchAction {
                                        val report = gateway.importRemoteProfile(remote.profileId)
                                        if (report.ok) {
                                            remoteProfiles = remoteProfiles.filterNot { it.profileId == remote.profileId }
                                            message = "${remote.name} içe alındı ve hesaba bağlandı."
                                        } else {
                                            error = report.error ?: "Profil içe alınamadı."
                                        }
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.testTag("cloud_import_remote_${remote.profileId}"),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("İçe al") }
                        }
                    }
                }
            }

            if (snapshot.conflicts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Çakışmalar",
                        subtitle = "Aynı kayıt iki tarafta farklı değişti. Karar senin; otomatik ezme yok.",
                        modifier = Modifier.padding(horizontal = Space.lg)
                    )
                }
                snapshot.conflicts.forEach { conflict ->
                    item(key = "conflict_${conflict.id}") {
                        ConflictCard(
                            conflict = conflict,
                            busy = busy,
                            onKeepLocal = {
                                launchAction {
                                    val report = gateway.resolveConflict(conflict.id, keepLocal = true)
                                    if (report.ok) message = "Yerel sürüm korundu ve buluta gönderildi."
                                    else error = report.error ?: "Çakışma çözülemedi."
                                }
                            },
                            onUseRemote = {
                                launchAction {
                                    val report = gateway.resolveConflict(conflict.id, keepLocal = false)
                                    if (report.ok) message = "Sunucu sürümü yerel veriye uygulandı."
                                    else error = report.error ?: "Çakışma çözülemedi."
                                }
                            }
                        )
                    }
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
                    title = "Bilgi",
                    message = it,
                    modifier = Modifier
                        .padding(horizontal = Space.lg, vertical = Space.sm)
                        .testTag("cloud_message")
                )
            }
        }
    }
}

@Composable
private fun ConflictCard(
    conflict: CloudSyncConflict,
    busy: Boolean,
    onKeepLocal: () -> Unit,
    onUseRemote: () -> Unit
) {
    Surface(
        modifier = Modifier
            .padding(horizontal = Space.lg, vertical = Space.xs)
            .fillMaxWidth()
            .testTag("cloud_conflict_${conflict.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(Space.lg)) {
            Text(
                if (conflict.reason == "deleted-remotely-but-edited-locally") {
                    "Sunucuda silinmiş, bu cihazda düzenlenmiş"
                } else {
                    "İki tarafta da değişmiş"
                },
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "Kayıt: ${conflict.id}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Yerel: ${if (conflict.local?.deletedAt != null) "silinmiş" else conflict.local?.updatedAt ?: "yok"} · " +
                    "Sunucu: ${if (conflict.remote.deletedAt != null) "silinmiş" else conflict.remote.updatedAt}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (conflict.local != null) {
                    OutlinedButton(
                        onClick = onKeepLocal,
                        enabled = !busy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_resolve_local_${conflict.id}")
                    ) { Text("Yereli koru") }
                }
                Button(
                    onClick = onUseRemote,
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cloud_resolve_remote_${conflict.id}")
                ) { Text("Sunucuyu kullan") }
            }
        }
    }
}
