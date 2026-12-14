package app.cinethos.mobile.data.migration

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A1 — eski WebView localStorage dökümünün yedek sözleşmesine çevrilmesi.
 * Gerçek HTML anahtarları kullanılır; beklenen değerler elle uydurulmaz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LegacyWebStorageSnapshotTest {

    private val storage = mapOf(
        "cinetrack.profiles.v1" to
            """[{"id":"profile-a","name":"Ana Profil"},{"id":"profile-b","name":"İkinci"}]""",
        "cinetrack.activeProfile.v1" to "profile-b",
        "cinetrack.profile.profile-a.watchlist.v1" to
            """[{"id":27205,"media_type":"movie","title":"Inception","status":"completed"}]""",
        "cinetrack.profile.profile-a.preferences.v1" to
            """{"hidden":["movie:680"],"disliked":[],"providers":[],"mood":"","reminders":false,"notified":[]}""",
        "cinetrack_deleted_keys_profile-a" to """{"movie:603":"2026-11-20T10:00:00.000Z"}""",
        "cinetrack_fav_actors_profile-a" to """[{"id":6193,"name":"Fixture Actor"}]""",
        "cinetrack.profile.profile-b.watchlist.v1" to
            """[{"id":1396,"media_type":"tv","title":"Breaking Bad","status":"watching"}]""",
        "unrelated.theme" to "dark"
    )

    @Test
    fun mapsLegacyLocalStorageToVersionThreeBackup() {
        val json = LegacyWebStorageSnapshot.toBackupJson(storage)!!
        val root = JSONObject(json)

        assertEquals(3, root.getInt("version"))
        assertEquals("profile-b", root.getString("activeProfileId"))
        val profiles = root.getJSONArray("profiles")
        assertEquals(2, profiles.length())

        val profileA = profiles.getJSONObject(0)
        assertEquals("profile-a", profileA.getString("id"))
        assertEquals("Ana Profil", profileA.getString("name"))
        assertEquals(1, profileA.getJSONArray("items").length())
        assertEquals("movie:680", profileA.getJSONObject("preferences").getJSONArray("hidden").getString(0))
        assertEquals(
            "2026-11-20T10:00:00.000Z",
            profileA.getJSONObject("deleted_keys").getString("movie:603")
        )
        assertEquals(6193, profileA.getJSONArray("favoriteActors").getJSONObject(0).getInt("id"))

        val profileB = profiles.getJSONObject(1)
        assertEquals("tv", profileB.getJSONArray("items").getJSONObject(0).getString("media_type"))
    }

    @Test
    fun mapsLegacySingleProfileFromProfileNameKey() {
        val single = mapOf(
            "cinetrack.profile.v1" to "Eski Profil",
            "cinetrack.profile.profile-default.watchlist.v1" to
                """[{"id":550,"media_type":"movie","title":"Fight Club","status":"watchlist"}]"""
        )
        val root = JSONObject(LegacyWebStorageSnapshot.toBackupJson(single)!!)
        assertEquals("Eski Profil", root.getJSONArray("profiles").getJSONObject(0).getString("name"))
        assertEquals(
            "profile-default",
            root.getJSONArray("profiles").getJSONObject(0).getString("id")
        )
    }

    @Test
    fun emptyOrIrrelevantStorageProducesNoBackup() {
        assertNull(LegacyWebStorageSnapshot.toBackupJson(emptyMap()))
        assertNull(LegacyWebStorageSnapshot.toBackupJson(mapOf("unrelated.theme" to "dark")))
        assertNull(
            LegacyWebStorageSnapshot.toBackupJson(
                mapOf("cinetrack.profiles.v1" to """[{"id":"profile-a","name":"A"}]""")
            )
        )
    }

    @Test
    fun locatorDetectsLegacyWebViewDataOnlyWhenPresent() {
        val root = java.nio.file.Files.createTempDirectory("legacy-webview").toFile()
        assertTrue(!LegacyWebViewDataLocator.exists(root))
        assertTrue(java.io.File(root, "IndexedDB").mkdirs())
        assertTrue(LegacyWebViewDataLocator.exists(root))
        root.deleteRecursively()
    }

    @Test
    fun locatorDetectsNestedDefaultPaths() {
        val root = java.nio.file.Files.createTempDirectory("legacy-webview-default").toFile()
        assertTrue(!LegacyWebViewDataLocator.exists(root))
        assertTrue(java.io.File(root, "Default/Local Storage").mkdirs())
        assertTrue(LegacyWebViewDataLocator.exists(root))
        root.deleteRecursively()
    }

    @Test
    fun locatorDetectsNestedIndexedDb() {
        val root = java.nio.file.Files.createTempDirectory("legacy-webview-idx").toFile()
        assertTrue(java.io.File(root, "Default/IndexedDB").mkdirs())
        assertTrue(LegacyWebViewDataLocator.exists(root))
        root.deleteRecursively()
    }

    @Test
    fun locatorIgnoresIrrelevantFiles() {
        val root = java.nio.file.Files.createTempDirectory("legacy-webview-irr").toFile()
        assertTrue(java.io.File(root, "random.txt").createNewFile())
        assertTrue(java.io.File(root, "Default").mkdirs())
        assertTrue(java.io.File(root, "Default/readme.md").createNewFile())
        assertTrue(!LegacyWebViewDataLocator.exists(root))
        root.deleteRecursively()
    }

    @Test
    fun locatorEmptyDirectoryIsFalse() {
        val root = java.nio.file.Files.createTempDirectory("legacy-webview-empty").toFile()
        assertTrue(!LegacyWebViewDataLocator.exists(root))
        root.deleteRecursively()
    }
}
