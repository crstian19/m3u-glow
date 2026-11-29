package com.m3u.data.parser.m3u

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.BufferedInputStream

/**
 * Reads the programme guide (EPG) URLs that many IPTV providers put in the
 * playlist header, e.g. `#EXTM3U url-tvg="https://a/guide.xml,https://b/guide.xml.gz"`.
 */
internal object M3uHeader {
    private const val HEADER_MARK = "#EXTM3U"
    private const val BOM = '﻿'
    private val EPG_ATTRIBUTE = Regex(
        """(?:^|\s)(?:url-tvg|x-tvg-url)\s*=\s*(?:"([^"]*)"|'([^']*)'|(\S+))""",
        RegexOption.IGNORE_CASE,
    )

    fun epgUrls(headerLine: String): List<String> {
        val line = headerLine.trimStart(BOM).trim()
        if (!line.startsWith(HEADER_MARK, ignoreCase = true)) return emptyList()
        return EPG_ATTRIBUTE.findAll(line.substring(HEADER_MARK.length))
            .flatMap { match ->
                val value = match.groupValues.drop(1).firstOrNull(String::isNotEmpty).orEmpty()
                value.split(',').asSequence()
            }
            .map(String::trim)
            .filter(::isRemoteUrl)
            .distinct()
            .toList()
    }

    /** Whether the first line is the `#EXTM3U` header every printable playlist starts with. */
    fun isPlaylistHeader(firstLine: String): Boolean =
        firstLine.trimStart(BOM).trim().startsWith(HEADER_MARK, ignoreCase = true)

    private fun isRemoteUrl(value: String): Boolean =
        value.none(Char::isWhitespace) && value.toHttpUrlOrNull() != null
}

/**
 * Returns the first line of the stream without consuming it, reading at most [limit] bytes.
 */
internal fun BufferedInputStream.peekFirstLine(limit: Int = 8192): String {
    mark(limit + 1)
    val bytes = ByteArray(limit)
    var length = 0
    try {
        while (length < limit) {
            val next = read()
            if (next == -1 || next == '\n'.code || next == '\r'.code) break
            bytes[length++] = next.toByte()
        }
    } finally {
        reset()
    }
    return String(bytes, 0, length, Charsets.UTF_8)
}

/**
 * A readable name for a guide added from a playlist header: the file name,
 * or the host when the URL has no path. Never includes credentials or query tokens.
 */
internal fun epgSourceTitle(epgUrl: String): String {
    val withoutScheme = epgUrl.substringAfter("://")
    val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
    val host = authority.substringAfterLast('@').substringBefore(':')
    val fileName = withoutScheme
        .substringBefore('?')
        .substringBefore('#')
        .substringAfter('/', missingDelimiterValue = "")
        .substringAfterLast('/')
    return fileName.ifBlank { host }.ifBlank { "EPG" }
}
