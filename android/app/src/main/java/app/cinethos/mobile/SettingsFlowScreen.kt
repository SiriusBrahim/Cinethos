package app.cinethos.mobile

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

import androidx.activity.compose.BackHandler
import app.cinethos.mobile.about.rememberReducedMotion
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SETTINGS_PREFS_NAME = "cinethos_settings"
private fun android.content.Context.settingsPrefs() =
    getSharedPreferences(SETTINGS_PREFS_NAME, android.content.Context.MODE_PRIVATE)

private fun android.content.Context.areNotificationsAllowed(): Boolean {
    if (Build.VERSION.SDK_INT >= 33) {
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    if (Build.VERSION.SDK_INT >= 24) {
        return getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }
    return true
}

private fun android.content.Context.openNotificationSettings() {
    val intent = if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    }
    startActivity(intent)
}

private enum class SettingsSubRoute { MAIN, PROFILE, CONNECTIONS, SECURITY, PRIVACY, DATA, PERMISSIONS }
private enum class SettingsPicker { NONE, LANGUAGE, POSTER, DIVERSITY }

@Immutable
private data class SettingsPalette(
    val isDark: Boolean,
    val background: Color, val elevated: Color, val card: Color, val surface: Color,
    val accent: Color, val accentMuted: Color, val onAccent: Color, val neon: Color, val success: Color, val warning: Color,
    val primary: Color, val secondary: Color, val border: Color
)

private fun settingsPalette(palette: CinethosPalette): SettingsPalette = SettingsPalette(
    isDark = palette.isDark,
    background = palette.background,
    elevated = palette.backgroundElevated,
    card = palette.cardSurface,
    surface = palette.surface,
    accent = palette.accent,
    accentMuted = palette.accentMuted,
    onAccent = palette.onAccent,
    neon = palette.accent,
    success = palette.success,
    warning = palette.warning,
    primary = palette.textPrimary,
    secondary = palette.textSecondary,
    border = palette.divider
)

private val LocalCinethosSettingsPalette = staticCompositionLocalOf {
    settingsPalette(resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true))
}

private data class SettingsService(val id: String, val name: String, val description: String, val enabled: Boolean)
private data class SettingsSession(val id: String, val device: String, val meta: String, val current: Boolean)

