package com.m3u.data.service.internal

import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.DataSource
import com.m3u.data.database.model.Playlist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActivePlaybackTest {
    private val hevc = Channel(category = "", title = "4K", url = "https://a/4k.ts", playlistUrl = "https://a/list.m3u")
    private val h264 = Channel(category = "", title = "HD", url = "https://b/hd.ts", playlistUrl = "https://b/list.m3u")
    private val insecure = Playlist(
        title = "Self-signed",
        url = "https://a/list.m3u",
        source = DataSource.M3U,
        allowInsecureTls = true,
    )

    @Test
    fun aGenerationSeesItsOwnChannelAndPlaylist() {
        val active = ActivePlayback()
        active.start(generation = 1, channel = hevc, playlist = insecure)

        assertEquals(hevc, active.of(1)?.channel)
        assertEquals(true, active.of(1)?.playlist?.allowInsecureTls)
    }

    /**
     * A track event from the previous channel arrives after the zap. It used to be stored
     * against whatever the channel flow held then, so the new channel got the old codec badge.
     */
    @Test
    fun eventsFromAnOlderGenerationGetNothing() {
        val active = ActivePlayback()
        active.start(generation = 1, channel = hevc, playlist = insecure)
        active.start(generation = 2, channel = h264, playlist = null)

        assertNull(active.of(1))
        assertEquals(h264, active.of(2)?.channel)
        assertNull(active.of(2)?.playlist, "a normal playlist must not inherit the old switch")
    }

    @Test
    fun nothingIsActiveAfterRelease() {
        val active = ActivePlayback()
        active.start(generation = 1, channel = hevc, playlist = insecure)
        active.clear()

        assertNull(active.of(1))
    }
}
