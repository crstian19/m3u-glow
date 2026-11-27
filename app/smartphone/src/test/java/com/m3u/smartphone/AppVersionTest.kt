package com.m3u.smartphone

import kotlin.test.Test
import kotlin.test.assertEquals

/** The phone and TV apps share one version; versionCode must follow versionName. */
class AppVersionTest {
    @Test
    fun versionCodeIsDerivedFromVersionName() {
        val (major, minor, patch) = BuildConfig.VERSION_NAME.split(".").map(String::toInt)
        assertEquals(major * 10_000 + minor * 100 + patch, BuildConfig.VERSION_CODE)
    }

    @Test
    fun versionMatchesTheSharedGradleProperty() {
        val shared = generateSequence(java.io.File("").absoluteFile) { it.parentFile }
            .map { java.io.File(it, "gradle.properties") }
            .first { it.isFile && it.readText().contains("appVersionName=") }
            .readLines()
            .first { it.startsWith("appVersionName=") }
            .substringAfter("=")
        assertEquals(shared, BuildConfig.VERSION_NAME)
    }
}
