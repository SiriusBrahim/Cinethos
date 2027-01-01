package app.cinethos.mobile.about

import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OpenSourceLicensesScreen(entries: List<LicenseEntry>, onBack: () -> Unit) {
    val palette = LocalAboutPalette.current
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<LicenseEntry?>(null) }
    val filtered = remember(entries, query) {
        entries.filter { "${it.name} ${it.licenseName}".contains(query, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }
    if (selected != null) {
        LazyColumn(Modifier.fillMaxSize().background(palette.background).testTag("screen-licenses"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { AboutTopBar(selected!!.name, { selected = null }) }
            item {
                AboutGroupCard(contentPadding = 14.dp, verticalSpacing = 8.dp) {
                    Text("Sürüm: ${selected!!.version}", color = palette.textSecondary, style = CinethosTypography.LabelMedium)
                    StatusPill(selected!!.licenseName, palette.accent)
                    Text(selected!!.licenseText, color = palette.textPrimary, style = CinethosTypography.Caption, lineHeight = 17.sp)
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize().background(palette.background).testTag("screen-licenses"),
            contentPadding = PaddingValues(top = 18.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { AboutTopBar("Açık kaynak lisansları", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
            item {
                OutlinedTextField(value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),
                    placeholder = { Text("Bağımlılık veya lisans ara") }, singleLine = true,
                    shape = CinethosShapes.Large)
            }
            item {
                Text("Gradle yapılandırmasındaki örnek bağımlılıklar. Tam lisans paketleri yayın öncesinde doğrulanmalıdır.",
                    color = palette.textSecondary, style = CinethosTypography.Caption, modifier = Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal))
            }
            items(filtered, key = { it.name }) { entry ->
                AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) {
                    AboutActionRow(entry.name, "Sürüm ${entry.version} · ${entry.licenseName}", null) { selected = entry }
                }
            }
            if (filtered.isEmpty()) item {
                Text("Eşleşen lisans bulunamadı.", color = palette.textSecondary,
                    modifier = Modifier.padding(CinethosSpacing.Xl))
            }
        }
    }
}

@Composable
fun TermsOfUseScreen(onBack: () -> Unit) {
    AboutDocumentScreen(
        title = "Kullanım koşulları",
        subtitle = "Tasarım prototipi · Taslak belge",
        onBack = onBack,
        paragraphs = listOf(
            "Bu belge Cinethos uygulamasının tasarım prototipi için hazırlanmış örnek metindir; yürürlükteki nihai kullanım koşulları değildir.",
            "Uygulama arayüzü, örnek içerikler ve etkileşimler geliştirme ve değerlendirme amacıyla sunulmaktadır.",
            "Uygulamanın yayınlanmasından önce kullanım kapsamı, fikrî mülkiyet, sorumluluklar ve kullanıcı hakları hukuki incelemeyle netleştirilecektir."
        )
    )
}

@Composable
fun PrivacyDraftDocScreen(onBack: () -> Unit) {
    AboutDocumentScreen(
        title = "Gizlilik politikası",
        subtitle = "Taslak · Veri mimarisi kesinleşmedi",
        onBack = onBack,
        paragraphs = listOf(
            "Bu ekran bir gizlilik politikası taslağıdır. Cinethos'un nihai veri işleme biçimi henüz belirlenmediğinden burada gerçek veri toplama veya saklama taahhüdü verilmemektedir.",
            "Profil, izleme listesi, tercihler, yedekleme ve olası bulut eşitleme süreçleri uygulamanın sonraki geliştirme aşamalarında netleştirilecektir.",
            "Yayın öncesinde işlenen veri türleri, amaçlar, saklama süreleri, üçüncü taraf hizmetler ve kullanıcı hakları açıkça açıklanacaktır."
        )
    )
}

@Composable
private fun AboutDocumentScreen(title: String, subtitle: String, onBack: () -> Unit, paragraphs: List<String>) {
    val palette = LocalAboutPalette.current
    LazyColumn(Modifier.fillMaxSize().background(palette.background).testTag("screen-about-document"),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AboutTopBar(title, onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), contentPadding = 16.dp, verticalSpacing = 12.dp) {
                StatusPill("Taslak belge", palette.warningOrange)
                Text(subtitle, color = palette.textSecondary, style = CinethosTypography.Caption)
                paragraphs.forEach { Text(it, color = palette.textPrimary, style = CinethosTypography.BodyMedium, lineHeight = 20.sp) }
            }
        }
    }
}

@Composable
fun FeedbackScreen(
    onBack: () -> Unit,
    submitMode: FeedbackSubmitMode = FeedbackSubmitMode.PREVIEW_ONLY,
    dispatcher: FeedbackDispatcher? = null,
    onPreviewSubmit: (FeedbackSubmission) -> Unit
) {
    val palette = LocalAboutPalette.current
    var category by remember { mutableStateOf(FeedbackCategory.SUGGESTION) }
    var message by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().background(palette.background).testTag("screen-feedback"),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AboutTopBar("Geri bildirim", onBack, Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal)) }
        item {
            AboutGroupCard(Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal), contentPadding = 14.dp, verticalSpacing = 12.dp) {
                Text("Bildirim türü", color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackCategory.entries.forEach { option ->
                        val isSelected = category == option
                        Row(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(CinethosShapes.Medium)
                                .background(if (isSelected) palette.accent.copy(alpha = 0.15f) else palette.surface)
                                .clickable(role = Role.RadioButton) { category = option }
                                .semantics { selected = isSelected }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(option.label, color = if (isSelected) palette.neonCore else palette.textSecondary,
                                style = CinethosTypography.LabelMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Text("Mesajın", color = palette.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = message, onValueChange = { if (it.length <= 1000) message = it },
                    modifier = Modifier.fillMaxWidth(), minLines = 5, maxLines = 8,
                    placeholder = { Text("Önerini veya karşılaştığın hatayı yaz…") })
                Text("${message.length}/1000", color = palette.textSecondary, style = CinethosTypography.Caption,
                    modifier = Modifier.align(Alignment.End))
                Button(
                    onClick = {
                        val submission = FeedbackSubmission(category, message.trim())
                        if (submitMode == FeedbackSubmitMode.DISPATCH && dispatcher != null) dispatcher.submit(submission)
                        onPreviewSubmit(submission)
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.background)
                ) {
                    Text(if (submitMode == FeedbackSubmitMode.DISPATCH) "Gönder" else "Önizlemeyi göster",
                        fontWeight = FontWeight.Bold)
                }
                Text("Bu prototipte geri bildirim gerçek bir adrese gönderilmez.",
                    color = palette.textSecondary, style = CinethosTypography.Caption)
            }
        }
    }
}
