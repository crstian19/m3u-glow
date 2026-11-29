package com.m3u.data.importing

/**
 * Turns the events of one playlist import into ordered [ImportProgress] states.
 *
 * Downloading and reading overlap for a streamed playlist: the parser reads channels while the
 * bytes are still arriving. The session keeps the download step in front until the source is
 * exhausted, then reports reading, saving and done so the user sees the phases in order.
 */
internal class ImportProgressSession(
    private val onProgress: (ImportProgress) -> Unit,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private val startedAt = nowMillis()
    private var stepRank = -1
    private var downloadComplete = false
    private var bytesRead = 0L
    private var bytesTotal: Long? = null
    private var latestReadingCount = 0L

    fun startDownloading() {
        if (stepRank >= ImportStep.DOWNLOADING.ordinal) return
        stepRank = ImportStep.DOWNLOADING.ordinal
        onProgress(
            ImportProgress(
                step = ImportStep.DOWNLOADING,
                bytesRead = 0L,
                bytesTotal = null,
            )
        )
    }

    fun downloading(bytesRead: Long, bytesTotal: Long?) {
        if (stepRank > ImportStep.DOWNLOADING.ordinal) return
        this.bytesRead = bytesRead.coerceAtLeast(0L)
        if (bytesTotal != null && bytesTotal >= 0L) this.bytesTotal = bytesTotal
        stepRank = ImportStep.DOWNLOADING.ordinal
        onProgress(
            ImportProgress(
                step = ImportStep.DOWNLOADING,
                bytesRead = this.bytesRead,
                bytesTotal = this.bytesTotal,
            )
        )
    }

    /** The source was fully read; the remaining work is parsing what was staged. */
    fun downloadFinished() {
        if (downloadComplete) return
        downloadComplete = true
        emitReading()
    }

    /** Starts a read phase that has no download step in front of it. */
    fun beginReading() {
        downloadFinished()
    }

    /** A network M3U downloads while it is read; a local M3U starts at reading. */
    fun startM3uSource(networkSource: Boolean) {
        if (networkSource) startDownloading() else beginReading()
    }

    fun reading(count: Long) {
        latestReadingCount = count.coerceAtLeast(0L)
        if (downloadComplete) emitReading()
    }

    fun saving(current: Long, total: Long) {
        downloadComplete = true
        stepRank = ImportStep.SAVING.ordinal
        onProgress(
            ImportProgress(
                step = ImportStep.SAVING,
                current = current.coerceAtLeast(0L),
                total = total.coerceAtLeast(0L),
            )
        )
    }

    fun done(channels: Long, groups: Long) {
        stepRank = ImportStep.DONE.ordinal
        onProgress(
            ImportProgress(
                step = ImportStep.DONE,
                current = channels.coerceAtLeast(0L),
                total = channels.coerceAtLeast(0L),
                groups = groups.coerceAtLeast(0L),
                elapsedMillis = (nowMillis() - startedAt).coerceAtLeast(0L),
            )
        )
    }

    private fun emitReading() {
        if (stepRank > ImportStep.READING.ordinal) return
        stepRank = ImportStep.READING.ordinal
        onProgress(
            ImportProgress(
                step = ImportStep.READING,
                current = latestReadingCount,
            )
        )
    }
}
