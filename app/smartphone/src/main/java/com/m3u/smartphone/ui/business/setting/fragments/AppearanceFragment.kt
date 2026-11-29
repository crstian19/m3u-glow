package com.m3u.smartphone.ui.business.setting.fragments

import com.m3u.smartphone.ui.material.components.SegmentedListArrangement
import com.m3u.smartphone.ui.material.components.ListSegment
import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeviceHub
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SheetState
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.m3u.core.foundation.architecture.preferences.ClipMode
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import com.m3u.core.foundation.architecture.preferences.ThemePreference
import com.m3u.core.foundation.architecture.preferences.ThemePreset
import com.m3u.core.foundation.architecture.preferences.ThemeStyle
import com.m3u.core.foundation.architecture.preferences.UiScale
import com.m3u.core.foundation.architecture.preferences.mutablePreferenceOf
import com.m3u.core.foundation.architecture.preferences.stringOrNull
import com.m3u.core.foundation.architecture.preferences.themePreferencesOf
import com.m3u.core.foundation.ui.thenIf
import com.m3u.core.foundation.util.basic.title
import com.m3u.data.database.model.ColorScheme
import com.m3u.smartphone.ui.business.setting.components.isCustom
import com.m3u.smartphone.ui.material.components.BottomSheet
import com.m3u.smartphone.ui.material.components.ThemeAddSelection
import com.m3u.i18n.R.string
import com.m3u.smartphone.ui.business.setting.components.SwitchSharedPreference
import com.m3u.smartphone.ui.material.components.MessageItem
import com.m3u.smartphone.ui.material.components.Preference
import com.m3u.smartphone.ui.material.components.TextPreference
import com.m3u.smartphone.ui.material.components.ThemeSelection
import com.m3u.smartphone.ui.material.ktx.Edge
import com.m3u.smartphone.ui.material.ktx.blurEdges
import com.m3u.smartphone.ui.material.ktx.isAtTop
import com.m3u.smartphone.ui.material.ktx.plus
import com.m3u.smartphone.ui.material.model.LocalSpacing

