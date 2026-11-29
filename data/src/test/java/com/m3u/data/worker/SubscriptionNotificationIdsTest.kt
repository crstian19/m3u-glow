package com.m3u.data.worker

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SubscriptionNotificationIdsTest {
    private val seed = "https://example.test/live/playlist.m3u"

    @Test
    fun `progress and terminal notifications use different ids for the same playlist`() {
        val progress = subscriptionProgressNotificationId(seed)
        val terminal = subscriptionTerminalNotificationId(seed)

        assertNotEquals(progress, terminal)
    }

    @Test
    fun `the id is stable for the same playlist`() {
        assertEquals(
            subscriptionProgressNotificationId(seed),
            subscriptionProgressNotificationId(seed),
        )
        assertEquals(
            subscriptionTerminalNotificationId(seed),
            subscriptionTerminalNotificationId(seed),
        )
    }

    @Test
    fun `different playlists get different ids`() {
        val other = "https://example.test/live/other.m3u"

        assertNotEquals(
            subscriptionProgressNotificationId(seed),
            subscriptionProgressNotificationId(other),
        )
        assertNotEquals(
            subscriptionTerminalNotificationId(seed),
            subscriptionTerminalNotificationId(other),
        )
    }

    @Test
    fun `progress and terminal ids stay in separate ranges`() {
        val seeds = listOf(seed, "epg", "http://xtream.test\u0000viewer", "local-file")

        seeds.forEach { seed ->
            val progress = subscriptionProgressNotificationId(seed)
            val terminal = subscriptionTerminalNotificationId(seed)

            assertTrue(
                progress >= SUBSCRIPTION_PROGRESS_NOTIFICATION_ID_BASE &&
                    progress < SUBSCRIPTION_TERMINAL_NOTIFICATION_ID_BASE
            )
            assertTrue(terminal >= SUBSCRIPTION_TERMINAL_NOTIFICATION_ID_BASE)
        }
    }
}
