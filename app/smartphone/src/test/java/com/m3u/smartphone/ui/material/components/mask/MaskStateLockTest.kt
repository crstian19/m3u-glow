package com.m3u.smartphone.ui.material.components.mask

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * Runs every call on one thread, like the main thread the mask lives on in the app.
 */
class MaskStateLockTest {
    private val mainThread: ExecutorCoroutineDispatcher =
        Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + mainThread)
    private val state = onMain { MaskStateCoroutineImpl(minDuration = 1, coroutineScope = scope) }

    @AfterTest
    fun tearDown() {
        onMain { state.dispose() }
        scope.cancel()
        mainThread.close()
    }

    // Regression: `locked` was computed once at construction and stayed false forever.
    @Test
    fun `locked follows lock and unlock`() {
        val key = Any()
        assertFalse(onMain { state.locked })

        onMain { state.lock(key) }
        assertTrue(onMain { state.locked })

        onMain { state.unlock(key) }
        awaitLocked(false)
    }

    @Test
    fun `locked stays true while any key is held`() {
        val first = Any()
        val second = Any()
        onMain {
            state.lock(first)
            state.lock(second)
        }

        onMain { state.unlock(first) }
        // Let the queued unlock job of the first key run before checking.
        onMain { }
        assertTrue(onMain { state.locked })

        onMain { state.unlock(second) }
        awaitLocked(false)
    }

    @Test
    fun `a locked mask is visible even after sleep`() {
        onMain {
            state.lock(Any())
            state.sleep()
        }
        assertTrue(onMain { state.visible })
    }

    private fun <T> onMain(block: () -> T): T = runBlocking(mainThread) { block() }

    private fun awaitLocked(expected: Boolean) = runBlocking {
        withTimeout(2.seconds) {
            while (onMain { state.locked } != expected) delay(10)
        }
    }
}
