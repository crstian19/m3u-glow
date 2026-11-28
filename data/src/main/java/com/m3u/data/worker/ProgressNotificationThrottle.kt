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

/**
 * Keeps the latest progress count so the final state can be posted even when a throttled
 * update carrying it was dropped.
 */
internal class ThrottledProgress(
    private val throttle: ProgressNotificationThrottle,
) {
    private var latest: Int? = null

    /** Records [count] and returns whether this update should be posted now. */
    fun onProgress(count: Int): Boolean {
        latest = count
        return throttle.shouldPost()
    }

    /**
     * Marks the work finished and returns the last count to post as its final state, or null
     * when no progress update ever arrived.
     */
    fun finish(): Int? {
        val count = latest ?: return null
        return if (throttle.shouldPost(isFinal = true)) count else null
    }
}
