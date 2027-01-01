package app.cinethos.mobile.about

import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosTypography
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class ReleaseNoteEntry(
    val version: String,
    val dateLabel: String,
    val isCurrent: Boolean = false,
    val addedFeatures: List<String> = emptyList(),
    val bugFixes: List<String> = emptyList()
)

fun defaultReleaseNotes(currentVersion: String): List<ReleaseNoteEntry> = listOf(
    ReleaseNoteEntry(
        version = currentVersion,
        dateLabel = "Tasarım prototipi · Aralık 2026",
        isCurrent = true,
        addedFeatures = listOf(
            "Hakkında ekranı dokuz bölümlü yapıya taşındı",
            "Proje bağlantıları ve sürüm notları ekranları eklendi",
            "Açık kaynak lisansları için arama ve detay görünümü eklendi"
        ),
        bugFixes = listOf(
            "Uzun uygulama bilgisi satırları için taşma iyileştirildi",
            "Erişilebilirlik ve azaltılmış animasyon desteği eklendi"
        )
    ),
    ReleaseNoteEntry(
        version = "0.0.9",
        dateLabel = "Örnek geçmiş kayıt",
        addedFeatures = listOf("Cinethos marka ve koyu tema arayüz iskeleti"),
        bugFixes = listOf("Örnek tasarım metinleri düzenlendi")
    )
)

@Composable
fun ReleaseNotesScreen(entries: List<ReleaseNoteEntry>, onBack: () -> Unit) {
    val palette = LocalAboutPalette.current
    LazyColumn(
        Modifier.fillMaxSize().background(palette.background).testTag("screen-release-notes"),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { AboutTopBar("Sürüm notları", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            Text("Bu liste tasarım prototipi için hazırlanmış örnek kayıtlardır.",
                color = palette.textSecondary, style = CinethosTypography.Caption,
                modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
        }
        items(entries, key = { it.version }) { entry ->
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), contentPadding = 16.dp, verticalSpacing = 10.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Sürüm ${entry.version}", color = palette.textPrimary,
                        style = CinethosTypography.CardTitle, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    StatusPill(if (entry.isCurrent) "Mevcut prototip" else "Örnek kayıt",
                        if (entry.isCurrent) palette.accent else palette.textSecondary)
                }
                Text(entry.dateLabel, color = palette.textSecondary, style = CinethosTypography.Caption)
                if (entry.addedFeatures.isNotEmpty()) {
                    HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                    Text("Eklenen özellikler", color = palette.neonCore, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold)
                    entry.addedFeatures.forEach { Text("• $it", color = palette.textPrimary.copy(alpha = 0.9f), style = CinethosTypography.LabelMedium, lineHeight = 18.sp) }
                }
                if (entry.bugFixes.isNotEmpty()) {
                    HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                    Text("Düzenlemeler", color = palette.neonCore, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.Bold)
                    entry.bugFixes.forEach { Text("• $it", color = palette.textSecondary, style = CinethosTypography.LabelMedium, lineHeight = 18.sp) }
                }
            }
        }
    }
}
