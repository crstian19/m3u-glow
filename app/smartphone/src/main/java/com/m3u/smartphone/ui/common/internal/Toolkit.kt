package com.m3u.smartphone.ui.common.internal

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import com.m3u.core.foundation.architecture.preferences.UiScale
import com.m3u.core.foundation.architecture.preferences.preferenceOf
import com.m3u.core.foundation.architecture.preferences.stringOrNull
import com.m3u.core.foundation.architecture.preferences.themePreferencesOf
import com.m3u.core.foundation.util.compose.scaledDensity
import com.m3u.smartphone.ui.common.helper.Helper
import com.m3u.smartphone.ui.common.helper.LocalHelper
import com.m3u.smartphone.ui.material.LocalM3UHapticFeedback
import com.m3u.smartphone.ui.material.components.FontFamilies
import com.m3u.smartphone.ui.material.components.withFontFamily
import com.m3u.smartphone.ui.material.createM3UHapticFeedback
import com.m3u.smartphone.ui.material.model.LocalSpacing
import com.m3u.smartphone.ui.material.model.Spacing
import com.m3u.smartphone.ui.material.model.Theme
import androidx.compose.material3.Typography as Material3Typography

@Composable
fun Toolkit(
    helper: Helper,
    alwaysUseDarkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val prevTypography = MaterialTheme.typography
    val smartphoneTypography: Material3Typography = remember(prevTypography) {
        prevTypography.withFontFamily(FontFamilies.GoogleSans)
    }
    val compactDimension by preferenceOf(PreferencesKeys.COMPACT_DIMENSION)
    val storedUiScale by preferenceOf(
        PreferencesKeys.UI_SCALE,
        UiScale.DEFAULT.name
    ) { it.stringOrNull(PreferencesKeys.UI_SCALE) }
    val themePreferences by themePreferencesOf()

    val baseDensity = LocalDensity.current
    val uiScale = UiScale.fromStored(storedUiScale)
    val interfaceDensity = remember(baseDensity, uiScale) {
        scaledDensity(baseDensity, uiScale.scale)
    }

    val isSystemInDarkTheme = isSystemInDarkTheme()

    val useDarkTheme = when {
        alwaysUseDarkTheme -> true
        themePreferences.followSystemTheme -> isSystemInDarkTheme
        else -> themePreferences.selection.isDark
    }

    val spacing = if (compactDimension) Spacing.COMPACT
    else Spacing.REGULAR
    CompositionLocalProvider(
        LocalHelper provides helper,
        LocalM3UHapticFeedback provides createM3UHapticFeedback(),
        LocalSpacing provides spacing,
        LocalDensity provides interfaceDensity
    ) {
        Theme(
            argb = themePreferences.selection.argb,
            themeStyle = themePreferences.selection.style,
            useDarkTheme = useDarkTheme,
            useDynamicColors = themePreferences.useDynamicColors,
            typography = smartphoneTypography
        ) {
            LaunchedEffect(useDarkTheme) {
                helper.isSystemBarUseDarkMode = useDarkTheme
            }
            content()
        }
    }
}
