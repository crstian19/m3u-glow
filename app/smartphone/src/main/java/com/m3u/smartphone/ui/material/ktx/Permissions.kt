package com.m3u.smartphone.ui.material.ktx

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** What to do before an action that needs [permission]. */
internal enum class PermissionAction { Proceed, ShowRationale, Request }

/**
 * Decides whether an action can run now. Some permissions do not exist on every API level:
 * POST_NOTIFICATIONS before Android 13 is granted implicitly, and WRITE_EXTERNAL_STORAGE is
 * always reported as denied from Android 13, so both are skipped there.
 */
internal fun permissionAction(
    permission: String,
    sdkInt: Int,
    isGranted: Boolean,
    shouldShowRationale: Boolean,
): PermissionAction {
    val skip = when (permission) {
        Manifest.permission.POST_NOTIFICATIONS -> sdkInt < Build.VERSION_CODES.TIRAMISU
        Manifest.permission.WRITE_EXTERNAL_STORAGE -> sdkInt >= Build.VERSION_CODES.TIRAMISU
        else -> false
    }
    return when {
        skip || isGranted -> PermissionAction.Proceed
        shouldShowRationale -> PermissionAction.ShowRationale
        else -> PermissionAction.Request
    }
}

/** A runtime permission whose state is refreshed after each request and on every resume. */
@Stable
class RuntimePermission internal constructor(
    val permission: String,
    private val context: Context,
) {
    internal var launcher: ActivityResultLauncher<String>? = null

    var isGranted: Boolean by mutableStateOf(checkGranted())
        private set

    fun shouldShowRationale(): Boolean {
        val activity = context.findActivity() ?: return false
        return ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    fun launchRequest() {
        checkNotNull(launcher) { "permission launcher is not ready" }.launch(permission)
    }

    internal fun refresh() {
        isGranted = checkGranted()
    }

    private fun checkGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun rememberRuntimePermission(permission: String): RuntimePermission {
    val context = LocalContext.current
    val state = remember(permission, context) { RuntimePermission(permission, context) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { state.refresh() }
    SideEffect { state.launcher = launcher }
    LifecycleResumeEffect(state) {
        state.refresh()
        onPauseOrDispose {}
    }
    return state
}

fun RuntimePermission.checkPermissionOrRationale(
    showRationale: () -> Unit = {},
    block: () -> Unit,
) {
    when (permissionAction(permission, Build.VERSION.SDK_INT, isGranted, shouldShowRationale())) {
        PermissionAction.Proceed -> block()
        PermissionAction.ShowRationale -> showRationale()
        PermissionAction.Request -> launchRequest()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
