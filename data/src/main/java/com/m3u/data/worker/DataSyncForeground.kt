package com.m3u.data.worker

import android.app.Notification
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.ForegroundInfo

/**
 * Foreground service type for playlist refresh, backup and restore work.
 *
 * From Android 14 (target SDK 34) a foreground service must declare a type that matches the
 * manifest, or starting it throws MissingForegroundServiceTypeException. Types exist from
 * Android 10; older versions take no type.
 */
internal fun dataSyncForegroundServiceType(sdkInt: Int = Build.VERSION.SDK_INT): Int? =
    if (sdkInt >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else null

internal fun dataSyncForegroundInfo(notificationId: Int, notification: Notification): ForegroundInfo {
    val type = dataSyncForegroundServiceType() ?: return ForegroundInfo(notificationId, notification)
    return ForegroundInfo(notificationId, notification, type)
}
