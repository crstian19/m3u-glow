package com.m3u.data.importing

import androidx.work.Data
import androidx.work.workDataOf

/**
 * WorkManager progress keys for [ImportProgress]. The app reads them from [androidx.work.WorkInfo]
 * so the screens can follow the import without opening the notification.
 */
object ImportProgressWorkKeys {
    const val STEP = "import-step"
    const val CURRENT = "import-current"
    const val TOTAL = "import-total"
    const val BYTES_READ = "import-bytes-read"
    const val BYTES_TOTAL = "import-bytes-total"
    const val GROUPS = "import-groups"
    const val ELAPSED_MILLIS = "import-elapsed-millis"
    const val FAILURE = "import-failure"
    const val FAILURE_HTTP_CODE = "import-failure-http-code"
    const val TERMINAL = "import-terminal"
}

private const val FAILURE_HTTP_STATUS = "http-status"

fun ImportProgress.toValues(): Map<String, Any> = buildMap {
    put(ImportProgressWorkKeys.STEP, step.name)
    put(ImportProgressWorkKeys.CURRENT, current)
    total?.let { put(ImportProgressWorkKeys.TOTAL, it) }
    put(ImportProgressWorkKeys.BYTES_READ, bytesRead)
    bytesTotal?.let { put(ImportProgressWorkKeys.BYTES_TOTAL, it) }
    groups?.let { put(ImportProgressWorkKeys.GROUPS, it) }
    elapsedMillis?.let { put(ImportProgressWorkKeys.ELAPSED_MILLIS, it) }
    if (terminal) put(ImportProgressWorkKeys.TERMINAL, true)
    when (val failure = failure) {
        null -> Unit
        ImportFailure.NoConnection -> put(ImportProgressWorkKeys.FAILURE, "no-connection")
        ImportFailure.Tls -> put(ImportProgressWorkKeys.FAILURE, "tls")
        ImportFailure.InvalidFormat -> put(ImportProgressWorkKeys.FAILURE, "invalid-format")
        ImportFailure.Cancelled -> put(ImportProgressWorkKeys.FAILURE, "cancelled")
        ImportFailure.Unknown -> put(ImportProgressWorkKeys.FAILURE, "unknown")
        is ImportFailure.HttpStatus -> {
            put(ImportProgressWorkKeys.FAILURE, FAILURE_HTTP_STATUS)
            put(ImportProgressWorkKeys.FAILURE_HTTP_CODE, failure.code)
        }
    }
}

/** Reads progress published by an import, or null when the work published none yet. */
fun importProgressOf(values: Map<String, Any?>): ImportProgress? {
    val step = (values[ImportProgressWorkKeys.STEP] as? String)
        ?.let { name -> ImportStep.entries.firstOrNull { it.name == name } }
        ?: return null
    return ImportProgress(
        step = step,
        current = values.long(ImportProgressWorkKeys.CURRENT),
        total = values.optionalLong(ImportProgressWorkKeys.TOTAL),
        bytesRead = values.long(ImportProgressWorkKeys.BYTES_READ),
        bytesTotal = values.optionalLong(ImportProgressWorkKeys.BYTES_TOTAL),
        groups = values.optionalLong(ImportProgressWorkKeys.GROUPS),
        elapsedMillis = values.optionalLong(ImportProgressWorkKeys.ELAPSED_MILLIS),
        failure = values.failure(),
        terminal = values[ImportProgressWorkKeys.TERMINAL] == true,
    )
}

fun ImportProgress.toWorkData(): Data =
    workDataOf(*toValues().map { (key, value) -> key to value }.toTypedArray())

fun Data.toImportProgress(): ImportProgress? = importProgressOf(keyValueMap)

private fun Map<String, Any?>.long(key: String): Long = optionalLong(key) ?: 0L

private fun Map<String, Any?>.optionalLong(key: String): Long? = when (val value = this[key]) {
    is Long -> value
    is Int -> value.toLong()
    is Number -> value.toLong()
    else -> null
}

private fun Map<String, Any?>.failure(): ImportFailure? =
    when (val value = this[ImportProgressWorkKeys.FAILURE] as? String) {
        "no-connection" -> ImportFailure.NoConnection
        "tls" -> ImportFailure.Tls
        "invalid-format" -> ImportFailure.InvalidFormat
        "cancelled" -> ImportFailure.Cancelled
        "unknown" -> ImportFailure.Unknown
        FAILURE_HTTP_STATUS -> ImportFailure.HttpStatus(
            (optionalLong(ImportProgressWorkKeys.FAILURE_HTTP_CODE) ?: 0L).toInt()
        )
        else -> null
    }
