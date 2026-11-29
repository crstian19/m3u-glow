package com.m3u.data.importing

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class ImportProgressFormatTest {
    @Test
    fun `counts follow the locale grouping`() {
        assertEquals("18,240", ImportProgressFormat.count(Locale.US, 18_240L))
        assertEquals("18.240", ImportProgressFormat.count(Locale.GERMANY, 18_240L))
        assertEquals("0", ImportProgressFormat.count(Locale.US, 0L))
    }

    @Test
    fun `sizes are short and drop a meaningless decimal`() {
        assertEquals("512 B", ImportProgressFormat.size(Locale.US, 512L))
        assertEquals("1.5 KB", ImportProgressFormat.size(Locale.US, 1_536L))
        assertEquals("12.4 MB", ImportProgressFormat.size(Locale.US, 13_002_342L))
        assertEquals("30 MB", ImportProgressFormat.size(Locale.US, 31_457_280L))
        assertEquals("1 GB", ImportProgressFormat.size(Locale.US, 1_073_741_824L))
    }

    @Test
    fun `sizes use the locale decimal separator`() {
        assertEquals("12,4 MB", ImportProgressFormat.size(Locale.GERMANY, 13_002_342L))
    }

    @Test
    fun `elapsed time is short and human`() {
        assertEquals("0 s", ImportProgressFormat.elapsed(0L))
        assertEquals("42 s", ImportProgressFormat.elapsed(42_000L))
        assertEquals("1 min 12 s", ImportProgressFormat.elapsed(72_000L))
        assertEquals("2 min", ImportProgressFormat.elapsed(120_000L))
        assertEquals("1 h 2 min", ImportProgressFormat.elapsed(3_720_000L))
    }
}
