package com.m3u.smartphone.ui.business.configuration.components

import java.util.Locale
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class XtreamDisplayDateTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun epochSecondsBecomeALocalizedDate() {
        assertEquals("Jan 1, 2024", xtreamDisplayDate("1704067200", Locale.US, utc))
        assertEquals("1 ene 2024", xtreamDisplayDate("1704067200", Locale.forLanguageTag("es-ES"), utc))
    }

    @Test
    fun theDeviceTimeZoneDecidesTheDay() {
        val madrid = TimeZone.getTimeZone("Europe/Madrid")
        assertEquals("Jan 1, 2024", xtreamDisplayDate("1704067200", Locale.US, madrid))
        val newYork = TimeZone.getTimeZone("America/New_York")
        assertEquals("Dec 31, 2023", xtreamDisplayDate("1704067200", Locale.US, newYork))
    }

    @Test
    fun invalidValuesShowNothing() {
        assertNull(xtreamDisplayDate(null, Locale.US, utc))
        assertNull(xtreamDisplayDate("", Locale.US, utc))
        assertNull(xtreamDisplayDate("never", Locale.US, utc))
        assertNull(xtreamDisplayDate("-5", Locale.US, utc))
    }
}
