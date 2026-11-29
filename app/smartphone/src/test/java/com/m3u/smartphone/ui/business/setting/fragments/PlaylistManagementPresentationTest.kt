package com.m3u.smartphone.ui.business.setting.fragments

import java.util.Locale
import com.m3u.business.setting.PlaylistSubscriptionState
import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistManagementPresentationTest {
    @Test
    fun `the status card prefers the tracked subscription progress`() {
        val tracked = ImportProgress(ImportStep.READING, current = 10)
        val other = ImportProgress(ImportStep.SAVING, current = 1, total = 2)
        val state = PlaylistSubscriptionState(
            phase = com.m3u.business.setting.PlaylistSubscriptionPhase.RUNNING,
            progress = tracked,
        )

        assertEquals(
            tracked,
            playlistStatusCardProgress(state, mapOf("other" to other)),
        )
        assertEquals(
            other,
            playlistStatusCardProgress(
                PlaylistSubscriptionState.Idle,
                mapOf("other" to other),
            ),
        )
        assertEquals(
            null,
            playlistStatusCardProgress(PlaylistSubscriptionState.Idle, emptyMap()),
        )
    }

    @Test
    fun `add playlist stays enabled while the list loads or a subscription runs`() {
        assertTrue(
            playlistAddActionEnabled(
                dataOperationInProgress = false,
                providerOperationInProgress = false,
            )
        )
    }

    @Test
    fun `add playlist waits for operations that own the playlist data`() {
        assertFalse(
            playlistAddActionEnabled(
                dataOperationInProgress = true,
                providerOperationInProgress = false,
            )
        )
        assertFalse(
            playlistAddActionEnabled(
                dataOperationInProgress = false,
                providerOperationInProgress = true,
            )
        )
    }

    @Test
    fun `playlist titles follow the current locale collation`() {
        val titles = listOf("Örebro", "Zebra", "Ängelholm", "Åland")

        assertEquals(
            listOf("Zebra", "Åland", "Ängelholm", "Örebro"),
            titles.sortedWith(
                playlistTitleComparator(Locale.forLanguageTag("sv-SE"))
            ),
        )
        assertEquals(
            listOf("Åland", "Ängelholm", "Örebro", "Zebra"),
            titles.sortedWith(
                playlistTitleComparator(Locale.forLanguageTag("en-US"))
            ),
        )
    }

    @Test
    fun `playlist title collation remains case insensitive`() {
        val comparator = playlistTitleComparator(Locale.ENGLISH)

        assertEquals(0, comparator.compare("News", "news"))
        assertEquals(0, comparator.compare("News\u202E", "News"))
    }
}
