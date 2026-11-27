package com.m3u.smartphone.ui.business.channel.components

import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class TrackLabelTest {
    private val us = Locale.US
    private val spain = Locale.forLanguageTag("es-ES")

    @Test
    fun hlsVariantsWithoutResolutionDifferByBitrate() {
        // Like Apple's bipbop: only CODECS and BANDWIDTH in the master playlist.
        val low = TrackInfo(codecs = "avc1.4d401e, mp4a.40.2", bitrate = 232_370)
        val high = TrackInfo(codecs = "avc1.4d401f, mp4a.40.2", bitrate = 1_927_833)
        assertEquals("H.264 · 232 kbps", trackLabel(low, C.TRACK_TYPE_VIDEO, us))
        assertEquals("H.264 · 1.9 Mbps", trackLabel(high, C.TRACK_TYPE_VIDEO, us))
        assertNotEquals(trackLabel(low, C.TRACK_TYPE_VIDEO, us), trackLabel(high, C.TRACK_TYPE_VIDEO, us))
    }

    @Test
    fun videoShowsCodecResolutionAndBitrate() {
        val track = TrackInfo(mimeType = MimeTypes.VIDEO_H265, width = 1920, height = 1080, bitrate = 4_500_000)
        assertEquals("HEVC · 1920×1080 · 4.5 Mbps", trackLabel(track, C.TRACK_TYPE_VIDEO, us))
        assertEquals("HEVC · 1920×1080 · 4,5 Mbps", trackLabel(track, C.TRACK_TYPE_VIDEO, spain))
        assertEquals("HEVC", trackLabel(TrackInfo(codecs = "hvc1.1.6.L120.90"), C.TRACK_TYPE_VIDEO, us))
    }

    @Test
    fun audioShowsLanguageCodecAndChannels() {
        val track = TrackInfo(mimeType = MimeTypes.AUDIO_E_AC3, language = "es", channels = 6, bitrate = 384_000)
        assertEquals("Spanish · E-AC-3 · 5.1 · 384 kbps", trackLabel(track, C.TRACK_TYPE_AUDIO, us))
        assertEquals("Español · E-AC-3 · 5.1 · 384 kbps", trackLabel(track, C.TRACK_TYPE_AUDIO, spain))
        assertEquals("AAC · Stereo", trackLabel(TrackInfo(codecs = "mp4a.40.2", channels = 2), C.TRACK_TYPE_AUDIO, us))
    }

    @Test
    fun subtitlesShowLabelAndLanguage() {
        val track = TrackInfo(mimeType = MimeTypes.TEXT_VTT, label = "CC", language = "en")
        assertEquals("CC · English", trackLabel(track, C.TRACK_TYPE_TEXT, us))
    }

    @Test
    fun unknownTracksGiveAnEmptyLabelForTheFallback() {
        assertEquals("", trackLabel(TrackInfo(), C.TRACK_TYPE_VIDEO, us))
    }
}
