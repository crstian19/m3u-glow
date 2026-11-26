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
class Migration26To27Test {
    @get:Rule
    val migrationHelper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        databaseClass = M3UDatabase::class.java,
    )

    @Test
    fun existingPlaylistsKeepCertificateVerification() {
        migrationHelper.createDatabase(DATABASE_NAME, 26).apply {
            execSQL(
                """
                INSERT INTO playlists (
                    title, url, pinned_groups, hidden_groups, source, epg_urls,
                    auto_refresh_programmes
                ) VALUES ('Playlist', '$PLAYLIST_URL', '[]', '[]', 'm3u', '[]', 0)
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            DATABASE_NAME,
            27,
            true,
            DatabaseMigrations.MIGRATION_26_27,
        )
        migrated.query(
            "SELECT allow_insecure_tls FROM playlists WHERE url = '$PLAYLIST_URL'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        migrated.close()
    }

    private companion object {
        const val DATABASE_NAME = "migration-26-27"
        const val PLAYLIST_URL = "https://example.test/playlist.m3u"
    }
}
