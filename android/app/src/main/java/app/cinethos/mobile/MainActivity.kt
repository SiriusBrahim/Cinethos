package app.cinethos.mobile

import android.os.Bundle
import app.cinethos.mobile.bridge.CinethosNativePlugin
import com.getcapacitor.BridgeActivity

/**
 * Hybrid host: the established React UI is rendered by Capacitor while the
 * Kotlin application services remain available in the Android process.
 * Native Compose screens are retained in source for comparison, but are not
 * the first-stage product UI.
 */
class MainActivity : BridgeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        registerPlugin(CinethosNativePlugin::class.java)
        super.onCreate(savedInstanceState)
    }
}
