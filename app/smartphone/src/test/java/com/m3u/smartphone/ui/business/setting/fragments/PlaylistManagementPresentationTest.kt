package com.m3u.smartphone.ui.business.setting.fragments

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistManagementPresentationTest {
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
