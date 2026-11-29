package com.m3u.data.importing

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

/** Locale-aware number, size and duration formatting shared by the notification and the app. */
object ImportProgressFormat {
    private val UNITS = listOf("B", "KB", "MB", "GB", "TB", "PB")
    private const val KILOBYTE = 1024.0
    private const val SECONDS_PER_MINUTE = 60L
    private const val SECONDS_PER_HOUR = 60L * SECONDS_PER_MINUTE

    /** A channel or programme count with the locale's grouping, for example `18,240`. */
    fun count(locale: Locale, value: Long): String =
        NumberFormat.getIntegerInstance(locale).format(value)

    /**
     * A short file size, for example `12.4 MB` or `30 MB`.
     *
     * Binary units like the platform formatter, with one decimal until the value is large
     * enough that the decimal says nothing.
     */
    fun size(locale: Locale, bytes: Long): String {
        if (bytes < 1024L) return "${bytes.coerceAtLeast(0L)} B"
        var value = bytes.toDouble()
        var unit = 0
        while (value >= KILOBYTE && unit < UNITS.lastIndex) {
            value /= KILOBYTE
            unit++
        }
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val pattern = if (value >= 100.0) "#,##0" else "#,##0.#"
        return "${DecimalFormat(pattern, symbols).format(value)} ${UNITS[unit]}"
    }

    /** A short elapsed time, for example `42 s`, `1 min 12 s` or `1 h 2 min`. */
    fun elapsed(millis: Long): String {
        val seconds = (millis.coerceAtLeast(0L) / 1000L)
        return when {
            seconds < SECONDS_PER_MINUTE -> "$seconds s"
            seconds < SECONDS_PER_HOUR -> {
                val minutes = seconds / SECONDS_PER_MINUTE
                val rest = seconds % SECONDS_PER_MINUTE
                if (rest == 0L) "$minutes min" else "$minutes min $rest s"
            }
            else -> {
                val hours = seconds / SECONDS_PER_HOUR
                val minutes = (seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
                if (minutes == 0L) "$hours h" else "$hours h $minutes min"
            }
        }
    }
}
