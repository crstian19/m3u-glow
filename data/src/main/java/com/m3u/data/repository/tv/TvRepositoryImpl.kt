package com.m3u.data.repository.tv

import android.content.Context
import android.content.res.Configuration
import android.net.nsd.NsdServiceInfo
import android.provider.Settings
import com.m3u.core.foundation.architecture.Publisher
import com.m3u.data.BuildConfig
import com.m3u.data.api.TvApiDelegate
import com.m3u.data.tv.Utils
import com.m3u.data.tv.http.HttpServer
import com.m3u.data.tv.http.PairingAuthority
import com.m3u.data.tv.model.TvInfo
import com.m3u.data.tv.nsd.NsdDeviceManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration

class TvRepositoryImpl @Inject constructor(
    private val nsdDeviceManager: NsdDeviceManager,
    private val httpServer: HttpServer,
    private val tvApi: TvApiDelegate,
    private val publisher: Publisher,
    private val pairingAuthority: PairingAuthority,
    @param:ApplicationContext private val context: Context
) : TvRepository() {
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isTelevision: Boolean
        get() {
            val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
            return mode == Configuration.UI_MODE_TYPE_TELEVISION || publisher.isTelevisionApp
        }

    private val broadcastRegistered = MutableStateFlow(false)

    // The pin is only shown on the TV screen; it is never part of the mDNS broadcast.
    override val broadcastCodeOnTv: StateFlow<Int?> = combine(
        broadcastRegistered,
        pairingAuthority.pin,
    ) { registered, pin -> if (registered) pin else null }
        .stateIn(coroutineScope, SharingStarted.Eagerly, null)

    private val _connected = MutableStateFlow<TvInfo?>(null)
    override val connected: StateFlow<TvInfo?> = _connected.asStateFlow()

    private var broadcastOnTvJob: Job? = null
    private var connectToTvJob: Job? = null
    private val timber = Timber.tag("TvRepository")

    init {
        if (isTelevision) broadcastOnTv()
    }

    override fun broadcastOnTv() {
        closeBroadcastOnTv()
        broadcastOnTvJob = coroutineScope.launch {
            val serverPort = debugServerPort() ?: Utils.findPort()
            timber.d("broadcastOnTv start, port=$serverPort")
            httpServer.start(serverPort)
            try {
                while (true) {
                    val host = Utils.getLocalHostAddress()
                    if (host == null) {
                        delay(HOST_RETRY_DELAY_MILLIS)
                        continue
                    }
                    timber.d("broadcast host=$host, port=$serverPort")
                    nsdDeviceManager
                        .broadcast(
                            port = serverPort,
                            metadata = mapOf(
                                NsdDeviceManager.META_DATA_PORT to serverPort,
                                NsdDeviceManager.META_DATA_HOST to host
                            )
                        )
                        .collect { registered ->
                            timber.d("broadcast registration changed: registered=${registered != null}")
                            broadcastRegistered.value = registered != null
                        }
                }
            } finally {
                broadcastRegistered.value = false
                httpServer.stop()
            }
        }
    }

    override fun closeBroadcastOnTv() {
        timber.d("closeBroadcastOnTv")
        broadcastRegistered.value = false
        broadcastOnTvJob?.cancel()
        broadcastOnTvJob = null
    }

    override fun connectToTv(
        broadcastCode: Int,
        timeout: Duration
    ): Flow<ConnectionToTvValue> = flow {
        timber.d("connectToTv start, timeout=$timeout")
        emit(ConnectionToTvValue.Searching)
        val paired = withTimeoutOrNull(timeout) {
            val direct = debugDirectEndpoint()
            if (direct != null) return@withTimeoutOrNull pair(direct, broadcastCode)
            timber.d("NSD search collecting")
            // The pin is not broadcast, so ask each TV found once; only the one showing it pairs.
            val tried = mutableSetOf<ConnectionToTvValue.Completed>()
            nsdDeviceManager
                .search()
                .mapNotNull { services ->
                    services
                        .mapNotNull { it.toEndpoint() }
                        .filter { tried.add(it) }
                        .firstNotNullOfOrNull { pair(it, broadcastCode) }
                }
                .firstOrNull()
        }
        if (paired == null) {
            timber.w("connectToTv timeout")
            emit(ConnectionToTvValue.Timeout)
            return@flow
        }
        val (completed, token) = paired

        timber.d("NSD matched TV: host=${completed.host}, port=${completed.port}")
        emit(ConnectionToTvValue.Connecting)
        connectToTvJob?.cancel()
        timber.d("prepare TvApi start")
        val info = tvApi.prepare(completed.host, completed.port, token).firstOrNull()
        if (info == null) {
            timber.w("prepare TvApi returned null")
            _connected.value = null
            emit(ConnectionToTvValue.Idle("TV did not respond."))
            return@flow
        }
        timber.d("prepare TvApi completed: $info")
        _connected.value = info
        emit(completed)
    }.flowOn(Dispatchers.IO)
        .catch { error ->
            timber.e(error, "connectToTv failed")
            _connected.value = null
            emit(ConnectionToTvValue.Idle(error.message))
        }

    override suspend fun disconnectToTv() {
        timber.d("disconnectToTv")
        connectToTvJob?.cancel()
        connectToTvJob = null
        _connected.value = null
        tvApi.close()
    }

    private suspend fun pair(
        endpoint: ConnectionToTvValue.Completed,
        broadcastCode: Int,
    ): Pair<ConnectionToTvValue.Completed, String>? {
        val token = runCatching { tvApi.pair(endpoint.host, endpoint.port, broadcastCode) }
            .onFailure { timber.w(it, "pairing failed, host=${endpoint.host}") }
            .getOrNull()
        return token?.let { endpoint to it }
    }

    private fun NsdServiceInfo.toEndpoint(): ConnectionToTvValue.Completed? {
        val port = getAttribute(NsdDeviceManager.META_DATA_PORT)?.toIntOrNull() ?: return null
        val host = getAttribute(NsdDeviceManager.META_DATA_HOST) ?: return null
        return ConnectionToTvValue.Completed(host, port)
    }

    private fun NsdServiceInfo.getAttribute(key: String): String? = attributes[key]?.decodeToString()

    private fun debugDirectEndpoint(): ConnectionToTvValue.Completed? {
        if (!BuildConfig.DEBUG) return null
        val host = debugSetting(DEBUG_TV_HOST)?.takeIf { it.isNotBlank() } ?: return null
        val port = debugSetting(DEBUG_TV_PORT)?.toIntOrNull() ?: return null
        timber.d("debug direct TV endpoint enabled: host=$host, port=$port")
        return ConnectionToTvValue.Completed(host, port)
    }

    private fun debugServerPort(): Int? {
        if (!BuildConfig.DEBUG) return null
        return debugSetting(DEBUG_SERVER_PORT)?.toIntOrNull()
            ?.also { timber.d("debug TV server port enabled: port=$it") }
    }

    private fun debugSetting(key: String): String? = Settings.Global.getString(context.contentResolver, key)

    private companion object {
        const val DEBUG_TV_HOST = "m3u_remote_control_tv_host"
        const val DEBUG_TV_PORT = "m3u_remote_control_tv_port"
        const val DEBUG_SERVER_PORT = "m3u_remote_control_server_port"
        const val HOST_RETRY_DELAY_MILLIS = 1_000L
    }
}
