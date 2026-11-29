package com.m3u.data.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.work.ForegroundInfo
import com.m3u.data.R
import com.m3u.data.database.model.DataSource
import com.m3u.i18n.R.string
import kotlinx.coroutines.CancellationException
import timber.log.Timber

/**
 * Promotes the running worker to a foreground service, and keeps working if the platform
 * refuses the start.
 *
 * Work that can run longer than the background job time limit must run foreground, otherwise
 * the system stops it and WorkManager retries the whole import from scratch. Background start
 * restrictions can still refuse the promotion; the work then continues as a regular job, as it
 * did before, instead of failing.
 */
internal class ForegroundPromotion(
    private val onRefused: (IllegalStateException) -> Unit = { exception ->
        Timber.tag(TAG)
            .w(exception, "Foreground service start was refused; continuing in the background")
    },
    private val startForeground: suspend () -> Unit,
) {
    suspend fun promote(): Boolean = try {
        startForeground()
        true
    } catch (cancellation: CancellationException) {
        // CancellationException is an IllegalStateException; it must stop the work instead of
        // being mistaken for a refused foreground start.
        throw cancellation
    } catch (exception: IllegalStateException) {
        onRefused(exception)
        false
    }

    private companion object {
        const val TAG = "ForegroundPromotion"
    }
}

/** Sources whose import can run past the platform's background job time limit. */
internal fun DataSource.runsLongImport(): Boolean = when (this) {
    DataSource.M3U, DataSource.Xtream, DataSource.EPG, DataSource.Provider -> true
    else -> false
}

/**
 * The ongoing notification long imports share with the subscription worker, so the foreground
 * notification and the progress notification are the same one.
 */
internal object PlaylistWorkNotification {
    const val CHANNEL_ID = "subscribe_channel"

    fun ensureChannel(context: Context, notificationManager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(string.data_worker_subscription_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description =
            context.getString(string.data_worker_subscription_notification_channel_description)
        notificationManager.createNotificationChannel(channel)
    }

    fun builder(context: Context): Notification.Builder =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.round_file_download_24)

    fun foregroundInfo(
        context: Context,
        notificationManager: NotificationManager,
        notificationId: Int,
        title: CharSequence?,
    ): ForegroundInfo {
        ensureChannel(context, notificationManager)
        val builder = builder(context).setOngoing(true)
        if (title != null) builder.setContentTitle(title)
        return dataSyncForegroundInfo(notificationId, builder.build())
    }
}

/**
 * Stable per-playlist notification id, so two imports of different playlists do not share the
 * foreground notification, and a retry of the same import reuses it.
 *
 * The id stays inside `[base, base + NOTIFICATION_ID_SPAN)`, which keeps the ranges of the
 * workers disjoint as long as their bases are at least [NOTIFICATION_ID_SPAN] apart.
 */
internal fun playlistWorkNotificationId(seed: String, base: Int): Int =
    base + seed.hashCode().mod(NOTIFICATION_ID_SPAN)

/** Leases the provider import notification range. */
internal const val PROVIDER_NOTIFICATION_ID_BASE = 2_000_000

/** Leases the extension contribution notification range. */
internal const val CONTRIBUTION_NOTIFICATION_ID_BASE = 3_000_000

/**
 * Subscription imports keep progress and terminal notifications in separate ranges. The
 * foreground service owns the progress id and removes it on teardown; the summary and the
 * failure with its Retry action use their own id, so that teardown cannot remove them.
 */
internal const val SUBSCRIPTION_PROGRESS_NOTIFICATION_ID_BASE = 4_000_000
internal const val SUBSCRIPTION_TERMINAL_NOTIFICATION_ID_BASE = 5_000_000

internal fun subscriptionProgressNotificationId(seed: String): Int =
    playlistWorkNotificationId(seed, SUBSCRIPTION_PROGRESS_NOTIFICATION_ID_BASE)

internal fun subscriptionTerminalNotificationId(seed: String): Int =
    playlistWorkNotificationId(seed, SUBSCRIPTION_TERMINAL_NOTIFICATION_ID_BASE)

private const val NOTIFICATION_ID_SPAN = 1_000_000