@Composable
internal fun CinethosSettingsFlow(
    back: () -> Unit,
    profileDisplayName: String,
    profileHandle: String,
    profileBio: String,
    onProfilePreviewUpdated: (String, String, String) -> Unit,
    themeSettings: CinethosThemeSettings,
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit,
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.settingsPrefs() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var route by remember { mutableStateOf(SettingsSubRoute.MAIN) }
    var language by remember { mutableStateOf(preferences.getString("language", "Türkçe") ?: "Türkçe") }
    var poster by remember { mutableStateOf(preferences.getString("poster", "Yüksek") ?: "Yüksek") }
    var reminders by remember { mutableStateOf(preferences.getBoolean("reminders", true)) }
    var alerts by remember { mutableStateOf(preferences.getBoolean("alerts", true)) }
    var digest by remember { mutableStateOf(preferences.getBoolean("digest", true)) }
    var trailers by remember { mutableStateOf(preferences.getBoolean("trailers", true)) }
    var previewAudio by remember { mutableStateOf(preferences.getBoolean("preview_audio", false)) }
    var diversity by remember { mutableStateOf(preferences.getString("diversity", "Dengeli") ?: "Dengeli") }
    var name by remember(profileDisplayName) { mutableStateOf(profileDisplayName) }
    var handle by remember(profileHandle) { mutableStateOf(profileHandle) }
    var bio by remember(profileBio) { mutableStateOf(profileBio) }
    var services by remember { mutableStateOf(listOf(
        SettingsService("cloud", "Bulut Eşitleme", "Görsel önizleme — bağlantı aktif değil", true),
        SettingsService("letterboxd", "Letterboxd", "Görsel önizleme — bağlantı aktif değil", false),
        SettingsService("tmdb", "TMDB", "Görsel önizleme — bağlantı aktif değil", true)
    )) }
    var appLock by remember { mutableStateOf(false) }
    val sessions = remember { listOf(SettingsSession("s1", "Mevcut cihaz (Örnek)", "Salt okunur prototip kaydı", true), SettingsSession("s2", "Diğer oturum (Örnek)", "Salt okunur prototip kaydı", false)) }
    var personalized by remember { mutableStateOf(preferences.getBoolean("personalized", true)) }
    var semantic by remember { mutableStateOf(preferences.getBoolean("semantic", true)) }
    var backgroundNetwork by remember { mutableStateOf(preferences.getBoolean("background_network", true)) }
    var notificationEnabled by remember { mutableStateOf(context.areNotificationsAllowed()) }
    var notice by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationEnabled = context.areNotificationsAllowed()
        if (!granted) notice = "Bildirim izni verilmedi. İzni daha sonra cihaz ayarlarından açabilirsin."
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) notificationEnabled = context.areNotificationsAllowed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val palette = settingsPalette(LocalCinethosPalette.current)
    val reducedMotion = rememberReducedMotion()

    if (!LocalInspectionMode.current) BackHandler(route != SettingsSubRoute.MAIN) { route = SettingsSubRoute.MAIN }

    CompositionLocalProvider(LocalCinethosSettingsPalette provides palette) {
        MaterialTheme(
            colorScheme = if (palette.isDark) darkColorScheme(primary = palette.accent, background = palette.background, surface = palette.elevated, onPrimary = palette.onAccent, onBackground = palette.primary, onSurface = palette.primary)
            else lightColorScheme(primary = palette.accent, background = palette.background, surface = palette.elevated, onPrimary = palette.onAccent, onBackground = palette.primary, onSurface = palette.primary),
            typography = CinethosMaterialTypography
        ) {
            Surface(modifier.fillMaxSize(), color = palette.background) {
                CinethosResponsiveRoot(
                    modifier = Modifier.fillMaxSize().testTag("screen-settings"),
                    maxContentWidth = CinethosLayout.SettingsMaxWidth
                ) { _ ->
                AnimatedContent(route, transitionSpec = { fadeIn(tween(if (reducedMotion) 0 else 180)) togetherWith fadeOut(tween(if (reducedMotion) 0 else 140)) }, label = "SettingsNavigation") { page ->
                    when (page) {
                        SettingsSubRoute.MAIN -> SettingsMain(
                            themeSettings, onAppearanceModeChange, onAccentPaletteChange,
                            language, poster, reminders, alerts, digest, trailers, previewAudio, diversity,
                            onLanguage = { language = it; preferences.edit().putString("language", it).apply(); notice = "Dil tercihin kaydedildi. Uygulamanın tüm metinlerinin çevrilmesi henüz tamamlanmadı." },
                            onPoster = { poster = it; preferences.edit().putString("poster", it).apply() },
                            onReminders = { reminders = it; preferences.edit().putBoolean("reminders", it).apply() },
                            onAlerts = { alerts = it; preferences.edit().putBoolean("alerts", it).apply() },
                            onDigest = { digest = it; preferences.edit().putBoolean("digest", it).apply() },
                            onTrailers = { trailers = it; preferences.edit().putBoolean("trailers", it).apply() },
                            onAudio = { previewAudio = it; preferences.edit().putBoolean("preview_audio", it).apply() },
                            onDiversity = { diversity = it; preferences.edit().putString("diversity", it).apply() },
                            onNavigate = { route = it }, back = back
                        )
                        SettingsSubRoute.PROFILE -> SettingsProfile(name, handle, bio, { route = SettingsSubRoute.MAIN }) { n, h, b ->
                            name = n
                            handle = h
                            bio = b
                            onProfilePreviewUpdated(n, h, b)
                            notice = "Profil önizlemesi güncellendi. Bu bilgiler yalnızca prototip oturumu boyunca geçerlidir; gerçek hesap kaydı yapılmadı."
                        }
                        SettingsSubRoute.CONNECTIONS -> SettingsConnections(services, { route = SettingsSubRoute.MAIN }) { id -> services = services.map { if (it.id == id) it.copy(enabled = !it.enabled) else it } }
                        SettingsSubRoute.SECURITY -> SettingsSecurity(appLock, sessions, { route = SettingsSubRoute.MAIN }, { appLock = it }) { notice = it }
                        SettingsSubRoute.PRIVACY -> SettingsSimplePage("Gizlilik politikası", "Taslak ekran — doğrulanmış metin değil", { route = SettingsSubRoute.MAIN }) {
                            SettingsBadge("Taslak")
                            SettingsBody("Cinethos'un nihai gizlilik politikası henüz yayınlanmamıştır. Veri saklama, eşitleme ve hesap yönetimi esasları veri mimarisi kesinleştiğinde bu ekrana eklenecektir.")
                        }
                        SettingsSubRoute.DATA -> SettingsSimplePage("Kişisel verilerin kullanımı", "Bağımsız öneri ve analiz tercihleri", { route = SettingsSubRoute.MAIN }) {
                            SettingsSwitch("Kişiselleştirilmiş öneriler", "Tercih kaydedilir; öneri motoruna bağlantı aşamalı yapılacak", personalized, { personalized = it; preferences.edit().putBoolean("personalized", it).apply() })
                            SettingsDivider()
                            SettingsSwitch("Semantik zevk analizi", "Tercih kaydedilir; analiz motoruna bağlantı henüz yok", semantic, { semantic = it; preferences.edit().putBoolean("semantic", it).apply() })
                        }
                        SettingsSubRoute.PERMISSIONS -> SettingsSimplePage("İzin ve bildirim tercihleri", "Android izin durumu ve uygulama tercihleri", { route = SettingsSubRoute.MAIN }) {
                            SettingsSection("ANDROID SİSTEM İZNİ", Icons.Rounded.Lock)
                            SettingsSwitch(
                                "Bildirim izni",
                                if (notificationEnabled) "Android tarafından izin verildi" else "Android bildirim izni kapalı",
                                notificationEnabled,
                                { requested ->
                                    if (!requested) {
                                        context.openNotificationSettings()
                                    } else if (Build.VERSION.SDK_INT >= 33) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        context.openNotificationSettings()
                                    }
                                }
                            )
                            SettingsBody("Bu anahtar gerçek Android bildirim izninin durumunu gösterir. Uygulama içi hatırlatıcı tercihleri ayrıca yönetilir.")
                            SettingsDivider()
                            SettingsSection("UYGULAMA İÇİ TERCİH", Icons.Rounded.Settings)
                            SettingsSwitch("Arka plan ağ erişimi tercihi", "Kaydedilen tercih; Android ağ trafiğini kısıtlamaz", backgroundNetwork, { backgroundNetwork = it; preferences.edit().putBoolean("background_network", it).apply() })
                            Button(onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                context.startActivity(intent)
                            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Android uygulama ayarlarını aç") }
                        }
                    }
                }
                notice?.let { message ->
                    val palette = LocalCinethosPalette.current
                    AlertDialog(
                        onDismissRequest = { notice = null },
                        containerColor = palette.backgroundElevated,
                        titleContentColor = palette.textPrimary,
                        textContentColor = palette.textSecondary,
                        title = { Text("Bilgi", style = CinethosTypography.TitleMedium) },
                        text = { Text(message) },
                        confirmButton = {
                            TextButton(onClick = { notice = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Tamam", color = palette.accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun SettingsMain(
    themeSettings: CinethosThemeSettings,
    onAppearanceModeChange: (CinethosAppearanceMode) -> Unit,
    onAccentPaletteChange: (CinethosAccentPalette) -> Unit,
    language: String, poster: String, reminders: Boolean, alerts: Boolean, digest: Boolean,
    trailers: Boolean, audio: Boolean, diversity: String,
    onLanguage:(String)->Unit, onPoster:(String)->Unit,
    onReminders:(Boolean)->Unit, onAlerts:(Boolean)->Unit, onDigest:(Boolean)->Unit, onTrailers:(Boolean)->Unit, onAudio:(Boolean)->Unit,
    onDiversity:(String)->Unit, onNavigate:(SettingsSubRoute)->Unit, back:()->Unit
) {
    val p = LocalCinethosSettingsPalette.current
    var picker by remember { mutableStateOf(SettingsPicker.NONE) }
    LazyColumn(Modifier.fillMaxSize().background(p.background), contentPadding = PaddingValues(top=18.dp,bottom=32.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("Ayarlar","Cinethos hesap ve deneyim tercihleri",back,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsSection("HESAP VE GÜVENLİK",Icons.Rounded.Person,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
            SettingsAction("Profil bilgileri","Temsilî profil verisi (prototip)",null) { onNavigate(SettingsSubRoute.PROFILE) }; SettingsDivider()
            SettingsAction("Hesap bağlantısı","Görsel önizleme — gerçek bağlantı yok","Önizleme") { onNavigate(SettingsSubRoute.CONNECTIONS) }; SettingsDivider()
            SettingsAction("Güvenlik ve oturum","Prototip kilit önizlemesi ve oturum listesi",null) { onNavigate(SettingsSubRoute.SECURITY) }
        } }
        item { SettingsSection("GÖRÜNÜM VE DENEYİM",Icons.Rounded.Settings,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,10.dp) {
            Text("Görünüm modu",color=p.primary,style=CinethosTypography.CardTitle,fontWeight=FontWeight.Bold)
            Text("Seçim tüm uygulama kabuğuna uygulanır ve cihazda kalıcı saklanır.",color=p.secondary,style = CinethosTypography.Caption)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                SettingsThemeCard(CinethosAppearanceMode.SYSTEM,themeSettings.appearanceMode==CinethosAppearanceMode.SYSTEM,{onAppearanceModeChange(CinethosAppearanceMode.SYSTEM)},Modifier.weight(1f))
                SettingsThemeCard(CinethosAppearanceMode.LIGHT,themeSettings.appearanceMode==CinethosAppearanceMode.LIGHT,{onAppearanceModeChange(CinethosAppearanceMode.LIGHT)},Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                SettingsThemeCard(CinethosAppearanceMode.DARK,themeSettings.appearanceMode==CinethosAppearanceMode.DARK,{onAppearanceModeChange(CinethosAppearanceMode.DARK)},Modifier.weight(1f))
                SettingsThemeCard(CinethosAppearanceMode.OLED,themeSettings.appearanceMode==CinethosAppearanceMode.OLED,{onAppearanceModeChange(CinethosAppearanceMode.OLED)},Modifier.weight(1f))
            }
            SettingsDivider()
            Text("Vurgu rengi",color=p.primary,style=CinethosTypography.CardTitle,fontWeight=FontWeight.Bold)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                SettingsAccentCard(CinethosAccentPalette.MIDNIGHT_VIOLET,themeSettings.accentPalette==CinethosAccentPalette.MIDNIGHT_VIOLET,{onAccentPaletteChange(CinethosAccentPalette.MIDNIGHT_VIOLET)},Modifier.weight(1f))
                SettingsAccentCard(CinethosAccentPalette.AURORA_TEAL,themeSettings.accentPalette==CinethosAccentPalette.AURORA_TEAL,{onAccentPaletteChange(CinethosAccentPalette.AURORA_TEAL)},Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                SettingsAccentCard(CinethosAccentPalette.FESTIVAL_GOLD,themeSettings.accentPalette==CinethosAccentPalette.FESTIVAL_GOLD,{onAccentPaletteChange(CinethosAccentPalette.FESTIVAL_GOLD)},Modifier.weight(1f))
                SettingsAccentCard(CinethosAccentPalette.EMBER_ROSE,themeSettings.accentPalette==CinethosAccentPalette.EMBER_ROSE,{onAccentPaletteChange(CinethosAccentPalette.EMBER_ROSE)},Modifier.weight(1f))
            }
        } }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) { SettingsAction("Uygulama dili","Tercih kaydedilir; tam yerelleştirme henüz bağlı değil",language) { picker=SettingsPicker.LANGUAGE } } }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) { SettingsAction("Poster kalitesi","Tercih kaydedilir; görsel yükleyiciye henüz bağlı değil",poster) { picker=SettingsPicker.POSTER } } }
        item { SettingsSection("BİLDİRİMLER",Icons.Rounded.Notifications,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,12.dp) {
            SettingsSwitch("İzleme hatırlatıcıları",if(reminders)"Tercih açık" else "Tercih kapalı",reminders,onReminders); SettingsBody("Tercih kalıcı kaydedilir; zamanlanmış hatırlatıcı altyapısı henüz bağlı değil."); SettingsDivider()
            SettingsSwitch("Yeni öneri bildirimleri",if(alerts)"Tercih açık" else "Tercih kapalı",alerts,onAlerts); SettingsBody("Tercih kalıcı kaydedilir; öneri bildirimi gönderimi henüz bağlı değil."); SettingsDivider()
            SettingsSwitch("Haftalık zevk özeti",if(digest)"Tercih açık" else "Tercih kapalı",digest,onDigest); SettingsBody("Tercih kalıcı kaydedilir; haftalık özet zamanlayıcısı henüz bağlı değil.")
        } }
        item { SettingsSection("OYNATMA VE KEŞİF",Icons.Rounded.PlayArrow,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,12.dp) {
            SettingsSwitch("Fragman otomatik oynatma","Tercih kaydedilir; fragman oynatıcısına henüz bağlı değil",trailers,onTrailers); SettingsDivider()
            SettingsSwitch("Önizleme sesi","Tercih kaydedilir; önizleme oynatıcısına henüz bağlı değil",audio,onAudio)
        } }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) { SettingsAction("Öneri çeşitliliği","Tercih kaydedilir; öneri motoruna henüz bağlı değil",diversity) { picker=SettingsPicker.DIVERSITY } } }
        item { SettingsSection("GİZLİLİK VE VERİ TERCİHLERİ",Icons.Rounded.Lock,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
            SettingsAction("Kişisel verilerin kullanımı","Kişiselleştirme ve semantik zevk analizi",null) { onNavigate(SettingsSubRoute.DATA) }; SettingsDivider()
            SettingsAction("Gizlilik politikası","Taslak ekran (doğrulanmış metin değil)","Taslak") { onNavigate(SettingsSubRoute.PRIVACY) }; SettingsDivider()
            SettingsAction("İzin ve bildirim tercihleri","Sistem izinleri ve uygulama içi tercihler",null) { onNavigate(SettingsSubRoute.PERMISSIONS) }
        } }
        item { Text("Tercihler bu cihazda kalıcı saklanır. Bazı seçenekler ilgili özellik altyapısı tamamlandığında etkin davranış kazanacaktır. Uygulama bilgileri Hakkında'da, yedekleme/önbellek İşlem Merkezi'ndedir.",color=p.secondary,style = CinethosTypography.Caption,modifier=Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal,vertical=4.dp)) }
    }
    val options = when(picker) { SettingsPicker.LANGUAGE -> listOf("Türkçe","English"); SettingsPicker.POSTER -> listOf("Standart","Yüksek"); SettingsPicker.DIVERSITY -> listOf("Benzer","Dengeli","Keşif"); else -> emptyList() }
    if (picker != SettingsPicker.NONE) SettingsPickerDialog(
        when(picker) { SettingsPicker.LANGUAGE -> "Uygulama dili (önizleme)"; SettingsPicker.POSTER -> "Poster kalitesi"; else -> "Öneri çeşitliliği" },
        options, when(picker) { SettingsPicker.LANGUAGE -> language; SettingsPicker.POSTER -> poster; else -> diversity },
        { value -> when(picker) { SettingsPicker.LANGUAGE -> onLanguage(value); SettingsPicker.POSTER -> onPoster(value); SettingsPicker.DIVERSITY -> onDiversity(value); else -> Unit }; picker=SettingsPicker.NONE },
        { picker=SettingsPicker.NONE }
    )
}

@Composable private fun SettingsProfile(name:String,handle:String,bio:String,back:()->Unit,save:(String,String,String)->Unit) {
    val p=LocalCinethosSettingsPalette.current
    var n by remember(name){mutableStateOf(name)}; var h by remember(handle){mutableStateOf(handle)}; var b by remember(bio){mutableStateOf(bio)}
    LazyColumn(Modifier.fillMaxSize().background(p.background),contentPadding=PaddingValues(top=18.dp,bottom=32.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("Profil bilgileri","Temsilî profil durumu",back,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),16.dp,8.dp) { SettingsBadge("Temsilî prototip veri"); Box(Modifier.size(64.dp).clip(CircleShape).background(Brush.linearGradient(listOf(p.accent, p.accentMuted))),contentAlignment=Alignment.Center){Text(n.trim().take(1).uppercase().ifEmpty{"Ö"},color=p.onAccent,style=CinethosTypography.Headline)}; Text(n.ifBlank{"Örnek İzleyici"},color=p.primary,fontWeight=FontWeight.Bold); Text(h,color=p.secondary,style = CinethosTypography.LabelMedium) } }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,12.dp) {
            OutlinedTextField(n,{n=it},label={Text("Görünen ad (örnek)")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(h,{h=it},label={Text("Tanıtıcı (örnek)")},singleLine=true,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(b,{b=it},label={Text("Not")},minLines=2,maxLines=3,modifier=Modifier.fillMaxWidth())
            Text("Bu bilgiler yalnızca uygulama içindeki temsilî profil önizlemesini değiştirir; hesap oluşturmaz veya kalıcı olarak kaydetmez.", color=p.secondary, style = CinethosTypography.Caption, lineHeight=16.sp)
            Button(
                onClick = {
                    val cleanHandle = h.trim().replace(" ", "").let { if (it.startsWith("@")) it else "@$it" }
                    save(n.trim(), cleanHandle, b.trim())
                },
                enabled = n.isNotBlank() && h.trim().removePrefix("@").isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Önizlemeyi güncelle") }
        } }
    }
}
@Composable private fun SettingsConnections(services:List<SettingsService>,back:()->Unit,toggle:(String)->Unit) {
    LazyColumn(Modifier.fillMaxSize().background(LocalCinethosSettingsPalette.current.background),contentPadding=PaddingValues(top=18.dp,bottom=32.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("Hesap bağlantısı","Görsel önizleme — gerçek bağlantı yok",back,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { Row(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)){SettingsBadge("Prototip / gerçek hesap bağlantısı yok")} }
        items(services,key={it.id}) { service -> SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)){SettingsTitle(service.name);SettingsBody(service.description)}
                TextButton(onClick={ {toggle(service.id)} }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if(service.enabled)"Önizleme: Açık" else "Önizleme: Kapalı") }
            }
        } }
    }
}
@Composable private fun SettingsSecurity(locked:Boolean,sessions:List<SettingsSession>,back:()->Unit,toggle:(Boolean)->Unit,info:(String)->Unit) {
    LazyColumn(Modifier.fillMaxSize().background(LocalCinethosSettingsPalette.current.background),contentPadding=PaddingValues(top=18.dp,bottom=32.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("Güvenlik ve oturum","Prototip görünümü — aktif güvenlik işlemi yok",back,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,12.dp) { SettingsBadge(); SettingsSwitch("Uygulama kilidi (önizleme)","Gerçek biyometrik/PIN kilidi bağlı değil",locked,toggle) } }
        item { SettingsSection("AKTİF OTURUMLAR (ÖRNEK)",Icons.Rounded.Lock,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        items(sessions,key={it.id}) { session -> SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp) { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){SettingsTitle(session.device);SettingsBody(session.meta)};if(session.current)Text("Bu cihaz",color=LocalCinethosSettingsPalette.current.success,style = CinethosTypography.Caption,fontWeight=FontWeight.Bold)} } }
        item { TextButton(onClick={info("Oturum sonlandırma işlemi gerçek oturum yönetimi olmadığından bu aşamada devre dışıdır (prototip).")},modifier=Modifier.heightIn(min = 48.dp).padding(horizontal = CinethosSpacing.ScreenHorizontal)){Text("Diğer oturumları kapat (prototip · bağlı değil)")} }
    }
}
@Composable private fun SettingsSimplePage(title:String,subtitle:String,back:()->Unit,content:@Composable ColumnScope.()->Unit) {
    LazyColumn(Modifier.fillMaxSize().background(LocalCinethosSettingsPalette.current.background),contentPadding=PaddingValues(top=18.dp,bottom=32.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar(title,subtitle,back,Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item { SettingsGroup(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),14.dp,12.dp,content) }
    }
}

@Composable private fun SettingsThemeCard(mode:CinethosAppearanceMode,selected:Boolean,onClick:()->Unit,modifier:Modifier=Modifier) {
    val p=LocalCinethosSettingsPalette.current
    val dark=mode==CinethosAppearanceMode.DARK || mode==CinethosAppearanceMode.OLED
    Column(modifier.sizeIn(minWidth=CinethosSpacing.TouchTarget,minHeight=CinethosSpacing.TouchTarget).clip(CinethosShapes.SmallCard).background(if(selected)p.accent.copy(alpha=.08f) else p.surface.copy(alpha=.55f)).border(if(selected)1.5.dp else 1.dp,if(selected)p.accent else p.border,CinethosShapes.SmallCard).semantics { this.selected = selected }.clickable(role = Role.Button, onClick=onClick).padding(9.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth()) {
            // Fixed swatches intentionally preview each appearance mode independently of the active theme.
            Column(Modifier.fillMaxWidth().height(50.dp).clip(CinethosShapes.Small).background(when(mode){CinethosAppearanceMode.SYSTEM->p.surface;CinethosAppearanceMode.LIGHT->Color(0xFFF4F5F8);CinethosAppearanceMode.DARK->Color(0xFF0A0C12);CinethosAppearanceMode.OLED->Color.Black}).padding(7.dp),verticalArrangement=Arrangement.SpaceBetween) {
                Box(Modifier.width(30.dp).height(4.dp).clip(CircleShape).background(p.accent))
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){Box(Modifier.width(20.dp).height(26.dp).clip(RoundedCornerShape(4.dp)).background(if(dark)Color(0xFF191F2E) else Color.White));Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Box(Modifier.width(38.dp).height(6.dp).clip(RoundedCornerShape(2.dp)).background(if(dark)Color(0xFF191F2E) else Color.White));Box(Modifier.width(26.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.secondary.copy(alpha=.35f)))}}
            }
            if(selected) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(p.accent),contentAlignment=Alignment.Center){Icon(Icons.Rounded.Check,null,tint=p.onAccent,modifier=Modifier.size(12.dp))}
        }
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)){SettingsTitle(mode.label);if(selected)Text("Seçili",color=p.neon,style = CinethosTypography.Caption,fontWeight=FontWeight.Bold)}
        Text(mode.subtitle,color=p.secondary,style = CinethosTypography.Caption)
    }
}
@Composable private fun SettingsAccentCard(palette:CinethosAccentPalette,selected:Boolean,onClick:()->Unit,modifier:Modifier=Modifier) {
    val p=LocalCinethosSettingsPalette.current
    val swatch=when(palette){CinethosAccentPalette.MIDNIGHT_VIOLET->Color(0xFFB8A0FF);CinethosAccentPalette.AURORA_TEAL->Color(0xFF5EEAD4);CinethosAccentPalette.FESTIVAL_GOLD->Color(0xFFFBBF24);CinethosAccentPalette.EMBER_ROSE->Color(0xFFFDA4AF)}
    Row(modifier.sizeIn(minWidth=CinethosSpacing.TouchTarget,minHeight=CinethosSpacing.TouchTarget).clip(CinethosShapes.SmallCard).background(if(selected)p.accent.copy(alpha=.10f) else p.surface.copy(alpha=.45f)).border(if(selected)1.5.dp else 1.dp,if(selected)p.accent else p.border,CinethosShapes.SmallCard).semantics { this.selected = selected }.clickable(role = Role.Button, onClick=onClick).padding(9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(15.dp).clip(CircleShape).background(swatch))
        Text(palette.label,color=p.primary,style = CinethosTypography.Caption,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,modifier=Modifier.weight(1f))
        if(selected) Icon(Icons.Rounded.Check,stringResource(R.string.a11y_selected),tint=p.neon,modifier=Modifier.size(14.dp))
    }
}
@Composable private fun SettingsPickerDialog(title:String,options:List<String>,selected:String,onSelect:(String)->Unit,onDismiss:()->Unit) {
    val p=LocalCinethosSettingsPalette.current
    AlertDialog(onDismissRequest=onDismiss,containerColor=p.elevated,titleContentColor=p.primary,textContentColor=p.secondary,title={Text(title,color=p.primary,style=CinethosTypography.TitleMedium)},text={Column(verticalArrangement=Arrangement.spacedBy(4.dp)){options.forEach{option->val chosen=option==selected;Row(Modifier.fillMaxWidth().heightIn(min=CinethosSpacing.TouchTarget).clip(CinethosShapes.Small).background(if(chosen)p.accent.copy(alpha=.14f) else Color.Transparent).semantics { this.selected = chosen }.clickable(role = Role.RadioButton){onSelect(option)}.padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(option,color=if(chosen)p.neon else p.primary,style=CinethosTypography.LabelMedium,fontWeight=if(chosen)FontWeight.Bold else FontWeight.Medium);if(chosen)Icon(Icons.Rounded.Check,null,tint=p.accent)}}}},confirmButton={TextButton(onClick=onDismiss, modifier=Modifier.heightIn(min = 48.dp)){Text("Kapat",color=p.accent,fontWeight=FontWeight.SemiBold)}})
}
@Composable private fun SettingsTopBar(title:String,subtitle:String,back:()->Unit,modifier:Modifier=Modifier) {
    val p=LocalCinethosSettingsPalette.current
    Column(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Box(Modifier.size(CinethosSpacing.TouchTarget).clip(CinethosShapes.SmallCard).background(p.card).border(1.dp,p.border,CinethosShapes.SmallCard).clickable(role = Role.Button,onClick=back),contentAlignment=Alignment.Center){Icon(Icons.AutoMirrored.Rounded.ArrowBack,stringResource(R.string.a11y_back),tint=p.primary,modifier=Modifier.size(18.dp))};Column(Modifier.weight(1f)){Text(title,color=p.primary,style=CinethosTypography.TitleLarge);Text(subtitle,color=p.secondary,style=CinethosTypography.Caption)}};HorizontalDivider(color=p.border.copy(alpha=.7f))}
}
@Composable private fun SettingsSection(title:String,icon:ImageVector,modifier:Modifier=Modifier) {
    val p=LocalCinethosSettingsPalette.current
    Row(modifier.padding(top=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){Icon(icon,null,tint=p.neon,modifier=Modifier.size(14.dp));Text(title,color=p.primary,style=CinethosTypography.LabelMedium,fontWeight=FontWeight.ExtraBold,letterSpacing=.5.sp)}
}
@Composable private fun SettingsGroup(modifier:Modifier=Modifier,padding: androidx.compose.ui.unit.Dp=0.dp,spacing: androidx.compose.ui.unit.Dp=0.dp,content:@Composable ColumnScope.()->Unit) {
    val p=LocalCinethosSettingsPalette.current
    Column(modifier.fillMaxWidth().clip(CinethosShapes.Large).background(p.card).border(1.dp,p.border,CinethosShapes.Large).padding(padding),verticalArrangement=Arrangement.spacedBy(spacing),content=content)
}
@Composable private fun SettingsAction(title:String,subtitle:String,value:String?,click:()->Unit) {
    val p=LocalCinethosSettingsPalette.current
    Row(Modifier.fillMaxWidth().heightIn(min=58.dp).clickable(role = Role.Button,onClick=click).padding(horizontal=14.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){SettingsTitle(title);SettingsBody(subtitle)};if(value!=null)Text(value,color=p.neon,style = CinethosTypography.LabelMedium,fontWeight=FontWeight.SemiBold);Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight,null,tint=p.accent,modifier=Modifier.size(18.dp))}
}
@Composable private fun SettingsSwitch(title:String,subtitle:String,checked:Boolean,change:(Boolean)->Unit) {
    val p=LocalCinethosSettingsPalette.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){SettingsTitle(title);SettingsBody(subtitle)};Switch(checked,change,colors=SwitchDefaults.colors(checkedThumbColor=p.onAccent,checkedTrackColor=p.accent,uncheckedThumbColor=p.secondary,uncheckedTrackColor=p.surface))}
}
@Composable private fun SettingsDivider(){HorizontalDivider(color=LocalCinethosSettingsPalette.current.border.copy(alpha=.7f))}
@Composable private fun SettingsTitle(text:String){Text(text,color=LocalCinethosSettingsPalette.current.primary,style=CinethosTypography.LabelLarge)}
@Composable private fun SettingsBody(text:String){Text(text,color=LocalCinethosSettingsPalette.current.secondary,style=CinethosTypography.Caption,lineHeight=17.sp)}
@Composable private fun SettingsBadge(text:String="Prototip / bağlı değil"){val p=LocalCinethosSettingsPalette.current;Box(Modifier.clip(CinethosShapes.Pill).background(p.warning.copy(alpha=.14f)).border(1.dp,p.warning.copy(alpha=.45f),CinethosShapes.Pill).padding(horizontal=9.dp,vertical=3.dp)){Text(text,color=p.warning,style=CinethosTypography.Caption,fontWeight=FontWeight.Bold)}}
