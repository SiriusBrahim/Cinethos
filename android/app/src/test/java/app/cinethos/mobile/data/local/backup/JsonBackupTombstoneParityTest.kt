package app.cinethos.mobile.data.local.backup

import androidx.room.Room
import app.cinethos.mobile.data.local.CinethosDatabase
import app.cinethos.mobile.data.local.backup.CinethosBackupRepository.ImportMode
import app.cinethos.mobile.data.local.entity.DocumentMetadataEntity
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A10 — JSON export/import, MERGE ve REPLACE_ALL yolunda tombstone koruma.
 *
 * HTML referansı:
 * - `buildLocalBackupDocument` / `useProfileBackupCoordinator.handleExportBackup`:
 *   tombstone'lar profil bazlı `deleted_keys` nesnesi olarak yazılır, anahtar `tür:id`.
 * - `normalizeProfile` (`document-normalize.ts`): aynı profilde canlı kaydı olan
 *   `deleted_keys` girdisi düşürülür → kayıt ve tombstone aynı anda yaşamaz.
 * - `reconcileUserDataDocumentsLossless` (`user-data-merge.ts`, MERGE): tombstone
 *   kümeleri birleştirilir; aynı anahtar için **en yeni** `deletedAt` korunur.
 * - `overwrite` (REPLACE_ALL, tam belge): yedekteki profiller/tombstone'lar
 *   eksiksiz geri gelir, yedekte olmayan yerel tombstone'lar kalkar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JsonBackupTombstoneParityTest {
    private lateinit var database: CinethosDatabase
    private lateinit var dao: app.cinethos.mobile.data.local.dao.CinethosDao
    private lateinit var repository: CinethosBackupRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, CinethosDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.cinethosDao()
        repository = CinethosBackupRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    // ------------------------------------------------------- Senaryo A: round-trip

    @Test
    fun multiProfileExportImportRoundTripPreservesEveryProfileAndTombstone() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedProfile("PROFILE-B", "İkinci Profil")
        seedItem("PROFILE-A", "movie", "680", "A Filmi")
        seedItem("PROFILE-A", "tv", "680", "A Dizisi") // aynı sayısal kimlik, farklı tür
        seedItem("PROFILE-B", "movie", "680", "B Filmi")
        dao.upsertTombstones(
            listOf(
                TombstoneEntity("PROFILE-A", "movie:603", "2026-11-20T10:00:00.000Z"),
                TombstoneEntity("PROFILE-A", "tv:603", "2026-11-22T10:00:00.000Z")
            )
        )
        seedMetadata()

        val exported = repository.exportJson("2026-12-05T09:00:00.000Z")
        val root = JSONObject(exported)
        assertEquals(4, root.getInt("version"))
        assertEquals("PROFILE-A", root.getString("activeProfileId"))
        val profiles = root.getJSONArray("profiles")
        assertEquals(2, profiles.length())

        val profileA = profiles.getJSONObject(0)
        assertEquals("PROFILE-A", profileA.getString("id"))
        assertEquals(
            mapOf(
                "movie:603" to "2026-11-20T10:00:00.000Z",
                "tv:603" to "2026-11-22T10:00:00.000Z"
            ),
            tombstoneMap(profileA.getJSONObject("deleted_keys"))
        )
        assertEquals(setOf("movie:680", "tv:680"), itemKeys(profileA.getJSONArray("items")))

        // HTML yedeği boş `deleted_keys` yazmaz.
        val profileB = profiles.getJSONObject(1)
        assertFalse("Boş deleted_keys yazılmamalı", profileB.has("deleted_keys"))
        assertEquals(setOf("movie:680"), itemKeys(profileB.getJSONArray("items")))

        withFreshDatabase { target, targetRepository ->
            val imported = targetRepository.importJson(exported, ImportMode.REPLACE_ALL)
            assertEquals(2, imported.profileCount)
            assertEquals(3, imported.itemCount)
            val targetDao = target.cinethosDao()
            assertEquals(setOf("PROFILE-A", "PROFILE-B"), targetDao.getAllProfiles().map { it.profileId }.toSet())
            assertEquals(setOf("movie:680", "tv:680"),
                targetDao.getSavedItemsForProfile("PROFILE-A").map { it.mediaType + ":" + it.mediaId }.toSet())
            assertEquals(setOf("movie:680"),
                targetDao.getSavedItemsForProfile("PROFILE-B").map { it.mediaType + ":" + it.mediaId }.toSet())
            assertEquals(
                mapOf(
                    "movie:603" to "2026-11-20T10:00:00.000Z",
                    "tv:603" to "2026-11-22T10:00:00.000Z"
                ),
                tombstoneMap(targetDao.getTombstones("PROFILE-A"))
            )
            assertTrue(targetDao.getTombstones("PROFILE-B").isEmpty())
            assertEquals("PROFILE-A", targetDao.getMetadata("activeProfileId"))
        }
    }

    @Test
    fun exportImportRoundTripPreservesTombstones() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedItem("PROFILE-A", "movie", "680", "A Filmi")
        seedItem("PROFILE-A", "tv", "680", "A Dizisi")
        dao.upsertTombstones(
            listOf(
                TombstoneEntity("PROFILE-A", "movie:603", "2026-11-20T10:00:00.000Z"),
                TombstoneEntity("PROFILE-A", "tv:603", "2026-11-22T10:00:00.000Z")
            )
        )
        seedMetadata()

        val exported = repository.exportJson("2026-12-05T09:00:00.000Z")
        val root = JSONObject(exported)
        assertEquals(1, root.getJSONArray("profiles").length())

        withFreshDatabase { target, targetRepository ->
            targetRepository.importJson(exported, ImportMode.REPLACE_ALL)
            val targetDao = target.cinethosDao()
            assertEquals(
                mapOf(
                    "movie:603" to "2026-11-20T10:00:00.000Z",
                    "tv:603" to "2026-11-22T10:00:00.000Z"
                ),
                tombstoneMap(targetDao.getTombstones("PROFILE-A"))
            )
            assertEquals(
                setOf("movie:680", "tv:680"),
                targetDao.getSavedItemsForProfile("PROFILE-A")
                    .map { it.mediaType + ":" + it.mediaId }.toSet()
            )
            val reExported = JSONObject(targetRepository.exportJson("2026-12-05T09:00:00.000Z"))
            assertEquals(
                "Export/import/export profil gövdesi değişmemeli",
                canonicalJson(root.getJSONArray("profiles")),
                canonicalJson(reExported.getJSONArray("profiles"))
            )
        }
    }

    // ------------------------------------------------------------ Senaryo B: MERGE

    @Test
    fun mergeKeepsLocalTombstonesAndAddsIncomingOnes() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedProfile("PROFILE-B", "İkinci Profil")
        seedItem("PROFILE-A", "movie", "680", "Yerel Film")
        dao.upsertTombstones(
            listOf(
                TombstoneEntity("PROFILE-A", "movie:900", "2026-12-01T10:00:00.000Z"),
                TombstoneEntity("PROFILE-A", "tv:680", "2026-12-04T10:00:00.000Z"),
                TombstoneEntity("PROFILE-B", "movie:777", "2026-12-01T10:00:00.000Z")
            )
        )

        // Gelen yedek: yeni bir tombstone, daha ESKİ damgalı aynı anahtar ve yeni kayıt.
        val incoming = JSONObject()
            .put("version", 4)
            .put("schemaVersion", 3)
            .put("activeProfileId", "PROFILE-A")
            .put(
                "profiles", JSONArray()
                    .put(
                        profileJson("PROFILE-A", "Ana Profil")
                            .put(
                                "items", JSONArray().put(itemJson("tv", "1396", "Gelen Dizi"))
                            )
                            .put(
                                "deleted_keys", JSONObject()
                                    .put("movie:603", "2026-11-20T10:00:00.000Z")
                                    .put("tv:680", "2026-11-20T10:00:00.000Z")
                            )
                    )
            )
            .toString()

        repository.importJson(incoming, ImportMode.MERGE)

        assertEquals(
            "MERGE'de aynı anahtar için en yeni deletedAt korunmalı",
            mapOf(
                "movie:900" to "2026-12-01T10:00:00.000Z",
                "tv:680" to "2026-12-04T10:00:00.000Z",
                "movie:603" to "2026-11-20T10:00:00.000Z"
            ),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
        assertEquals(
            "Yerel kayıt korunmalı, gelen kayıt eklenmeli",
            setOf("movie:680", "tv:1396"),
            dao.getSavedItemsForProfile("PROFILE-A").map { it.mediaType + ":" + it.mediaId }.toSet()
        )
        // Eski yerel profil B ve tombstone'u korunur; yedekte olmayan C eklenmez.
        assertEquals(
            mapOf("movie:777" to "2026-12-01T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-B"))
        )
        assertEquals("Tombstone çoğalmamalı", 4, dao.getAllTombstones().size)
        assertEquals(setOf("PROFILE-A", "PROFILE-B"),
            dao.getAllProfiles().map { it.profileId }.toSet())
    }

    // ------------------------------------------------------- Senaryo C: REPLACE_ALL

    @Test
    fun replaceAllReplacesImportedProfileAndPreservesLegacyProfiles() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedProfile("PROFILE-B", "Yerel Profil")
        seedItem("PROFILE-A", "movie", "680", "Yerel Film")
        seedItem("PROFILE-B", "tv", "550", "Yerel Dizi")
        dao.upsertTombstones(
            listOf(
                TombstoneEntity("PROFILE-A", "movie:900", "2026-12-01T10:00:00.000Z"),
                TombstoneEntity("PROFILE-B", "tv:550", "2026-12-01T10:00:00.000Z")
            )
        )

        val incoming = JSONObject()
            .put("version", 4)
            .put("schemaVersion", 3)
            .put("activeProfileId", "PROFILE-A")
            .put(
                "profiles", JSONArray()
                    .put(
                        profileJson("PROFILE-A", "Ana Profil")
                            .put("items", JSONArray().put(itemJson("tv", "1396", "Yedek Dizi")))
                            .put(
                                "deleted_keys", JSONObject()
                                    .put("movie:603", "2026-11-20T10:00:00.000Z")
                                    .put("tv:603", "2026-11-22T10:00:00.000Z")
                            )
                    )
            )
            .toString()

        repository.importJson(incoming, ImportMode.REPLACE_ALL)

        assertEquals(
            "Yedekteki tombstone'lar eksiksiz geri gelmeli",
            mapOf(
                "movie:603" to "2026-11-20T10:00:00.000Z",
                "tv:603" to "2026-11-22T10:00:00.000Z"
            ),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
        assertEquals(
            "Yedekte olmayan kayıt kalmamalı",
            setOf("tv:1396"),
            dao.getSavedItemsForProfile("PROFILE-A").map { it.mediaType + ":" + it.mediaId }.toSet()
        )
        assertNull(dao.getTombstones("PROFILE-A").firstOrNull { it.mediaKey == "movie:900" })
        // Eski ek profil B ve verileri korunur (veri kaybı yok).
        assertEquals(listOf("tv:550"), dao.getSavedItemsForProfile("PROFILE-B").map { it.mediaType + ":" + it.mediaId })
        assertEquals(mapOf("tv:550" to "2026-12-01T10:00:00.000Z"), tombstoneMap(dao.getTombstones("PROFILE-B")))
        assertEquals(setOf("PROFILE-A", "PROFILE-B"),
            dao.getAllProfiles().map { it.profileId }.toSet())
    }

    // ------------------------------------------------- P-008 fixture + normalizasyon

    @Test
    fun p008FixtureTombstonesDecodeAndLegacyMigrationImportKeepsIsolation() = runBlocking {
        val fixture = p008Fixture()
        for (version in listOf("v3", "v4")) {
            val payload = fixture.getJSONObject("input").getJSONObject("payloads").getJSONObject(version).toString()
            val userBackup = CinethosBackupCodec.decode(payload)
            assertEquals(
                "$version: kullanıcı yedeğindeki tüm profiller çözülmeli",
                fixture.getJSONObject("expected").getJSONObject(version).getJSONArray("profiles").length(),
                userBackup.profiles.size
            )
            val decoded = CinethosBackupCodec.decodeLegacyMigration(payload)
            val profileA = decoded.profiles.first { it.profile.profileId == "PROFILE-A" }
            assertEquals(
                "$version: tombstone profili ve damgası korunmalı",
                mapOf("movie:603" to "2026-11-20T10:00:00.000Z"),
                tombstoneMap(profileA.tombstones)
            )
            assertEquals(
                "$version: canlı kayıtlar korunmalı",
                setOf("movie:27205", "tv:1396"),
                profileA.items.map { it.mediaType + ":" + it.mediaId }.toSet()
            )
            val profileB = decoded.profiles.first { it.profile.profileId == "PROFILE-B" }
            assertEquals(emptyMap<String, String>(), tombstoneMap(profileB.tombstones))
        }

        val v4 = fixture.getJSONObject("input").getJSONObject("payloads").getJSONObject("v4").toString()
        val imported = repository.importJson(v4, ImportMode.REPLACE_ALL)
        assertEquals(2, imported.profileCount)
        assertEquals(setOf("PROFILE-A", "PROFILE-B"), dao.getAllProfiles().map { it.profileId }.toSet())
        assertEquals(
            mapOf("movie:603" to "2026-11-20T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
        assertEquals(emptyMap<String, String>(), tombstoneMap(dao.getTombstones("PROFILE-B")))
        assertEquals("activeProfileId yedekten gelmeli", "PROFILE-A", dao.getMetadata("activeProfileId"))

        withFreshDatabase { migrationDb, migrationRepository ->
            migrationRepository.importLegacyMigrationJson(v4)
            val migrationDao = migrationDb.cinethosDao()
            assertEquals(setOf("PROFILE-A", "PROFILE-B"),
                migrationDao.getAllProfiles().map { it.profileId }.toSet())
            assertEquals(
                mapOf("movie:603" to "2026-11-20T10:00:00.000Z"),
                tombstoneMap(migrationDao.getTombstones("PROFILE-A"))
            )
            assertTrue(migrationDao.getTombstones("PROFILE-B").isEmpty())
        }
    }

    @Test
    fun tombstoneForLiveItemIsDroppedLikeHtmlNormalization() = runBlocking {
        // HTML `normalizeProfile`: canlı kaydı olan `deleted_keys` girdisi düşürülür.
        val document = JSONObject()
            .put("version", 4)
            .put(
                "profiles", JSONArray().put(
                    profileJson("PROFILE-A", "Ana Profil")
                        .put(
                            "items",
                            JSONArray().put(itemJson("movie", "603", "Canlı Film"))
                        )
                        .put(
                            "deleted_keys", JSONObject()
                                .put("movie:603", "2026-11-20T10:00:00.000Z")
                                .put("tv:603", "2026-11-22T10:00:00.000Z")
                        )
                )
            )
            .toString()

        val decoded = CinethosBackupCodec.decode(document)
        assertEquals(
            "Canlı kaydın tombstone'u düşürülmeli",
            mapOf("tv:603" to "2026-11-22T10:00:00.000Z"),
            tombstoneMap(decoded.profiles.single().tombstones)
        )

        repository.importJson(document, ImportMode.REPLACE_ALL)
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "603"))
        assertEquals(
            mapOf("tv:603" to "2026-11-22T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
    }

    // ------------------------------------------- Hata ve atomiklik (gerçek Room DB)

    @Test
    fun mergeFailureWhileWritingTombstoneRollsBackEveryBackupTable() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedItem("PROFILE-A", "movie", "680", "Yerel Film")
        dao.upsertTombstones(
            listOf(TombstoneEntity("PROFILE-A", "tv:680", "2026-12-04T10:00:00.000Z"))
        )
        failTombstoneInsert()

        val incoming = JSONObject()
            .put("version", 4)
            .put(
                "profiles", JSONArray()
                    .put(
                        profileJson("PROFILE-A", "Ana Profil")
                            .put("items", JSONArray().put(itemJson("tv", "1396", "Gelen Dizi")))
                            .put("deleted_keys", JSONObject().put("movie:603", "2026-11-20T10:00:00.000Z"))
                    )
                    .put(
                        profileJson("PROFILE-NEW", "Yeni Profil")
                            .put("items", JSONArray().put(itemJson("movie", "42", "Yeni Film")))
                            .put("deleted_keys", JSONObject().put("movie:42", "2026-11-21T10:00:00.000Z"))
                    )
            )
            .toString()

        val failure = runCatching { repository.importJson(incoming, ImportMode.MERGE) }
        assertTrue("Tombstone yazımı başarısız olmalı", failure.isFailure)

        assertNull("Yarım kalan profil yazılmamalı", dao.getProfile("PROFILE-NEW"))
        assertNull("Yarım kalan kayıt yazılmamalı", dao.getSavedItem("PROFILE-A", "tv", "1396"))
        assertNull(dao.getSavedItem("PROFILE-NEW", "movie", "42"))
        assertNotNull("Yerel kayıt korunmalı", dao.getSavedItem("PROFILE-A", "movie", "680"))
        assertEquals(
            mapOf("tv:680" to "2026-12-04T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
        assertEquals(1, dao.getAllTombstones().size)
        assertEquals(setOf("PROFILE-A"), dao.getAllProfiles().map { it.profileId }.toSet())
    }

    @Test
    fun replaceAllFailureWhileWritingTombstoneRestoresPreviousDatabase() = runBlocking {
        seedProfile("PROFILE-A", "Ana Profil")
        seedProfile("PROFILE-B", "Yerel Profil")
        seedItem("PROFILE-A", "movie", "680", "Yerel Film")
        seedItem("PROFILE-B", "tv", "550", "Yerel Dizi")
        dao.upsertTombstones(
            listOf(
                TombstoneEntity("PROFILE-A", "movie:900", "2026-12-01T10:00:00.000Z"),
                TombstoneEntity("PROFILE-B", "tv:550", "2026-12-01T10:00:00.000Z")
            )
        )
        seedMetadata()
        failTombstoneInsert()

        val incoming = JSONObject()
            .put("version", 4)
            .put("activeProfileId", "PROFILE-A")
            .put(
                "profiles", JSONArray().put(
                    profileJson("PROFILE-A", "Ana Profil")
                        .put("items", JSONArray().put(itemJson("tv", "1396", "Yedek Dizi")))
                        .put(
                            "deleted_keys", JSONObject()
                                .put("movie:603", "2026-11-20T10:00:00.000Z")
                                .put("tv:603", "2026-11-22T10:00:00.000Z")
                        )
                )
            )
            .toString()

        val failure = runCatching { repository.importJson(incoming, ImportMode.REPLACE_ALL) }
        assertTrue("Tombstone yazımı başarısız olmalı", failure.isFailure)

        assertEquals("Silinen profiller geri gelmeli", setOf("PROFILE-A", "PROFILE-B"),
            dao.getAllProfiles().map { it.profileId }.toSet())
        assertNotNull(dao.getSavedItem("PROFILE-A", "movie", "680"))
        assertNotNull(dao.getSavedItem("PROFILE-B", "tv", "550"))
        assertNull("Yedekteki kayıt kısmen yazılmamalı", dao.getSavedItem("PROFILE-A", "tv", "1396"))
        assertEquals(
            mapOf("movie:900" to "2026-12-01T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-A"))
        )
        assertEquals(
            mapOf("tv:550" to "2026-12-01T10:00:00.000Z"),
            tombstoneMap(dao.getTombstones("PROFILE-B"))
        )
        assertEquals(2, dao.getAllTombstones().size)
        assertEquals("PROFILE-A", dao.getMetadata("activeProfileId"))
    }

    // ------------------------------------------------------------------- helpers

    private fun failTombstoneInsert() {
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_import_tombstone BEFORE INSERT ON tombstones " +
                "BEGIN SELECT RAISE(ABORT, 'injected import tombstone failure'); END"
        )
    }

    private suspend fun seedProfile(profileId: String, name: String) {
        dao.insertProfile(
            ProfileEntity(profileId, name, "2026-01-01T00:00:00.000Z", "{}", false, 3)
        )
    }

    private suspend fun seedItem(profileId: String, type: String, id: String, title: String) {
        dao.insertSavedItems(
            listOf(
                SavedItemEntity(
                    profileId = profileId,
                    mediaType = type,
                    mediaId = id,
                    title = title,
                    status = "completed",
                    personalRating = null,
                    updatedAt = "2026-01-01T00:00:00.000Z",
                    payloadJson = itemJson(type, id, title).toString()
                )
            )
        )
    }

    private suspend fun seedMetadata() {
        dao.putMetadata(
            listOf(
                DocumentMetadataEntity("activeProfileId", "PROFILE-A"),
                DocumentMetadataEntity("engineVersion", "v3.2.0"),
                DocumentMetadataEntity("revision", "12"),
                DocumentMetadataEntity("updatedAt", "2026-11-30T22:00:00.000Z")
            )
        )
    }

    private fun profileJson(id: String, name: String): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("createdAt", "2026-01-01T00:00:00.000Z")
        .put("preferences", JSONObject())

    private fun itemJson(type: String, id: String, title: String): JSONObject {
        val numeric = id.toLongOrNull()
        return JSONObject()
            .put("id", numeric ?: id)
            .put("media_type", type)
            .put("title", title)
            .put("status", "completed")
            .put("updatedAt", "2026-01-01T00:00:00.000Z")
    }

    private fun tombstoneMap(tombstones: List<TombstoneEntity>): Map<String, String> =
        tombstones.associate { it.mediaKey to it.deletedAt }

    private fun tombstoneMap(json: JSONObject): Map<String, String> {
        val keys = json.keys()
        val result = mutableMapOf<String, String>()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = json.getString(key)
        }
        return result
    }

    private fun itemKeys(items: JSONArray): Set<String> =
        (0 until items.length()).map {
            val item = items.getJSONObject(it)
            item.getString("media_type") + ":" + item.get("id").toString()
        }.toSet()

    private fun p008Fixture(): JSONObject {
        val stream = javaClass.classLoader!!.getResourceAsStream("parity/p-008.json")
            ?: error("P-008 fixture test kaynaklarında bulunamadı: parity/p-008.json")
        return JSONObject(stream.bufferedReader().use { it.readText() })
    }

    private suspend fun withFreshDatabase(block: suspend (CinethosDatabase, CinethosBackupRepository) -> Unit) {
        val fresh = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            CinethosDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            block(fresh, CinethosBackupRepository(fresh))
        } finally {
            fresh.close()
        }
    }

    private fun canonicalJson(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> {
            val keys = mutableListOf<String>()
            val iterator = value.keys()
            while (iterator.hasNext()) keys += iterator.next()
            keys.sorted().joinToString(prefix = "{", postfix = "}") { key ->
                JSONObject.quote(key) + ":" + canonicalJson(value.get(key))
            }
        }
        is JSONArray -> (0 until value.length()).joinToString(prefix = "[", postfix = "]") {
            canonicalJson(value.get(it))
        }
        is String -> JSONObject.quote(value)
        else -> value.toString()
    }
}
