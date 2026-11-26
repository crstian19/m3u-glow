package com.m3u.data.database.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Video codec and height seen the last time a channel played. Keyed by URL, not by channel id,
 * so it survives playlist refreshes that delete and re-insert channels.
 */
@Entity(
    tableName = "channel_media_info",
    primaryKeys = ["playlist_url", "channel_url"],
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["url"],
            childColumns = ["playlist_url"],
            onUpdate = ForeignKey.CASCADE,
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
@Immutable
data class ChannelMediaInfo(
    @ColumnInfo(name = "playlist_url")
    val playlistUrl: String,
    @ColumnInfo(name = "channel_url")
    val channelUrl: String,
    @ColumnInfo(name = "video_codec")
    val videoCodec: String,
    @ColumnInfo(name = "video_height")
    val videoHeight: Int? = null,
)

private val HEVC_HINT = Regex("""(?i)(?<![a-z0-9])(hevc|h\.?265|x265)(?![a-z0-9])""")

/** Short label for a video MIME type, or null for codecs not worth a badge. */
fun videoCodecLabel(mimeType: String?): String? = when (mimeType?.lowercase()) {
    "video/hevc", "video/dolby-vision" -> "HEVC"
    "video/avc" -> "H.264"
    "video/av01" -> "AV1"
    "video/x-vnd.on2.vp9" -> "VP9"
    "video/mpeg2" -> "MPEG-2"
    else -> null
}

/** Resolution label for a video height in pixels. */
fun videoHeightLabel(height: Int?): String? = when {
    height == null || height <= 0 -> null
    height >= 2160 -> "4K"
    height >= 1440 -> "1440p"
    height >= 1080 -> "1080p"
    height >= 720 -> "720p"
    height >= 576 -> "576p"
    height >= 480 -> "480p"
    else -> "${height}p"
}

/** "HEVC" when the playlist marks the channel as HEVC in its title or URL. */
fun codecHintFromText(vararg texts: String?): String? =
    if (texts.any { it != null && HEVC_HINT.containsMatchIn(it) }) "HEVC" else null

/**
 * Badge shown next to a channel name. What the player actually saw wins; before the first
 * play, fall back to what the playlist says in the title or URL.
 */
fun channelCodecBadge(info: ChannelMediaInfo?, title: String, url: String): String? {
    if (info != null) {
        return listOfNotNull(info.videoCodec, videoHeightLabel(info.videoHeight))
            .joinToString(" ")
    }
    return codecHintFromText(title, url)
}
