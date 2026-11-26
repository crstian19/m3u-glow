package com.m3u.smartphone.ui.material.ktx

import android.Manifest
import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionActionTest {
    private data class Case(
        val name: String,
        val permission: String,
        val sdkInt: Int,
        val isGranted: Boolean,
        val shouldShowRationale: Boolean,
        val expected: PermissionAction,
    )

    private val cases = listOf(
        Case("granted runs the action", CAMERA, 34, true, false, PermissionAction.Proceed),
        Case("first denial asks", CAMERA, 34, false, false, PermissionAction.Request),
        Case("repeated denial explains", CAMERA, 34, false, true, PermissionAction.ShowRationale),
        Case("notifications before Android 13 need no request", NOTIFICATIONS, 32, false, false, PermissionAction.Proceed),
        Case("notifications on Android 13 are requested", NOTIFICATIONS, 33, false, false, PermissionAction.Request),
        Case("notifications on Android 13 granted", NOTIFICATIONS, 33, true, false, PermissionAction.Proceed),
        Case("storage on Android 12 is requested", STORAGE, 32, false, false, PermissionAction.Request),
        Case("storage on Android 12 explains after denial", STORAGE, 32, false, true, PermissionAction.ShowRationale),
        Case("storage from Android 13 is always denied, so skipped", STORAGE, 33, false, false, PermissionAction.Proceed),
        Case("storage on Android 16 skipped even with rationale", STORAGE, 36, false, true, PermissionAction.Proceed),
    )

    @Test
    fun decidesWhatToDoBeforeAnAction() {
        cases.forEach { case ->
            assertEquals(
                case.expected,
                permissionAction(case.permission, case.sdkInt, case.isGranted, case.shouldShowRationale),
                case.name,
            )
        }
    }

    private companion object {
        const val CAMERA = Manifest.permission.CAMERA
        const val NOTIFICATIONS = Manifest.permission.POST_NOTIFICATIONS
        const val STORAGE = Manifest.permission.WRITE_EXTERNAL_STORAGE
    }
}
