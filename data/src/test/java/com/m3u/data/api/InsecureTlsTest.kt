package com.m3u.data.api

import com.m3u.data.database.model.DataSource
import com.m3u.data.database.model.Playlist
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InsecureTlsTest {
    private val server = MockWebServer()

    @BeforeTest
    fun setUp() {
        // A self-signed certificate, like the ones many IPTV providers use.
        val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(certificate)
            .build()
        server.useHttps(serverCertificates.sslSocketFactory())
        server.start()
    }

    @AfterTest
    fun tearDown() = server.close()

    private fun client(vararg playlists: Playlist): OkHttpClient = ApiModule.provideOkhttpClient(
        insecureTlsHosts = InsecureTlsHosts { playlists.toList() },
        insecureClient = ApiModule.provideInsecureOkhttpClient(),
    )

    private fun OkHttpClient.fetch(): Int {
        server.enqueue(MockResponse.Builder().body("#EXTM3U").build())
        val request = Request.Builder().url(server.url("/playlist.m3u")).build()
        return newCall(request).execute().use { it.code }
    }

    private fun playlist(url: String, allowInsecureTls: Boolean) = Playlist(
        title = "Provider",
        url = url,
        source = DataSource.M3U,
        allowInsecureTls = allowInsecureTls,
    )

    @Test
    fun invalidCertificatesAreRejectedByDefault() {
        // The catching interceptor turns the handshake failure into a 999 response.
        assertEquals(999, client().fetch())
    }

    @Test
    fun aPlaylistWithoutTheSwitchDoesNotRelaxItsHost() {
        val url = server.url("/playlist.m3u").toString()
        assertEquals(999, client(playlist(url, allowInsecureTls = false)).fetch())
    }

    @Test
    fun aPlaylistWithTheSwitchRelaxesOnlyItsHost() {
        val url = server.url("/playlist.m3u").toString()
        assertEquals(200, client(playlist(url, allowInsecureTls = true)).fetch())
        val other = playlist("https://other.example/list.m3u", allowInsecureTls = true)
        assertEquals(999, client(other).fetch())
    }

    @Test
    fun insecureHostsComeFromPlaylistAndEpgUrls() {
        val hosts = insecureTlsHosts(
            listOf(
                playlist("https://Provider.Example:8443/get.php?u=a", allowInsecureTls = true)
                    .copy(epgUrls = listOf("https://epg.example/guide.xml", "not a url")),
                playlist("https://secure.example/list.m3u", allowInsecureTls = false),
                playlist("file:///sdcard/list.m3u", allowInsecureTls = true),
            )
        )
        assertEquals(setOf("provider.example", "epg.example"), hosts)
    }
}
