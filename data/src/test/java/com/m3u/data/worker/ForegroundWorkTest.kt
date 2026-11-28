package com.m3u.data.worker

import com.m3u.data.database.model.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking

class ForegroundWorkTest {
    @Test
    fun `promotion reports success`() = runBlocking {
        var refused: IllegalStateException? = null
        var promoted = false
        val promotion = ForegroundPromotion(
            startForeground = { promoted = true },
            onRefused = { refused = it },
        )

        assertTrue(promotion.promote())
        assertTrue(promoted)
        assertNull(refused)
    }

    @Test
    fun `a refused start keeps the work running`() = runBlocking {
        val refusal = IllegalStateException("foreground service start not allowed")
        var refused: IllegalStateException? = null
        val promotion = ForegroundPromotion(
            startForeground = { throw refusal },
            onRefused = { refused = it },
        )

        assertFalse(promotion.promote())
        assertEquals(refusal, refused)
    }

    @Test
    fun `an unexpected failure still propagates`() {
        val promotion = ForegroundPromotion(
            startForeground = { throw IllegalArgumentException("broken notification") },
            onRefused = {},
        )

        assertFailsWith<IllegalArgumentException> {
            runBlocking { promotion.promote() }
        }
    }

    @Test
    fun `cancellation passes through without being treated as a refusal`() {
        val cancellation = CancellationException("worker stopped")
        var refused: IllegalStateException? = null
        val promotion = ForegroundPromotion(
            startForeground = { throw cancellation },
            onRefused = { refused = it },
        )

        val thrown = assertFailsWith<CancellationException> {
            runBlocking { promotion.promote() }
        }
        assertEquals(cancellation, thrown)
        assertNull(refused)
    }

    @Test
    fun `provider and contribution notification id ranges stay disjoint`() {
        val seeds = (1..1_000).map { "https://example.test/playlist/$it.m3u" }

        val providerIds = seeds.map {
            playlistWorkNotificationId(it, PROVIDER_NOTIFICATION_ID_BASE)
        }
        val contributionIds = seeds.map {
            playlistWorkNotificationId(it, CONTRIBUTION_NOTIFICATION_ID_BASE)
        }

        assertTrue(
            providerIds.all {
                it >= PROVIDER_NOTIFICATION_ID_BASE &&
                    it < CONTRIBUTION_NOTIFICATION_ID_BASE
            }
        )
        assertTrue(contributionIds.all { it >= CONTRIBUTION_NOTIFICATION_ID_BASE })
        assertTrue(providerIds.toSet().intersect(contributionIds.toSet()).isEmpty())
    }

    @Test
    fun `long imports request foreground`() {
        assertTrue(DataSource.M3U.runsLongImport())
        assertTrue(DataSource.Xtream.runsLongImport())
        assertTrue(DataSource.EPG.runsLongImport())
        assertTrue(DataSource.Provider.runsLongImport())
        assertFalse(DataSource.Emby.runsLongImport())
        assertFalse(DataSource.Jellyfin.runsLongImport())
        assertFalse(DataSource.Dropbox.runsLongImport())
    }
}
