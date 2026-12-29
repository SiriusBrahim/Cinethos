package app.cinethos.mobile.core.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P1-1 / A9 — istemci kimlik bilgisi sınırı.
 *
 * APK yapılandırması yalnız taban URL ve proxy bayrağı taşır. Anahtarsız ve
 * proxy'siz bir yapı "yapılandırılmamış" sayılır; proxy modunda istemci
 * anahtarı bilmeden çalışır.
 */
class TmdbCredentialBoundaryTest {

    @Test
    fun defaultBuildConfigHasNoCredentialAndIsNotConfigured() {
        val config = TmdbConfig.fromBuildConfig()
        assertFalse(
            "Anahtar ve proxy yokken uzak katalog 'yapılandırılmış' sayılmamalı.",
            config.isConfigured
        )
    }

    @Test
    fun proxyModeIsConfiguredWithoutAnyCredential() {
        val proxied = TmdbConfig(
            baseUrl = "https://proxy.example/tmdb/3/",
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true
        )
        assertTrue(proxied.isConfigured)
    }

    @Test
    fun proxyFlagWithoutBaseUrlStaysUnconfigured() {
        val broken = TmdbConfig(baseUrl = "", imageBaseUrl = "", keylessProxy = true)
        assertFalse(broken.isConfigured)
    }

    @Test
    fun blankOrInvalidProxyBaseUrlIsNotConfigured() {
        val invalid = listOf(
            "   ",
            "not a url",
            "http://proxy.example",
            "ftp://proxy.example",
            "file:///etc/passwd",
            "https://",
            "https://proxy.example?token=abc",
            "https://proxy.example#fragment",
            "https://user:pass@proxy.example"
        )
        invalid.forEach { value ->
            assertFalse(
                "Geçersiz proxy adresi yapılandırılmış sayılmamalı: '$value'",
                TmdbConfig(
                    baseUrl = value,
                    imageBaseUrl = "https://image.example/t/p/",
                    keylessProxy = true
                ).isConfigured
            )
        }
    }

    @Test
    fun validHttpsProxyBaseUrlIsConfigured() {
        val valid = TmdbConfig(
            baseUrl = "https://proxy.example",
            imageBaseUrl = "https://image.example/t/p/",
            keylessProxy = true
        )
        assertTrue(valid.isConfigured)
    }

    @Test
    fun httpProxyBaseUrlIsRejectedInProductionConfiguration() {
        assertFalse(
            "Üretim proxy adresi HTTP kabul etmemeli.",
            TmdbConfig.isValidProxyBaseUrl("http://proxy.example")
        )
        assertFalse(
            TmdbConfig(
                baseUrl = "http://proxy.example",
                imageBaseUrl = "https://image.example/t/p/",
                keylessProxy = true
            ).isConfigured
        )
    }

    @Test
    fun httpIsAllowedOnlyWithExplicitTestFlagAndLoopbackHost() {
        assertTrue(
            "Test bayrağı loopback HTTP MockWebServer için açıkça izin vermeli.",
            TmdbConfig(
                baseUrl = "http://127.0.0.1:8080",
                imageBaseUrl = "https://image.example/t/p/",
                keylessProxy = true,
                allowInsecureLoopbackForTests = true
            ).isConfigured
        )
        assertTrue(
            TmdbConfig.isValidProxyBaseUrl("http://localhost:8080", allowInsecureLoopbackForTests = true)
        )
        assertFalse(
            "Test bayrağı loopback dışı HTTP'yi açmamalı.",
            TmdbConfig(
                baseUrl = "http://proxy.example",
                imageBaseUrl = "https://image.example/t/p/",
                keylessProxy = true,
                allowInsecureLoopbackForTests = true
            ).isConfigured
        )
        assertFalse(
            "Test bayrağı olsa bile HTTPS dışı özel bir host kabul edilmemeli.",
            TmdbConfig.isValidProxyBaseUrl("http://192.168.1.10:8080", allowInsecureLoopbackForTests = true)
        )
    }

    @Test
    fun buildConfigNeverEnablesInsecureLoopbackTestFlag() {
        assertFalse(
            "fromBuildConfig test istisnasını asla etkinleştirmemeli.",
            TmdbConfig.fromBuildConfig().allowInsecureLoopbackForTests
        )
    }

    @Test
    fun directBaseUrlWithoutProxyFlagIsNeverConfigured() {
        val direct = TmdbConfig(
            baseUrl = "https://api.themoviedb.org/3/",
            imageBaseUrl = "https://image.tmdb.org/t/p/",
            keylessProxy = false
        )
        assertFalse(
            "Proxy bayrağı olmadan doğrudan TMDB adresi yapılandırılmış sayılmamalı.",
            direct.isConfigured
        )
    }
}
