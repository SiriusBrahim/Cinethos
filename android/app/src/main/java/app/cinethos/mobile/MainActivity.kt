package app.cinethos.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.cinethos.mobile.ui.CinethosApp
import app.cinethos.mobile.ui.theme.CinethosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as CinethosApplication).localRepository
        setContent {
            CinethosTheme {
                CinethosApp(repository)
            }
        }
    }
}
