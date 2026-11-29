package com.m3u.business.setting

import androidx.work.WorkInfo
import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportStep

/** The parts of a playlist work entry the row progress only needs. */
internal data class PlaylistImportWork(
    val tags: Set<String>,
    val state: WorkInfo.State,
    val progress: ImportProgress?,
)

/**
 * The progress to show in each playlist row from WorkManager's list order, oldest first.
 *
 * Only the latest work per playlist counts, so a successful import clears the failure of the
 * one before it, and a running import replaces it. A successful work shows nothing.
 */
internal fun latestPlaylistImportProgressByUrl(
    works: List<PlaylistImportWork>,
    urlByTag: Map<String, String>,
): Map<String, ImportProgress> {
    val latestByUrl = mutableMapOf<String, PlaylistImportWork>()
    works.forEach { work ->
        val url = work.tags.firstNotNullOfOrNull(urlByTag::get) ?: return@forEach
        latestByUrl[url] = work
    }
    return latestByUrl.mapNotNull { (url, work) ->
        when (work.state) {
            WorkInfo.State.SUCCEEDED,
            WorkInfo.State.CANCELLED -> null
            WorkInfo.State.FAILED -> work.progress
                ?.takeIf { it.step == ImportStep.FAILED }
                ?.let { progress -> url to progress }
            WorkInfo.State.RUNNING,
            WorkInfo.State.ENQUEUED,
            WorkInfo.State.BLOCKED -> work.progress?.let { progress -> url to progress }
        }
    }.toMap()
}
