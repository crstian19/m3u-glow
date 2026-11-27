package com.m3u.data.service.internal

import com.m3u.data.SSLs
import javax.net.SocketFactory
import javax.net.ssl.SSLSocketFactory

/**
 * Sockets for an RTSP control connection. Plain `rtsp://` servers speak TCP, so a TLS socket
 * would send them a handshake they never answer; only `rtsps://` gets TLS, and skips the
 * certificate check only when the playlist allows it.
 */
internal fun rtspSocketFactory(url: String, allowInsecureTls: Boolean): SocketFactory = when {
    !url.trimStart().startsWith("rtsps://", ignoreCase = true) -> SocketFactory.getDefault()
    allowInsecureTls -> SSLs.TLSTrustAll.socketFactory
    else -> SSLSocketFactory.getDefault()
}