@Composable
internal fun AppearanceFragment(
    colorSchemes: List<ColorScheme>,
    openColorScheme: (ColorScheme) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    restoreSchemes: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val spacing = LocalSpacing.current

    val themePreferences by themePreferencesOf()
    val dynamicColorsPreference =
        mutablePreferenceOf(PreferencesKeys.USE_DYNAMIC_COLORS)
    val followSystemThemePreference =
        mutablePreferenceOf(PreferencesKeys.FOLLOW_SYSTEM_THEME)
    val selectedTheme = themePreferences.selection
    val isDarkMode = selectedTheme.isDark
    val useDynamicColors = themePreferences.useDynamicColors
    val themeStyle = selectedTheme.style
    val themePresetId = selectedTheme.presetId
    val colorArgb = selectedTheme.argb
    var clipMode by mutablePreferenceOf(PreferencesKeys.CLIP_MODE)
    var compactDimension by mutablePreferenceOf(PreferencesKeys.COMPACT_DIMENSION)
    var noPictureMode by mutablePreferenceOf(PreferencesKeys.NO_PICTURE_MODE)
    val followSystemTheme = themePreferences.followSystemTheme
    var godMode by mutablePreferenceOf(PreferencesKeys.GOD_MODE)
    var storedUiScale by mutablePreferenceOf(
        PreferencesKeys.UI_SCALE,
        UiScale.DEFAULT.name,
        read = { it.stringOrNull(PreferencesKeys.UI_SCALE) }
    )
    val interfaceSize = UiScale.fromStored(storedUiScale)
    var interfaceSizeSheetVisible by remember { mutableStateOf(false) }
    val interfaceSizeSheetState = rememberModalBottomSheetState()

    val colorScheme = MaterialTheme.colorScheme

    val leftContentDescription = stringResource(string.ui_theme_card_left)
    val rightContentDescription = stringResource(string.ui_theme_card_right)
    val editColorHint = stringResource(string.feat_setting_appearance_hint_edit_color)
    val useDynamicColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicColorsActive = areDynamicColorsActive(
        requested = useDynamicColors,
        supported = useDynamicColorsAvailable,
    )
    val systemUsesDarkTheme = isSystemInDarkTheme()
    val themeOptions = buildList {
        selectThemeSchemeVariants(
            schemes = colorSchemes,
            followSystemTheme = followSystemTheme,
            systemUsesDarkTheme = systemUsesDarkTheme,
        ).forEach { stored ->
            add(
                AppearanceThemeOption(
                    presetId = ThemePreset.MATERIAL,
                    argb = stored.argb,
                    isDark = if (followSystemTheme) {
                        systemUsesDarkTheme
                    } else {
                        stored.isDark
                    },
                    style = ThemeStyle.MATERIAL,
                    colorScheme = stored,
                )
            )
        }
        add(
            AppearanceThemeOption.warmEditorial(
                isDark = followSystemTheme && systemUsesDarkTheme,
            )
        )
        if (!followSystemTheme) {
            add(AppearanceThemeOption.warmEditorial(isDark = true))
        }
    }

    LazyColumn(
        verticalArrangement = SegmentedListArrangement,
        contentPadding = contentPadding + PaddingValues(spacing.medium),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = colorScheme.surfaceContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .background(colorScheme.surfaceContainerHighest)
                        .padding(spacing.medium)
                        .fillMaxWidth(),
                ) {
                    @SuppressLint("UnusedBoxWithConstraintsScope")
                    BoxWithConstraints(
                        Modifier.align(Alignment.Start)
                    ) {
                        MessageItem(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                            alignedToStart = true,
                            contentDescription = leftContentDescription,
                            modifier = Modifier.sizeIn(maxWidth = maxWidth * 0.8f)
                        )
                    }
                    Spacer(Modifier.height(spacing.small))
                    @SuppressLint("UnusedBoxWithConstraintsScope")
                    BoxWithConstraints(
                        Modifier.align(Alignment.End)
                    ) {
                        MessageItem(
                            containerColor = colorScheme.secondary,
                            contentColor = colorScheme.onSecondary,
                            alignedToStart = false,
                            contentDescription = rightContentDescription,
                            modifier = Modifier.sizeIn(maxWidth = maxWidth * 0.8f)
                        )
                    }

                }
                HorizontalDivider()
                val lazyListState = rememberLazyListState()
                LazyRow(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appearance-theme-selection-list")
                        .selectableGroup()
                        .thenIf(!lazyListState.isAtTop) {
                            Modifier.blurEdges(
                                colorScheme.surface, edges = listOf(Edge.Start, Edge.End)
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    contentPadding = PaddingValues(spacing.medium)
                ) {
                    items(
                        items = themeOptions,
                        key = AppearanceThemeOption::key,
                    ) { option ->
                        val selected =
                            !dynamicColorsActive &&
                                themePresetId == option.presetId &&
                                colorArgb == option.argb &&
                                themeStyle == option.style &&
                                (followSystemTheme || isDarkMode == option.isDark)
                        ThemeSelection(
                            argb = option.argb,
                            isDark = option.isDark,
                            themeStyle = option.style,
                            selected = selected,
                            themeName = option.localizedName(),
                            onClick = { onSelectTheme(option.toPreference()) },
                            onLongClick = option.colorScheme?.takeIf { it.isCustom }?.let { stored ->
                                { openColorScheme(stored) }
                            },
                            onLongClickLabel = editColorHint
                                .takeIf { option.colorScheme?.isCustom == true },
                        )
                    }
                    item(key = "custom-color") {
                        ThemeAddSelection(
                            label = stringResource(string.feat_setting_theme_custom),
                            onClick = {
                                openColorScheme(
                                    ColorScheme(
                                        argb = colorArgb,
                                        isDark = if (followSystemTheme) systemUsesDarkTheme else isDarkMode,
                                        name = ColorScheme.NAME_TEMP,
                                    )
                                )
                            },
                        )
                    }
                }
            }

        }
        item { Spacer(modifier = Modifier.height(spacing.small)) }
        item {
            TextPreference(
                segment = ListSegment(index = 0, count = 8),
                title = stringResource(string.feat_setting_clip_mode).title(),
                icon = Icons.Rounded.FitScreen,
                trailing = when (clipMode) {
                    ClipMode.ADAPTIVE -> stringResource(string.feat_setting_clip_mode_adaptive)
                    ClipMode.CLIP -> stringResource(string.feat_setting_clip_mode_clip)
                    ClipMode.STRETCHED -> stringResource(string.feat_setting_clip_mode_stretched)
                    else -> ""
                }.title(),
                onClick = {
                    clipMode = when (clipMode) {
                        ClipMode.ADAPTIVE -> ClipMode.CLIP
                        ClipMode.CLIP -> ClipMode.STRETCHED
                        ClipMode.STRETCHED -> ClipMode.ADAPTIVE
                        else -> ClipMode.ADAPTIVE
                    }
                }
            )
        }
        item {
            SwitchSharedPreference(
                segment = ListSegment(index = 1, count = 8),
                title = string.feat_setting_compact_dimension,
                icon = Icons.Rounded.FormatSize,
                checked = compactDimension,
                onChanged = { compactDimension = !compactDimension }
            )
        }
        item {
            TextPreference(
                segment = ListSegment(index = 2, count = 8),
                title = stringResource(string.feat_setting_interface_size).title(),
                icon = Icons.Rounded.DisplaySettings,
                trailing = stringResource(interfaceSizeLabelRes(interfaceSize)).title(),
                onClick = { interfaceSizeSheetVisible = true }
            )
        }
        item {
            SwitchSharedPreference(
                segment = ListSegment(index = 3, count = 8),
                title = string.feat_setting_no_picture_mode,
                content = string.feat_setting_no_picture_mode_description,
                icon = Icons.Rounded.HideImage,
                checked = noPictureMode,
                onChanged = { noPictureMode = !noPictureMode }
            )
        }
        item {
            SwitchSharedPreference(
                segment = ListSegment(index = 4, count = 8),
                title = string.feat_setting_follow_system_theme,
                icon = Icons.Rounded.DarkMode,
                checked = followSystemTheme,
                onChanged = {
                    followSystemThemePreference.value = !followSystemTheme
                },
            )
        }
        item {
            SwitchSharedPreference(
                segment = ListSegment(index = 5, count = 8),
                title = string.feat_setting_use_dynamic_colors,
                content = string.feat_setting_use_dynamic_colors_unavailable.takeUnless { useDynamicColorsAvailable },
                icon = Icons.Rounded.ColorLens,
                checked = useDynamicColors && useDynamicColorsAvailable,
                onChanged = {
                    dynamicColorsPreference.value = !useDynamicColors
                },
                enabled = useDynamicColorsAvailable
            )
        }
        item {
            Preference(
                segment = ListSegment(index = 6, count = 8),
                title = stringResource(string.feat_setting_restore_schemes).title(),
                icon = Icons.Rounded.Restore,
                onClick = restoreSchemes
            )
        }
        item {
            SwitchSharedPreference(
                segment = ListSegment(index = 7, count = 8),
                title = string.feat_setting_god_mode,
                content = string.feat_setting_god_mode_description,
                icon = Icons.Rounded.DeviceHub,
                checked = godMode,
                onChanged = { godMode = !godMode }
            )
        }
    }

    InterfaceSizeSheet(
        visible = interfaceSizeSheetVisible,
        selected = interfaceSize,
        sheetState = interfaceSizeSheetState,
        onSelect = { option ->
            storedUiScale = option.name
            interfaceSizeSheetVisible = false
        },
        onDismissRequest = { interfaceSizeSheetVisible = false }
    )
}

