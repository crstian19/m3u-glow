package com.m3u.smartphone.ui.material.components

import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.m3u.core.foundation.util.basic.title
import com.m3u.data.database.model.Playlist
import com.m3u.data.database.model.Channel
import com.m3u.i18n.R.string
import androidx.compose.material3.IconButton
import com.m3u.smartphone.ui.material.model.LocalSpacing

@Immutable
sealed class MediaSheetValue {
    data class ForyouScreen(
        val playlist: Playlist? = null
    ) : MediaSheetValue()

    data class PlaylistScreen(
        val channel: Channel? = null
    ) : MediaSheetValue()

    data class FavoriteScreen(
        val channel: Channel? = null
    ) : MediaSheetValue()
}


@Composable
fun MediaSheet(
    value: MediaSheetValue,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onUnsubscribePlaylist: (Playlist) -> Unit = { noImpl() },
    onPlaylistConfiguration: (Playlist) -> Unit = { noImpl() },
    onFavoriteChannel: (Channel) -> Unit = { noImpl() },
    onHideChannel: (Channel) -> Unit = { noImpl() },
    onSaveChannelCover: (Channel) -> Unit = { noImpl() },
    onCreateShortcut: (Channel) -> Unit = { noImpl() }
) {
    val spacing = LocalSpacing.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()

    val sheetState = rememberModalBottomSheetState()
    val visible = when (value) {
        is MediaSheetValue.ForyouScreen -> value.playlist != null
        is MediaSheetValue.PlaylistScreen -> value.channel != null
        is MediaSheetValue.FavoriteScreen -> value.channel != null
    }
    BottomSheet(
        sheetState = sheetState,
        visible = visible,
        shouldDismissOnBackPress = false,
        header = {
            when (value) {
                is MediaSheetValue.ForyouScreen -> ForyouScreenMediaSheetHeaderImpl(
                    playlist = value.playlist,
                    onPlaylistConfiguration = onPlaylistConfiguration
                )

                is MediaSheetValue.PlaylistScreen -> PlaylistScreenMediaSheetHeaderImpl(
                    channel = value.channel
                )

                is MediaSheetValue.FavoriteScreen -> FavoriteScreenMediaSheetHeaderImpl(
                    channel = value.channel
                )
            }
        },
        body = {
            Column(
                verticalArrangement = SegmentedListArrangement,
                modifier = Modifier.padding(spacing.medium)
            ) {
                when (value) {
                    is MediaSheetValue.ForyouScreen -> {
                        value.playlist?.let { playlist ->
                            val playlistUrl = playlist.url
                            MediaSheetItem(
                                icon = Icons.Rounded.Delete,
                                segment = ListSegment(0, 2),
                                stringRes = string.feat_foryou_unsubscribe_playlist,
                                onClick = {
                                    onUnsubscribePlaylist(playlist)
                                    onDismissRequest()
                                }
                            )
                            MediaSheetItem(
                                icon = Icons.Rounded.ContentCopy,
                                segment = ListSegment(1, 2),
                                stringRes = string.feat_foryou_copy_playlist_url,
                                onClick = {
                                    // Xtream URLs carry the username and password.
                                    val clip = ClipData.newPlainText(null, playlistUrl).apply {
                                        description.extras = PersistableBundle().apply {
                                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                        }
                                    }
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(clip.toClipEntry())
                                    }
                                    onDismissRequest()
                                }
                            )
                        }
                    }

                    is MediaSheetValue.PlaylistScreen -> {
                        value.channel?.let {
                            MediaSheetItem(
                                icon = if (it.favourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                segment = ListSegment(0, 4),
                                stringRes = if (!it.favourite) string.feat_playlist_dialog_favourite_title
                                else string.feat_playlist_dialog_favourite_cancel_title,
                                onClick = {
                                    onFavoriteChannel(it)
                                    onDismissRequest()
                                }
                            )
                            MediaSheetItem(
                                icon = Icons.Rounded.VisibilityOff,
                                segment = ListSegment(1, 4),
                                stringRes = string.feat_playlist_dialog_hide_title,
                                onClick = {
                                    onHideChannel(it)
                                    onDismissRequest()
                                }
                            )
                            MediaSheetItem(
                                icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                segment = ListSegment(2, 4),
                                stringRes = string.feat_playlist_dialog_create_shortcut_title,
                                onClick = {
                                    onCreateShortcut(it)
                                    onDismissRequest()
                                }
                            )
                            MediaSheetItem(
                                icon = Icons.Rounded.Image,
                                segment = ListSegment(3, 4),
                                stringRes = string.feat_playlist_dialog_save_picture_title,
                                onClick = {
                                    onSaveChannelCover(it)
                                    onDismissRequest()
                                }
                            )
                        }
                    }

                    is MediaSheetValue.FavoriteScreen -> {
                        value.channel?.let {
                            MediaSheetItem(
                                icon = if (it.favourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                segment = ListSegment(0, 2),
                                stringRes = if (!it.favourite) string.feat_playlist_dialog_favourite_title
                                else string.feat_playlist_dialog_favourite_cancel_title,
                                onClick = {
                                    onFavoriteChannel(it)
                                    onDismissRequest()
                                }
                            )
                            MediaSheetItem(
                                icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                segment = ListSegment(1, 2),
                                stringRes = string.feat_playlist_dialog_create_shortcut_title,
                                onClick = {
                                    onCreateShortcut(it)
                                    onDismissRequest()
                                }
                            )
                        }
                    }
                }
            }
        },
        onDismissRequest = onDismissRequest,
        modifier = modifier
    )
}

@Composable
private fun RowScope.ForyouScreenMediaSheetHeaderImpl(
    playlist: Playlist?,
    onPlaylistConfiguration: (Playlist) -> Unit,
) {
    val spacing = LocalSpacing.current
    playlist?.let {
        Row {
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = it.title,
                    style = MaterialTheme.typography.titleLarge
                )
                it.userAgent?.ifEmpty { null }?.let { ua ->
                    Text(
                        text = ua,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalContentColor.current.copy(0.38f),
                        maxLines = 1,
                        fontFamily = FontFamilies.LexendExa,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { onPlaylistConfiguration(playlist) },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
private fun RowScope.PlaylistScreenMediaSheetHeaderImpl(
    channel: Channel?
) {
    channel?.let {
        Text(
            text = it.title,
            style = MaterialTheme.typography.titleLarge
        )
    }
    Spacer(modifier = Modifier.weight(1f))
}

@Composable
private fun RowScope.FavoriteScreenMediaSheetHeaderImpl(
    channel: Channel?
) {
    channel?.let {
        Text(
            text = it.title,
            style = MaterialTheme.typography.titleLarge
        )
    }
    Spacer(modifier = Modifier.weight(1f))
}

@Composable
private fun MediaSheetItem(
    @StringRes stringRes: Int,
    icon: ImageVector,
    segment: ListSegment,
    onClick: () -> Unit
) {
    Preference(
        title = stringResource(stringRes).title(),
        icon = icon,
        segment = segment,
        onClick = onClick,
    )
}

private fun noImpl(): Nothing =
    throw NotImplementedError("A Media Sheet operation is not implemented")