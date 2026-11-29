package com.m3u.data.importing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Mirrors the order in which [PlaylistRepositoryImpl] drives an Xtream import. */
class XtreamImportProgressOrderTest {
    @Test
    fun `xtream reading counts stream before saving`() {
        var now = 0L
        val states = mutableListOf<ImportProgress>()
        val session = ImportProgressSession({ states += it }, { now })

        session.beginReading()
        session.reading(500L)
        session.reading(1_000L)
        session.saving(current = 500L, total = 1_000L)
        session.saving(current = 1_000L, total = 1_000L)
        now = 5_000L
        session.done(channels = 1_000L, groups = 3L)

        assertEquals(
            listOf(
                ImportStep.READING,
                ImportStep.SAVING,
                ImportStep.DONE,
            ),
            states.map(ImportProgress::step).distinct(),
        )
        assertEquals(
            listOf(0L, 500L, 1_000L),
            states.filter { it.step == ImportStep.READING }.map { it.current },
        )
        assertTrue(
            states.indexOfFirst { it.step == ImportStep.SAVING } >
                states.indexOfLast { it.step == ImportStep.READING }
        )
    }
}
