package com.m3u.data.tv.http

import androidx.annotation.Keep
import com.m3u.data.tv.http.endpoint.Playlists
import com.m3u.data.tv.http.endpoint.Remotes
import com.m3u.data.tv.http.endpoint.SayHellos
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.KotlinxWebsocketSerializationConverter
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

internal class HttpServerImpl @Inject constructor(
    private val sayHellos: SayHellos,
    private val playlists: Playlists,
    private val remotes: Remotes,
    private val pairingAuthority: PairingAuthority,
) : HttpServer {
    private var server: EmbeddedServer<*, *>? = null

    override fun start(port: Int) {
        if (server != null) return
        server = embeddedServer(Netty, port = port) {
            tvServerModule(pairingAuthority) {
                sayHellos.apply(this)
                playlists.apply(this)
                remotes.apply(this)
            }
        }.apply { start(wait = false) }
    }

    override fun stop() {
        server?.stop()
        server = null
    }
}

@Keep
@Serializable
data class PairRep(val token: String)

internal const val PAIR_PATH = "/pair"
internal const val PAIR_PIN_PARAMETER = "pin"
private const val AUTH_PROVIDER = "paired-phone"

/**
 * The TV's LAN server. Only [PAIR_PATH] is open; it trades the pin shown on screen for a token.
 * Every route added by [protectedRoutes] needs `Authorization: Bearer <token>`.
 *
 * There is no CORS: the only client is the phone app, and without CORS a web page cannot read
 * responses or send the custom Authorization header, so it cannot drive the TV.
 */
internal fun Application.tvServerModule(
    pairingAuthority: PairingAuthority,
    protectedRoutes: Route.() -> Unit,
) {
    val json = Json { ignoreUnknownKeys = true }
    install(ContentNegotiation) { json(json) }
    install(WebSockets) {
        contentConverter = KotlinxWebsocketSerializationConverter(json)
        pingPeriod = 15.seconds
        timeout = 15.seconds
    }
    install(Authentication) {
        bearer(AUTH_PROVIDER) {
            authenticate { credential ->
                if (pairingAuthority.isAuthorized(credential.token)) UserIdPrincipal("phone") else null
            }
        }
    }
    routing {
        post(PAIR_PATH) {
            val token = pairingAuthority.pair(call.request.queryParameters[PAIR_PIN_PARAMETER])
            if (token == null) {
                call.respond(HttpStatusCode.Forbidden)
            } else {
                call.respond(PairRep(token))
            }
        }
        authenticate(AUTH_PROVIDER) {
            protectedRoutes()
        }
    }
}
