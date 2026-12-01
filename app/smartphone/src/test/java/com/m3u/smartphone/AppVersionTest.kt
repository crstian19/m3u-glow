package com.m3u.smartphone

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The phone and TV apps share one version; versionCode must follow versionName. */
class AppVersionTest {
    @Test
    fun versionCodeIsDerivedFromVersionName() {
        val (major, minor, patch) = BuildConfig.VERSION_NAME.split(".").map(String::toInt)
        assertEquals(major * 10_000 + minor * 100 + patch, BuildConfig.VERSION_CODE)
    }

    /** releaser-pleaser replaces the version on the marked line, so its shape must not drift. */
    @Test
    fun versionNameMatchesTheReleaserPleaserMarkerLine() {
        assertEquals(
            "val appVersionName: String = \"${BuildConfig.VERSION_NAME}\" // x-releaser-pleaser-version",
            versionMarkerLine(),
        )
    }

    private fun versionMarkerLine(): String {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").isFile && File(it, "build.gradle.kts").isFile }
        val markerLines = File(root, "build.gradle.kts").readLines()
            .filter { it.contains("x-releaser-pleaser-version") }
        assertEquals(1, markerLines.size, "build.gradle.kts needs exactly one version marker")
        return markerLines.single().trim()
    }
}
