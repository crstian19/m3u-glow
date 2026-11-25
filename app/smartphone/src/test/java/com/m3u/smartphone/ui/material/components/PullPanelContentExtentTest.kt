package com.m3u.smartphone.ui.material.components

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PullPanelContentExtentTest {
    private data class Case(
        val name: String,
        val maxWidth: Int,
        val maxHeight: Int,
        val aspectRatio: Float,
        val fraction: Float,
        val useVertical: Boolean,
        val expected: Int,
    )

    @Test
    fun `content extent matches the expected size`() {
        val cases = listOf(
            Case("collapsed panel keeps the full height", 1000, 2000, 16 / 9f, 0f, true, 2000),
            Case("expanded panel shrinks content to the video height", 1000, 2000, 16 / 9f, 1f, true, 562),
            Case("half expanded panel", 1000, 2000, 16 / 9f, 0.5f, true, 1281),
            Case("landscape expanded panel shrinks content to the video width", 2000, 1000, 16 / 9f, 1f, false, 1778),
            // Regression: a very wide video in landscape used to give a negative
            // distance and Constraints.copy(max < min) crashed the app.
            Case("video wider than the screen in landscape", 1000, 2000, 0.1f, 1f, false, 200),
            Case("video taller than the screen in portrait", 1000, 500, 0.5f, 1f, true, 500),
            Case("zero aspect ratio falls back to the default", 1000, 2000, 0f, 1f, true, 700),
            Case("NaN fraction is treated as collapsed", 1000, 2000, 16 / 9f, Float.NaN, true, 2000),
            Case("fraction above one is clamped", 1000, 2000, 16 / 9f, 3f, true, 562),
            Case("empty layout", 0, 0, 16 / 9f, 1f, true, 0),
        )
        cases.forEach { case ->
            assertEquals(
                expected = case.expected,
                actual = pullPanelContentExtent(
                    maxWidth = case.maxWidth,
                    maxHeight = case.maxHeight,
                    aspectRatio = case.aspectRatio,
                    fraction = case.fraction,
                    useVertical = case.useVertical,
                    fallbackAspectRatio = if (case.useVertical) 10 / 7f else 4 / 3f,
                ),
                message = case.name,
            )
        }
    }

    @Test
    fun `content extent always stays within the available space`() {
        val random = Random(seed = 42)
        val dangerousFloats = floatArrayOf(
            0f, -0f, -1f, 1e-9f, 1e9f, Float.MIN_VALUE, Float.MAX_VALUE,
            Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY,
        )
        val dangerousSizes = intArrayOf(0, 1, 2, 4096, 100_000)

        fun float() = if (random.nextBoolean()) dangerousFloats.random(random)
        else random.nextFloat() * 10f - 2f

        fun size() = if (random.nextBoolean()) dangerousSizes.random(random)
        else random.nextInt(0, 5000)

        repeat(20_000) {
            val maxWidth = size()
            val maxHeight = size()
            val useVertical = random.nextBoolean()
            val aspectRatio = float()
            val fraction = float()
            val fallback = float()
            val extent = pullPanelContentExtent(
                maxWidth = maxWidth,
                maxHeight = maxHeight,
                aspectRatio = aspectRatio,
                fraction = fraction,
                useVertical = useVertical,
                fallbackAspectRatio = fallback,
            )
            val mainAxis = if (useVertical) maxHeight else maxWidth
            assertTrue(
                extent in 0..mainAxis,
                "extent=$extent outside 0..$mainAxis for w=$maxWidth h=$maxHeight " +
                    "vertical=$useVertical ratio=$aspectRatio fraction=$fraction fallback=$fallback",
            )
        }
    }
}
