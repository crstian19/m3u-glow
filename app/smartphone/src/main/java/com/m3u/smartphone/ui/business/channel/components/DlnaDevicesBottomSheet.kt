package com.m3u.smartphone.ui.business.channel.components

import com.m3u.smartphone.ui.material.components.SegmentedListArrangement
import com.m3u.smartphone.ui.material.components.Preference
import com.m3u.smartphone.ui.material.components.ListSegment
import androidx.compose.foundation.lazy.itemsIndexed
import com.m3u.smartphone.ui.material.components.AppLoadingIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.m3u.core.foundation.util.basic.title
import com.m3u.i18n.R.string
import com.m3u.core.foundation.components.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.m3u.smartphone.ui.material.components.mask.MaskState
import com.m3u.smartphone.ui.material.model.LocalSpacing
import com.m3u.smartphone.ui.material.components.UnstableBadge
import com.m3u.smartphone.ui.material.components.UnstableValue
import net.mm2d.upnp.Device

@Composable
internal fun DlnaDevicesBottomSheet(
    isDevicesVisible: Boolean,
    devices: List<Device>,
    searching: Boolean,
    maskState: MaskState,
    onDismiss: () -> Unit,
    connectDlnaDevice: (device: Device) -> Unit,
    openInExternalPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val state = rememberModalBottomSheetState()

    val openInExternalPlayerString = stringResource(string.feat_channel_open_in_external_app)

    LaunchedEffect(isDevicesVisible) {
        if (isDevicesVisible) state.show()
        else state.hide()
    }
    if (isDevicesVisible) {
        ModalBottomSheet(
            sheetState = state,
            onDismissRequest = onDismiss,
            modifier = modifier,
//            windowInsets = WindowInsets(0)
        ) {
            LaunchedEffect(devices, state.isVisible) {
                if (state.isVisible) state.expand()
            }
            LaunchedEffect(Unit) {
                maskState.sleep()
            }

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    modifier = Modifier.padding(
                        horizontal = spacing.medium,
                        vertical = spacing.small
                    )
                ) {
                    Text(
                        text = stringResource(string.feat_channel_dialog_dlna_devices),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    UnstableBadge(UnstableValue.EXPERIMENTAL)
                    Spacer(
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedVisibility(
                        visible = searching
                    ) {
                        AppLoadingIndicator()
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .sizeIn(
                            maxHeight = 320.dp
                        )
                        .padding(horizontal = 16.dp),
                    verticalArrangement = SegmentedListArrangement,
                ) {
                    val count = devices.size + 1
                    item {
                        Preference(
                            title = openInExternalPlayerString.title(),
                            segment = ListSegment(0, count),
                            onClick = openInExternalPlayer,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = openInExternalPlayerString
                                )
                            },
                        )
                    }
                    itemsIndexed(devices) { index, device ->
                        DlnaDeviceItem(
                            device = device,
                            segment = ListSegment(index + 1, count),
                            onClick = { connectDlnaDevice(device) },
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }
            }
        }
    }
}