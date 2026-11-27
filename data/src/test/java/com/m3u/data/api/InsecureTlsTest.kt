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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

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

    private fun client(vararg playlists: Playlist): OkHttpClient =
        client(InsecureTlsHosts { playlists.toList() })

    private fun client(hosts: InsecureTlsHosts): OkHttpClient = ApiModule.provideOkhttpClient(
        insecureTlsHosts = hosts,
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
    fun insecureHostsAreTheOptedInPlaylistAddresses() {
        val hosts = insecureTlsHosts(
            listOf(
                playlist("https://Provider.Example:8443/get.php?u=a", allowInsecureTls = true),
                playlist("https://Provider.Example:8443/xmltv.php?u=a", allowInsecureTls = true)
                    .copy(source = DataSource.EPG),
                playlist("https://secure.example/list.m3u", allowInsecureTls = false),
                playlist("file:///sdcard/list.m3u", allowInsecureTls = true),
                playlist("not a url", allowInsecureTls = true),
            )
        )
        assertEquals(setOf("provider.example"), hosts)
    }

    /**
     * An opted-in playlist is downloaded without checks, so its `url-tvg` header can be forged.
     * Before this, that header put any host, such as a bank or the real provider, on the list.
     */
    @Test
    fun epgLinksFromThePlaylistHeaderDoNotSwitchOffChecksForOtherHosts() {
        val hosts = insecureTlsHosts(
            listOf(
                playlist("https://self-signed.example/list.m3u", allowInsecureTls = true)
                    .copy(epgUrls = listOf("https://victim.example/guide.xml")),
            )
        )
        assertEquals(setOf("self-signed.example"), hosts)
    }

    /**
     * A new playlist is downloaded before it is saved, so its switch is not in the database
     * yet. Before this, a playlist on a self-signed server could not be added at all.
     */
    @Test
    fun aNewPlaylistIsDownloadedWithTheSwitchBeforeItIsSaved() = runBlocking {
        val hosts = InsecureTlsHosts { emptyList() }
        val client = client(hosts)
        val url = server.url("/playlist.m3u").toString()

        assertEquals(999, client.fetch())
        val inside = hosts.allowingWhile(listOf(url)) { client.fetch() }
        assertEquals(200, inside)
        assertEquals(999, client.fetch(), "the exception ends with the download")
    }

    /**
     * The import saves the switch inside the window, but the database observer applies it a
     * moment later. Before this, a guide download on the same server that started in between
     * failed the check.
     */
    @Test
    fun theSavedSwitchCoversTheHostAsSoonAsTheWindowEnds() = runBlocking {
        val saved = mutableListOf<Playlist>()
        val hosts = InsecureTlsHosts { saved.toList() }
        assertFalse(hosts.allows("provider.example"), "nothing saved yet")

        hosts.allowingWhile(listOf("https://provider.example/list.m3u")) {
            saved += playlist("https://provider.example/list.m3u", allowInsecureTls = true)
        }

        assertTrue(hosts.allows("provider.example"))
    }

    @Test
    fun theExceptionEndsEvenWhenTheDownloadFails() = runBlocking {
        val hosts = InsecureTlsHosts { emptyList() }
        runCatching {
            hosts.allowingWhile(listOf("https://provider.example/list.m3u")) {
                assertTrue(hosts.allows("provider.example"))
                error("download failed")
            }
        }
        assertFalse(hosts.allows("provider.example"))
    }

    @Test
    fun overlappingDownloadsOfTheSameHostKeepTheExceptionUntilTheLastEnds() = runBlocking {
        val hosts = InsecureTlsHosts { emptyList() }
        val url = "https://provider.example/live"
        hosts.allowingWhile(listOf(url)) {
            hosts.allowingWhile(listOf("$url/vod")) {}
            assertTrue(hosts.allows("PROVIDER.example"))
        }
        assertFalse(hosts.allows("provider.example"))
    }
}
