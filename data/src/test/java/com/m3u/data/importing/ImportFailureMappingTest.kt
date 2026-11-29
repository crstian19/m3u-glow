package com.m3u.data.importing

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImportFailureMappingTest {
    @Test
    fun `network failures map to no connection`() {
        listOf(
            UnknownHostException(),
            ConnectException(),
            SocketTimeoutException(),
        ).forEach { error ->
            assertEquals(ImportFailure.NoConnection, importFailureOf(error), error.toString())
        }
    }

    @Test
    fun `tls failures map to the secure connection reason`() {
        assertEquals(
            ImportFailure.Tls,
            importFailureOf(SSLHandshakeException("certificate rejected")),
        )
    }

    @Test
    fun `http status keeps only the code`() {
        assertEquals(ImportFailure.HttpStatus(403), importFailureOf(HttpStatusException(403)))
    }

    @Test
    fun `invalid playlists and cancellations are their own reasons`() {
        assertEquals(
            ImportFailure.InvalidFormat,
            importFailureOf(InvalidPlaylistFormatException()),
        )
        assertEquals(
            ImportFailure.Cancelled,
            importFailureOf(kotlinx.coroutines.CancellationException()),
        )
    }

    @Test
    fun `an unknown exception stays unknown`() {
        assertEquals(ImportFailure.Unknown, importFailureOf(IllegalStateException("boom")))
    }

    @Test
    fun `a wrapped failure keeps its reason`() {
        assertEquals(
            ImportFailure.HttpStatus(500),
            importFailureOf(RuntimeException(HttpStatusException(500))),
        )
    }

    @Test
    fun `failure reporting logs the original error and maps the reason`() {
        val error = HttpStatusException(500)
        var logged: Throwable? = null

        val progress = importFailureProgress(error) { logged = it }

        assertEquals(error, logged)
        assertEquals(ImportStep.FAILED, progress.step)
        assertEquals(ImportFailure.HttpStatus(500), progress.failure)
    }

    @Test
    fun `retry only makes sense for transient reasons`() {
        assertTrue(ImportFailure.NoConnection.isRetryable)
        assertTrue(ImportFailure.Unknown.isRetryable)
        assertTrue(ImportFailure.HttpStatus(500).isRetryable)
        assertTrue(ImportFailure.HttpStatus(429).isRetryable)
        assertFalse(ImportFailure.HttpStatus(403).isRetryable)
        assertFalse(ImportFailure.Tls.isRetryable)
        assertFalse(ImportFailure.InvalidFormat.isRetryable)
        assertFalse(ImportFailure.Cancelled.isRetryable)
    }
}

class ImportProgressWorkDataTest {
    @Test
    fun `every step round trips through work data values`() {
        val values = listOf(
            ImportProgress(ImportStep.DOWNLOADING, bytesRead = 10, bytesTotal = 20),
            ImportProgress(ImportStep.READING, current = 18_240),
            ImportProgress(ImportStep.SAVING, current = 9_500, total = 18_240),
            ImportProgress(ImportStep.PROGRAMME_GUIDE, current = 120_000),
            ImportProgress(
                ImportStep.DONE,
                current = 18_240,
                total = 18_240,
                groups = 42,
                elapsedMillis = 72_000,
            ),
            ImportProgress(
                ImportStep.FAILED,
                failure = ImportFailure.HttpStatus(403),
                terminal = true,
            ),
        )

        values.forEach { progress ->
            assertEquals(progress, importProgressOf(progress.toValues()), progress.toString())
        }
    }

    @Test
    fun `work without import progress has no state`() {
        assertEquals(null, importProgressOf(errorValues()))
    }

    private fun errorValues(): Map<String, Any?> = mapOf("progress" to 0)
}
