package com.m3u.smartphone.ui.business.setting.components

import android.annotation.SuppressLint
import com.google.android.material.color.utilities.Hct
import com.m3u.data.database.model.ColorScheme
import java.util.Locale

/** Colors the user made get their hex code as a name; the bundled ones have a word. */
internal val ColorScheme.isCustom: Boolean
    get() = name.startsWith("#")

/** "#FF60FF", "ff60ff" or "  #Ff60fF " → opaque ARGB; anything else → null. */
internal fun parseHexColor(input: String): Int? {
    val digits = input.trim().removePrefix("#")
    if (digits.length != 6 || !digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        return null
    }
    return digits.toInt(16) or OPAQUE
}

internal fun formatHexColor(argb: Int): String =
    "#%06X".format(Locale.ROOT, argb and RGB_MASK)

/**
 * The seed for a hue picked on the slider. Material You only keeps the hue of the seed for
 * its palette, so chroma and tone are fixed at values that make a clear swatch.
 */
@SuppressLint("RestrictedApi")
internal fun seedForHue(hue: Float): Int =
    Hct.from(hue.toDouble(), SEED_CHROMA, SEED_TONE).toInt() or OPAQUE

@SuppressLint("RestrictedApi")
internal fun hueOf(argb: Int): Float = Hct.fromInt(argb or OPAQUE).hue.toFloat()

private const val OPAQUE = 0xFF shl 24
private const val RGB_MASK = 0xFFFFFF
private const val SEED_CHROMA = 60.0
private const val SEED_TONE = 60.0
