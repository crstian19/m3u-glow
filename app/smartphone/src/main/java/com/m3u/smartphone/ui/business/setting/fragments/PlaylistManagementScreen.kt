package com.m3u.smartphone.ui.business.setting.fragments

import androidx.compose.material3.ButtonDefaults
import com.m3u.smartphone.ui.material.components.ListSegment
import androidx.compose.material3.SegmentedListItem
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m3u.business.setting.BackingUpAndRestoringState
import com.m3u.business.setting.PlaylistSubscriptionPhase
import com.m3u.business.setting.PlaylistSubscriptionState
import com.m3u.business.setting.ProviderDiscoveryState
import com.m3u.business.setting.ProviderOperationState
import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.DataSource
import com.m3u.data.database.model.Playlist
import com.m3u.data.importing.ImportProgress
import com.m3u.data.repository.provider.ProviderAccountSummary
import com.m3u.data.worker.playlistWorkTag
import com.m3u.i18n.R.plurals
import com.m3u.i18n.R.string
import com.m3u.smartphone.ui.business.configuration.providerDisplayName
import com.m3u.smartphone.ui.business.setting.components.EpgPlaylistItem
import com.m3u.smartphone.ui.business.setting.components.HiddenChannelItem
import com.m3u.smartphone.ui.business.setting.components.HiddenPlaylistGroupItem
import com.m3u.smartphone.ui.material.components.ImportProgressStatus
import com.m3u.smartphone.ui.material.ktx.UiBidiFormatter
import com.m3u.smartphone.ui.material.ktx.plus
import com.m3u.smartphone.ui.material.ktx.rememberUiBidiFormatter
import com.m3u.smartphone.ui.material.ktx.safeDisplayText
import java.text.Collator
import java.util.Locale

/**
 * The progress shown in the fallback status card: the tracked subscription's own state first,
 * and another running import only when that state has none.
 */
internal fun playlistStatusCardProgress(
    state: PlaylistSubscriptionState,
    importProgressByUrl: Map<String, ImportProgress>,
): ImportProgress? = state.visibleProgress() ?: importProgressByUrl.values.firstOrNull()

private val PlaylistPageMaxWidth = 720.dp

internal fun playlistTitleComparator(locale: Locale): Comparator<String> {
    val collator = Collator.getInstance(locale).apply {
        strength = Collator.SECONDARY
    }
    return Comparator { left, right ->
        collator.compare(left.safeDisplayText(), right.safeDisplayText())
    }
}

internal fun playlistTitleInLocalizedSentence(
    title: String,
    bidiFormatter: UiBidiFormatter,
): String = bidiFormatter.natural(title.safeDisplayText())

/**
 * Only operations that own the playlist data block the add action. A loading playlist list and
 * a subscription already running do not: the editor gates a second submission on its own, and
 * the list keeps loading independently.
 */
internal fun playlistAddActionEnabled(
    dataOperationInProgress: Boolean,
    providerOperationInProgress: Boolean,
): Boolean = !dataOperationInProgress && !providerOperationInProgress

