package com.m3u.data.worker

import com.m3u.data.api.InsecureTlsHosts
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.SystemClock
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.m3u.data.R
import com.m3u.data.database.model.DataSource
import com.m3u.data.importing.AndroidImportProgressTextResources
import com.m3u.data.importing.ImportFailure
import com.m3u.data.importing.ImportProgress
import com.m3u.data.importing.ImportProgressTextFormatter
import com.m3u.data.importing.ImportStep
import com.m3u.data.importing.importFailureOf
import com.m3u.data.importing.toWorkData
import com.m3u.data.parser.xtream.XtreamInput
import com.m3u.data.repository.playlist.PlaylistDataMaintenanceCoordinator
import com.m3u.data.repository.playlist.PlaylistRepository
import com.m3u.data.repository.programme.ProgrammeRepository
import com.m3u.i18n.R.string
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import java.util.UUID

private const val PROGRESS_NOTIFICATION_INTERVAL_MILLIS = 1_000L
private const val PROGRESS_WORK_INTERVAL_MILLIS = 250L

@HiltWorker
class SubscriptionWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val playlistRepository: PlaylistRepository,
    private val programmeRepository: ProgrammeRepository,
    private val notificationManager: NotificationManager,
    private val workManager: WorkManager,
    private val insecureTlsHosts: InsecureTlsHosts,
) : CoroutineWorker(context, params) {
    private val dataSource = inputData
        .getString(INPUT_STRING_DATA_SOURCE_VALUE)
        ?.let { DataSource.ofOrNull(it) }

    private val title = inputData.getString(INPUT_STRING_TITLE)
    private val basicUrl = inputData.getString(INPUT_STRING_BASIC_URL)
    private val username = inputData.getString(INPUT_STRING_USERNAME)
    private val password = inputData.getString(INPUT_STRING_PASSWORD)
    private val url = inputData.getString(INPUT_STRING_URL)
    private val epgPlaylistUrl = inputData.getString(INPUT_STRING_EPG_PLAYLIST_URL)
    private val epgIgnoreCache = inputData.getBoolean(INPUT_BOOLEAN_EPG_IGNORE_CACHE, false)
    private val requireExistingPlaylist =
        inputData.getBoolean(INPUT_BOOLEAN_REQUIRE_EXISTING_PLAYLIST, false)
    private val allowInsecureTls = inputData.getBoolean(INPUT_BOOLEAN_ALLOW_INSECURE_TLS, false)
    private val notificationSeed: String by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val source = when (dataSource) {
            DataSource.EPG -> epgPlaylistUrl
            DataSource.Xtream -> basicUrl?.let { "$it\u0000${username.orEmpty()}" }
            else -> url
        }
        source?.takeIf(String::isNotBlank) ?: id.toString()
    }
    private val progressNotificationId: Int by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        subscriptionProgressNotificationId(notificationSeed)
    }
    private val terminalNotificationId: Int by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        subscriptionTerminalNotificationId(notificationSeed)
    }
    private val progressNotificationThrottle = ProgressNotificationThrottle(
        minimumIntervalMillis = PROGRESS_NOTIFICATION_INTERVAL_MILLIS,
        nowMillis = SystemClock::elapsedRealtime,
    )
    private val progressWorkThrottle = ProgressNotificationThrottle(
        minimumIntervalMillis = PROGRESS_WORK_INTERVAL_MILLIS,
        nowMillis = SystemClock::elapsedRealtime,
    )
    private val progressTextFormatter = ImportProgressTextFormatter(
        locale = context.resources.configuration.locales[0],
        resources = AndroidImportProgressTextResources(context.resources),
    )
    private val importProgressPublisher = ImportProgressPublisher(
        notificationThrottle = ThrottledImportProgress(progressNotificationThrottle),
        workThrottle = ThrottledImportProgress(progressWorkThrottle),
        publishNotification = ::notifyProgress,
        publishWork = { progress ->
            runCatching { setProgressAsync(progress.toWorkData()) }
        },
    )

    override suspend fun doWork(): Result = coroutineScope {
        dataSource ?: return@coroutineScope Result.failure()
        PlaylistWorkNotification.ensureChannel(context, notificationManager)
        // Imports of large playlists take longer than a background job may run, and the system
        // would stop and restart them. Run as a dataSync foreground service instead.
        if (dataSource.runsLongImport()) {
            foregroundPromotion.promote()
        }
        coroutineContext[Job]?.invokeOnCompletion { cause ->
            when (cause) {
                null -> {}
                is CancellationException -> importProgressPublisher.publishFinal(
                    ImportProgress(
                        step = ImportStep.FAILED,
                        failure = ImportFailure.Cancelled,
                    )
                )

                else -> importProgressPublisher.publishFinal(
                    ImportProgress(
                        step = ImportStep.FAILED,
                        failure = importFailureOf(cause),
                    )
                )
            }
        }
        when (dataSource) {
            DataSource.M3U -> {
                val url = url ?: return@coroutineScope Result.failure()
                PlaylistDataMaintenanceCoordinator.withExclusive {
                    val existing = if (requireExistingPlaylist) {
                        playlistRepository.get(url)
                    } else {
                        null
                    }
                    if (requireExistingPlaylist && existing == null) {
                        return@withExclusive Result.success()
                    }
                    try {
                        val title = existing?.title ?: title
                        val result = if (title == null) {
                            Result.failure()
                        } else if (title.isBlank()) {
                            val message = context.getString(string.data_error_empty_title)
                            createN10nBuilder()
                                .setContentText(message)
                                .buildThenNotify()
                            Result.failure()
                        } else {
                            withInsecureTlsIfAllowed(hostUrls = listOf(url)) {
                                playlistRepository.m3uOrThrow(title, url) { progress ->
                                    importProgressPublisher.onProgress(progress)
                                }
                                listOf(url)
                            }

                            importProgressPublisher.finish()
                            Result.success()
                        }
                        result
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        importProgressPublisher.publishFinal(
                            ImportProgress(
                                step = ImportStep.FAILED,
                                failure = importFailureOf(error),
                            )
                        )
                        Result.failure()
                    }
                }
            }

            DataSource.EPG -> {
                val playlistUrl = epgPlaylistUrl ?: return@coroutineScope Result.failure()
                val ignoreCache = epgIgnoreCache
                try {
                    programmeRepository.checkOrRefreshProgrammesOrThrow(
                        playlistUrl,
                        ignoreCache = ignoreCache
                    )
                        .onEach { count ->
                            importProgressPublisher.onProgress(
                                ImportProgress(
                                    step = ImportStep.PROGRAMME_GUIDE,
                                    current = count.toLong(),
                                    total = null,
                                )
                            )
                        }
                        .collect()
                    // The throttle may have dropped the last emission; post it as the final
                    // state so the progress the user sees matches what was imported.
                    importProgressPublisher.finish()
                    Result.success()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    importProgressPublisher.publishFinal(
                        ImportProgress(
                            step = ImportStep.FAILED,
                            failure = importFailureOf(e),
                        )
                    )
                    Result.failure()
                }
            }

            DataSource.Xtream -> {
                title ?: return@coroutineScope Result.failure()
                basicUrl ?: return@coroutineScope Result.failure()
                username ?: return@coroutineScope Result.failure()
                password ?: return@coroutineScope Result.failure()
                PlaylistDataMaintenanceCoordinator.withExclusive {
                    val existing = if (requireExistingPlaylist && url != null) {
                        playlistRepository.get(url)
                    } else {
                        null
                    }
                    if (requireExistingPlaylist && existing == null) {
                        return@withExclusive Result.success()
                    }
                    val effectiveTitle = existing?.title ?: title
                    if (
                        effectiveTitle.isBlank() ||
                        basicUrl.isBlank() ||
                        username.isBlank() ||
                        password.isBlank()
                    ) {
                        url ?: return@withExclusive Result.failure()
                        val message = context.getString(string.data_error_empty_title)
                        createN10nBuilder()
                            .setContentText(message)
                            .buildThenNotify()
                        Result.failure()
                    } else {
                        try {
                        val type = url?.let { XtreamInput.decodeFromPlaylistUrlOrNull(it)?.type }
                        withInsecureTlsIfAllowed(hostUrls = listOf(basicUrl)) {
                            playlistRepository.xtreamOrThrow(
                                effectiveTitle, basicUrl, username, password, type
                            ) { progress ->
                                importProgressPublisher.onProgress(progress)
                            }
                        }
                        importProgressPublisher.finish()
                        Result.success()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (e: Exception) {
                            importProgressPublisher.publishFinal(
                                ImportProgress(
                                    step = ImportStep.FAILED,
                                    failure = importFailureOf(e),
                                )
                            )
                            Result.failure()
                        }
                    }
                }
            }

            else -> {
                // do nothing
                Result.failure()
            }
        }
    }

    /**
     * With "allow invalid certificates" on, the first download of a new playlist skips the
     * certificate check for its host, and the playlists it creates keep the switch on.
     */
    private suspend fun withInsecureTlsIfAllowed(
        hostUrls: List<String>,
        importPlaylists: suspend () -> List<String>,
    ) {
        if (!allowInsecureTls) {
            importPlaylists()
            return
        }
        insecureTlsHosts.allowingWhile(hostUrls) {
            importPlaylists().forEach { playlistRepository.onUpdatePlaylistAllowInsecureTls(it, true) }
        }
    }

    private fun Notification.Builder.buildThenNotify() {
        if (isStopped) return
        notificationManager.cancel(progressNotificationId)
        notificationManager.notify(terminalNotificationId, build())
    }

    /**
     * Renders one import state into the same ongoing notification #13 uses. Determinate when
     * the step knows its total, indeterminate otherwise. The final state always posts.
     */
    private fun notifyProgress(progress: ImportProgress) {
        if (isStopped && !progress.isFinal) return
        val text = progressTextFormatter.text(progress)
        val builder = createN10nBuilder()
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
        when (progress.step) {
            ImportStep.DOWNLOADING -> builder.setProgressOrIndeterminate(
                current = progress.bytesRead,
                total = progress.bytesTotal,
            )

            ImportStep.SAVING -> builder.setProgressOrIndeterminate(
                current = progress.current,
                total = progress.total,
            )

            ImportStep.READING,
            ImportStep.PROGRAMME_GUIDE -> builder.setProgress(0, 0, true)

            ImportStep.DONE -> Unit
            ImportStep.FAILED -> {
                builder.setColor(Color.RED)
                val failure = progress.failure ?: ImportFailure.Unknown
                if (failure.isRetryable) builder.setActions(retryAction)
            }
        }
        if (!progress.isFinal) {
            builder.setOngoing(true)
            if (progress.step != ImportStep.FAILED) builder.setActions(cancelAction)
        }
        val id = if (progress.isFinal) terminalNotificationId else progressNotificationId
        if (progress.isFinal) notificationManager.cancel(progressNotificationId)
        notificationManager.notify(id, builder.build())
    }

    private fun Notification.Builder.setProgressOrIndeterminate(
        current: Long,
        total: Long?,
    ): Notification.Builder {
        if (total == null || total <= 0L) return setProgress(0, 0, true)
        val max = total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt().coerceAtLeast(1)
        val value = (current.coerceAtLeast(0L).toDouble() / total.toDouble() * max)
            .toInt()
            .coerceIn(0, max)
        return setProgress(max, value, false)
    }

    private val foregroundPromotion = ForegroundPromotion {
        setForeground(getForegroundInfo())
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        PlaylistWorkNotification.ensureChannel(context, notificationManager)
        return dataSyncForegroundInfo(progressNotificationId, createN10nBuilder().build())
    }

    private fun createN10nBuilder(): Notification.Builder =
        PlaylistWorkNotification.builder(context)
            .setContentTitle(
                when (dataSource) {
                    DataSource.EPG ->
                        context.getString(string.data_worker_subscription_notification_channel_name)
                    else -> title
                }
            )

    private fun findCancelActionTitle() =
        context.getString(string.data_worker_subscription_action_cancel)

    private fun findRetryActionTitle() =
        context.getString(string.data_worker_subscription_action_retry)

    private val cancelAction: Notification.Action by lazy {
        Notification.Action.Builder(
            Icon.createWithResource(
                context,
                R.drawable.round_cancel_24
            ),
            findCancelActionTitle(),
            workManager.createCancelPendingIntent(id)
        )
            .build()
    }
    /** Runs this subscription again with the same input (see [SubscriptionRetryReceiver]). */
    private val retryAction: Notification.Action by lazy {
        val intent = Intent(context, SubscriptionRetryReceiver::class.java)
            .putExtras(retryExtras(inputData.keyValueMap))
            .putExtra(SubscriptionRetryReceiver.EXTRA_NOTIFICATION_ID, terminalNotificationId)
        Notification.Action.Builder(
            Icon.createWithResource(
                context,
                R.drawable.round_refresh_24
            ),
            findRetryActionTitle(),
            PendingIntent.getBroadcast(
                context,
                terminalNotificationId,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
            .build()
    }

    companion object {
        /** Enqueues [request] again through the same builder, so it keeps its unique work name. */
        internal fun retry(workManager: WorkManager, request: RetryRequest): UUID? =
            when (request.source) {
                DataSource.M3U -> m3u(
                    workManager = workManager,
                    title = request.title ?: return null,
                    url = request.url ?: return null,
                    requireExistingPlaylist = request.requireExistingPlaylist,
                    allowInsecureTls = request.allowInsecureTls,
                )
                DataSource.Xtream -> xtream(
                    workManager = workManager,
                    title = request.title ?: return null,
                    url = request.url.orEmpty(),
                    basicUrl = request.basicUrl ?: return null,
                    username = request.username ?: return null,
                    password = request.password ?: return null,
                    requireExistingPlaylist = request.requireExistingPlaylist,
                    allowInsecureTls = request.allowInsecureTls,
                )
                DataSource.EPG -> epg(
                    workManager = workManager,
                    playlistUrl = request.epgPlaylistUrl ?: return null,
                    ignoreCache = request.epgIgnoreCache,
                )
                else -> null
            }

        /** Reads a request back from the extras of the retry intent; null if it is not one. */
        internal fun retryRequestOf(values: Map<String, Any?>): RetryRequest? {
            val source = (values[INPUT_STRING_DATA_SOURCE_VALUE] as? String)
                ?.let { DataSource.ofOrNull(it) } ?: return null
            return RetryRequest(
                source = source,
                title = values[INPUT_STRING_TITLE] as? String,
                url = values[INPUT_STRING_URL] as? String,
                basicUrl = values[INPUT_STRING_BASIC_URL] as? String,
                username = values[INPUT_STRING_USERNAME] as? String,
                password = values[INPUT_STRING_PASSWORD] as? String,
                epgPlaylistUrl = values[INPUT_STRING_EPG_PLAYLIST_URL] as? String,
                epgIgnoreCache = values[INPUT_BOOLEAN_EPG_IGNORE_CACHE] as? Boolean ?: false,
                requireExistingPlaylist =
                    values[INPUT_BOOLEAN_REQUIRE_EXISTING_PLAYLIST] as? Boolean ?: false,
                allowInsecureTls = values[INPUT_BOOLEAN_ALLOW_INSECURE_TLS] as? Boolean ?: false,
            )
        }

        private const val INPUT_STRING_TITLE = "title"
        private const val INPUT_STRING_URL = "url"
        private const val INPUT_STRING_EPG_PLAYLIST_URL = "epg"
        private const val INPUT_BOOLEAN_EPG_IGNORE_CACHE = "ignore_cache"
        private const val INPUT_BOOLEAN_ALLOW_INSECURE_TLS = "allow-insecure-tls"
        private const val INPUT_BOOLEAN_REQUIRE_EXISTING_PLAYLIST =
            "require-existing-playlist"
        private const val INPUT_STRING_BASIC_URL = "basic_url"
        private const val INPUT_STRING_USERNAME = "username"
        private const val INPUT_STRING_PASSWORD = "password"
        private const val INPUT_STRING_DATA_SOURCE_VALUE = "data-source"
        const val TAG = "subscription"
        fun m3u(
            workManager: WorkManager,
            title: String,
            url: String,
            requireExistingPlaylist: Boolean = false,
            policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
            allowInsecureTls: Boolean = false,
        ): UUID {
            val uri = Uri.parse(url)
            val localSource = url.isLocalM3uSource()
            val workTag = playlistRefreshWorkTag(DataSource.M3U, url)
            val permissionTag = persistedUriPermissionTag(uri)
            val request = OneTimeWorkRequestBuilder<SubscriptionWorker>()
                .setInputData(
                    workDataOf(
                        INPUT_STRING_TITLE to title,
                        INPUT_STRING_URL to url,
                        INPUT_BOOLEAN_REQUIRE_EXISTING_PLAYLIST to requireExistingPlaylist,
                        INPUT_BOOLEAN_ALLOW_INSECURE_TLS to allowInsecureTls,
                        INPUT_STRING_DATA_SOURCE_VALUE to DataSource.M3U.value
                    )
                )
                .addTag(workTag)
                .addTag(playlistWorkTag(url))
                .addTag(TAG)
                .addTag(DataSource.M3U.value)
                .apply {
                    if (localSource) {
                        addTag(permissionTag)
                    }
                }
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .apply {
                    if (!localSource) {
                        setConstraints(
                            Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build()
                        )
                    }
                }
                .build()
            if (localSource) {
                enqueuePersistedUriWork(
                    workManager = workManager,
                    permissionTag = permissionTag,
                ) {
                    workManager.enqueueUniqueWork(
                        workTag,
                        policy,
                        request,
                    )
                }
            } else {
                workManager.enqueueUniqueWork(
                    workTag,
                    policy,
                    request,
                )
            }
            return request.id
        }

        fun epg(
            workManager: WorkManager,
            playlistUrl: String,
            ignoreCache: Boolean,
            policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
        ): UUID {
            val workTag = playlistRefreshWorkTag(DataSource.EPG, playlistUrl)
            val request = OneTimeWorkRequestBuilder<SubscriptionWorker>()
                .setInputData(
                    workDataOf(
                        INPUT_STRING_EPG_PLAYLIST_URL to playlistUrl,
                        INPUT_BOOLEAN_EPG_IGNORE_CACHE to ignoreCache,
                        INPUT_STRING_DATA_SOURCE_VALUE to DataSource.EPG.value,
                    )
                )
                .addTag(workTag)
                .addTag(playlistWorkTag(playlistUrl))
                .addTag(TAG)
                .addTag(DataSource.EPG.value)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            workManager.enqueueUniqueWork(
                workTag,
                policy,
                request,
            )
            return request.id
        }

        fun xtream(
            workManager: WorkManager,
            title: String,
            url: String,
            basicUrl: String,
            username: String,
            password: String,
            requireExistingPlaylist: Boolean = false,
            policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
            allowInsecureTls: Boolean = false,
        ): UUID {
            val workTag = hashedWorkTag(
                namespace = "subscription-xtream",
                value = "$basicUrl\u0000$username",
            )
            val request = OneTimeWorkRequestBuilder<SubscriptionWorker>()
                .setInputData(
                    workDataOf(
                        INPUT_STRING_TITLE to title,
                        INPUT_STRING_URL to url,
                        INPUT_STRING_BASIC_URL to basicUrl,
                        INPUT_STRING_USERNAME to username,
                        INPUT_STRING_PASSWORD to password,
                        INPUT_BOOLEAN_REQUIRE_EXISTING_PLAYLIST to requireExistingPlaylist,
                        INPUT_BOOLEAN_ALLOW_INSECURE_TLS to allowInsecureTls,
                        INPUT_STRING_DATA_SOURCE_VALUE to DataSource.Xtream.value
                    )
                )
                .addTag(workTag)
                .addTag(DataSource.Xtream.value)
                .apply {
                    if (url.isNotBlank()) {
                        addTag(xtreamPlaylistWorkTag(url))
                        addTag(playlistWorkTag(url))
                    }
                    val playlistUrls = xtreamPlaylistUrls(url, basicUrl, username, password)
                    playlistUrls.forEach { playlistUrl ->
                        addTag(xtreamPlaylistWorkTag(playlistUrl))
                        addTag(playlistWorkTag(playlistUrl))
                    }
                }
                .addTag(TAG)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            workManager.enqueueUniqueWork(
                workTag,
                policy,
                request,
            )
            return request.id
        }
    }
}

internal fun String.isLocalM3uSource(): Boolean =
    startsWith("content:", ignoreCase = true) ||
        startsWith("file:", ignoreCase = true)

internal fun m3uSubscriptionWorkName(url: String): String =
    playlistRefreshWorkTag(DataSource.M3U, url)

internal fun epgSubscriptionWorkName(url: String): String =
    playlistRefreshWorkTag(DataSource.EPG, url)

internal fun xtreamPlaylistWorkTag(url: String): String =
    playlistRefreshWorkTag(DataSource.Xtream, url)

fun playlistRefreshWorkTag(
    source: DataSource,
    url: String,
): String = when (source) {
    DataSource.M3U -> hashedWorkTag(namespace = "subscription-m3u", value = url)
    DataSource.EPG -> hashedWorkTag(namespace = "subscription-epg", value = url)
    DataSource.Xtream ->
        hashedWorkTag(namespace = "subscription-xtream-playlist", value = url)
    DataSource.Emby,
    DataSource.Jellyfin,
    DataSource.Provider ->
        hashedWorkTag(namespace = "provider-refresh", value = url)
    else -> hashedWorkTag(
        namespace = "subscription-${source.value}",
        value = url,
    )
}

fun playlistWorkTag(url: String): String =
    hashedWorkTag(namespace = "playlist-work", value = url)

/**
 * The playlists an Xtream subscription is expected to create, used to tag its work. The saved
 * URLs can differ (the server reports its own protocol and port); xtreamOrThrow returns those.
 */
internal fun xtreamPlaylistUrls(
    url: String,
    basicUrl: String,
    username: String,
    password: String,
): List<String> {
    val xtreamInput = XtreamInput.decodeFromPlaylistUrlOrNull(url) ?: XtreamInput(
        basicUrl = basicUrl,
        username = username,
        password = password
    )
    val types = xtreamInput.type?.let(::listOf) ?: listOf(
        DataSource.Xtream.TYPE_LIVE,
        DataSource.Xtream.TYPE_SERIES,
        DataSource.Xtream.TYPE_VOD,
    )
    return types.map { type -> XtreamInput.encodeToPlaylistUrl(xtreamInput.copy(type = type)) }
}

internal data class RetryRequest(
    val source: DataSource,
    val title: String?,
    val url: String?,
    val basicUrl: String?,
    val username: String?,
    val password: String?,
    val epgPlaylistUrl: String?,
    val epgIgnoreCache: Boolean,
    val requireExistingPlaylist: Boolean,
    val allowInsecureTls: Boolean,
)

/** Worker input as intent extras; only the String and Boolean values the worker uses. */
internal fun retryExtras(values: Map<String, Any?>): android.os.Bundle =
    android.os.Bundle().apply {
        values.forEach { (key, value) ->
            when (value) {
                is String -> putString(key, value)
                is Boolean -> putBoolean(key, value)
            }
        }
    }
