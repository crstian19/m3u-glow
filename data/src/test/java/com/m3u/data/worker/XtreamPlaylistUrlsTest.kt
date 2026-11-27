package com.m3u.data.worker

import com.m3u.data.database.model.DataSource
import com.m3u.data.parser.xtream.XtreamInput
import kotlin.test.Test
import kotlin.test.assertEquals

/** The playlists that get the certificate switch after an Xtream subscription. */
class XtreamPlaylistUrlsTest {
    private val input = XtreamInput(basicUrl = "https://provider.example:8443", username = "u", password = "p")

    @Test
    fun aNewAccountCreatesLiveSeriesAndVodPlaylists() {
        val urls = xtreamPlaylistUrls("", input.basicUrl, input.username, input.password)
        assertEquals(
            listOf(DataSource.Xtream.TYPE_LIVE, DataSource.Xtream.TYPE_SERIES, DataSource.Xtream.TYPE_VOD),
            urls.map { XtreamInput.decodeFromPlaylistUrl(it).type },
        )
    }

    @Test
    fun aRefreshOfOneTypeKeepsOnlyThatPlaylist() {
        val vod = XtreamInput.encodeToPlaylistUrl(input.copy(type = DataSource.Xtream.TYPE_VOD))
        assertEquals(listOf(vod), xtreamPlaylistUrls(vod, input.basicUrl, input.username, input.password))
    }
}
