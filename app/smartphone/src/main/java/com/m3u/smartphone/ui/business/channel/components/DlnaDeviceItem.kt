package com.m3u.smartphone.ui.business.channel.components

import com.m3u.smartphone.ui.material.components.Preference
import com.m3u.smartphone.ui.material.components.ListSegment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.Icon
import net.mm2d.upnp.Device

@Composable
internal fun DlnaDeviceItem(
    device: Device?,
    segment: ListSegment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Preference(
        title = device?.friendlyName.orEmpty(),
        segment = segment,
        onClick = onClick,
        trailing = {
            Icon(
                imageVector = Icons.Rounded.Cast,
                contentDescription = null
            )
        },
        modifier = modifier,
    )
}