@Composable
internal fun PlaylistManagementOverviewScreen(
    backingUpOrRestoring: BackingUpAndRestoringState,
    playlists: Map<Playlist, Int>?,
    playlistSubscriptionInProgress: Boolean,
    playlistSubscriptionState: PlaylistSubscriptionState,
    playlistImportProgressByUrl: Map<String, ImportProgress>,
    epgCount: Int,
    hiddenChannelCount: Int,
    hiddenCategoryCount: Int,
    providerDiscoveryState: ProviderDiscoveryState,
    providerAccountSummaries: List<ProviderAccountSummary>,
    providerOperationState: ProviderOperationState,
    onAddPlaylist: () -> Unit,
    onCancelPlaylistSubscription: () -> Unit,
    onDismissPlaylistSubscription: () -> Unit,
    onRetryPlaylistSubscription: (DataSource) -> Unit,
    onOpenPlaylistConfiguration: (Playlist) -> Unit,
    onOpenEpgSources: () -> Unit,
    onOpenHiddenChannels: () -> Unit,
    onOpenHiddenCategories: () -> Unit,
    onReauthenticateProviderAccount: (ProviderAccountSummary) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val currentLocale = LocalLocale.current.platformLocale
    val titleComparator = remember(currentLocale) {
        playlistTitleComparator(currentLocale)
    }
    val orderedPlaylists = playlists?.entries.orEmpty().sortedWith(
        compareBy(titleComparator) { entry -> entry.key.title }
    )
    val accountsRequiringAttention = providerAccountSummaries.filter { account ->
        account.requiresReauthentication
    }
    val operationInProgress = providerOperationState.isBusy
    val backupInProgress =
        backingUpOrRestoring == BackingUpAndRestoringState.BACKING_UP ||
            backingUpOrRestoring == BackingUpAndRestoringState.BOTH
    val restoreInProgress =
        backingUpOrRestoring == BackingUpAndRestoringState.RESTORING ||
            backingUpOrRestoring == BackingUpAndRestoringState.BOTH
    val dataOperationInProgress =
        backingUpOrRestoring != BackingUpAndRestoringState.NONE
    val subscriptionInProgress =
        playlistSubscriptionState.isInProgress ||
            playlistSubscriptionInProgress
    val subscriptionStatusVisible =
        playlistSubscriptionState.phase != PlaylistSubscriptionPhase.IDLE

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("playlist-management-overview"),
        contentPadding = contentPadding + PaddingValues(vertical = 16.dp),
    ) {
        if (accountsRequiringAttention.isNotEmpty()) {
            item(key = "attention-heading") {
                PlaylistPageContent {
                    PlaylistSectionHeading(
                        text = stringResource(string.feat_setting_playlist_needs_attention),
                    )
                }
            }
            items(
                items = accountsRequiringAttention,
                key = { account -> account.playlistUrl },
            ) { account ->
                PlaylistPageContent {
                    ProviderReauthenticationCard(
                        account = account,
                        inProgress = providerOperationState.isReauthenticating(
                            account.playlistUrl
                        ),
                        enabled = !operationInProgress && !dataOperationInProgress,
                        onReauthenticate = {
                            onReauthenticateProviderAccount(account)
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }

        item(key = "add-playlist") {
            PlaylistPageContent {
                PlaylistDestinationRow(
                    headline = stringResource(string.feat_setting_label_add_playlist),
                    supporting = stringResource(
                        string.feat_setting_playlist_add_description
                    ),
                    icon = Icons.Rounded.Add,
                    onClick = onAddPlaylist,
                    emphasized = true,
                    enabled = playlistAddActionEnabled(
                        dataOperationInProgress = dataOperationInProgress,
                        providerOperationInProgress = operationInProgress,
                    ),
                    modifier = Modifier.testTag("playlist-add-action"),
                )
            }
        }

        item(key = "playlists-heading") {
            PlaylistPageContent {
                PlaylistSectionHeading(
                    text = stringResource(string.feat_setting_playlist_your_playlists),
                )
            }
        }
        if (playlists == null) {
            item(key = "playlists-loading") {
                PlaylistPageContent {
                    PlaylistLoadingState()
                }
            }
        } else {
            if (playlistSubscriptionState.phase != PlaylistSubscriptionPhase.IDLE) {
                item(key = "playlist-subscription-status") {
                    PlaylistPageContent {
                        PlaylistSubscriptionStatusCard(
                            state = playlistSubscriptionState,
                            retryEnabled =
                                !dataOperationInProgress &&
                                    !operationInProgress &&
                                    !playlistSubscriptionInProgress,
                            onCancel = onCancelPlaylistSubscription,
                            onDismiss = onDismissPlaylistSubscription,
                            onRetry = onRetryPlaylistSubscription,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
            } else if (playlistSubscriptionInProgress) {
                item(key = "playlist-update-in-progress") {
                    PlaylistPageContent {
                        PlaylistImportInProgressCard(
                            progress = playlistStatusCardProgress(
                                state = playlistSubscriptionState,
                                importProgressByUrl = playlistImportProgressByUrl,
                            ),
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .testTag("playlist-management-update-in-progress"),
                        )
                    }
                }
            }
            if (orderedPlaylists.isEmpty() && !subscriptionInProgress) {
                item(key = "playlists-empty") {
                    PlaylistPageContent {
                        PlaylistInlineEmptyState(
                            text = stringResource(
                                string.feat_setting_playlist_no_playlists
                            ),
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = orderedPlaylists,
                    key = { _, entry -> entry.key.url },
                ) { index, (playlist, channelCount) ->
                    val providerAccount = providerAccountSummaries.firstOrNull { account ->
                        account.playlistUrl == playlist.url
                    }
                    val providerName = providerAccount?.let { account ->
                        providerDisplayName(account, providerDiscoveryState)
                    }
                    PlaylistPageContent {
                        PlaylistSubscriptionRow(
                            playlist = playlist,
                            channelCount = channelCount,
                            providerDisplayName = providerName,
                            importProgress = playlistImportProgressByUrl[playlist.url],
                            enabled = !dataOperationInProgress && !operationInProgress,
                            onClick = { onOpenPlaylistConfiguration(playlist) },
                            segment = ListSegment(index, orderedPlaylists.size),
                            modifier = Modifier
                                .segmentGap(index)
                                .testTag(
                                    "playlist-management-item:${playlistWorkTag(playlist.url)}"
                                ),
                        )
                    }
                }
            }
        }

        item(key = "content-heading") {
            PlaylistPageContent {
                PlaylistSectionHeading(
                    text = stringResource(
                        string.feat_setting_playlist_content_and_guide
                    ),
                )
            }
        }
        item(key = "epg-sources") {
            PlaylistPageContent {
                PlaylistDestinationRow(
                    headline = stringResource(string.feat_setting_label_epg_playlists),
                    supporting = listOf(
                        stringResource(string.feat_setting_playlist_manage_epg_description),
                        pluralStringResource(
                            plurals.feat_setting_playlist_epg_source_count,
                            epgCount,
                            epgCount,
                        ),
                    ),
                    icon = Icons.Rounded.DateRange,
                    onClick = onOpenEpgSources,
                    segment = ListSegment(0, 3),
                    modifier = Modifier.segmentGap(0).testTag("playlist-overview-epg-sources"),
                )
            }
        }
        item(key = "hidden-channels") {
            PlaylistPageContent {
                PlaylistDestinationRow(
                    headline = stringResource(string.feat_setting_label_hidden_channels),
                    supporting = listOf(
                        stringResource(
                            string.feat_setting_playlist_restore_hidden_channels_description
                        ),
                        pluralStringResource(
                            plurals.feat_setting_playlist_hidden_channel_count,
                            hiddenChannelCount,
                            hiddenChannelCount,
                        ),
                    ),
                    icon = Icons.Rounded.VisibilityOff,
                    onClick = onOpenHiddenChannels,
                    segment = ListSegment(1, 3),
                    modifier = Modifier.segmentGap(1).testTag("playlist-overview-hidden-channels"),
                )
            }
        }
        item(key = "hidden-categories") {
            PlaylistPageContent {
                PlaylistDestinationRow(
                    headline = stringResource(
                        string.feat_setting_label_hidden_playlist_groups
                    ),
                    supporting = listOf(
                        stringResource(
                            string.feat_setting_playlist_restore_hidden_categories_description
                        ),
                        pluralStringResource(
                            plurals.feat_setting_playlist_hidden_category_count,
                            hiddenCategoryCount,
                            hiddenCategoryCount,
                        ),
                    ),
                    icon = Icons.AutoMirrored.Rounded.List,
                    onClick = onOpenHiddenCategories,
                    segment = ListSegment(2, 3),
                    modifier = Modifier.segmentGap(2).testTag("playlist-overview-hidden-categories"),
                )
            }
        }

        item(key = "data-heading") {
            PlaylistPageContent {
                PlaylistSectionHeading(
                    text = stringResource(
                        string.feat_setting_playlist_data_and_recovery
                    ),
                )
            }
        }
        item(key = "backup") {
            PlaylistPageContent {
                PlaylistDataActionRow(
                    headline = stringResource(string.feat_setting_label_backup),
                    supporting = stringResource(
                        string.feat_setting_playlist_backup_description
                    ),
                    icon = Icons.Rounded.Backup,
                    loading = backupInProgress,
                    enabled = !dataOperationInProgress && !operationInProgress,
                    onClick = onBackup,
                    segment = ListSegment(0, 2),
                    modifier = Modifier.segmentGap(0).testTag("playlist-backup-action"),
                )
            }
        }
        item(key = "restore") {
            PlaylistPageContent {
                PlaylistDataActionRow(
                    headline = stringResource(string.feat_setting_label_restore),
                    supporting = stringResource(
                        string.feat_setting_playlist_restore_description
                    ),
                    icon = Icons.Rounded.Restore,
                    loading = restoreInProgress,
                    enabled = !dataOperationInProgress && !operationInProgress,
                    onClick = onRestore,
                    segment = ListSegment(1, 2),
                    modifier = Modifier.segmentGap(1).testTag("playlist-restore-action"),
                )
            }
        }
    }
}

@Composable
private fun PlaylistSubscriptionStatusCard(
    state: PlaylistSubscriptionState,
    retryEnabled: Boolean,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onRetry: (DataSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.phase == PlaylistSubscriptionPhase.IDLE) return

    val bidiFormatter = rememberUiBidiFormatter()
    val statusText = when (state.phase) {
        PlaylistSubscriptionPhase.IDLE -> return
        PlaylistSubscriptionPhase.ENQUEUED ->
            stringResource(string.feat_setting_subscription_status_queued)
        PlaylistSubscriptionPhase.RUNNING ->
            stringResource(string.feat_setting_subscription_status_running)
        PlaylistSubscriptionPhase.SUCCEEDED ->
            stringResource(string.feat_setting_subscription_status_succeeded)
        PlaylistSubscriptionPhase.FAILED ->
            stringResource(string.feat_setting_subscription_status_failed)
        PlaylistSubscriptionPhase.CANCELLED ->
            stringResource(string.feat_setting_subscription_status_cancelled)
    }
    val sourceText = state.source?.let { source -> stringResource(source.resId) }
    val title = state.title
        ?.safeDisplayText()
        ?.takeIf(String::isNotBlank)
        ?.let(bidiFormatter::natural)
    val isInProgress = state.isInProgress
    val containerColor = when (state.phase) {
        PlaylistSubscriptionPhase.ENQUEUED,
        PlaylistSubscriptionPhase.RUNNING ->
            MaterialTheme.colorScheme.tertiaryContainer
        PlaylistSubscriptionPhase.SUCCEEDED ->
            MaterialTheme.colorScheme.primaryContainer
        PlaylistSubscriptionPhase.FAILED ->
            MaterialTheme.colorScheme.errorContainer
        PlaylistSubscriptionPhase.CANCELLED,
        PlaylistSubscriptionPhase.IDLE ->
            MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when (state.phase) {
        PlaylistSubscriptionPhase.ENQUEUED,
        PlaylistSubscriptionPhase.RUNNING ->
            MaterialTheme.colorScheme.onTertiaryContainer
        PlaylistSubscriptionPhase.SUCCEEDED ->
            MaterialTheme.colorScheme.onPrimaryContainer
        PlaylistSubscriptionPhase.FAILED ->
            MaterialTheme.colorScheme.onErrorContainer
        PlaylistSubscriptionPhase.CANCELLED,
        PlaylistSubscriptionPhase.IDLE ->
            MaterialTheme.colorScheme.onSurface
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier
            .fillMaxWidth()
            .testTag("playlist-subscription-status")
            .semantics {
                liveRegion = LiveRegionMode.Polite
                stateDescription = statusText
            },
    ) {
        Column(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 8.dp,
                top = 16.dp,
                bottom = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isInProgress -> CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .clearAndSetSemantics {},
                        color = contentColor,
                        strokeWidth = 2.dp,
                    )
                    state.phase == PlaylistSubscriptionPhase.SUCCEEDED -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                    )
                    state.phase == PlaylistSubscriptionPhase.FAILED -> Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    title?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = TextDirection.ContentOrLtr,
                            ),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    sourceText?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    val progress = state.visibleProgress()
                    if (progress != null) {
                        ImportProgressStatus(
                            progress = progress,
                            showIndicator = isInProgress,
                        )
                    } else {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 8.dp,
                    alignment = Alignment.End,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.source
                    ?.takeIf {
                        state.phase == PlaylistSubscriptionPhase.FAILED
                    }
                    ?.let { failedSource ->
                        TextButton(
                            onClick = { onRetry(failedSource) },
                            enabled = retryEnabled,
                            modifier = Modifier.testTag(
                                "playlist-subscription-retry"
                            ),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(string.ui_action_retry))
                        }
                    }
                TextButton(
                    onClick = if (isInProgress) onCancel else onDismiss,
                    modifier = Modifier.testTag(
                        if (isInProgress) {
                            "playlist-subscription-cancel"
                        } else {
                            "playlist-subscription-dismiss"
                        }
                    ),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        stringResource(
                            if (isInProgress) {
                                android.R.string.cancel
                            } else {
                                android.R.string.ok
                            }
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistImportInProgressCard(
    progress: ImportProgress?,
    modifier: Modifier = Modifier,
) {
    val loadingText = stringResource(string.feat_setting_playlist_update_in_progress)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .clearAndSetSemantics {},
                strokeWidth = 2.dp,
            )
            if (progress != null) {
                ImportProgressStatus(
                    progress = progress,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Text(
                    text = loadingText,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun PlaylistSubscriptionRow(
    playlist: Playlist,
    channelCount: Int,
    providerDisplayName: String?,
    importProgress: ImportProgress?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    segment: ListSegment = ListSegment(0, 1),
) {
    val bidiFormatter = rememberUiBidiFormatter()
    val title = bidiFormatter.natural(playlist.title)
    val source = providerDisplayName
        ?.safeDisplayText()
        ?.takeIf(String::isNotBlank)
        ?.let(bidiFormatter::natural)
        ?: stringResource(playlist.source.resId)
    val count = pluralStringResource(
        plurals.feat_setting_playlist_channel_count,
        channelCount,
        channelCount,
    )
    val sourceIcon = when (playlist.source) {
        DataSource.M3U -> Icons.Rounded.Link
        DataSource.Xtream -> Icons.Rounded.Cloud
        DataSource.Emby, DataSource.Jellyfin, DataSource.Provider ->
            Icons.Rounded.Extension
        else -> Icons.AutoMirrored.Rounded.List
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = segment.index, count = segment.count),
        enabled = enabled,
        colors = playlistSegmentedColors(),
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = source,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.ContentOrLtr,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = count,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (importProgress != null) {
                    ImportProgressStatus(
                        progress = importProgress,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        },
        leadingContent = {
            Icon(
                imageVector = sourceIcon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { role = Role.Button },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                textDirection = TextDirection.ContentOrLtr,
            ),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlaylistInlineEmptyState(
    text: String,
    modifier: Modifier = Modifier,
) {
    ListItem(
        content = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge),
    )
}

@Composable
private fun PlaylistLoadingState(
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val stateText = text ?: stringResource(string.ui_state_loading)
    ListItem(
        content = {
            Text(
                text = stateText,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        leadingContent = {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .clearAndSetSemantics {},
                strokeWidth = 2.dp,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                stateDescription = stateText
            },
    )
}

@Composable
internal fun EpgSourceListScreen(
    epgs: List<Playlist>,
    onAddEpgSource: () -> Unit,
    onDeleteEpgPlaylist: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var pendingDeletion by remember { mutableStateOf<Playlist?>(null) }
    val bidiFormatter = rememberUiBidiFormatter()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("playlist-list:epg-sources"),
        contentPadding = contentPadding + PaddingValues(vertical = 16.dp),
    ) {
        item(key = "add-epg-source") {
            PlaylistPageContent {
                PlaylistDestinationRow(
                    headline = stringResource(
                        string.feat_setting_playlist_add_epg_source
                    ),
                    supporting = stringResource(
                        string.feat_setting_playlist_add_epg_source_description
                    ),
                    icon = Icons.Rounded.Add,
                    onClick = onAddEpgSource,
                    emphasized = true,
                    enabled = enabled,
                    modifier = Modifier.testTag("playlist-add-epg-action"),
                )
            }
        }
        if (epgs.isEmpty()) {
            item(key = "empty") {
                PlaylistEmptyState(
                    text = stringResource(
                        string.feat_setting_playlist_epg_sources_empty
                    ),
                    icon = Icons.Rounded.DateRange,
                )
            }
        } else {
            itemsIndexed(
                items = epgs,
                key = { _, playlist -> playlist.url },
            ) { index, playlist ->
                val titleInAction = playlistTitleInLocalizedSentence(
                    title = playlist.title,
                    bidiFormatter = bidiFormatter,
                )
                val deleteDescription = stringResource(
                    string.feat_setting_playlist_delete_epg_action_description,
                    titleInAction,
                )
                PlaylistPageContent {
                    SegmentedRowContainer(index = index, count = epgs.size) {
                        EpgPlaylistItem(
                        epgPlaylist = playlist,
                        onDeleteEpgPlaylist = { pendingDeletion = playlist },
                        deleteContentDescription = deleteDescription,
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(
                                "playlist-epg:${playlistWorkTag(playlist.url)}"
                            ),
                    )
                    }
                }
            }
        }
    }

    pendingDeletion?.let { playlist ->
        val title = playlistTitleInLocalizedSentence(
            title = playlist.title,
            bidiFormatter = bidiFormatter,
        )
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = {
                Text(stringResource(string.feat_setting_playlist_delete_epg_title))
            },
            text = {
                Text(
                    stringResource(
                        string.feat_setting_playlist_delete_epg_message,
                        title,
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletion = null
                        onDeleteEpgPlaylist(playlist.url)
                    },
                    modifier = Modifier.testTag("playlist-delete-epg-confirm"),
                    enabled = enabled,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(string.ui_action_delete_epg))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
            modifier = Modifier.testTag("playlist-delete-epg-dialog"),
        )
    }
}

@Composable
internal fun HiddenChannelListScreen(
    hiddenChannels: List<Channel>,
    onUnhideChannel: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val bidiFormatter = rememberUiBidiFormatter()
    PlaylistManagementList(
        empty = hiddenChannels.isEmpty(),
        emptyText = stringResource(string.feat_setting_playlist_hidden_channels_empty),
        emptyIcon = Icons.Rounded.VisibilityOff,
        testTag = "playlist-list:hidden-channels",
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        itemsIndexed(
            items = hiddenChannels,
            key = { _, channel -> channel.id },
        ) { index, channel ->
            val titleInAction = bidiFormatter.natural(channel.title)
            PlaylistPageContent {
                SegmentedRowContainer(index = index, count = hiddenChannels.size) {
                    HiddenChannelItem(
                    channel = channel,
                    onShow = { onUnhideChannel(channel.id) },
                    showLabel = stringResource(string.feat_setting_playlist_show_action),
                    showContentDescription = stringResource(
                        string.feat_setting_playlist_show_channel_action_description,
                        titleInAction,
                    ),
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist-hidden-channel:${channel.id}"),
                )
                }
            }
        }
    }
}

@Composable
internal fun HiddenCategoryListScreen(
    hiddenCategoriesWithPlaylists: List<Pair<Playlist, String>>,
    onUnhidePlaylistCategory: (playlistUrl: String, category: String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val bidiFormatter = rememberUiBidiFormatter()
    PlaylistManagementList(
        empty = hiddenCategoriesWithPlaylists.isEmpty(),
        emptyText = stringResource(string.feat_setting_playlist_hidden_categories_empty),
        emptyIcon = Icons.AutoMirrored.Rounded.List,
        testTag = "playlist-list:hidden-categories",
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        itemsIndexed(
            items = hiddenCategoriesWithPlaylists,
            key = { _, (playlist, category) ->
                "${playlist.url}\u0000$category"
            },
        ) { index, (playlist, category) ->
            val categoryInAction = bidiFormatter.natural(category)
            val categoryKey = playlistWorkTag("${playlist.url}\u0000$category")
            PlaylistPageContent {
                SegmentedRowContainer(index = index, count = hiddenCategoriesWithPlaylists.size) {
                    HiddenPlaylistGroupItem(
                    playlist = playlist,
                    group = category,
                    onShow = {
                        onUnhidePlaylistCategory(playlist.url, category)
                    },
                    showLabel = stringResource(string.feat_setting_playlist_show_action),
                    showContentDescription = stringResource(
                        string.feat_setting_playlist_show_category_action_description,
                        categoryInAction,
                    ),
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist-hidden-category:$categoryKey"),
                )
                }
            }
        }
    }
}

@Composable
private fun PlaylistDestinationRow(
    headline: String,
    supporting: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    segment: ListSegment = ListSegment(0, 1),
) {
    PlaylistDestinationRow(
        headline = headline,
        supporting = listOf(supporting),
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        emphasized = emphasized,
        enabled = enabled,
        segment = segment,
    )
}

@Composable
private fun PlaylistDestinationRow(
    headline: String,
    supporting: List<String>,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    enabled: Boolean = true,
    segment: ListSegment = ListSegment(0, 1),
) {
    val colors = if (emphasized) {
        playlistSegmentedColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    } else {
        playlistSegmentedColors()
    }
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = segment.index, count = segment.count),
        enabled = enabled,
        colors = colors,
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                supporting.forEach { line ->
                    Text(text = line, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        leadingContent = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        },
        trailingContent = {
            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics { role = Role.Button },
    ) {
        Text(text = headline, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PlaylistDataActionRow(
    headline: String,
    supporting: String,
    icon: ImageVector,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    segment: ListSegment = ListSegment(0, 1),
) {
    val loadingDescription = stringResource(string.ui_state_loading)
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = segment.index, count = segment.count),
        enabled = enabled,
        colors = playlistSegmentedColors(),
        supportingContent = {
            Text(text = supporting, style = MaterialTheme.typography.bodyMedium)
        },
        leadingContent = {
            Icon(imageVector = icon, contentDescription = null)
        },
        trailingContent = {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(24.dp)
                        .clearAndSetSemantics { },
                    strokeWidth = 2.dp,
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics {
                role = Role.Button
                if (loading) {
                    stateDescription = loadingDescription
                    liveRegion = LiveRegionMode.Polite
                }
            },
    ) {
        Text(text = headline, style = MaterialTheme.typography.titleMedium)
    }
}

/** Segmented rows on this page sit on surfaceContainerHigh so each group reads as a block. */
@Composable
private fun playlistSegmentedColors(
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) = ListItemDefaults.segmentedColors(
    containerColor = containerColor,
    contentColor = contentColor,
)

@Composable
private fun PlaylistSectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
private fun PlaylistInsetDivider(
    startPadding: Dp = 56.dp,
) {
    HorizontalDivider(
        modifier = Modifier
            .widthIn(max = PlaylistPageMaxWidth)
            .fillMaxWidth()
            .padding(start = startPadding)
    )
}

@Composable
private fun PlaylistPageContent(
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = PlaylistPageMaxWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun PlaylistManagementList(
    empty: Boolean,
    emptyText: String,
    emptyIcon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(testTag),
        contentPadding = contentPadding + PaddingValues(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (empty) {
            item(key = "empty") {
                PlaylistEmptyState(text = emptyText, icon = emptyIcon)
            }
        } else {
            content()
        }
    }
}

@Composable
private fun PlaylistEmptyState(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = PlaylistPageMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Space between segmented rows that live in separate lazy items. */
private fun Modifier.segmentGap(index: Int): Modifier =
    if (index == 0) this else padding(top = ListItemDefaults.SegmentedGap)

/** Segmented container for list rows that hold their own action buttons. */
@Composable
private fun SegmentedRowContainer(
    index: Int,
    count: Int,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = index, count = count).shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.segmentGap(index),
        content = content,
    )
}
