package com.m3u.data.importing

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ImportProgressTextTest {
    private val formatter = ImportProgressTextFormatter(
        locale = Locale.US,
        resources = EnglishResources,
    )

    @Test
    fun `downloading with a known total shows both sizes`() {
        assertEquals(
            "Downloading playlist · 12.4 MB of 30 MB",
            formatter.text(
                ImportProgress(
                    step = ImportStep.DOWNLOADING,
                    bytesRead = 13_002_342L,
                    bytesTotal = 31_457_280L,
                )
            ),
        )
    }

    @Test
    fun `downloading without a total shows the read size only`() {
        assertEquals(
            "Downloading playlist · 12.4 MB",
            formatter.text(
                ImportProgress(
                    step = ImportStep.DOWNLOADING,
                    bytesRead = 13_002_342L,
                    bytesTotal = null,
                )
            ),
        )
    }

    @Test
    fun `reading shows channels found`() {
        assertEquals(
            "Reading channels · 18,240 found",
            formatter.text(ImportProgress(step = ImportStep.READING, current = 18_240L)),
        )
        assertEquals(
            "Reading channels · 1 channel found",
            formatter.text(ImportProgress(step = ImportStep.READING, current = 1L)),
        )
    }

    @Test
    fun `saving shows the saved and staged totals`() {
        assertEquals(
            "Saving channels · 9,500 of 18,240",
            formatter.text(
                ImportProgress(
                    step = ImportStep.SAVING,
                    current = 9_500L,
                    total = 18_240L,
                )
            ),
        )
    }

    @Test
    fun `programme guide shows programmes loaded`() {
        assertEquals(
            "Loading programme guide · 120,000 programmes",
            formatter.text(
                ImportProgress(step = ImportStep.PROGRAMME_GUIDE, current = 120_000L)
            ),
        )
    }

    @Test
    fun `done shows channels, groups and elapsed time`() {
        assertEquals(
            "Playlist ready · 18,240 channels in 42 groups · 1 min 12 s",
            formatter.text(
                ImportProgress(
                    step = ImportStep.DONE,
                    current = 18_240L,
                    total = 18_240L,
                    groups = 42L,
                    elapsedMillis = 72_000L,
                )
            ),
        )
    }

    @Test
    fun `every failure has a specific reason`() {
        val expected = mapOf(
            ImportFailure.NoConnection to "No connection",
            ImportFailure.HttpStatus(403) to "Server answered 403",
            ImportFailure.Tls to "Secure connection failed",
            ImportFailure.InvalidFormat to "Not a valid M3U playlist",
            ImportFailure.Cancelled to "Cancelled",
            ImportFailure.Unknown to "unknown error",
        )
        expected.forEach { (failure, text) ->
            assertEquals(
                text,
                formatter.text(ImportProgress(step = ImportStep.FAILED, failure = failure)),
                failure.toString(),
            )
        }
    }

    @Test
    fun `failure text never includes the url or credentials`() {
        val url = "https://user:password@example.test/playlist.m3u?username=alice&password=s3cret"
        val failures = listOf(
            importFailureOf(java.io.IOException("failed to read $url")),
            importFailureOf(HttpStatusException(403)),
            importFailureOf(javax.net.ssl.SSLHandshakeException(url)),
            importFailureOf(java.net.UnknownHostException(url)),
            ImportFailure.Cancelled,
        )
        failures.forEach { failure ->
            val text = formatter.text(ImportProgress(step = ImportStep.FAILED, failure = failure))
            listOf("username", "password", "alice", "s3cret", "example.test", "https://")
                .forEach { secret ->
                    assertFalse(text.contains(secret, ignoreCase = true), "$failure -> $text")
                }
        }
    }
}

/** English phrasing identical to the default resources, so the formatter can run on the JVM. */
private object EnglishResources : ImportProgressTextResources {
    override fun downloading(bytes: String, total: String?): String =
        if (total == null) "Downloading playlist · $bytes"
        else "Downloading playlist · $bytes of $total"

    override fun reading(count: Int, formattedCount: String): String =
        if (count == 1) "Reading channels · $formattedCount channel found"
        else "Reading channels · $formattedCount found"

    override fun saving(formattedCurrent: String, formattedTotal: String): String =
        "Saving channels · $formattedCurrent of $formattedTotal"

    override fun programmeGuide(count: Int, formattedCount: String): String =
        if (count == 1) "Loading programme guide · $formattedCount programme"
        else "Loading programme guide · $formattedCount programmes"

    override fun ready(
        channelCount: Int,
        formattedChannels: String,
        groupCount: Int,
        formattedGroups: String,
        elapsed: String,
    ): String {
        val channels = if (channelCount == 1) "$formattedChannels channel"
        else "$formattedChannels channels"
        val groups = if (groupCount == 1) "$formattedGroups group"
        else "$formattedGroups groups"
        return "Playlist ready · $channels in $groups · $elapsed"
    }

    override fun failure(failure: ImportFailure): String = when (failure) {
        ImportFailure.NoConnection -> "No connection"
        is ImportFailure.HttpStatus -> "Server answered ${failure.code}"
        ImportFailure.Tls -> "Secure connection failed"
        ImportFailure.InvalidFormat -> "Not a valid M3U playlist"
        ImportFailure.Cancelled -> "Cancelled"
        ImportFailure.Unknown -> "unknown error"
    }
}
