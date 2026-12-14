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
        assertTrue("APK yapılandırması API anahtarı içermemeli.", config.apiKey.isEmpty())
        assertTrue("APK yapılandırması okuma tokenı içermemeli.", config.readToken.isEmpty())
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
        assertTrue(proxied.apiKey.isEmpty())
        assertTrue(proxied.readToken.isEmpty())
    }

    @Test
    fun proxyFlagWithoutBaseUrlStaysUnconfigured() {
        val broken = TmdbConfig(baseUrl = "", imageBaseUrl = "", keylessProxy = true)
        assertFalse(broken.isConfigured)
    }

    @Test
    fun injectedCredentialStillConfiguresTheClientForTests() {
        val testConfig = TmdbConfig(
            apiKey = "test-key",
            baseUrl = "https://api.themoviedb.org/3/",
            imageBaseUrl = "https://image.tmdb.org/t/p/"
        )
        assertTrue(testConfig.isConfigured)
    }
}
