package com.m3u.smartphone.ui.business.channel.components

import java.util.Locale
import com.m3u.smartphone.ui.material.components.ListSegment
import com.m3u.data.database.model.videoCodecLabel
import androidx.media3.common.MimeTypes
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.media3.common.C
import androidx.media3.common.Format
import com.m3u.data.service.PlayerTrack
import com.m3u.i18n.R.string

@Composable
internal fun FormatItem(
    track: PlayerTrack,
    type: @C.TrackType Int,
    selected: Boolean,
    segment: ListSegment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val fallback = stringResource(string.feat_channel_track_unknown)
    val text = remember(track.format, type, locale) {
        trackLabel(track.format.toTrackInfo(), type, locale)
    }.ifBlank { fallback }
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = segment.index, count = segment.count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        trailingContent = if (selected) {
            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null) }
        } else {
            null
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text)
    }
}

/** The parts of a Media3 [Format] that a track label needs; kept plain so it is easy to test. */
internal data class TrackInfo(
    val label: String? = null,
    val language: String? = null,
    val mimeType: String? = null,
    val codecs: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val bitrate: Int = 0,
    val channels: Int = 0,
)

internal fun Format.toTrackInfo() = TrackInfo(
    label = label,
    language = language,
    mimeType = sampleMimeType,
    codecs = codecs,
    width = width,
    height = height,
    bitrate = bitrate,
    channels = channelCount,
)

/**
 * One line that tells tracks apart: HLS variants often share a codec and have no resolution,
 * so the bitrate is what differs.
 */
internal fun trackLabel(track: TrackInfo, type: @C.TrackType Int, locale: Locale): String = when (type) {
    C.TRACK_TYPE_VIDEO -> listOfNotNull(
        track.label?.takeIf(String::isNotBlank),
        videoCodecLabel(track.mimeType) ?: videoCodecFromCodecs(track.codecs),
        if (track.width > 0 && track.height > 0) "${track.width}×${track.height}" else null,
        bitrateLabel(track.bitrate, locale),
    )

    C.TRACK_TYPE_AUDIO -> listOfNotNull(
        track.label?.takeIf(String::isNotBlank),
        track.language?.takeIf(String::isNotBlank)?.let { languageName(it, locale) },
        audioCodecLabel(track.mimeType) ?: audioCodecFromCodecs(track.codecs),
        channelLabel(track.channels),
        bitrateLabel(track.bitrate, locale),
    )

    C.TRACK_TYPE_TEXT -> listOfNotNull(
        track.label?.takeIf(String::isNotBlank),
        track.language?.takeIf(String::isNotBlank)?.let { languageName(it, locale) },
    )

    else -> listOfNotNull(track.mimeType)
}.distinct().joinToString(separator = " · ")

/** RFC 6381 codec strings, as HLS master playlists give them in CODECS. */
private fun String?.codecEntries(): List<String> =
    this?.split(',')?.map { it.trim().lowercase() }.orEmpty()

private fun videoCodecFromCodecs(codecs: String?): String? = codecs.codecEntries().firstNotNullOfOrNull {
    when {
        it.startsWith("avc1") || it.startsWith("avc3") -> "H.264"
        it.startsWith("hvc1") || it.startsWith("hev1") -> "HEVC"
        it.startsWith("av01") -> "AV1"
        it.startsWith("vp09") || it.startsWith("vp9") -> "VP9"
        else -> null
    }
}

private fun audioCodecFromCodecs(codecs: String?): String? = codecs.codecEntries().firstNotNullOfOrNull {
    when {
        it.startsWith("mp4a.40") -> "AAC"
        it == "ac-3" -> "AC-3"
        it == "ec-3" -> "E-AC-3"
        it == "opus" -> "Opus"
        it == "mp4a.6b" || it == "mp4a.69" -> "MP3"
        else -> null
    }
}
private fun bitrateLabel(bitrate: Int, locale: Locale): String? = when {
    bitrate <= 0 -> null
    bitrate >= 1_000_000 -> String.format(locale, "%.1f Mbps", bitrate / 1_000_000.0)
    else -> "${bitrate / 1_000} kbps"
}

private fun audioCodecLabel(mimeType: String?): String? = when (mimeType) {
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_AC3 -> "AC-3"
    MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "E-AC-3"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_MPEG -> "MP3"
    MimeTypes.AUDIO_MPEG_L2 -> "MP2"
    MimeTypes.AUDIO_DTS -> "DTS"
    MimeTypes.AUDIO_TRUEHD -> "TrueHD"
    MimeTypes.AUDIO_FLAC -> "FLAC"
    else -> null
}

private fun channelLabel(channels: Int): String? = when {
    channels <= 0 -> null
    channels == 1 -> "Mono"
    channels == 2 -> "Stereo"
    channels == 6 -> "5.1"
    channels == 8 -> "7.1"
    else -> "${channels}ch"
}

private fun languageName(tag: String, locale: Locale): String =
    Locale.forLanguageTag(tag).getDisplayLanguage(locale)
        .takeIf(String::isNotBlank)
        ?.replaceFirstChar { it.titlecase(locale) }
        ?: tag
