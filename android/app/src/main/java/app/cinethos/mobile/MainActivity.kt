package app.cinethos.mobile

import com.getcapacitor.BridgeActivity

/**
 * Hybrid host: the established React UI is rendered by Capacitor while the
 * Kotlin application services remain available in the Android process.
 * Native Compose screens are retained in source for comparison, but are not
 * the first-stage product UI.
 */
class MainActivity : BridgeActivity()
