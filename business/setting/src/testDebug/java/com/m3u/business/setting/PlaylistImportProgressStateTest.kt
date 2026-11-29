package com.m3u.business.setting

import androidx.work.WorkInfo
import com.m3u.data.database.model.DataSource
import com.m3u.data.importing.ImportFailure
import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportStep
import com.m3u.data.importing.importProgressOf
import com.m3u.data.importing.toValues
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlaylistImportProgressStateTest {
    private val tracking = PlaylistSubscriptionTracking(
        title = "Living room",
        source = DataSource.M3U,
        workId = UUID.fromString("71f17847-cb07-428d-b390-9b4169de4c22"),
    )

    @Test
    fun `every step survives the trip from work data to the screen state`() {
        val steps = listOf(
            ImportProgress(ImportStep.DOWNLOADING, bytesRead = 1_000, bytesTotal = 2_000),
            ImportProgress(ImportStep.READING, current = 500),
            ImportProgress(ImportStep.SAVING, current = 250, total = 500),
            ImportProgress(ImportStep.PROGRAMME_GUIDE, current = 1_000),
            ImportProgress(ImportStep.DONE, current = 500, groups = 4, elapsedMillis = 1_000),
            ImportProgress(
                ImportStep.FAILED,
                failure = ImportFailure.NoConnection,
                terminal = true,
            ),
        )

        listOf(
            ImportStep.DOWNLOADING,
            ImportStep.READING,
            ImportStep.SAVING,
            ImportStep.PROGRAMME_GUIDE,
        ).forEach { step ->
            val progress = steps.first { it.step == step }
            val state = resolvePlaylistSubscriptionState(
                tracking = tracking,
                workState = WorkInfo.State.RUNNING,
                progress = importProgressOf(progress.toValues()),
            )

            assertEquals(PlaylistSubscriptionPhase.RUNNING, state.phase)
            assertEquals(progress, state.progress)
        }
    }

    @Test
    fun `a running import is determinate only when its step knows the total`() {
        val saving = ImportProgress(ImportStep.SAVING, current = 250, total = 500)
        val reading = ImportProgress(ImportStep.READING, current = 250)

        assertEquals(0.5f, saving.fraction)
        assertEquals(null, reading.fraction)
    }

    @Test
    fun `a failed import carries its reason into the state`() {
        val state = resolvePlaylistSubscriptionState(
            tracking = tracking,
            workState = WorkInfo.State.FAILED,
            progress = ImportProgress(
                step = ImportStep.FAILED,
                failure = ImportFailure.HttpStatus(503),
                terminal = true,
            ),
        )

        assertEquals(PlaylistSubscriptionPhase.FAILED, state.phase)
        assertEquals(ImportFailure.HttpStatus(503), state.progress?.failure)
    }

    @Test
    fun `the done summary keeps channels groups and elapsed time`() {
        val done = ImportProgress(
            step = ImportStep.DONE,
            current = 18_240,
            total = 18_240,
            groups = 42,
            elapsedMillis = 72_000,
        )
        val state = resolvePlaylistSubscriptionState(
            tracking = tracking,
            workState = WorkInfo.State.SUCCEEDED,
            progress = done,
        )

        assertEquals(PlaylistSubscriptionPhase.SUCCEEDED, state.phase)
        val progress = assertNotNull(state.progress)
        assertEquals(18_240L, progress.current)
        assertEquals(42L, progress.groups)
        assertEquals(72_000L, progress.elapsedMillis)
        assertTrue(progress.terminal || progress.step == ImportStep.DONE)
    }

    @Test
    fun `only the progress that matches the phase is shown`() {
        val saving = ImportProgress(ImportStep.SAVING, current = 250, total = 500)
        val failed = ImportProgress(ImportStep.FAILED, failure = ImportFailure.NoConnection)

        assertEquals(
            saving,
            resolvePlaylistSubscriptionState(tracking, WorkInfo.State.RUNNING, saving)
                .visibleProgress(),
        )
        assertEquals(
            null,
            resolvePlaylistSubscriptionState(tracking, WorkInfo.State.CANCELLED, saving)
                .visibleProgress(),
        )
        assertEquals(
            failed,
            resolvePlaylistSubscriptionState(tracking, WorkInfo.State.FAILED, failed)
                .visibleProgress(),
        )
        assertEquals(
            null,
            resolvePlaylistSubscriptionState(tracking, WorkInfo.State.FAILED, saving)
                .visibleProgress(),
        )
    }

    @Test
    fun `a later success clears an older failure in the row`() {
        val url = "https://example.test/live.m3u"
        val failed = PlaylistImportWork(
            tags = setOf("playlist-tag"),
            state = WorkInfo.State.FAILED,
            progress = ImportProgress(
                step = ImportStep.FAILED,
                failure = ImportFailure.NoConnection,
            ),
        )
        val succeeded = PlaylistImportWork(
            tags = setOf("playlist-tag"),
            state = WorkInfo.State.SUCCEEDED,
            progress = ImportProgress(ImportStep.DONE, current = 10),
        )

        val progress = latestPlaylistImportProgressByUrl(
            works = listOf(failed, succeeded),
            urlByTag = mapOf("playlist-tag" to url),
        )

        assertEquals(emptyMap(), progress)
    }

    @Test
    fun `a running import replaces an older failure in the row`() {
        val url = "https://example.test/live.m3u"
        val failed = PlaylistImportWork(
            tags = setOf("playlist-tag"),
            state = WorkInfo.State.FAILED,
            progress = ImportProgress(
                step = ImportStep.FAILED,
                failure = ImportFailure.NoConnection,
            ),
        )
        val saving = ImportProgress(ImportStep.SAVING, current = 250, total = 500)
        val running = PlaylistImportWork(
            tags = setOf("playlist-tag"),
            state = WorkInfo.State.RUNNING,
            progress = saving,
        )

        val progress = latestPlaylistImportProgressByUrl(
            works = listOf(failed, running),
            urlByTag = mapOf("playlist-tag" to url),
        )

        assertEquals(mapOf(url to saving), progress)
    }

    @Test
    fun `a failed state without progress keeps a generic reason`() {
        val state = resolvePlaylistSubscriptionState(
            tracking = tracking,
            workState = WorkInfo.State.FAILED,
            progress = null,
        )

        assertEquals(PlaylistSubscriptionPhase.FAILED, state.phase)
        assertEquals(null, state.progress)
    }
}
