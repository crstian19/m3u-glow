package com.m3u.tv

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * TV text is read from the couch, so every palette change must keep
 * WCAG contrast for each text/surface and focus pair.
 */
class TvColorsContrastTest {
    private val surfaces = mapOf(
        "Background" to TvColors.Background,
        "BackgroundSoft" to TvColors.BackgroundSoft,
        "Surface" to TvColors.Surface,
        "SurfaceRaised" to TvColors.SurfaceRaised,
    )

    @Test
    fun bodyTextIsReadableOnEverySurface() {
        assertContrast("TextPrimary", TvColors.TextPrimary, surfaces, NORMAL_TEXT)
        assertContrast("TextSecondary", TvColors.TextSecondary, surfaces, NORMAL_TEXT)
    }

    @Test
    fun secondaryAccentsAreReadableOnEverySurface() {
        assertContrast("TextMuted", TvColors.TextMuted, surfaces, LARGE_TEXT)
        assertContrast("Accent", TvColors.Accent, surfaces, LARGE_TEXT)
        assertContrast("Danger", TvColors.Danger, surfaces, LARGE_TEXT)
        assertContrast("Focus", TvColors.Focus, surfaces, LARGE_TEXT)
    }

    @Test
    fun focusedContentIsReadable() {
        assertContrast("OnFocus", TvColors.OnFocus, mapOf("Focus" to TvColors.Focus), NORMAL_TEXT)
    }

    private fun assertContrast(
        name: String,
        foreground: Color,
        backgrounds: Map<String, Color>,
        minimum: Float,
    ) {
        backgrounds.forEach { (backgroundName, background) ->
            val ratio = contrast(foreground, background)
            assertTrue(
                ratio >= minimum,
                "$name on $backgroundName has contrast $ratio, expected at least $minimum",
            )
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        const val NORMAL_TEXT = 4.5f
        const val LARGE_TEXT = 3f
    }
}
