package com.m3u.core.foundation.util.basic

import kotlin.test.Test
import kotlin.test.assertEquals

class StringsTest {
    @Test
    fun `capitalises the start of every sentence in the crash report description`() {
        val description = "off by default. reports are stripped of URLs and credentials before " +
            "they leave the device. the change applies the next time the app starts"
        assertEquals(
            "Off by default. Reports are stripped of URLs and credentials before they leave " +
                "the device. The change applies the next time the app starts",
            description.sentenceCase(),
        )
    }

    @Test
    fun `capitalises a single phrase and leaves the rest alone`() {
        assertEquals("Send crash reports", "send crash reports".sentenceCase())
    }

    @Test
    fun `keeps acronyms and other capitals`() {
        assertEquals(
            "Uses URLs and HTTPS. VPN stays as written",
            "uses URLs and HTTPS. VPN stays as written".sentenceCase(),
        )
    }

    @Test
    fun `capitalises after question and exclamation marks`() {
        assertEquals(
            "Are you sure? Yes. Done!",
            "are you sure? yes. done!".sentenceCase(),
        )
    }

    @Test
    fun `keeps an empty string`() {
        assertEquals("", "".sentenceCase())
    }
}
