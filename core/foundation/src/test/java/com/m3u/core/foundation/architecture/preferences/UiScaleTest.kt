package com.m3u.core.foundation.architecture.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class UiScaleTest {
    @Test
    fun `every offered scale maps back to its option`() {
        assertEquals(UiScale.SMALL, UiScale.fromStored(0.85f))
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(1.0f))
        assertEquals(UiScale.LARGE, UiScale.fromStored(1.15f))
        assertEquals(UiScale.EXTRA_LARGE, UiScale.fromStored(1.3f))
    }

    @Test
    fun `unknown stored values fall back to the default scale`() {
        val unknown = listOf<Float>(
            0f,
            0.5f,
            0.9f,
            1.1f,
            2f,
            -1f,
            Float.NaN,
            Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY,
        )

        unknown.forEach { stored ->
            assertEquals(UiScale.DEFAULT, UiScale.fromStored(stored), "stored=$stored")
        }
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(null))
    }

    @Test
    fun `the default scale changes nothing`() {
        assertEquals(1f, UiScale.DEFAULT.scale)
    }
}
