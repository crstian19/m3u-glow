package com.m3u.data.worker

import com.m3u.data.database.model.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RetryRequestTest {
    @Test
    fun theWorkerInputIsReadBack() {
        val request = SubscriptionWorker.retryRequestOf(
            mapOf(
                "data-source" to DataSource.Xtream.value,
                "title" to "Provider",
                "url" to "",
                "basic_url" to "https://provider.example",
                "username" to "user",
                "password" to "secret",
                "require-existing-playlist" to true,
                "allow-insecure-tls" to true,
            )
        )
        assertEquals(DataSource.Xtream, request?.source)
        assertEquals("https://provider.example", request?.basicUrl)
        assertEquals(true, request?.requireExistingPlaylist)
        assertEquals(true, request?.allowInsecureTls)
    }

    @Test
    fun anIntentWithoutADataSourceIsIgnored() {
        assertNull(SubscriptionWorker.retryRequestOf(emptyMap()))
        assertNull(SubscriptionWorker.retryRequestOf(mapOf("data-source" to "nope")))
    }
}
