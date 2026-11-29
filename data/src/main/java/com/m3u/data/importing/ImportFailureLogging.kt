package com.m3u.data.importing

/**
 * Logs the original failure for local diagnostics and returns the terminal progress state
 * shown to the user. The log stays local; the message shown never uses the exception text.
 */
internal fun importFailureProgress(
    error: Throwable,
    log: (Throwable) -> Unit,
): ImportProgress {
    log(error)
    return ImportProgress(
        step = ImportStep.FAILED,
        failure = importFailureOf(error),
    )
}
