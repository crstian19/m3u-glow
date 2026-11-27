package com.m3u.data.tv.http

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respondText
import io.ktor.server.routing.post
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TvServerModuleTest {
    private val authority = PairingAuthority(SecureRandom(), System::currentTimeMillis)

    private fun ApplicationTestBuilder.tvServer() {
        application {
            tvServerModule(authority) {
                post("/remotes/{direction}") { call.respondText("pressed") }
                webSocket("/say_hello") { outgoing.send(Frame.Text("hello")) }
            }
        }
    }

    private suspend fun HttpClient.pairWithScreenPin(): String {
        val response = post("$PAIR_PATH?$PAIR_PIN_PARAMETER=${authority.pin.value}")
        assertEquals(HttpStatusCode.OK, response.status)
        return Json.decodeFromString<PairRep>(response.bodyAsText()).token
    }

    @Test
    fun protectedRoutesRejectRequestsWithoutAToken() = testApplication {
        tvServer()
        assertEquals(HttpStatusCode.Unauthorized, client.post("/remotes/1").status)
    }

    @Test
    fun protectedRoutesRejectAnUnknownToken() = testApplication {
        tvServer()
        val response = client.post("/remotes/1") { bearerAuth("forged") }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun pairingWithTheScreenPinUnlocksProtectedRoutes() = testApplication {
        tvServer()
        val token = client.pairWithScreenPin()
        val response = client.post("/remotes/1") { bearerAuth(token) }
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("pressed", response.bodyAsText())
    }

    @Test
    fun pairingWithAWrongPinIsForbidden() = testApplication {
        tvServer()
        val wrong = if (authority.pin.value == 123_456) 654_321 else 123_456
        assertEquals(HttpStatusCode.Forbidden, client.post("$PAIR_PATH?$PAIR_PIN_PARAMETER=$wrong").status)
        assertEquals(HttpStatusCode.Forbidden, client.post(PAIR_PATH).status)
    }

    @Test
    fun webSocketNeedsAToken() = testApplication {
        tvServer()
        val ws = createClient { install(WebSockets) }
        assertFailsWith<Exception> {
            ws.webSocket("/say_hello") { incoming.receive() }
        }
        val token = client.pairWithScreenPin()
        ws.webSocket("/say_hello", request = { bearerAuth(token) }) {
            assertEquals("hello", (incoming.receive() as Frame.Text).readText())
        }
    }

    @Test
    fun browsersGetNoCorsPermission() = testApplication {
        tvServer()
        val response = client.post("$PAIR_PATH?$PAIR_PIN_PARAMETER=1") {
            header(HttpHeaders.Origin, "https://evil.example")
        }
        assertNull(response.headers[HttpHeaders.AccessControlAllowOrigin])
    }
}
