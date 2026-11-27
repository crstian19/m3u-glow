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
import java.util.concurrent.ConcurrentHashMap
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

    /** Hosts of playlists being added with the switch on; they are not in the database yet. */
    private val pending = ConcurrentHashMap<String, Int>()

    fun allows(host: String): Boolean {
        val lowercase = host.lowercase()
        if (pending.containsKey(lowercase)) return true
        val current = hosts ?: runBlocking { insecureTlsHosts(load()) }.also { hosts = it }
        return lowercase in current
    }

    /**
     * Skips certificate checks for the hosts of [urls] while [block] runs. A new playlist is
     * downloaded before it is saved, so its own switch cannot cover that first download;
     * [block] must save the switch on the playlist before it returns.
     *
     * The saved switch is read back before the exception ends: the database observer catches
     * up a moment later, and work started by the import (a guide on the same server) could
     * otherwise hit the host in between and fail the check.
     */
    suspend fun <T> allowingWhile(urls: List<String>, block: suspend () -> T): T {
        val added = urls.mapNotNull { it.toHttpUrlOrNull()?.host?.lowercase() }.distinct()
        added.forEach { host -> pending.merge(host, 1, Int::plus) }
        try {
            return block().also { hosts = insecureTlsHosts(load()) }
        } finally {
            added.forEach { host ->
                pending.computeIfPresent(host) { _, count -> (count - 1).takeIf { it > 0 } }
            }
        }
    }
}

/**
 * The hosts of every playlist that opted out of certificate checks. Only the playlist's own
 * address counts: its EPG links can come from the `url-tvg` header of a file that was itself
 * downloaded without checks, so whoever tampered with that download could otherwise switch
 * off the checks for any host. EPG sources the app saved with the switch on count as playlists.
 */
internal fun insecureTlsHosts(playlists: List<Playlist>): Set<String> = playlists
    .asSequence()
    .filter { it.allowInsecureTls }
    .map { it.url }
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
