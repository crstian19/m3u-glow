package com.m3u.crash

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CrashReportsTest {
    @Test
    fun `reads the opt-in switch`() {
        val settings = FakeSettings(
            flowOf(preferencesOf(PreferencesKeys.CRASH_REPORTS to true)),
        )
        assertTrue(CrashReports.readCrashReportsEnabled(settings, timeoutMillis = 1_000))
    }

    @Test
    fun `an absent or false switch counts as off`() {
        val absent = FakeSettings(flowOf(preferencesOf()))
        val disabled = FakeSettings(
            flowOf(preferencesOf(PreferencesKeys.CRASH_REPORTS to false)),
        )
        assertFalse(CrashReports.readCrashReportsEnabled(absent, timeoutMillis = 1_000))
        assertFalse(CrashReports.readCrashReportsEnabled(disabled, timeoutMillis = 1_000))
    }

    @Test
    fun `a failing read counts as off`() {
        val settings = FakeSettings(flow { throw IllegalStateException("disk") })
        assertFalse(CrashReports.readCrashReportsEnabled(settings, timeoutMillis = 1_000))
    }

    @Test
    fun `a read that does not finish in time counts as off`() {
        val settings = FakeSettings(flow { awaitCancellation() })
        assertFalse(CrashReports.readCrashReportsEnabled(settings, timeoutMillis = 50))
    }

    private class FakeSettings(
        override val data: Flow<Preferences>,
    ) : DataStore<Preferences> {
        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = throw UnsupportedOperationException("read-only test double")
    }
}
