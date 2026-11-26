package com.m3u.data.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration27To28Test {
    @get:Rule
    val migrationHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        databaseClass = M3UDatabase::class.java,
    )

    @Test
    fun mediaInfoTableFollowsItsPlaylist() {
        migrationHelper.createDatabase(DATABASE_NAME, 27).apply {
            execSQL(
                """
                INSERT INTO playlists (
                    title, url, pinned_groups, hidden_groups, source, epg_urls,
                    auto_refresh_programmes, allow_insecure_tls
                ) VALUES ('Playlist', '$PLAYLIST_URL', '[]', '[]', 'm3u', '[]', 0, 0)
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            DATABASE_NAME,
            28,
            true,
            DatabaseMigrations.MIGRATION_27_28,
        )
        migrated.execSQL("PRAGMA foreign_keys = ON")
        migrated.execSQL(
            """
            INSERT INTO channel_media_info (playlist_url, channel_url, video_codec, video_height)
            VALUES ('$PLAYLIST_URL', 'https://example.test/1.ts', 'HEVC', 1080)
            """.trimIndent()
        )
        migrated.execSQL("DELETE FROM playlists WHERE url = '$PLAYLIST_URL'")
        migrated.query("SELECT COUNT(*) FROM channel_media_info").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        migrated.close()
    }

    private companion object {
        const val DATABASE_NAME = "migration-27-28"
        const val PLAYLIST_URL = "https://example.test/playlist.m3u"
    }
}
