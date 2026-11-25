package com.m3u.data.repository.playlist

import androidx.work.ExistingWorkPolicy
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistRefreshReasonTest {
    @Test
    fun `user refresh restarts a running download`() {
        assertEquals(ExistingWorkPolicy.REPLACE, PlaylistRefreshReason.USER.toWorkPolicy())
    }

    // Regression: the background refresh fired on opening a playlist used REPLACE
    // and kept cancelling the download already in progress.
    @Test
    fun `background refresh never cancels a running download`() {
        assertEquals(ExistingWorkPolicy.KEEP, PlaylistRefreshReason.BACKGROUND.toWorkPolicy())
    }
}
