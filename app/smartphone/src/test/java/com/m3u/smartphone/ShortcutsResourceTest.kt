package com.m3u.smartphone

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Static shortcuts are plain XML, so a renamed application id or activity
 * is not caught by the compiler. The launcher then shows a shortcut that does nothing.
 */
class ShortcutsResourceTest {
    private val intents: List<Element> by lazy {
        val file = File("src/main/res/xml/shortcuts.xml")
        assertTrue(file.isFile, "shortcuts.xml not found at ${file.absolutePath}")
        val document = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("intent")
        (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun everyShortcutHasAnIntent() {
        assertTrue(intents.isNotEmpty(), "expected at least one shortcut intent")
    }

    @Test
    fun shortcutsTargetThisApplication() {
        intents.forEach { intent ->
            assertEquals(BuildConfig.APPLICATION_ID, intent.androidAttribute("targetPackage"))
        }
    }

    @Test
    fun shortcutsTargetAnExistingActivity() {
        intents.forEach { intent ->
            val targetClass = intent.androidAttribute("targetClass")
            try {
                Class.forName(targetClass, false, javaClass.classLoader)
            } catch (_: ClassNotFoundException) {
                fail("shortcut targets missing class $targetClass")
            }
        }
    }

    private fun Element.androidAttribute(name: String): String =
        getAttributeNS(ANDROID_NAMESPACE, name)

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    }
}
