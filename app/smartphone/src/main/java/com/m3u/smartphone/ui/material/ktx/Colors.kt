package com.m3u.smartphone.ui.material.ktx

import android.annotation.SuppressLint
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.DynamicColor
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.m3u.core.foundation.architecture.preferences.ThemePreset
import com.m3u.core.foundation.architecture.preferences.ThemeStyle

fun createAppColorScheme(
    argb: Int,
    isDark: Boolean,
    themeStyle: Int,
): ColorScheme = when (themeStyle) {
    ThemeStyle.WARM_EDITORIAL -> createWarmEditorialScheme(isDark)
    else -> createScheme(argb, isDark)
}

/**
 * Builds the app palette from [argb] with the same algorithm Android uses for wallpaper colors
 * (Material "tonal spot"), so a picked color looks like Material You would.
 */
@SuppressLint("RestrictedApi")
fun createScheme(
    argb: Int,
    isDark: Boolean
): ColorScheme {
    val scheme = SchemeTonalSpot(Hct.fromInt(argb), isDark, 0.0)
    val roles = MaterialDynamicColors()
    fun DynamicColor.color() = Color(getArgb(scheme))
    return ColorScheme(
        primary = roles.primary().color(),
        onPrimary = roles.onPrimary().color(),
        primaryContainer = roles.primaryContainer().color(),
        onPrimaryContainer = roles.onPrimaryContainer().color(),
        inversePrimary = roles.inversePrimary().color(),
        secondary = roles.secondary().color(),
        onSecondary = roles.onSecondary().color(),
        secondaryContainer = roles.secondaryContainer().color(),
        onSecondaryContainer = roles.onSecondaryContainer().color(),
        tertiary = roles.tertiary().color(),
        onTertiary = roles.onTertiary().color(),
        tertiaryContainer = roles.tertiaryContainer().color(),
        onTertiaryContainer = roles.onTertiaryContainer().color(),
        background = roles.background().color(),
        onBackground = roles.onBackground().color(),
        surface = roles.surface().color(),
        onSurface = roles.onSurface().color(),
        surfaceVariant = roles.surfaceVariant().color(),
        onSurfaceVariant = roles.onSurfaceVariant().color(),
        surfaceTint = roles.surfaceTint().color(),
        inverseSurface = roles.inverseSurface().color(),
        inverseOnSurface = roles.inverseOnSurface().color(),
        error = roles.error().color(),
        onError = roles.onError().color(),
        errorContainer = roles.errorContainer().color(),
        onErrorContainer = roles.onErrorContainer().color(),
        outline = roles.outline().color(),
        outlineVariant = roles.outlineVariant().color(),
        scrim = roles.scrim().color(),
        surfaceBright = roles.surfaceBright().color(),
        surfaceDim = roles.surfaceDim().color(),
        surfaceContainer = roles.surfaceContainer().color(),
        surfaceContainerHigh = roles.surfaceContainerHigh().color(),
        surfaceContainerHighest = roles.surfaceContainerHighest().color(),
        surfaceContainerLow = roles.surfaceContainerLow().color(),
        surfaceContainerLowest = roles.surfaceContainerLowest().color(),
        primaryFixed = roles.primaryFixed().color(),
        primaryFixedDim = roles.primaryFixedDim().color(),
        onPrimaryFixed = roles.onPrimaryFixed().color(),
        onPrimaryFixedVariant = roles.onPrimaryFixedVariant().color(),
        secondaryFixed = roles.secondaryFixed().color(),
        secondaryFixedDim = roles.secondaryFixedDim().color(),
        onSecondaryFixed = roles.onSecondaryFixed().color(),
        onSecondaryFixedVariant = roles.onSecondaryFixedVariant().color(),
        tertiaryFixed = roles.tertiaryFixed().color(),
        tertiaryFixedDim = roles.tertiaryFixedDim().color(),
        onTertiaryFixed = roles.onTertiaryFixed().color(),
        onTertiaryFixedVariant = roles.onTertiaryFixedVariant().color(),
    )
}

/**
 * A warm editorial palette inspired by paper, ink, and restrained print accents.
 *
 * These are semantic Material color roles, not a direct copy of another product's
 * brand tokens. Text/container pairs are deliberately kept above WCAG AA contrast.
 */
