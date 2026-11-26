package com.m3u.data.database.model

import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelMediaInfoTest {
    @Test
    fun hevcHintsInTitlesAndUrls() {
        val cases = listOf(
            "La 1 HEVC" to "HEVC",
            "La 1 [hevc]" to "HEVC",
            "Movie H.265 FHD" to "HEVC",
            "Movie H265" to "HEVC",
            "Movie.x265.mkv" to "HEVC",
            "La 1 HD" to null,
            "La 1 H.264" to null,
            "CHEVCO News" to null,
            "x2650 channel" to null,
            "" to null,
        )
        cases.forEach { (title, expected) ->
            assertEquals(expected, codecHintFromText(title, "http://host/live/1.ts"), title)
        }
        assertEquals("HEVC", codecHintFromText("News", "http://host/hevc/news.m3u8"))
        assertEquals(null, codecHintFromText(null, null))
    }

    @Test
    fun codecLabelsFromMimeTypes() {
        val cases = mapOf(
            "video/hevc" to "HEVC",
            "VIDEO/HEVC" to "HEVC",
            "video/dolby-vision" to "HEVC",
            "video/avc" to "H.264",
            "video/av01" to "AV1",
            "video/x-vnd.on2.vp9" to "VP9",
            "video/mpeg2" to "MPEG-2",
            "audio/mp4a-latm" to null,
            null to null,
        )
        cases.forEach { (mime, expected) -> assertEquals(expected, videoCodecLabel(mime), "$mime") }
    }

    @Test
    fun resolutionLabels() {
        val cases = mapOf(
            2160 to "4K", 4320 to "4K", 1440 to "1440p", 1080 to "1080p", 1088 to "1080p",
            720 to "720p", 576 to "576p", 480 to "480p", 360 to "360p", 0 to null, null to null,
        )
        cases.forEach { (height, expected) -> assertEquals(expected, videoHeightLabel(height), "$height") }
    }

    @Test
    fun playedCodecWinsOverTheTitleHint() {
        val played = ChannelMediaInfo("p", "u", videoCodec = "H.264", videoHeight = 720)
        assertEquals("H.264 720p", channelCodecBadge(played, title = "News HEVC", url = "u"))
        assertEquals("HEVC", channelCodecBadge(null, title = "News HEVC", url = "u"))
        assertEquals(null, channelCodecBadge(null, title = "News", url = "u"))
        val noHeight = ChannelMediaInfo("p", "u", videoCodec = "HEVC")
        assertEquals("HEVC", channelCodecBadge(noHeight, title = "News", url = "u"))
    }
}
