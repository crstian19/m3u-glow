package com.m3u.data.worker

import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ThrottledImportProgressTest {
    private var now = 0L
    private val throttle = ProgressNotificationThrottle(
        minimumIntervalMillis = 1_000L,
        nowMillis = { now },
    )
    private val progress = ThrottledImportProgress(throttle)

    @Test
    fun `progress reports whether to publish`() {
        assertTrue(progress.onProgress(ImportProgress(ImportStep.READING, current = 10)) != null)
        now = 10L
        assertNull(progress.onProgress(ImportProgress(ImportStep.READING, current = 20)))
    }

    @Test
    fun `finish always returns the latest state`() {
        progress.onProgress(ImportProgress(ImportStep.READING, current = 500))
        now = 10L
        assertNull(progress.onProgress(ImportProgress(ImportStep.SAVING, 1, 2)))

        val final = progress.finish()

        assertEquals(ImportStep.SAVING, final?.step)
        assertEquals(1L, final?.current)
    }

    @Test
    fun `finish without any progress has nothing to publish`() {
        assertNull(progress.finish())
    }

    @Test
    fun `work updates pass four times per second while the notification waits`() {
        var time = 0L
        val publishedToWork = mutableListOf<ImportProgress>()
        val publishedToNotification = mutableListOf<ImportProgress>()
        val publisher = ImportProgressPublisher(
            notificationThrottle = ThrottledImportProgress(
                ProgressNotificationThrottle(1_000L) { time }
            ),
            workThrottle = ThrottledImportProgress(
                ProgressNotificationThrottle(250L) { time }
            ),
            publishNotification = { publishedToNotification += it },
            publishWork = { publishedToWork += it },
        )

        publisher.onProgress(ImportProgress(ImportStep.READING, current = 1))
        time = 300L
        publisher.onProgress(ImportProgress(ImportStep.READING, current = 2))
        time = 560L
        publisher.onProgress(ImportProgress(ImportStep.READING, current = 3))
        time = 1_100L
        publisher.onProgress(ImportProgress(ImportStep.SAVING, current = 4, total = 10))
        publisher.finish()

        assertEquals(listOf(1L, 2L, 3L, 4L, 4L), publishedToWork.map { it.current })
        assertEquals(4L, publishedToNotification.last().current)
        assertTrue(publishedToNotification.last().terminal)
        assertFalse(publishedToNotification.all { it.terminal })
    }

    @Test
    fun `publish final bypasses a throttle that just published`() {
        val published = mutableListOf<ImportProgress>()
        val publisher = ImportProgressPublisher(
            notificationThrottle = ThrottledImportProgress(
                ProgressNotificationThrottle(1_000L) { 0L }
            ),
            workThrottle = ThrottledImportProgress(
                ProgressNotificationThrottle(250L) { 0L }
            ),
            publishNotification = { published += it },
            publishWork = {},
        )
        publisher.onProgress(ImportProgress(ImportStep.SAVING, current = 1, total = 2))
        publisher.publishFinal(
            ImportProgress(ImportStep.FAILED, failure = com.m3u.data.importing.ImportFailure.Tls)
        )

        assertEquals(2, published.size)
        assertEquals(ImportStep.FAILED, published.last().step)
        assertTrue(published.last().terminal)
    }
}