private fun createWarmEditorialScheme(isDark: Boolean): ColorScheme {
    val base = createScheme(ThemePreset.WARM_EDITORIAL_SEED, isDark)
    val scheme = if (isDark) {
        base.copy(
            primary = Color(0xFFF0A58D),
            onPrimary = Color(0xFF4E1406),
            primaryContainer = Color(0xFF70301C),
            onPrimaryContainer = Color(0xFFFFDAD0),
            inversePrimary = Color(0xFF9B422B),
            secondary = Color(0xFFB8CEA0),
            onSecondary = Color(0xFF263417),
            secondaryContainer = Color(0xFF3C4C2A),
            onSecondaryContainer = Color(0xFFDCE8C9),
            tertiary = Color(0xFFA5CBE4),
            onTertiary = Color(0xFF0C344A),
            tertiaryContainer = Color(0xFF264D63),
            onTertiaryContainer = Color(0xFFCDE5F7),
            background = Color(0xFF141413),
            onBackground = Color(0xFFF2F0E8),
            surface = Color(0xFF141413),
            onSurface = Color(0xFFF2F0E8),
            surfaceVariant = Color(0xFF474640),
            onSurfaceVariant = Color(0xFFC9C6BD),
            surfaceTint = Color(0xFFF0A58D),
            inverseSurface = Color(0xFFE6E3DA),
            inverseOnSurface = Color(0xFF2F2E2A),
            outline = Color(0xFF938F85),
            outlineVariant = Color(0xFF474640),
            surfaceBright = Color(0xFF3A3934),
            surfaceDim = Color(0xFF141413),
            surfaceContainerLowest = Color(0xFF10100F),
            surfaceContainerLow = Color(0xFF1B1B19),
            surfaceContainer = Color(0xFF201F1D),
            surfaceContainerHigh = Color(0xFF2A2926),
            surfaceContainerHighest = Color(0xFF34332F),
        )
    } else {
        base.copy(
            primary = Color(0xFF9B422B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF4D4C8),
            onPrimaryContainer = Color(0xFF351008),
            inversePrimary = Color(0xFFF0A58D),
            secondary = Color(0xFF53653F),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCE8C9),
            onSecondaryContainer = Color(0xFF152109),
            tertiary = Color(0xFF3F6784),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFCDE5F7),
            onTertiaryContainer = Color(0xFF071E2C),
            background = Color(0xFFFAF9F5),
            onBackground = Color(0xFF1F1F1C),
            surface = Color(0xFFFAF9F5),
            onSurface = Color(0xFF1F1F1C),
            surfaceVariant = Color(0xFFE8E6DC),
            onSurfaceVariant = Color(0xFF4B4942),
            surfaceTint = Color(0xFF9B422B),
            inverseSurface = Color(0xFF31302C),
            inverseOnSurface = Color(0xFFF3F1EA),
            outline = Color(0xFF79776F),
            outlineVariant = Color(0xFFCBC9C0),
            surfaceBright = Color(0xFFFAF9F5),
            surfaceDim = Color(0xFFDDDCD4),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF5F3EC),
            surfaceContainer = Color(0xFFEFEEE7),
            surfaceContainerHigh = Color(0xFFE9E7DF),
            surfaceContainerHighest = Color(0xFFE3E1D9),
        )
    }
    return scheme.copy(
        primaryFixed = Color(0xFFF4D4C8),
        primaryFixedDim = Color(0xFFF0A58D),
        onPrimaryFixed = Color(0xFF351008),
        onPrimaryFixedVariant = Color(0xFF70301C),
        secondaryFixed = Color(0xFFDCE8C9),
        secondaryFixedDim = Color(0xFFB8CEA0),
        onSecondaryFixed = Color(0xFF152109),
        onSecondaryFixedVariant = Color(0xFF3C4C2A),
        tertiaryFixed = Color(0xFFCDE5F7),
        tertiaryFixedDim = Color(0xFFA5CBE4),
        onTertiaryFixed = Color(0xFF071E2C),
        onTertiaryFixedVariant = Color(0xFF264D63),
    )
}

internal fun contrastingContentColor(background: Color): Color =
    if (background.luminance() > DARK_CONTENT_LUMINANCE_THRESHOLD) {
        Color.Black
    } else {
        Color.White
    }

private const val DARK_CONTENT_LUMINANCE_THRESHOLD = 0.179f
