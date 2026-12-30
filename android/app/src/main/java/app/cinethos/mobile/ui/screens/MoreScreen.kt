package app.cinethos.mobile.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.cinethos.mobile.ui.components.NoticeCard
import app.cinethos.mobile.ui.components.SectionDivider
import app.cinethos.mobile.ui.components.SectionHeader
import app.cinethos.mobile.ui.components.SettingRow
import app.cinethos.mobile.ui.navigation.AppModule
import app.cinethos.mobile.ui.navigation.ModuleGroup
import app.cinethos.mobile.ui.navigation.ModuleRegistry
import app.cinethos.mobile.ui.navigation.ModuleStatus
import app.cinethos.mobile.ui.theme.LocalCinethosPalette
import app.cinethos.mobile.ui.theme.Space

/**
 * Faz 3 — "Daha Fazla" hub'ı.
 *
 * HTML mobil dock dışındaki modülleri tek sayfada toplar
 * (`MOBILE_OVERFLOW_ITEMS`). Yalnızca route + ekranı olan modüller
 * tıklanabilir; henüz taşınmamış modüller "Yakında" etiketiyle pasif satır
 * olarak listelenir, böylece boş placeholder ekranı açılmaz.
 */
@Composable
fun MoreScreen(
    modifier: Modifier = Modifier,
    modules: List<AppModule> = ModuleRegistry.moreHub,
    onOpenRoute: (String) -> Unit = {}
) {
    val palette = LocalCinethosPalette.current
    val groups = ModuleGroup.entries.filter { group -> modules.any { it.group == group } }
    val planned = modules.count { it.status == ModuleStatus.PLANNED }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.lg)
            .padding(bottom = Space.xxl)
    ) {
        Text(
            text = "Çalışma alanının tamamı",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = Space.lg)
        )
        Text(
            text = "Kütüphane dışındaki modüller ve hesap ayarları burada toplanır.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs)
        )

        groups.forEach { group ->
            val entries = modules.filter { it.group == group }
            SectionHeader(title = group.label)
            entries.forEach { module ->
                val available = module.status == ModuleStatus.AVAILABLE && module.route != null
                SettingRow(
                    title = module.label,
                    subtitle = module.description,
                    onClick = if (available) {
                        { module.route?.let(onOpenRoute) }
                    } else {
                        null
                    },
                    trailing = if (!available) {
                        { AvailabilityChip() }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("more_module_${module.id}")
                        .semantics {
                            if (!available) stateDescription = "Yakında"
                        }
                )
                SectionDivider()
            }
        }

        if (planned > 0) {
            Spacer(Modifier.height(Space.lg))
            NoticeCard(
                title = "Yol haritasında",
                message = "$planned modül henüz Android'e taşınmadı. " +
                    "Taşındıklarında bu sayfada açılır; şimdilik boş ekran açılmaz.",
                modifier = Modifier.testTag("more_planned_notice")
            )
        }

        Spacer(Modifier.height(Space.lg))
        Surface(
            shape = CircleShape,
            color = palette.accentSoft,
            contentColor = palette.accent,
            modifier = Modifier.padding(top = Space.sm)
        ) {
            Text(
                text = "Cinethos · HTML parity",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun AvailabilityChip() {
    val palette = LocalCinethosPalette.current
    Surface(
        shape = CircleShape,
        color = palette.goldSoft,
        contentColor = palette.gold,
        modifier = Modifier.testTag("more_status_planned")
    ) {
        Text(
            text = "Yakında",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

