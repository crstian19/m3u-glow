package com.m3u.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.m3u.data.database.dao.ChannelDao
import com.m3u.data.database.dao.RECOMPUTE_EFFECTIVE_METADATA_SQL
import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.ChannelMetadataBase
import com.m3u.data.database.model.ExtensionChannelMetadataOverlay
import com.m3u.data.database.model.Playlist
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChannelMetadataRecomputeTest {
    private lateinit var database: M3UDatabase
    private lateinit var channelDao: ChannelDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, M3UDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        channelDao = database.channelDao()
        runBlocking {
            database.playlistDao().insertOrReplace(
                Playlist(title = "Playlist", url = PLAYLIST_URL)
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun overlayWinsOverBaseAndBaseWinsOverStoredValue() = runBlocking {
        insertRawChannel(reference = "ref-a", title = "Stored", category = "StoredCat")

        channelDao.upsertMetadataBases(
            ChannelMetadataBase(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                title = "Base",
                category = "BaseCat",
            )
        )
        channelDao.recomputeEffectiveMetadata(PLAYLIST_URL, listOf("ref-a"))
        assertChannel(reference = "ref-a", title = "Base", category = "BaseCat")

        channelDao.upsertMetadataOverlays(
            ExtensionChannelMetadataOverlay(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                extensionId = "ext-z",
                title = null,
                category = "OverlayCat",
            )
        )
        channelDao.recomputeEffectiveMetadata(PLAYLIST_URL, listOf("ref-a"))
        assertChannel(reference = "ref-a", title = "Base", category = "OverlayCat")

        channelDao.upsertMetadataOverlays(
            ExtensionChannelMetadataOverlay(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                extensionId = "ext-a",
                title = "Overlay",
                category = null,
            )
        )
        channelDao.recomputeEffectiveMetadata(PLAYLIST_URL, listOf("ref-a"))
        assertChannel(reference = "ref-a", title = "Overlay", category = "OverlayCat")
    }

    @Test
    fun firstOverlayByExtensionIdProvidesTheValue() = runBlocking {
        insertRawChannel(reference = "ref-a", title = "Stored", category = "StoredCat")
        channelDao.upsertMetadataBases(
            ChannelMetadataBase(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                title = "Base",
                category = "BaseCat",
            )
        )
        channelDao.upsertMetadataOverlays(
            ExtensionChannelMetadataOverlay(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                extensionId = "ext-z",
                title = "Z",
                category = "ZCat",
            ),
            ExtensionChannelMetadataOverlay(
                playlistUrl = PLAYLIST_URL,
                channelReference = "ref-a",
                extensionId = "ext-a",
                title = "A",
                category = "ACat",
            ),
        )

        channelDao.recomputeEffectiveMetadata(PLAYLIST_URL, listOf("ref-a"))

        assertChannel(reference = "ref-a", title = "A", category = "ACat")
    }

    @Test
    fun channelWithoutMetadataKeepsItsStoredValue() = runBlocking {
        insertRawChannel(reference = "ref-a", title = "Stored", category = "StoredCat")
        insertRawChannel(reference = null, title = "Loose", category = "LooseCat")

        channelDao.recomputeEffectiveMetadata(PLAYLIST_URL, listOf("ref-a", "ref-missing"))

        assertChannel(reference = "ref-a", title = "Stored", category = "StoredCat")
        val loose = channelDao.getByPlaylistUrl(PLAYLIST_URL).single { it.relationId == null }
        assertEquals("Loose", loose.title)
        assertEquals("LooseCat", loose.category)
    }

    @Test
    fun synchronizeMetadataBasesCoversEveryChannelInTheBatch() = runBlocking {
        val channels = (1..1_200).map { index ->
            Channel(
                url = "https://example.test/$index",
                category = "Category $index",
                title = "Title $index",
                playlistUrl = PLAYLIST_URL,
                relationId = "ref-$index",
            )
        }

        channelDao.insertOrReplaceAll(*channels.toTypedArray())

        val stored = channelDao.getByPlaylistUrl(PLAYLIST_URL)
        assertEquals(channels.size, stored.size)
        stored.forEach { channel ->
            val index = channel.relationId!!.removePrefix("ref-").toInt()
            assertEquals("Title $index", channel.title)
            assertEquals("Category $index", channel.category)
        }
        assertEquals(channels.size, channelDao.getMetadataBases(PLAYLIST_URL).size)
    }

    @Test
    fun recomputeStatementSearchesTheBatchIndex() = runBlocking {
        insertRawChannel(reference = "ref-a", title = "A", category = "ACat")
        insertRawChannel(reference = "ref-b", title = "B", category = "BCat")
        val sql = RECOMPUTE_EFFECTIVE_METADATA_SQL
            .replace(":playlistUrl", "'$PLAYLIST_URL'")
            .replace(":channelReferences", "'ref-a', 'ref-b'")

        val plan = mutableListOf<String>()
        database.openHelper.writableDatabase
            .query("EXPLAIN QUERY PLAN $sql")
            .use { cursor ->
                val detail = cursor.getColumnIndexOrThrow("detail")
                while (cursor.moveToNext()) plan += cursor.getString(detail)
            }

        assertTrue(
            "Expected a search over the composite index, got: $plan",
            plan.any { it.contains("USING INDEX index_streams_playlist_url_relation_id") },
        )
        assertFalse(
            "The statement must not scan the playlist rows: $plan",
            plan.any { it.trim().startsWith("SCAN streams") },
        )
    }

    @Test
    fun recomputeReportsTheUpdatedRowCount() = runBlocking {
        insertRawChannel(reference = "ref-a", title = "A", category = "ACat")
        insertRawChannel(reference = "ref-b", title = "B", category = "BCat")

        val updated = channelDao.recomputeEffectiveMetadata(
            playlistUrl = PLAYLIST_URL,
            channelReferences = listOf("ref-a", "ref-b", "ref-missing"),
        )

        assertEquals(2, updated)
    }

    private suspend fun insertRawChannel(
        reference: String?,
        title: String,
        category: String,
    ) {
        channelDao.insertOrReplaceAllRaw(
            Channel(
                url = "https://example.test/${reference ?: title}",
                category = category,
                title = title,
                playlistUrl = PLAYLIST_URL,
                relationId = reference,
            )
        )
    }

    private suspend fun assertChannel(
        reference: String,
        title: String,
        category: String,
    ) {
        val channel = channelDao.getByPlaylistUrlAndRelationId(PLAYLIST_URL, reference)
        assertEquals(title, channel?.title)
        assertEquals(category, channel?.category)
    }

    private companion object {
        const val PLAYLIST_URL = "https://example.test/playlist.m3u"
    }
}
