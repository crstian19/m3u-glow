package com.m3u.data.parser.m3u

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.BufferedInputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class M3uHeaderTest {
    @Test
    fun `reads guide urls from the playlist header`() {
        val cases = listOf(
            "plain double quotes" to
                ("#EXTM3U url-tvg=\"https://a.test/guide.xml\"" to listOf("https://a.test/guide.xml")),
            "x-tvg-url alias" to
                ("#EXTM3U x-tvg-url=\"https://a.test/guide.xml.gz\"" to listOf("https://a.test/guide.xml.gz")),
            "comma separated list" to
                ("#EXTM3U url-tvg=\"https://a.test/1.xml, https://b.test/2.xml\"" to
                    listOf("https://a.test/1.xml", "https://b.test/2.xml")),
            "single quotes and other attributes" to
                ("#EXTM3U tvg-shift=1 url-tvg='http://a.test/g.xml' refresh=3600" to listOf("http://a.test/g.xml")),
            "unquoted value" to
                ("#EXTM3U url-tvg=https://a.test/g.xml" to listOf("https://a.test/g.xml")),
            "both attributes, duplicates removed" to
                ("#EXTM3U url-tvg=\"https://a.test/g.xml\" x-tvg-url=\"https://a.test/g.xml\"" to
                    listOf("https://a.test/g.xml")),
            "byte order mark and lower case header" to
                ("﻿#extm3u URL-TVG=\"https://a.test/g.xml\"" to listOf("https://a.test/g.xml")),
            "whitespace before the byte order mark" to
                (" \t﻿ #EXTM3U url-tvg=\"https://a.test/g.xml\"" to listOf("https://a.test/g.xml")),
            "header without guide" to ("#EXTM3U" to emptyList()),
            "empty guide" to ("#EXTM3U url-tvg=\"\"" to emptyList()),
            "not a header" to ("#EXTINF:-1 url-tvg=\"https://a.test/g.xml\",Name" to emptyList()),
            "non http schemes are ignored" to
                ("#EXTM3U url-tvg=\"file:///sdcard/g.xml,javascript:alert(1),content://x\"" to emptyList()),
            "scheme without host" to ("#EXTM3U url-tvg=\"https://,http://a.test/g.xml\"" to
                listOf("http://a.test/g.xml")),
            "single label hosts are allowed for home servers" to
                ("#EXTM3U url-tvg=\"http://tvheadend:9981/xmltv\"" to listOf("http://tvheadend:9981/xmltv")),
            "attribute name must not be a suffix" to
                ("#EXTM3U my-url-tvg=\"https://a.test/g.xml\"" to emptyList()),
        )
        cases.forEach { (name, case) ->
            val (line, expected) = case
            assertEquals(expected, M3uHeader.epgUrls(line), name)
        }
    }

    @Test
    fun `returned urls are always remote and never blank`() {
        val random = Random(seed = 7)
        val pieces = listOf(
            "#EXTM3U", " ", "url-tvg=", "x-tvg-url=", "\"", "'", ",", ",,", "https://", "http://",
            "a.test/g.xml", "file:///x", "", "=", "﻿", "\t", "URL-TVG=", "#EXTINF:", "\"\"",
        )
        repeat(20_000) {
            val line = buildString { repeat(random.nextInt(1, 12)) { append(pieces.random(random)) } }
            M3uHeader.epgUrls(line).forEach { url ->
                assertTrue(url.isNotBlank(), "blank url from <$line>")
                assertTrue(
                    url.startsWith("http://", true) || url.startsWith("https://", true),
                    "non remote url <$url> from <$line>",
                )
                assertFalse(url.contains(','), "unsplit url <$url> from <$line>")
                assertTrue(url.toHttpUrlOrNull() != null, "invalid url <$url> from <$line>")
            }
        }
    }

    @Test
    fun `peeking the first line does not consume the stream`() {
        val text = "#EXTM3U url-tvg=\"https://a.test/g.xml\"\r\n#EXTINF:-1,One\nhttps://a.test/1\n"
        val stream = BufferedInputStream(text.byteInputStream())

        assertEquals("#EXTM3U url-tvg=\"https://a.test/g.xml\"", stream.peekFirstLine())
        assertEquals(text, stream.readBytes().decodeToString())
    }

    @Test
    fun `peeking stops at the limit and still rewinds`() {
        val text = "x".repeat(100)
        val stream = BufferedInputStream(text.byteInputStream())

        assertEquals("x".repeat(10), stream.peekFirstLine(limit = 10))
        assertEquals(text, stream.readBytes().decodeToString())
    }

    @Test
    fun `guide titles never leak credentials or tokens`() {
        val cases = listOf(
            "https://a.test/epg/guide.xml.gz" to "guide.xml.gz",
            "https://user:secret@a.test/guide.xml?token=abc" to "guide.xml",
            "https://user:secret@a.test:8080/?token=abc" to "a.test",
            "https://a.test" to "a.test",
            "https://a.test/xmltv.php?username=u&password=p" to "xmltv.php",
        )
        cases.forEach { (url, expected) ->
            val title = epgSourceTitle(url)
            assertEquals(expected, title, url)
            listOf("secret", "token", "abc", "password", "user:").forEach { sensitive ->
                assertFalse(title.contains(sensitive), "$url -> $title")
            }
        }
    }
}
