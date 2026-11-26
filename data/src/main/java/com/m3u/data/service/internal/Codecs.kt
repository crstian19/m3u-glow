package com.m3u.data.service.internal

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import io.github.anilbeesetti.nextlib.mediainfo.MediaInfoBuilder

object Codecs {
    /**
     * MPEG-TS reader flags for live IPTV. Broadcast restreams often start without an IDR frame
     * and send H.264 without access unit delimiters; both flags are needed to start playback.
     */
    fun tsExtractorFlags(): Int = FLAG_ALLOW_NON_IDR_KEYFRAMES or FLAG_DETECT_ACCESS_UNITS

    fun createRenderersFactory(context: Context): RenderersFactory {
        return NextRenderersFactory(context).apply {
            setEnableDecoderFallback(true)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        }
    }

    fun getThumbnail(context: Context, uri: Uri): Bitmap? {
        val mediaInfo = MediaInfoBuilder()
            .from(context, uri)
            .build()
        val frame = mediaInfo?.getFrame()
        mediaInfo?.release()
        return frame
    }
}
