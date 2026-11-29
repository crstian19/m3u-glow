package com.m3u.smartphone.ui.business.foryou.components

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistGallerySpanTest {
    @Test
    fun `the empty state spans every grid line`() {
        assertEquals(5, emptyStateGridSpan(maxLineSpan = 5).currentLineSpan)
        assertEquals(2, emptyStateGridSpan(maxLineSpan = 2).currentLineSpan)
    }
}
