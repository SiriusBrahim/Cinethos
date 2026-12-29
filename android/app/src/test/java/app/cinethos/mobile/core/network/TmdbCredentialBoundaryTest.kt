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
            "ftp://proxy.example",
            "https://",
            "https://proxy.example?token=abc",
            "https://proxy.example#fragment"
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
