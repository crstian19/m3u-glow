package com.m3u.core.foundation.architecture.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class UiScaleTest {
    @Test
    fun `each stored name maps to its option and scale`() {
        assertEquals(UiScale.SMALL, UiScale.fromStored("SMALL"))
        assertEquals(0.85f, UiScale.SMALL.scale)

        assertEquals(UiScale.DEFAULT, UiScale.fromStored("DEFAULT"))
        assertEquals(1f, UiScale.DEFAULT.scale)

        assertEquals(UiScale.LARGE, UiScale.fromStored("LARGE"))
        assertEquals(1.15f, UiScale.LARGE.scale)

        assertEquals(UiScale.EXTRA_LARGE, UiScale.fromStored("EXTRA_LARGE"))
        assertEquals(1.3f, UiScale.EXTRA_LARGE.scale)
    }

    @Test
    fun `unknown and missing stored names fall back to the default`() {
        val unknown = listOf(
            "",
            "small",
            "SMALL ",
            "DEFAULT\n",
            "0.85",
            "1.3",
            "HUGE",
            "ExtraLarge",
        )

        unknown.forEach { stored ->
            assertEquals(UiScale.DEFAULT, UiScale.fromStored(stored), "stored=$stored")
        }
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(null))
    }

    @Test
    fun `the default name is the default scale`() {
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(UiScale.DEFAULT.name))
        assertEquals(1f, UiScale.DEFAULT.scale)
    }
}
