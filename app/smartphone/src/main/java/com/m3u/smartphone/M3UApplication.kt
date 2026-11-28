package com.m3u.smartphone

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import com.m3u.crash.CrashReportConfig
import com.m3u.crash.CrashReports
import com.m3u.data.worker.ExtensionPluginBootstrapWorker
import com.m3u.data.worker.PersistedUriPermissionCleanupWorker
import com.m3u.data.worker.ProviderCredentialRecoveryWorker
import com.m3u.data.worker.ProviderSessionCleanupWorker
import com.m3u.data.worker.initializePersistedUriPermissionLeases
import com.m3u.smartphone.startup.ApplicationStartupTask
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import timber.log.Timber.DebugTree
import javax.inject.Inject

@HiltAndroidApp
class M3UApplication : Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var startupTasks: Set<@JvmSuppressWildcards ApplicationStartupTask>

    override fun onCreate() {
        // First, before super.onCreate(): it installs the uncaught-exception handler, so a crash
        // during Hilt initialisation or the work below is still reported. It needs no Hilt state.
        CrashReports.installIfEnabled(
            context = this,
            config = CrashReportConfig(
                endpoint = BuildConfig.CRASH_REPORT_ENDPOINT,
                serviceName = "m3u-glow",
                serviceVersion = BuildConfig.VERSION_NAME,
            ),
        )
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }
        initializePersistedUriPermissionLeases(this)
        val workManager = WorkManager.getInstance(this)
        PersistedUriPermissionCleanupWorker.enqueueRecovery(
            workManager
        )
        ProviderCredentialRecoveryWorker.enqueue(workManager)
        ProviderSessionCleanupWorker.enqueue(
            workManager = workManager,
        )
        ExtensionPluginBootstrapWorker.enqueue(workManager)
        startupTasks.forEach { task -> task.enqueue(workManager) }
    }

    override val workManagerConfiguration: Configuration by lazy {
        Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
    }
}
