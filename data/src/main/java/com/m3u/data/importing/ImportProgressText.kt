package com.m3u.data.importing

import android.content.res.Resources
import java.util.Locale
import com.m3u.i18n.R.plurals
import com.m3u.i18n.R.string

/**
 * The localized phrases an import status is built from.
 *
 * Kept as an interface so the phrasing can be tested on the JVM and so the settled text
 * comes from string resources instead of a URL or an exception message.
 */
interface ImportProgressTextResources {
    fun downloading(bytes: String, total: String?): String

    fun reading(count: Int, formattedCount: String): String

    fun saving(formattedCurrent: String, formattedTotal: String): String

    fun programmeGuide(count: Int, formattedCount: String): String

    fun ready(
        channelCount: Int,
        formattedChannels: String,
        groupCount: Int,
        formattedGroups: String,
        elapsed: String,
    ): String

    fun failure(failure: ImportFailure): String
}

/** Builds the step text shown in the notification and in the app. */
class ImportProgressTextFormatter(
    private val locale: Locale,
    private val resources: ImportProgressTextResources,
) {
    fun text(progress: ImportProgress): String = when (progress.step) {
        ImportStep.DOWNLOADING -> {
            val read = ImportProgressFormat.size(locale, progress.bytesRead)
            val total = progress.bytesTotal?.let { ImportProgressFormat.size(locale, it) }
            resources.downloading(read, total)
        }

        ImportStep.READING -> resources.reading(
            count = progress.current.quantity(),
            formattedCount = ImportProgressFormat.count(locale, progress.current),
        )

        ImportStep.SAVING -> resources.saving(
            formattedCurrent = ImportProgressFormat.count(locale, progress.current),
            formattedTotal = ImportProgressFormat.count(locale, progress.total ?: 0L),
        )

        ImportStep.PROGRAMME_GUIDE -> resources.programmeGuide(
            count = progress.current.quantity(),
            formattedCount = ImportProgressFormat.count(locale, progress.current),
        )

        ImportStep.DONE -> resources.ready(
            channelCount = progress.current.quantity(),
            formattedChannels = ImportProgressFormat.count(locale, progress.current),
            groupCount = (progress.groups ?: 0L).quantity(),
            formattedGroups = ImportProgressFormat.count(locale, progress.groups ?: 0L),
            elapsed = ImportProgressFormat.elapsed(progress.elapsedMillis ?: 0L),
        )

        ImportStep.FAILED -> resources.failure(progress.failure ?: ImportFailure.Unknown)
    }
}

/** The phrasing of the import status in the app's resources. */
class AndroidImportProgressTextResources(
    private val resources: Resources,
) : ImportProgressTextResources {
    override fun downloading(bytes: String, total: String?): String =
        if (total == null) {
            resources.getString(string.data_import_downloading, bytes)
        } else {
            resources.getString(string.data_import_downloading_of_total, bytes, total)
        }

    override fun reading(count: Int, formattedCount: String): String =
        resources.getQuantityString(plurals.data_import_reading_channels, count, formattedCount)

    override fun saving(formattedCurrent: String, formattedTotal: String): String =
        resources.getString(
            string.data_import_saving_channels,
            formattedCurrent,
            formattedTotal,
        )

    override fun programmeGuide(count: Int, formattedCount: String): String =
        resources.getQuantityString(plurals.data_import_programme_guide, count, formattedCount)

    override fun ready(
        channelCount: Int,
        formattedChannels: String,
        groupCount: Int,
        formattedGroups: String,
        elapsed: String,
    ): String {
        val channels = resources.getQuantityString(
            plurals.data_import_channel_count,
            channelCount,
            formattedChannels,
        )
        val groups = resources.getQuantityString(
            plurals.data_import_group_count,
            groupCount,
            formattedGroups,
        )
        return resources.getString(string.data_import_ready, channels, groups, elapsed)
    }

    override fun failure(failure: ImportFailure): String = when (failure) {
        ImportFailure.NoConnection -> resources.getString(string.data_import_error_no_connection)
        is ImportFailure.HttpStatus -> resources.getString(
            string.data_import_error_http_status,
            failure.code,
        )

        ImportFailure.Tls -> resources.getString(string.data_import_error_tls)
        ImportFailure.InvalidFormat -> resources.getString(
            string.data_import_error_invalid_format,
        )
        ImportFailure.Cancelled -> resources.getString(string.data_import_error_cancelled)
        ImportFailure.Unknown -> resources.getString(string.ui_error_unknown)
    }
}

private fun Long.quantity(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
