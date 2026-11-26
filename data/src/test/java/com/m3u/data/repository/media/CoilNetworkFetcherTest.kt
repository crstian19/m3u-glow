package com.m3u.data.repository.media

import coil3.Uri
import coil3.annotation.InternalCoilApi
import coil3.util.FetcherServiceLoaderTarget
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Coil 3 has no network support of its own: the fetcher for http(s) URLs comes from a
 * separate artifact that registers itself through [ServiceLoader]. Without it, every
 * channel logo, cover and programme icon fails to load and Coil reports no build error.
 */
@OptIn(InternalCoilApi::class)
class CoilNetworkFetcherTest {
    @Test
    fun aNetworkFetcherIsRegisteredForUris() {
        val targets = ServiceLoader.load(FetcherServiceLoaderTarget::class.java).toList()
        assertTrue(
            targets.any { it.type() == Uri::class },
            "no Coil fetcher is registered for URIs; add io.coil-kt.coil3:coil-network-okhttp. " +
                "Found: ${targets.map { it.javaClass.name }}",
        )
    }
}
