package com.m3u.data.worker

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProgressNotificationThrottleTest {
    private var now = 0L
    private val throttle = ProgressNotificationThrottle(
        minimumIntervalMillis = 1_000L,
        nowMillis = { now },
    )

    @Test
    fun `first progress update goes through`() {
        assertTrue(throttle.shouldPost())
    }

    @Test
    fun `bursts within the interval are dropped`() {
        assertTrue(throttle.shouldPost())
        now = 1L
        assertFalse(throttle.shouldPost())
        now = 999L
        assertFalse(throttle.shouldPost())
    }

    @Test
    fun `an update passes once the interval elapsed`() {
        assertTrue(throttle.shouldPost())
        now = 999L
        assertFalse(throttle.shouldPost())
        now = 1_000L
        assertTrue(throttle.shouldPost())
        now = 1_500L
        assertFalse(throttle.shouldPost())
    }

    @Test
    fun `final update always goes through`() {
        assertTrue(throttle.shouldPost())
        now = 10L
        assertTrue(throttle.shouldPost(isFinal = true))
        assertFalse(throttle.shouldPost())
    }

    @Test
    fun `final update goes through before any progress update`() {
        assertTrue(throttle.shouldPost(isFinal = true))
        now = 10L
        assertFalse(throttle.shouldPost())
    }
}
