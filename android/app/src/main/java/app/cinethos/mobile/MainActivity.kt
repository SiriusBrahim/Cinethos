package app.cinethos.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.cinethos.mobile.ui.CinethosApp
import app.cinethos.mobile.ui.theme.CinethosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val application = application as CinethosApplication
        setContent {
            var themeMode by remember { mutableStateOf(application.themeStore.get()) }
            CinethosTheme(themeMode = themeMode) {
                CinethosApp(
                    store = application.localStore,
                    catalog = application.catalogGateway,
                    backup = application.backupGateway,
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        application.themeStore.set(mode)
                    }
                )
            }
        }
    }
}

