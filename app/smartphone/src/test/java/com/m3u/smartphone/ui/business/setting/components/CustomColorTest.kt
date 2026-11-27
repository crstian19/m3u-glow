package com.m3u.smartphone.ui.business.setting.components

import com.m3u.data.database.example.ColorSchemeExample
import com.m3u.data.database.model.ColorScheme
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomColorTest {
    @Test
    fun hexCodesAreReadWithOrWithoutHashAndInAnyCase() {
        val pink = 0xFFFF60FF.toInt()
        listOf("#FF60FF", "ff60ff", "  #Ff60fF ").forEach { input ->
            assertEquals(pink, parseHexColor(input), input)
        }
    }

    @Test
    fun anythingThatIsNotSixHexDigitsIsRejected() {
        listOf("", "#", "#FFF", "#FF60F", "#FF60FFF", "#GG60FF", "FF 60 FF", "#-F60FF", "0xFF60FF")
            .forEach { input -> assertNull(parseHexColor(input), input) }
    }

    @Test
    fun formattingAndParsingRoundTripForEveryColor() {
        val random = Random(42)
        repeat(2_000) {
            val rgb = random.nextInt(0x1000000)
            val text = formatHexColor(rgb)
            assertTrue(Regex("#[0-9A-F]{6}").matches(text), text)
            assertEquals(rgb or (0xFF shl 24), parseHexColor(text))
        }
    }

    @Test
    fun theSliderSeedKeepsThePickedHue() {
        for (hue in 0 until 360 step 5) {
            val seed = seedForHue(hue.toFloat())
            val diff = abs(hueOf(seed) - hue)
            assertTrue(min(diff, 360 - diff) < 2f, "hue $hue came back as ${hueOf(seed)}")
            assertEquals(0xFF, seed ushr 24, "seed must be opaque")
        }
    }

    @Test
    fun onlyColorsTheUserMadeCountAsCustom() {
        ColorSchemeExample.schemes.forEach { assertFalse(it.isCustom, it.name) }
        assertTrue(ColorScheme(0xFFFF60FF.toInt(), true, "#FF60FF").isCustom)
    }
}