@Composable
private fun InterfaceSizeSheet(
    visible: Boolean,
    selected: UiScale,
    sheetState: SheetState,
    onSelect: (UiScale) -> Unit,
    onDismissRequest: () -> Unit
) {
    val spacing = LocalSpacing.current
    val options = UiScale.entries
    BottomSheet(
        sheetState = sheetState,
        visible = visible,
        header = {
            Icon(
                imageVector = Icons.Rounded.DisplaySettings,
                contentDescription = null
            )
            Text(
                text = stringResource(string.feat_setting_interface_size).title(),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
        },
        body = {
            Column(
                verticalArrangement = SegmentedListArrangement,
                modifier = Modifier
                    .selectableGroup()
                    .padding(spacing.medium)
            ) {
                options.forEachIndexed { index, option ->
                    SegmentedListItem(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = options.size
                        ),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        trailingContent = if (option == selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = stringResource(interfaceSizeLabelRes(option)).title(),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        onDismissRequest = onDismissRequest
    )
}

private data class AppearanceThemeOption(
    val presetId: String,
    val argb: Int,
    val isDark: Boolean,
    val style: Int,
    val colorScheme: ColorScheme?,
) {
    val key: String
        get() = "$presetId:$argb:$isDark:${colorScheme?.name.orEmpty()}"

    fun toPreference(): ThemePreference = ThemePreference(
        presetId = presetId,
        argb = argb,
        isDark = isDark,
        style = style,
    )

    companion object {
        fun warmEditorial(isDark: Boolean) = AppearanceThemeOption(
            presetId = ThemePreset.WARM_EDITORIAL,
            argb = ThemePreset.WARM_EDITORIAL_SEED,
            isDark = isDark,
            style = ThemeStyle.WARM_EDITORIAL,
            colorScheme = null,
        )
    }
}

internal fun selectThemeSchemeVariants(
    schemes: List<ColorScheme>,
    followSystemTheme: Boolean,
    systemUsesDarkTheme: Boolean,
): List<ColorScheme> {
    if (!followSystemTheme) return schemes

    val addedSeeds = mutableSetOf<Int>()
    return buildList {
        schemes.forEach { scheme ->
            if (addedSeeds.add(scheme.argb)) {
                add(
                    schemes.firstOrNull { candidate ->
                        candidate.argb == scheme.argb &&
                            candidate.isDark == systemUsesDarkTheme
                    } ?: scheme
                )
            }
        }
    }
}

internal fun areDynamicColorsActive(
    requested: Boolean,
    supported: Boolean,
): Boolean = requested && supported

@Composable
private fun AppearanceThemeOption.localizedName(): String = when {
    presetId == ThemePreset.WARM_EDITORIAL && isDark ->
        stringResource(string.feat_setting_theme_ink)

    presetId == ThemePreset.WARM_EDITORIAL ->
        stringResource(string.feat_setting_theme_parchment)

    else -> colorScheme?.name.orEmpty().title()
}
