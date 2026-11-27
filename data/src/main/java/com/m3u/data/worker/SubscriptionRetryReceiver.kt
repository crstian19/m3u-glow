package com.m3u.data.worker

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager

/**
 * Handles "Retry" on a failed playlist download: enqueues the same subscription again and
 * dismisses the error. Not exported; only our own notification can send it.
 */
class SubscriptionRetryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val extras = intent.extras ?: return
        // Only Strings and Booleans are put in (see retryExtras); the typed getters cannot
        // read a key whose type is not known in advance.
        @Suppress("DEPRECATION")
        val values = extras.keySet().associateWith { key -> extras.get(key) }
        val request = SubscriptionWorker.retryRequestOf(values) ?: return
        SubscriptionWorker.retry(WorkManager.getInstance(context), request)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
        }
    }

    internal companion object {
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
