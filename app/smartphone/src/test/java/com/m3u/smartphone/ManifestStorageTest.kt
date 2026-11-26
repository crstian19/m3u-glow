package com.m3u.smartphone

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * "Save picture" writes to the shared Pictures folder with the File API. Android 11+
 * allows that for media files, but Android 10 only does with requestLegacyExternalStorage.
 * The flag is ignored from Android 11, so it looks removable; it is not while minSdk < 30.
 */
class ManifestStorageTest {
    @Test
    fun keepsLegacyStorageForAndroid10() {
        val file = File("src/main/AndroidManifest.xml")
        assertTrue(file.isFile, "AndroidManifest.xml not found at ${file.absolutePath}")
        val application = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
            .getElementsByTagName("application")
            .item(0) as org.w3c.dom.Element
        assertEquals(
            "true",
            application.getAttributeNS(ANDROID_NAMESPACE, "requestLegacyExternalStorage"),
            "requestLegacyExternalStorage must stay true while the app supports Android 10",
        )
    }

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
