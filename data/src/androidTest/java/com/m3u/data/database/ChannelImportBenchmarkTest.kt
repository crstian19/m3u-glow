package com.m3u.data.database

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.m3u.data.database.dao.ChannelDao
import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.ChannelMetadataBase
import com.m3u.data.database.model.Playlist
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Imports a generated playlist of [CHANNEL_COUNT] channels and records how long the metadata
 * work takes, both in its pre-fix shape (one UPDATE per channel, no composite index) and with
 * the batched statement and the index. Timings go to logcat under [TAG].
 *
 * The run takes minutes on a device, so it is skipped unless explicitly enabled:
 *
 * ```
 * ./gradlew :data:connectedDebugAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.runImportBenchmark=true
 * ```
 */
@RunWith(AndroidJUnit4::class)
class ChannelImportBenchmarkTest {
    private lateinit var database: M3UDatabase
    private lateinit var channelDao: ChannelDao

    @Before
    fun setUp() {
        assumeTrue(
            "Enable the import benchmark with -e runImportBenchmark=true",
            InstrumentationRegistry.getArguments()
                .getString(BENCHMARK_ARGUMENT) == "true",
        )
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, M3UDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        channelDao = database.channelDao()
        runBlocking {
            database.playlistDao().insertOrReplace(
                Playlist(title = "Benchmark", url = PLAYLIST_URL)
            )
        }
    }

    @After
    fun tearDown() {
        if (this::database.isInitialized) database.close()
    }

    @Test
    fun importTwentyThousandChannels() = runBlocking {
        seedChannelsWithoutMetadata()
        val legacyMillis = measureLegacyRecompute()
        Log.i(TAG, "legacy per-channel recompute without index: ${legacyMillis}ms")

        channelDao.deleteByPlaylistUrl(PLAYLIST_URL)
        val importMillis = measureCurrentImport()
        Log.i(TAG, "batched import with composite index: ${importMillis}ms")

        val stored = channelDao.getByPlaylistUrl(PLAYLIST_URL)
        assertEquals(CHANNEL_COUNT, stored.size)
        stored.forEach { channel ->
            val index = channel.relationId!!.removePrefix("ref-").toInt()
            assertEquals("Title $index", channel.title)
        }
    }

    private suspend fun measureCurrentImport(): Long {
        val started = System.currentTimeMillis()
        channels().chunked(BATCH_SIZE).forEach { batch ->
            channelDao.insertOrReplaceAll(*batch.toTypedArray())
        }
        return System.currentTimeMillis() - started
    }

    private suspend fun seedChannelsWithoutMetadata() {
        channels().chunked(BATCH_SIZE).forEach { batch ->
            channelDao.insertOrReplaceAllRaw(*batch.toTypedArray())
        }
        channelDao.upsertMetadataBases(
            *channels()
                .map { channel ->
                    ChannelMetadataBase(
                        playlistUrl = PLAYLIST_URL,
                        channelReference = channel.relationId!!,
                        title = channel.title,
                        category = channel.category,
                    )
                }
                .toTypedArray()
        )
    }

    private fun measureLegacyRecompute(): Long {
        val sqlite = database.openHelper.writableDatabase
        sqlite.execSQL("DROP INDEX `index_streams_playlist_url_relation_id`")
        val started = System.currentTimeMillis()
        sqlite.beginTransaction()
        try {
            for (index in 1..CHANNEL_COUNT) {
                sqlite.execSQL(
                    LEGACY_RECOMPUTE_SQL
                        .replace(":playlistUrl", "'$PLAYLIST_URL'")
                        .replace(":channelReference", "'ref-$index'")
                )
            }
            sqlite.setTransactionSuccessful()
        } finally {
            sqlite.endTransaction()
        }
        val elapsed = System.currentTimeMillis() - started
        sqlite.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_streams_playlist_url_relation_id` " +
                "ON `streams` (`playlist_url`, `relation_id`)"
        )
        return elapsed
    }

    private fun channels(): List<Channel> = (1..CHANNEL_COUNT).map { index ->
        Channel(
            url = "https://example.test/$index.ts",
            category = "Category $index",
            title = "Title $index",
            playlistUrl = PLAYLIST_URL,
            relationId = "ref-$index",
        )
    }

    private companion object {
        const val TAG = "ImportPerformance"
        const val BENCHMARK_ARGUMENT = "runImportBenchmark"
        const val CHANNEL_COUNT = 20_000
        const val BATCH_SIZE = 500
        const val PLAYLIST_URL = "https://example.test/benchmark.m3u"

        /** The statement shape before the fix: one UPDATE filtered by a single reference. */
        val LEGACY_RECOMPUTE_SQL = """
            UPDATE streams
            SET title = COALESCE(
                    (
                        SELECT overlay.title
                        FROM extension_channel_metadata_overlays AS overlay
                        WHERE overlay.playlist_url = :playlistUrl
                        AND overlay.channel_reference = :channelReference
                        AND overlay.title IS NOT NULL
                        ORDER BY overlay.extension_id ASC
                        LIMIT 1
                    ),
                    (
                        SELECT base.title
                        FROM channel_metadata_bases AS base
                        WHERE base.playlist_url = :playlistUrl
                        AND base.channel_reference = :channelReference
                    ),
                    title
                ),
                `group` = COALESCE(
                    (
                        SELECT overlay.category
                        FROM extension_channel_metadata_overlays AS overlay
                        WHERE overlay.playlist_url = :playlistUrl
                        AND overlay.channel_reference = :channelReference
                        AND overlay.category IS NOT NULL
                        ORDER BY overlay.extension_id ASC
                        LIMIT 1
                    ),
                    (
                        SELECT base.category
                        FROM channel_metadata_bases AS base
                        WHERE base.playlist_url = :playlistUrl
                        AND base.channel_reference = :channelReference
                    ),
                    `group`
                )
            WHERE playlist_url = :playlistUrl
            AND relation_id = :channelReference
        """
    }
}
