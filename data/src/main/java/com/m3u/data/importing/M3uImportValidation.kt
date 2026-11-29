package com.m3u.data.importing

/**
 * Decides when an M3U import is not a playlist at all.
 *
 * Providers ship playlists that start with `#EXTINF`, a blank line or a BOM, so the header is
 * not required. Only a source that did contain bytes but yielded no channel is rejected.
 */
internal object M3uImportValidation {
    /**
     * A source that starts with markup is not a playlist, even though the permissive parser
     * can turn an HTML line into a bogus channel. Nothing else requires the `#EXTM3U` header.
     */
    fun rejectsAsInvalid(
        parsedChannels: Int,
        sourceHasContent: Boolean,
        firstLine: String = "",
    ): Boolean {
        if (!sourceHasContent) return false
        if (firstLine.trimStart('\uFEFF').trimStart().startsWith("<")) return true
        return parsedChannels == 0
    }
}
