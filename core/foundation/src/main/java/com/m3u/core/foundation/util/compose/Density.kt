package com.m3u.core.foundation.util.compose

import androidx.compose.ui.unit.Density

/**
 * Scales dp and sp together by [scale] while keeping the system font scale.
 *
 * The density converts both dp and sp to pixels, so multiplying it enlarges spacing and text;
 * [Density.fontScale] still multiplies text on top of that.
 */
fun scaledDensity(base: Density, scale: Float): Density =
    Density(
        density = base.density * scale,
        fontScale = base.fontScale,
    )
