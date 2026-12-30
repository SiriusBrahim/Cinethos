package app.cinethos.mobile.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * P1-5 — Room 1 → 2 migration testi.
 *
 * Şema dosyaları `app/schemas` altından varlık olarak okunur; build.gradle'daki
 * `test.assets.srcDirs` bunu sağlar. Test, kullanıcı verisinin korunduğunu ve
 * v2'nin yeni `catalog_cache` tablosunu eklediğini doğrular.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class Migration1To2Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CinethosDatabase::class.java
    )

    private val databaseName = "migration-1-2-test.db"

    @Test
    fun migrate1To2KeepsUserDataAndAddsTheCatalogCacheTable() {
        helper.createDatabase(databaseName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO profiles (profileId, name, createdAt, preferencesJson, isDemo, sourceSchemaVersion)
                VALUES ('PROFILE-MIG', 'Mig', '2026-12-01T00:00:00Z', '{}', 0, 3)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO saved_items (profileId, mediaType, mediaId, title, status, personalRating, updatedAt, payloadJson)
                VALUES ('PROFILE-MIG', 'movie', '42', 'Kırk İki', 'completed', 8.5, '2026-12-01T00:00:00Z', '{}')
                """.trimIndent()
            )
        }

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            2,
            true,
            CinethosDatabase.MIGRATION_1_2
        )

        migrated.query("SELECT COUNT(*) FROM profiles").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Profil satırı korunmalı.", 1, cursor.getInt(0))
        }
        migrated.query(
            "SELECT title, status, personalRating FROM saved_items WHERE profileId = 'PROFILE-MIG'"
        ).use { cursor ->
            assertTrue("Kayıtlı yapım korunmalı.", cursor.moveToFirst())
            assertEquals("Kırk İki", cursor.getString(0))
            assertEquals("completed", cursor.getString(1))
            assertEquals(8.5, cursor.getDouble(2), 0.0001)
        }
        migrated.query("PRAGMA table_info(`catalog_cache`)").use { cursor ->
            val columns = buildList {
                while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
            }
            assertEquals(
                listOf("cacheKey", "payloadJson", "fetchedAt", "mediaType", "mediaId"),
                columns
            )
        }
    }
}
