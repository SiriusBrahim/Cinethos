package app.cinethos.mobile.core.designsystem.components

import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.R
import app.cinethos.mobile.LocalCinethosPalette
import app.cinethos.mobile.AuxiliaryPage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class SidebarDestination(val labelRes: Int, val page: AuxiliaryPage? = null) {
    PROFILE(R.string.nav_profile),
    SERIES(R.string.sidebar_series, AuxiliaryPage.SERIES),
    STATS(R.string.sidebar_stats, AuxiliaryPage.STATS),
    OPERATIONS(R.string.sidebar_operations, AuxiliaryPage.OPERATIONS),
    SETTINGS(R.string.sidebar_settings, AuxiliaryPage.SETTINGS),
    ABOUT(R.string.sidebar_about, AuxiliaryPage.ABOUT)
}

private val sidebarMainItems = listOf(SidebarDestination.SERIES, SidebarDestination.STATS)
private val sidebarBottomItems = listOf(
    SidebarDestination.OPERATIONS,
    SidebarDestination.SETTINGS,
    SidebarDestination.ABOUT
)

@Composable
internal fun CinethosSidebarContent(
    selectedItem: SidebarDestination?,
    profileDisplayName: String,
    profileHandle: String,
    onItemClick: (SidebarDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxHeight().fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CinethosBrandMark()
            Spacer(Modifier.width(12.dp))
            Text(
                "Cinethos",
                modifier = Modifier.testTag("sidebar-brand-title"),
                color = LocalCinethosPalette.current.textPrimary,
                style = CinethosTypography.TitleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }
        Spacer(Modifier.height(20.dp))
        DrawerProfileCard(
            userName = profileDisplayName,
            archiveSubtitle = stringResource(R.string.sidebar_archive_subtitle),
            levelSummary = profileHandle,
            isSelected = selectedItem == SidebarDestination.PROFILE,
            onClick = { onItemClick(SidebarDestination.PROFILE) }
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            sidebarMainItems.forEach { item ->
                MinimalSidebarRow(stringResource(item.labelRes), selectedItem == item) { onItemClick(item) }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(24.dp))
            sidebarBottomItems.forEach { item ->
                MinimalSidebarRow(stringResource(item.labelRes), selectedItem == item) { onItemClick(item) }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileSilhouetteAvatar(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 58.dp
) {
    val palette = LocalCinethosPalette.current
    Box(
        modifier.size(size).clip(CircleShape).background(palette.accent.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(size - 4.dp).clip(CircleShape)
                .background(palette.surfaceRaised)
                .border(2.dp, palette.accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w * 0.5f
                val silhouette = palette.textSecondary
                drawCircle(silhouette, w * 0.16f, Offset(cx, h * 0.38f))
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.95f)
                    cubicTo(w * 0.18f, h * 0.65f, w * 0.35f, h * 0.58f, cx, h * 0.58f)
                    cubicTo(w * 0.65f, h * 0.58f, w * 0.82f, h * 0.65f, w * 0.82f, h * 0.95f)
                    close()
                }
                drawPath(body, silhouette)
            }
        }
    }
}

@Composable
private fun DrawerProfileCard(
    userName: String,
    archiveSubtitle: String,
    levelSummary: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = CinethosShapes.Large
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(
                if (isSelected) LocalCinethosPalette.current.accent.copy(alpha = 0.1f)
                else LocalCinethosPalette.current.cardSurface
            )
            .border(
                1.dp,
                if (isSelected) LocalCinethosPalette.current.accent.copy(alpha = 0.5f)
                else LocalCinethosPalette.current.divider,
                shape
            )
             .semantics { role = Role.Tab; selected = isSelected }
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileSilhouetteAvatar()
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                userName,
                color = LocalCinethosPalette.current.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                archiveSubtitle,
                color = LocalCinethosPalette.current.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                levelSummary,
                color = LocalCinethosPalette.current.textSecondary,
                style = CinethosTypography.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinimalSidebarRow(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected) LocalCinethosPalette.current.accent.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .semantics { role = Role.Tab; selected = isSelected }
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = if (isSelected) LocalCinethosPalette.current.accent
            else LocalCinethosPalette.current.textSecondary,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
