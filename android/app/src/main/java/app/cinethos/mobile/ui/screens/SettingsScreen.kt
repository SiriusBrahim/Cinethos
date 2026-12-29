package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.SettingRow
import app.cinethos.mobile.ui.theme.Space
import app.cinethos.mobile.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    profileCount: Int,
    itemCount: Int,
    catalogConfigured: Boolean,
    onOpenBackup: () -> Unit,
    onOpenCloud: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = Space.xxl)
    ) {
        item {
            Column(Modifier.padding(horizontal = Space.lg, vertical = Space.sm)) {
                Text("Ayarlar", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Görünüm, katalog ve yerel veri tercihleri.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionHeader(
                title = "Görünüm",
                subtitle = "Sistem seçeneği cihaz temasını izler.",
                modifier = Modifier.padding(horizontal = Space.lg)
            )
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = Space.lg),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SettingRow(
                            title = mode.label,
                            subtitle = when (mode) {
                                ThemeMode.SYSTEM -> "Cihazın açık/koyu tercihine uy"
                                ThemeMode.DARK -> "Sinema salonu koyu paleti"
                                ThemeMode.LIGHT -> "Gündüz için sıcak, açık palet"
                            },
                            onClick = { onThemeMode(mode) },
                            trailing = {
                                RadioButton(
                                    selected = themeMode == mode,
                                    onClick = { onThemeMode(mode) }
                                )
                            }
                        )
                        if (index < ThemeMode.entries.lastIndex) {
                            SectionDivider(Modifier.padding(horizontal = Space.lg))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Katalog",
                modifier = Modifier.padding(horizontal = Space.lg)
            )
        }
        item {
            NoticeCard(
                title = if (catalogConfigured) "TMDB bağlı" else "TMDB yapılandırılmadı",
                message = if (catalogConfigured) {
                    "Uzak katalog, arama ve posterler kullanılabilir. API anahtarı APK içine gömülmez."
                } else {
                    "Keşfet ve uzak arama, güvenli TMDB erişimi yapılandırılana kadar bilinçli olarak boş kalır. Yerel kütüphane ve yedekleme çalışmaya devam eder."
                },
                modifier = Modifier
                    .padding(horizontal = Space.lg)
                    .testTag("settings_catalog_status")
            )
        }

        item {
            SectionHeader(
                title = "Depolama",
                subtitle = "Tüm veriler bu cihazda saklanır.",
                modifier = Modifier.padding(horizontal = Space.lg)
            )
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = Space.lg),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column {
                    SettingRow(title = "Profiller", trailing = { Text("$profileCount") })
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(title = "Kütüphane kayıtları", trailing = { Text("$itemCount") })
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(
                        title = "Veri ve yedekleme",
                        subtitle = "JSON dışa/içe aktarma, birleştirme ve geri yükleme",
                        onClick = onOpenBackup,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) }
                    )
                    SectionDivider(Modifier.padding(horizontal = Space.lg))
                    SettingRow(
                        title = "Bulut hesabı",
                        subtitle = "İsteğe bağlı Supabase hesabı ve senkronizasyon",
                        onClick = onOpenCloud,
                        trailing = { Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.testTag("settings_cloud_row")
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Hakkında",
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
                    Text("Cinethos", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Yerel öncelikli sinema kütüphanesi · Native Android",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
