package buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseSigningTest {
    private val complete = mapOf(
        KEYSTORE_PATH to "/tmp/m3u-glow.keystore",
        KEYSTORE_PASSWORD to "store-password",
        KEY_ALIAS to "m3u-glow",
        KEY_PASSWORD to "key-password",
    )

    @Test
    fun everyValueIsKeptWhenTheEnvironmentIsComplete() {
        assertEquals(
            ReleaseSigning(
                storeFilePath = "/tmp/m3u-glow.keystore",
                storePassword = "store-password",
                keyAlias = "m3u-glow",
                keyPassword = "key-password",
            ),
            releaseSigning(complete),
        )
    }

    @Test
    fun whitespaceAroundValuesIsIgnored() {
        val padded = complete.mapValues { (_, value) -> "  $value\n" }
        assertEquals(complete[KEYSTORE_PATH], releaseSigning(padded)?.storeFilePath)
    }

    @Test
    fun nothingIsConfiguredWhenTheEnvironmentIsEmpty() {
        assertNull(releaseSigning(emptyMap()))
    }

    @Test
    fun eachMissingValueDisablesReleaseSigning() {
        complete.keys.forEach { missing ->
            assertNull(releaseSigning(complete - missing), "missing $missing")
        }
    }

    @Test
    fun eachBlankValueDisablesReleaseSigning() {
        complete.keys.forEach { blank ->
            assertNull(releaseSigning(complete + (blank to "   ")), "blank $blank")
        }
    }

    @Test
    fun unknownVariablesDoNotEnableReleaseSigning() {
        assertNull(releaseSigning(mapOf("KEYSTORE" to "value", "PASSWORD" to "value")))
    }
}
