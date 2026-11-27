package com.m3u.data.worker

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.impl.WorkManagerImpl
import androidx.work.impl.model.WorkSpec
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * "Retry" on a failed download used to send an empty Intent and do nothing. It must enqueue
 * the same subscription again, with the same input and under the same unique name.
 */
@RunWith(AndroidJUnit4::class)
class SubscriptionRetryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val workManager = WorkManager.getInstance(context)
    private val uniqueWorkNames = mutableSetOf<String>()

    @After
    fun cancelScheduledWork() {
        uniqueWorkNames.forEach { workManager.cancelUniqueWork(it).result.get(5, TimeUnit.SECONDS) }
    }

    @Test
    fun retryEnqueuesTheSameM3uSubscriptionAgain() {
        val url = "https://example.test/${UUID.randomUUID()}/list.m3u"
        val name = m3uSubscriptionWorkName(url)
        uniqueWorkNames += name
        val first = SubscriptionWorker.m3u(
            workManager = workManager,
            title = "Provider",
            url = url,
            allowInsecureTls = true,
        )
        assertRetryReenqueues(name, first)
    }

    @Test
    fun retryEnqueuesTheSameXtreamSubscriptionAgain() {
        val basicUrl = "https://example.test/${UUID.randomUUID()}"
        val first = SubscriptionWorker.xtream(
            workManager = workManager,
            title = "Provider",
            url = "",
            basicUrl = basicUrl,
            username = "user",
            password = "secret",
        )
        val name = uniqueNameOf(first)
        uniqueWorkNames += name
        assertRetryReenqueues(name, first)
    }

    private fun assertRetryReenqueues(uniqueName: String, firstId: UUID) {
        val before = workSpec(firstId)
        workManager.cancelWorkById(firstId).result.get(5, TimeUnit.SECONDS)

        val intent = Intent(context, SubscriptionRetryReceiver::class.java)
            .putExtras(retryExtras(before.input.keyValueMap))
        SubscriptionRetryReceiver().onReceive(context, intent)

        val retried = awaitValue {
            workManager.getWorkInfosForUniqueWork(uniqueName).get(5, TimeUnit.SECONDS)
                .singleOrNull { it.id != firstId }
        }
        assertNotEquals(firstId, retried.id)
        assertEquals(before.input.keyValueMap, workSpec(retried.id).input.keyValueMap)
    }

    private val database get() = (workManager as WorkManagerImpl).workDatabase

    private fun workSpec(id: UUID): WorkSpec =
        awaitValue { database.workSpecDao().getWorkSpec(id.toString()) }

    private fun uniqueNameOf(id: UUID): String =
        awaitValue { database.workNameDao().getNamesForWorkSpecId(id.toString()).singleOrNull() }

    /** Enqueueing is asynchronous: the work shows up in the database a moment later. */
    private fun <T : Any> awaitValue(read: () -> T?): T {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            read()?.let { return it }
            Thread.sleep(50)
        }
        return checkNotNull(read()) { "work was not enqueued within 5 s" }
    }
}
