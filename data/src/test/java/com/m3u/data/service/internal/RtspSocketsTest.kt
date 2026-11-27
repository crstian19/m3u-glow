package com.m3u.data.service.internal

import javax.net.ssl.SSLSocketFactory
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RtspSocketsTest {
    /** Plain RTSP used to get a TLS socket, so cameras and RTSP servers never played. */
    @Test
    fun plainRtspUsesPlainSockets() {
        listOf(true, false).forEach { allow ->
            val factory = rtspSocketFactory("rtsp://camera.local:554/stream", allow)
            assertFalse(factory is SSLSocketFactory, "allowInsecureTls=$allow")
        }
    }

    @Test
    fun rtspsUsesTls() {
        listOf(true, false).forEach { allow ->
            val factory = rtspSocketFactory("RTSPS://camera.example/stream", allow)
            assertTrue(factory is SSLSocketFactory, "allowInsecureTls=$allow")
        }
    }
}
