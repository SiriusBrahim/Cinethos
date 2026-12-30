package app.cinethos.mobile

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P1-4 / A15 — Android Auto Backup kararı.
 *
 * Karar: kapalı. Kullanıcı verisi yalnız uygulamanın kendi JSON yedek akışıyla
 * taşınır. Bu statik test manifesti doğrular; cihazda backup/restore testi
 * yapılmadı (NOT RUN).
 */
class BackupPolicyManifestTest {

    private val manifest: String by lazy {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("android/app/src/main/AndroidManifest.xml")
        )
        candidates.first { it.isFile }.readText()
    }

    @Test
    fun autoBackupIsDisabled() {
        assertTrue(
            "Manifest android:allowBackup=\"false\" içermeli.",
            Regex("""android:allowBackup\s*=\s*"false"""").containsMatchIn(manifest)
        )
        assertFalse(
            "allowBackup açık kalmamalı.",
            Regex("""android:allowBackup\s*=\s*"true"""").containsMatchIn(manifest)
        )
    }

    @Test
    fun noBackupRulesAreDeclaredForADisabledBackup() {
        assertFalse(
            "Yedek kapalıyken dataExtractionRules/fullBackupContent bildirilmemeli.",
            manifest.contains("dataExtractionRules") || manifest.contains("fullBackupContent")
        )
    }
}
