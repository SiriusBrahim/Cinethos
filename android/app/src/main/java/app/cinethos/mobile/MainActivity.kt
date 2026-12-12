package app.cinethos.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

private val Background = Color(0xFF0A0D13)
private val SurfaceColor = Color(0xFF171D28)
private val Accent = Color(0xFFB8A0FF)
private val Muted = Color(0xFF8994A5)

private data class HomeDestination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    HomeDestination("Ana Sayfa", Icons.Filled.Home),
    HomeDestination("Keşfet", Icons.Filled.Explore),
    HomeDestination("Ara", Icons.Filled.Search),
    HomeDestination("Kütüphane", Icons.Filled.BookmarkBorder),
    HomeDestination("Profil", Icons.Filled.AccountCircle)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.rgb(10, 13, 19)
        window.navigationBarColor = android.graphics.Color.rgb(10, 13, 19)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    background = Background,
                    surface = SurfaceColor,
                    onPrimary = Background,
                    onBackground = Color.White,
                    onSurface = Color.White,
                    onSurfaceVariant = Muted
                )
            ) {
                EmptyHomeScreen()
            }
        }
    }
}

@Composable
private fun EmptyHomeScreen() {
    var selectedDestination by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceColor,
                drawerContentColor = Color.White,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "CINETHOS",
                        color = Accent,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(24.dp))
                    NavigationDrawerItem(
                        label = { Text("Ana Sayfa") },
                        selected = true,
                        icon = {
                            Icon(Icons.Filled.Home, contentDescription = null)
                        },
                        onClick = {
                            selectedDestination = 0
                            scope.launch { drawerState.close() }
                        }
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .statusBarsPadding()
        ) {
            TopBar(
                onMenuClick = { scope.launch { drawerState.open() } }
            )

            // A1 ilk adımında ana sayfa bilerek boş bırakıldı.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            BottomBar(
                selectedIndex = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun TopBar(onMenuClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "CINETHOS",
            modifier = Modifier.weight(1f),
            color = Accent,
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = "Yan menüyü aç",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun BottomBar(
    selectedIndex: Int,
    onDestinationSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceColor,
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, destination ->
                val selected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) Accent.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                        .clickable { onDestinationSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                        tint = if (selected) Accent else Muted,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }
}
