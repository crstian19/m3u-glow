package com.m3u.smartphone.ui.business.setting.fragments.preferences

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.m3u.core.foundation.util.basic.title
import com.m3u.i18n.R.string
import com.m3u.smartphone.ui.material.components.ListSegment
import com.m3u.smartphone.ui.material.components.Preference
import com.m3u.smartphone.ui.material.components.SegmentedListArrangement
import com.m3u.smartphone.ui.material.components.SettingDestination

@Composable
internal fun RegularPreferences(
    fragment: SettingDestination,
    navigateToPlaylistManagement: () -> Unit,
    navigateToExtensionPlugins: () -> Unit,
    navigateToThemeSelector: () -> Unit,
    navigateToOptional: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = SegmentedListArrangement,
    ) {
        Preference(
            segment = ListSegment(index = 0, count = 4),
            title = stringResource(string.feat_setting_playlist_management),
            icon = Icons.Rounded.MusicNote,
            selected = fragment.isPlaylistDestination(),
            onClick = navigateToPlaylistManagement
        )
        Preference(
            segment = ListSegment(index = 1, count = 4),
            title = stringResource(string.feat_setting_extension_plugins),
            icon = Icons.Rounded.Extension,
            selected = fragment.isExtensionPluginDestination(),
            onClick = navigateToExtensionPlugins,
            modifier = Modifier.testTag("extension-entry"),
        )
        Preference(
            segment = ListSegment(index = 2, count = 4),
            title = stringResource(string.feat_setting_appearance).title(),
            icon = Icons.Rounded.ColorLens,
            selected = fragment == SettingDestination.Appearance,
            onClick = navigateToThemeSelector
        )
        Preference(
            segment = ListSegment(index = 3, count = 4),
            title = stringResource(string.feat_setting_optional_features).title(),
            icon = Icons.Rounded.Tune,
            selected = fragment == SettingDestination.Optional,
            onClick = navigateToOptional
        )
    }
}

private fun SettingDestination.isPlaylistDestination(): Boolean = when (this) {
    SettingDestination.Playlists,
    is SettingDestination.PlaylistConfiguration,
    SettingDestination.PlaylistSourcePicker,
    is SettingDestination.PlaylistEditor,
    SettingDestination.PlaylistEpgSources,
    SettingDestination.PlaylistHiddenChannels,
    SettingDestination.PlaylistHiddenCategories -> true
    else -> false
}

private fun SettingDestination.isExtensionPluginDestination(): Boolean = when (this) {
    SettingDestination.ExtensionPlugins,
    is SettingDestination.ExtensionPluginDetails,
    is SettingDestination.ExtensionPluginAuthorization,
    is SettingDestination.ExtensionPluginSettings -> true
    else -> false
}
