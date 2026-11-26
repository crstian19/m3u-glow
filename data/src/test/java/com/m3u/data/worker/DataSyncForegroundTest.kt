package com.m3u.data.worker

import android.content.pm.ServiceInfo
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataSyncForegroundTest {
    @Test
    fun noServiceTypeBeforeAndroid10() {
        assertNull(dataSyncForegroundServiceType(sdkInt = 28))
    }

    @Test
    fun dataSyncTypeFromAndroid10() {
        listOf(29, 33, 34, 35, 36, 37).forEach { sdkInt ->
            assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, dataSyncForegroundServiceType(sdkInt))
        }
    }

    @Test
    fun manifestDeclaresDataSyncForWorkManagerForegroundService() {
        val document = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(File(MANIFEST))
        val services = document.getElementsByTagName("service")
        val service = (0 until services.length)
            .map { services.item(it) as Element }
            .single { it.getAttributeNS(ANDROID, "name") == SYSTEM_FOREGROUND_SERVICE }
        assertTrue(
            "dataSync" in service.getAttributeNS(ANDROID, "foregroundServiceType").split('|'),
            "$SYSTEM_FOREGROUND_SERVICE must declare foregroundServiceType=dataSync",
        )
        val permissions = document.getElementsByTagName("uses-permission")
        val declared = (0 until permissions.length).map {
            (permissions.item(it) as Element).getAttributeNS(ANDROID, "name")
        }
        assertTrue("android.permission.FOREGROUND_SERVICE_DATA_SYNC" in declared)
    }

    @Test
    fun workersBuildForegroundInfoOnlyThroughTheTypedHelper() {
        val offenders = File(SOURCES).walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "DataSyncForeground.kt" }
            .filter { file -> Regex("""\bForegroundInfo\(""").containsMatchIn(file.readText()) }
            .map { it.path }
            .toList()
        assertTrue(
            offenders.isEmpty(),
            "Use dataSyncForegroundInfo() instead of ForegroundInfo(...) in: $offenders",
        )
    }

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
        const val MANIFEST = "src/main/AndroidManifest.xml"
        const val SOURCES = "src/main/java"
        const val SYSTEM_FOREGROUND_SERVICE = "androidx.work.impl.foreground.SystemForegroundService"
    }
}
