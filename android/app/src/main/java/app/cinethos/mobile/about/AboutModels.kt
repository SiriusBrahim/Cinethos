package app.cinethos.mobile.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

data class AboutMetadata(
    val appName: String = "Cinethos",
    val tagline: String = "Kişisel sinema evrenin",
    val versionName: String = "0.1.0",
    val stageBadge: String = "Tasarım prototipi",
    val buildNumber: String = "1",
    val platform: String = "Android",
    val techStack: String = "Kotlin · Jetpack Compose",
    val developerSummary: String = "Bağımsız geliştirme",
    val designTeamSummary: String = "Cinethos arayüz ve ürün tasarımı",
    val catalogStatus: String = "Katalog ve içerik bilgileri bu prototipte örnek verilerle gösterilir.",
    val copyrightYear: Int = 2026
)

@Composable
fun rememberAboutMetadata(): AboutMetadata = remember { AboutMetadata() }

data class LicenseEntry(
    val name: String,
    val version: String,
    val licenseName: String,
    val licenseText: String
)

fun interface LicensesSourceProvider {
    fun loadLicenses(): List<LicenseEntry>
}

private const val APACHE_LICENSE = """Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/

TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

1. Definitions.
"License" shall mean the terms and conditions for use, reproduction,
and distribution as defined by Sections 1 through 9 of this document.

2. Grant of Copyright License.
Subject to the terms and conditions of this License, each Contributor
hereby grants to You a perpetual, worldwide, non-exclusive, no-charge,
royalty-free, irrevocable copyright license to reproduce, prepare
Derivative Works of, publicly display, publicly perform, sublicense,
and distribute the Work and such Derivative Works in Source or Object form.

3. Grant of Patent License.
Subject to the terms and conditions of this License, each Contributor
hereby grants to You a perpetual, worldwide, non-exclusive, no-charge,
royalty-free, irrevocable patent license to make, have made, use, offer
to sell, sell, import, and otherwise transfer the Work.

END OF TERMS AND CONDITIONS

This is a concise prototype display of the Apache-2.0 license terms.
The complete license text should be packaged before release."""

fun previewFallbackLicenses(): List<LicenseEntry> = listOf(
    LicenseEntry("AndroidX Activity Compose", "1.9.3", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Jetpack Compose UI", "BOM 2024.12.01", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Jetpack Compose Material 3", "BOM 2024.12.01", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Material Icons Extended", "BOM 2024.12.01", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Lifecycle Runtime Compose", "2.8.7", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Lifecycle ViewModel Compose", "2.8.7", "Apache-2.0", APACHE_LICENSE),
    LicenseEntry("Coil Compose", "2.7.0", "Apache-2.0", APACHE_LICENSE)
)

enum class FeedbackCategory(val label: String) {
    SUGGESTION("Öneri"),
    BUG("Hata bildirimi")
}

data class FeedbackSubmission(val category: FeedbackCategory, val message: String)

enum class FeedbackSubmitMode { PREVIEW_ONLY, DISPATCH }

fun interface FeedbackDispatcher {
    fun submit(submission: FeedbackSubmission)
}
