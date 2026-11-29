package com.m3u.core.foundation.util.compose

import androidx.compose.ui.unit.Density
import com.m3u.core.foundation.architecture.preferences.UiScale
import kotlin.test.Test
import kotlin.test.assertEquals

class ScaledDensityTest {
    @Test
    fun `each scale multiplies the density and keeps the system font scale`() {
        val base = Density(density = 2f, fontScale = 1.3f)

        UiScale.entries.forEach { option ->
            val scaled = scaledDensity(base, option.scale)

            assertEquals(2f * option.scale, scaled.density, "scale=${option.scale}")
            assertEquals(1.3f, scaled.fontScale, "scale=${option.scale}")
        }
    }

    @Test
    fun `the default scale keeps the base density untouched`() {
        val base = Density(density = 3.25f, fontScale = 0.85f)

        val scaled = scaledDensity(base, UiScale.DEFAULT.scale)

        assertEquals(base.density, scaled.density)
        assertEquals(base.fontScale, scaled.fontScale)
    }
}
