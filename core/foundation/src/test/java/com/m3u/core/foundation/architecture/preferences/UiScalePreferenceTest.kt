package com.m3u.core.foundation.architecture.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.mutablePreferencesOf
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class UiScalePreferenceTest {
    @Test
    fun `a float under the withdrawn key is read as default without throwing`() {
        val preferences = mutablePreferencesOf(LEGACY_UI_SCALE_KEY to 1.3f)

        val storedName = preferences.stringOrNull(PreferencesKeys.UI_SCALE)

        assertNull(storedName)
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(storedName))
    }

    @Test
    fun `a float under the interface size key is read as default without throwing`() {
        val preferences = mutablePreferencesOf(
            PreferencesKeys.UI_SCALE.withValueOfAnotherType(1.15f)
        )

        val storedName = preferences.stringOrNull(PreferencesKeys.UI_SCALE)

        assertNull(storedName)
        assertEquals(UiScale.DEFAULT, UiScale.fromStored(storedName))
    }

    @Test
    fun `a store with only the withdrawn float starts as default and is cleaned up`() =
        withStore { store ->
            store.edit { preferences ->
                preferences[LEGACY_UI_SCALE_KEY] = 1.3f
            }

            val stale = store.data.first()
            assertNull(stale.stringOrNull(PreferencesKeys.UI_SCALE))
            assertEquals(
                UiScale.DEFAULT,
                UiScale.fromStored(stale.stringOrNull(PreferencesKeys.UI_SCALE)),
            )

            store.removeLegacyUiScale()

            assertFalse(store.data.first().asMap().containsKey(LEGACY_UI_SCALE_KEY))
        }

    @Test
    fun `the cleanup drops the withdrawn float and keeps the stored name`() =
        withStore { store ->
            store.edit { preferences ->
                preferences[LEGACY_UI_SCALE_KEY] = 1.3f
                preferences[PreferencesKeys.UI_SCALE] = "SMALL"
            }

            store.removeLegacyUiScale()

            val stored = store.data.first()
            assertFalse(stored.asMap().containsKey(LEGACY_UI_SCALE_KEY))
            assertEquals("SMALL", stored.stringOrNull(PreferencesKeys.UI_SCALE))
            assertEquals(
                UiScale.SMALL,
                UiScale.fromStored(stored.stringOrNull(PreferencesKeys.UI_SCALE)),
            )
        }

    private fun withStore(block: suspend (Settings) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("m3u-ui-scale-preferences").toFile()
        val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(
            scope = storeScope,
            produceFile = {
                File(directory, "settings.preferences_pb")
            },
        )
        try {
            block(store)
        } finally {
            storeScope.cancel()
            directory.deleteRecursively()
        }
    }
}

/** Builds a pair whose value has a different type than the key declares. */
@Suppress("UNCHECKED_CAST")
private fun androidx.datastore.preferences.core.Preferences.Key<String>
    .withValueOfAnotherType(value: Float) =
    (this as androidx.datastore.preferences.core.Preferences.Key<Any?>) to value
