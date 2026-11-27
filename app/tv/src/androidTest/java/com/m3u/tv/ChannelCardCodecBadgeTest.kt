package com.m3u.tv

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.m3u.data.database.model.Channel
import com.m3u.data.database.model.ChannelMediaInfo
import org.junit.Rule
import org.junit.Test

/** TV channel cards show the same codec label as the phone list. */
class ChannelCardCodecBadgeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun show(
        channel: Channel,
        mediaInfo: Map<Pair<String, String>, ChannelMediaInfo> = emptyMap(),
        compact: Boolean,
    ) {
        composeRule.runOnUiThread {
            composeRule.activity.setContent {
                CompositionLocalProvider(LocalChannelMediaInfo provides mediaInfo) {
                    ChannelCard(
                        channel = channel,
                        onPlay = {},
                        compact = compact,
                        modifier = Modifier.size(width = 168.dp, height = 300.dp),
                    )
                }
            }
        }
    }

    @Test
    fun theCodecSeenDuringPlaybackIsShown() {
        val channel = channel(title = "News", url = "http://tv.example/news.ts")
        val info = ChannelMediaInfo(
            playlistUrl = channel.playlistUrl,
            channelUrl = channel.url,
            videoCodec = "HEVC",
            videoHeight = 1080,
        )
        listOf(true, false).forEach { compact ->
            show(channel, mapOf((channel.playlistUrl to channel.url) to info), compact)
            composeRule.onNodeWithText("HEVC 1080p").assertExists()
        }
    }

    @Test
    fun beforePlaybackTheTitleGivesAHint() {
        show(channel(title = "Movies HEVC", url = "http://tv.example/movies.ts"), compact = true)
        composeRule.onNodeWithText("HEVC").assertExists()
    }

    @Test
    fun noLabelWhenNothingIsKnown() {
        show(channel(title = "News", url = "http://tv.example/news.ts"), compact = false)
        composeRule.onNodeWithText("HEVC", substring = true).assertDoesNotExist()
    }

    private fun channel(title: String, url: String) = Channel(
        url = url,
        category = "General",
        title = title,
        playlistUrl = "http://tv.example/list.m3u",
    )
}
