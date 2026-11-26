package com.m3u.data.api

import com.m3u.data.Certs
import com.m3u.data.SSLs
import com.m3u.data.database.dao.PlaylistDao
import com.m3u.data.database.model.Playlist
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hosts whose TLS certificates are not checked. A host is here only while a playlist that
 * points at it has "allow invalid certificates" switched on; every other host is verified.
 */
@Singleton
class InsecureTlsHosts internal constructor(
    private val load: suspend () -> List<Playlist>,
) {
    @Inject
    constructor(playlistDao: PlaylistDao) : this(playlistDao::getAll) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playlistDao.observeAll().collect { hosts = insecureTlsHosts(it) }
        }
    }

    @Volatile
    private var hosts: Set<String>? = null

    fun allows(host: String): Boolean {
        val current = hosts ?: runBlocking { insecureTlsHosts(load()) }.also { hosts = it }
        return host.lowercase() in current
    }
}

/** The hosts of every playlist that opted out of certificate checks. */
internal fun insecureTlsHosts(playlists: List<Playlist>): Set<String> = playlists
    .asSequence()
    .filter { it.allowInsecureTls }
    .flatMap { sequenceOf(it.url) + it.epgUrls.asSequence() }
    .mapNotNull { it.toHttpUrlOrNull()?.host?.lowercase() }
    .toSet()

/** Sends requests for [InsecureTlsHosts] through [insecureClient]; everything else is verified. */
internal class InsecureTlsRouting(
    private val hosts: InsecureTlsHosts,
    private val insecureClient: OkHttpClient,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.isHttps && hosts.allows(request.url.host)) {
            return insecureClient.newCall(request).execute()
        }
        return chain.proceed(request)
    }
}

/** Copy of this builder that accepts any certificate and hostname. Only for opted-in playlists. */
internal fun OkHttpClient.Builder.trustAllCertificates(): OkHttpClient.Builder = this
    .sslSocketFactory(SSLs.TLSTrustAll.socketFactory, Certs.TrustAll)
    .hostnameVerifier { _, _ -> true }
