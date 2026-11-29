package com.m3u.data.importing

import dev.oxyroid.parser.m3u.M3UPlaylistParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class M3uImportValidationTest {
    @Test
    fun `playlists without the header are accepted`() {
        val samples = mapOf(
            "starts with extinf" to "#EXTINF:-1,One\nhttps://example.test/1.ts\n",
            "starts with a blank line" to "\n#EXTINF:-1,One\nhttps://example.test/1.ts\n",
            "starts with a byte order mark" to "\uFEFF#EXTINF:-1,One\nhttps://example.test/1.ts\n",
        )
        samples.forEach { (name, source) ->
            val parsed = M3UPlaylistParser.parse(source.byteInputStream()).toList()
            assertTrue(parsed.isNotEmpty(), name)
            assertFalse(M3uImportValidation.rejectsAsInvalid(parsed.size, true), name)
        }
    }

    @Test
    fun `an html page is rejected as an invalid playlist`() {
        val source = "<!doctype html><html><body>Not a playlist</body></html>"

        val parsed = M3UPlaylistParser.parse(source.byteInputStream()).toList()

        assertTrue(
            M3uImportValidation.rejectsAsInvalid(
                parsedChannels = parsed.size,
                sourceHasContent = true,
                firstLine = source,
            )
        )
    }

    @Test
    fun `an empty source is not rejected as an invalid playlist`() {
        assertFalse(M3uImportValidation.rejectsAsInvalid(0, sourceHasContent = false))
    }
}
