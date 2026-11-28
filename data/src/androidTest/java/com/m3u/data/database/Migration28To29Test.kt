package com.m3u.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration28To29Test {
    @get:Rule
    val migrationHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        databaseClass = M3UDatabase::class.java,
    )

    @Test
    fun streamMetadataIndexIsAddedAndKeepsRows() {
        migrationHelper.createDatabase(DATABASE_NAME, 28).apply {
            execSQL(
                """
                INSERT INTO playlists (
                    title, url, pinned_groups, hidden_groups, source, epg_urls,
                    auto_refresh_programmes, allow_insecure_tls
                ) VALUES ('Playlist', '$PLAYLIST_URL', '[]', '[]', 'm3u', '[]', 0, 0)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO streams (
                    url, `group`, title, playlist_url, favourite, relation_id
                ) VALUES ('https://example.test/1.ts', 'News', 'Channel', '$PLAYLIST_URL', 0, 'ref-1')
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            DATABASE_NAME,
            29,
            true,
            DatabaseMigrations.MIGRATION_28_29,
        )
        val indexedColumns = mutableListOf<String>()
        migrated.query(
            "PRAGMA index_info(`index_streams_playlist_url_relation_id`)"
        ).use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) indexedColumns += cursor.getString(name)
        }
        assertEquals(listOf("playlist_url", "relation_id"), indexedColumns)
        val indexNames = mutableListOf<String>()
        migrated.query("PRAGMA index_list(`streams`)").use { cursor ->
            val name = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) indexNames += cursor.getString(name)
        }
        assertTrue(indexNames.contains("index_streams_playlist_url_relation_id"))
        assertFalse(indexNames.contains("index_streams_playlist_url"))
        assertTrue(indexNames.contains("index_streams_favourite"))

        migrated.query(
            "SELECT title, relation_id FROM streams WHERE playlist_url = '$PLAYLIST_URL'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Channel", cursor.getString(0))
            assertEquals("ref-1", cursor.getString(1))
        }
        migrated.close()
    }

    private companion object {
        const val DATABASE_NAME = "migration-28-29"
        const val PLAYLIST_URL = "https://example.test/playlist.m3u"
    }
}
