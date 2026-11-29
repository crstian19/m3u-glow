package com.m3u.data.worker

/**
 * Decides whether a progress notification may be posted now.
 *
 * Imports report progress for every staged batch, far faster than the notification manager
 * accepts updates, so bursts are dropped and at most one update passes per
 * [minimumIntervalMillis]. The first update and anything flagged as final always pass.
 */
internal class ProgressNotificationThrottle(
    private val minimumIntervalMillis: Long,
    private val nowMillis: () -> Long,
) {
    private var lastPostedAt: Long? = null

    init {
        require(minimumIntervalMillis >= 0) { "Interval must not be negative" }
    }

    @Synchronized
    fun shouldPost(isFinal: Boolean = false): Boolean {
        val now = nowMillis()
        if (isFinal) {
            lastPostedAt = now
            return true
        }
        val last = lastPostedAt
        if (last != null && now - last < minimumIntervalMillis) return false
        lastPostedAt = now
        return true
    }
}

