package com.m3u.data.importing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Mirrors the order in which [PlaylistRepositoryImpl] drives an M3U import: the stream is read
 * and channels are staged at the same time, then the staged records are saved in batches.
 */
class M3uImportProgressOrderTest {
    @Test
    fun `m3u reports downloading, reading, saving with totals and done`() {
        var now = 0L
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }, { now })

        // A fake streamed source: bytes arrive while the parser finds channels.
        session.startDownloading()
        session.downloading(1_024L, bytesTotal = null)
        session.reading(500L)
        session.reading(1_000L)
        session.downloading(2_048L, bytesTotal = 2_048L)
        session.downloadFinished()
        session.reading(1_000L)

        // The save batches know the staged total.
        session.saving(current = 500L, total = 1_000L)
        session.saving(current = 1_000L, total = 1_000L)

        now = 72_000L
        session.done(channels = 1_000L, groups = 12L)

        assertEquals(
            listOf(
                ImportStep.DOWNLOADING,
                ImportStep.READING,
                ImportStep.SAVING,
                ImportStep.DONE,
            ),
            states.map(ImportProgress::step).distinct(),
        )
        assertTrue(states.all { it.step != ImportStep.SAVING || it.total == 1_000L })

        val reading = states.last { it.step == ImportStep.READING }
        assertEquals(1_000L, reading.current)

        val saving = states.filter { it.step == ImportStep.SAVING }
        assertEquals(listOf(500L, 1_000L), saving.map { it.current })
        assertEquals(listOf(1_000L, 1_000L), saving.map { it.total })

        val done = assertNotNull(states.lastOrNull { it.step == ImportStep.DONE })
        assertEquals(1_000L, done.current)
        assertEquals(12L, done.groups)
        assertEquals(72_000L, done.elapsedMillis)
    }

    @Test
    fun `a known total makes downloading determinate`() {
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }) { 0L }

        session.startDownloading()
        assertEquals(null, states.last().fraction)
        session.downloading(512L, bytesTotal = 2_048L)

        assertEquals(0.25f, states.last().fraction)
    }

    @Test
    fun `an unknown total keeps downloading indeterminate`() {
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }) { 0L }

        session.startDownloading()
        session.downloading(512L, bytesTotal = null)

        assertEquals(null, states.last().fraction)
        assertEquals(null, states.last().bytesTotal)
    }

    @Test
    fun `a local import streams reading counts before saving`() {
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }) { 0L }

        session.startM3uSource(networkSource = false)
        session.reading(100L)
        session.reading(500L)
        session.saving(current = 500L, total = 500L)

        assertEquals(
            listOf(0L, 100L, 500L),
            states.filter { it.step == ImportStep.READING }.map { it.current },
        )
        assertTrue(
            states.indexOfFirst { it.step == ImportStep.SAVING } >
                states.indexOfLast { it.step == ImportStep.READING }
        )
    }

    @Test
    fun `a local import starts at reading without a download step`() {
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }) { 0L }

        session.downloadFinished()
        session.reading(10L)

        assertEquals(listOf(ImportStep.READING), states.map(ImportProgress::step).distinct())
    }
}
