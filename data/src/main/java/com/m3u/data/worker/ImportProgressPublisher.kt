package com.m3u.data.worker

import com.m3u.data.importing.ImportProgress

/**
 * Keeps the latest [ImportProgress] so the final state can be published even when a throttled
 * update carrying it was dropped.
 */
internal class ThrottledImportProgress(
    private val throttle: ProgressNotificationThrottle,
) {
    private var latest: ImportProgress? = null

    /** Records [progress] and returns it when this update should be published now. */
    fun onProgress(progress: ImportProgress): ImportProgress? {
        latest = progress
        return if (throttle.shouldPost()) progress else null
    }

    /** Marks the work finished and returns the last progress to publish as its final state. */
    fun finish(): ImportProgress? {
        val progress = latest ?: return null
        return if (throttle.shouldPost(isFinal = true)) progress else null
    }
}

/**
 * Fan-out for import progress: WorkManager gets a more frequent update than the notification,
 * and both always end with the last state the import reported.
 */
internal class ImportProgressPublisher(
    private val notificationThrottle: ThrottledImportProgress,
    private val workThrottle: ThrottledImportProgress,
    private val publishNotification: (ImportProgress) -> Unit,
    private val publishWork: (ImportProgress) -> Unit,
) {
    private var latest: ImportProgress? = null

    fun onProgress(progress: ImportProgress) {
        latest = progress
        workThrottle.onProgress(progress)?.let(publishWork)
        notificationThrottle.onProgress(progress)?.let(publishNotification)
    }

    /** Publishes the last state again as terminal, bypassing both throttles. */
    fun finish(progress: ImportProgress? = null) {
        if (progress != null) latest = progress
        val final = latest?.copy(terminal = true) ?: return
        latest = final
        publishWork(final)
        publishNotification(final)
    }

    /** Publishes a terminal state (done or failed), bypassing both throttles. */
    fun publishFinal(progress: ImportProgress) {
        val final = progress.copy(terminal = true)
        latest = final
        publishWork(final)
        publishNotification(final)
    }
}
