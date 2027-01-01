package app.cinethos.mobile.about

import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import app.cinethos.mobile.core.designsystem.components.CinethosBrandMark

@Immutable
data class ProjectLinks(
    val websiteUrl: String? = null,
    val githubUrl: String = "https://github.com/SiriusBrahim/Cinethos",
    val supportEmail: String? = null
)

@Composable
fun CinethosAboutScreen(
    metadata: AboutMetadata,
    licenseCount: Int,
    projectLinks: ProjectLinks = ProjectLinks(),
    listState: LazyListState = rememberLazyListState(),
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenReleaseNotes: () -> Unit,
    onBuildCopied: (String) -> Unit,
    onLinkAction: (title: String, value: String, isPending: Boolean) -> Unit,
    onNavigate: (AboutRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAboutPalette.current
    val clipboard = LocalClipboardManager.current

    CinethosResponsiveRoot(
        modifier = modifier.fillMaxSize().background(palette.background).testTag("screen-about"),
        maxContentWidth = CinethosLayout.MaxContentWidth
    ) { _ ->
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "about_top_bar") {
            AboutTopBar("Hakkında", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_brand_hero") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal)
                    .clip(CinethosShapes.LargeCard)
                    .background(Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.16f), palette.cardSurface)))
                    .border(1.dp, palette.borderSubtle, CinethosShapes.LargeCard)
                    .padding(top = 26.dp, bottom = 26.dp, start = 18.dp, end = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CinethosBrandMark(size = 76.dp)
                Text(metadata.appName, color = palette.textPrimary, style = CinethosTypography.TitleLarge,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                Text(metadata.tagline, color = palette.textSecondary, style = CinethosTypography.Secondary,
                    lineHeight = 18.sp, textAlign = TextAlign.Center)
                Box(Modifier.padding(top = 14.dp).clip(CinethosShapes.Pill)
                    .background(palette.surface)
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), CinethosShapes.Pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text("Sürüm ${metadata.versionName} · ${metadata.stageBadge}",
                        color = palette.neonCore, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item(key = "sec_app_info_header") {
            AboutSectionHeader("UYGULAMA BİLGİLERİ", Icons.Rounded.Info, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_app_info_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                AboutKeyValueRow("Uygulama adı", metadata.appName)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutKeyValueRow("Sürüm", metadata.versionName)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutKeyValueRow("Build numarası", metadata.buildNumber, onClick = {
                    clipboard.setText(AnnotatedString(metadata.buildNumber))
                    onBuildCopied(metadata.buildNumber)
                })
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutKeyValueRow("Platform", metadata.platform)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutKeyValueRow("Teknoloji", metadata.techStack)
            }
        }

        item(key = "sec_team_header") {
            AboutSectionHeader("GELİŞTİRİCİ VE TASARIM EKİBİ", Icons.Rounded.Groups, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_team_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                AboutKeyValueRow("Geliştirici", metadata.developerSummary)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutKeyValueRow("Tasarım ve ürün", metadata.designTeamSummary)
            }
        }

        item(key = "sec_catalog_header") {
            AboutSectionHeader("VERİ KAYNAKLARI VE KATALOG", Icons.Rounded.MovieFilter, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_catalog_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), contentPadding = CinethosSpacing.CardPadding, verticalSpacing = 6.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Katalog kaynağı", color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    StatusPill("Örnek veri", palette.warningOrange)
                }
                Text(metadata.catalogStatus, color = palette.textSecondary, style = CinethosTypography.LabelMedium, lineHeight = 17.sp)
            }
        }

        item(key = "sec_licenses_header") {
            AboutSectionHeader("AÇIK KAYNAK LİSANSLARI", Icons.Rounded.Description, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_licenses_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                AboutActionRow("Açık kaynak lisansları",
                    "$licenseCount bağımlılık · arama ve lisans bilgisi", null) { onNavigate(AboutRoute.LICENSES) }
            }
        }

        item(key = "sec_updates_header") {
            AboutSectionHeader("GÜNCELLEMELER VE SÜRÜM NOTLARI", Icons.Rounded.SystemUpdate, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_updates_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                AboutActionRow("Güncellemeleri denetle", "Güncelleme denetimi bu prototipte etkin değil",
                    "Taslak", onCheckUpdates)
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutActionRow("Sürüm notları", "Prototip sürümünün örnek değişiklikleri", null, onOpenReleaseNotes)
            }
        }

        item(key = "sec_legal_header") {
            AboutSectionHeader("YASAL BELGELER VE DESTEK", Icons.Rounded.Policy, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_legal_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                AboutActionRow("Kullanım koşulları", "Taslak belge", null) { onNavigate(AboutRoute.TERMS) }
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutActionRow("Gizlilik politikası", "Veri mimarisi kesinleşince güncellenecek", "Taslak") { onNavigate(AboutRoute.PRIVACY_DRAFT) }
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutActionRow("Geri bildirim gönder", "Öneri veya hata bildirimi · yalnızca önizleme", "Önizleme") { onNavigate(AboutRoute.FEEDBACK) }
            }
        }

        item(key = "sec_links_header") {
            AboutSectionHeader("PROJE BAĞLANTILARI", Icons.Rounded.Link, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        item(key = "sec_links_card") {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                val websiteReady = !projectLinks.websiteUrl.isNullOrBlank()
                AboutActionRow("Resmî web sitesi", projectLinks.websiteUrl ?: "Henüz yayınlanmadı",
                    if (websiteReady) null else "Yakında") {
                    onLinkAction("Resmî web sitesi", projectLinks.websiteUrl ?: "Web sitesi henüz hazır değil.", !websiteReady)
                }
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutActionRow("GitHub proje sayfası", projectLinks.githubUrl, null) {
                    onLinkAction("GitHub proje sayfası", projectLinks.githubUrl, false)
                }
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                AboutActionRow("Destek ve iletişim", projectLinks.supportEmail ?: "Henüz belirlenmedi",
                    if (projectLinks.supportEmail.isNullOrBlank()) "Yakında" else null) {
                    onLinkAction("Destek ve iletişim", projectLinks.supportEmail ?: "İletişim adresi henüz belirlenmedi.", projectLinks.supportEmail.isNullOrBlank())
                }
            }
        }

        item(key = "sec_copyright") {
            Column(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("© ${metadata.copyrightYear} ${metadata.appName}", color = palette.textSecondary,
                    style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("Tüm hakları saklıdır.", color = palette.textSecondary.copy(alpha = 0.8f),
                    style = CinethosTypography.Caption, textAlign = TextAlign.Center)
            }
        }
    }
    }
}
