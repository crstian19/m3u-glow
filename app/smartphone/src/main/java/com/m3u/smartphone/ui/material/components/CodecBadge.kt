package com.m3u.smartphone.ui.material.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.m3u.data.database.model.ChannelMediaInfo
import com.m3u.data.repository.channel.ChannelRepository

/** Codec and height last seen per (playlist url, channel url). */
val LocalChannelMediaInfo =
    staticCompositionLocalOf<Map<Pair<String, String>, ChannelMediaInfo>> { emptyMap() }

@Composable
fun ProvideChannelMediaInfo(
    channelRepository: ChannelRepository,
    content: @Composable () -> Unit,
) {
    val mediaInfo by channelRepository.observeMediaInfo().collectAsState(initial = emptyMap())
    CompositionLocalProvider(LocalChannelMediaInfo provides mediaInfo, content = content)
}

/** Small label such as "HEVC 1080p" shown next to a channel name. */
@Composable
fun CodecBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
