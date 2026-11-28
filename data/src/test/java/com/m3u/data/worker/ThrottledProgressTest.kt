package com.m3u.data.worker

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThrottledProgressTest {
    private var now = 0L
    private val throttle = ProgressNotificationThrottle(
        minimumIntervalMillis = 1_000L,
        nowMillis = { now },
    )
    private val progress = ThrottledProgress(throttle)

    @Test
    fun `progress reports whether to post`() {
        assertTrue(progress.onProgress(10))
        now = 10L
        assertFalse(progress.onProgress(20))
    }

    @Test
    fun `final reports the latest count even when its update was dropped`() {
        assertTrue(progress.onProgress(500))
        now = 10L
        assertFalse(progress.onProgress(1_000))

        assertEquals(1_000, progress.finish())
    }

    @Test
    fun `final without progress has nothing to post`() {
        assertNull(progress.finish())
    }
}
