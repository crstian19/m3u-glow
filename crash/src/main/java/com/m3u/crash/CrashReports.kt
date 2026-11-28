package com.m3u.crash

import android.content.Context
import android.os.Build
import com.m3u.core.foundation.architecture.preferences.PreferencesKeys
import com.m3u.core.foundation.architecture.preferences.Settings
import com.m3u.core.foundation.architecture.preferences.settings
import io.opentelemetry.android.OpenTelemetryRum
import io.opentelemetry.android.RumBuilder
import io.opentelemetry.android.config.OtelRumConfig
import io.opentelemetry.android.instrumentation.crash.CrashReporterInstrumentation
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter
import io.opentelemetry.sdk.resources.Resource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import timber.log.Timber

/**
 * Where and how to send opt-in crash reports.
 *
 * @property endpoint OTLP/HTTP base URL, for example `https://crash.example.com`. Reports go to
 * `<endpoint>/v1/logs`. Empty disables the feature.
 * @property serviceName `service.name` resource attribute.
 * @property serviceVersion `service.version` resource attribute, normally the app version name.
 */
data class CrashReportConfig(
    val endpoint: String,
    val serviceName: String,
    val serviceVersion: String,
)

/**
 * Starts crash reporting when the user opted in and the build carries an endpoint.
 *
 * The OpenTelemetry SDK is not created at all while the setting is off, so no handler, thread or
 * exporter exists in that case. The setting is read once at start-up: changing it takes effect on
 * the next app start.
 */
object CrashReports {
    /**
     * Upper bound for the opt-in read at start-up. A stuck DataStore must not keep the app from
     * starting, so a read that takes longer counts as "off".
     */
    internal const val STARTUP_READ_TIMEOUT_MILLIS: Long = 2_000

    @Volatile
    private var rum: OpenTelemetryRum? = null

    fun installIfEnabled(context: Context, config: CrashReportConfig) {
        val endpoint = config.endpoint.trim().trimEnd('/')
        if (endpoint.isEmpty()) return

        val enabled = readCrashReportsEnabled(context.settings)
        if (!enabled) return

        runCatching {
            install(context.applicationContext, config.copy(endpoint = endpoint))
        }.onFailure { throwable ->
            // Telemetry must never keep the app from starting.
            Timber.w(throwable, "crash reporting could not start")
        }
    }

    /**
     * Reads the opt-in with a bound. Any failure counts as "off": a missing value, a broken
     * DataStore and a timeout (`TimeoutCancellationException`, caught by [runCatching]) alike.
     */
    internal fun readCrashReportsEnabled(
        settings: Settings,
        timeoutMillis: Long = STARTUP_READ_TIMEOUT_MILLIS,
    ): Boolean = runCatching {
        runBlocking {
            withTimeout(timeoutMillis) {
                settings.data.first()[PreferencesKeys.CRASH_REPORTS] == true
            }
        }
    }.getOrDefault(false)

    private fun install(context: Context, config: CrashReportConfig) {
        if (rum != null) return

        val rumConfig = OtelRumConfig()
            // Logs only: no traces, no metrics, and none of the automatic data collection.
            .setTracingDisabled()
            .setMetricsDisabled()
            .disableNetworkAttributes()
            .disableScreenAttributes()
            .disableSessionId()
            // The crash instrumentation is added explicitly instead of discovered on the classpath.
            .disableInstrumentationDiscovery()

        rum = RumBuilder
            .builder(context, rumConfig)
            .setResource(resource(config))
            .addLogRecordExporterCustomizer { _ ->
                ScrubbingLogRecordExporter(
                    OtlpHttpLogRecordExporter
                        .builder()
                        .setEndpoint("${config.endpoint}/v1/logs")
                        .build(),
                )
            }
            .addInstrumentation(CrashReporterInstrumentation())
            .build()
    }

    /**
     * Only stable, non-identifying attributes. In particular this avoids the SDK's default
     * `app.installation.id` and any user or account data.
     */
    private fun resource(config: CrashReportConfig): Resource =
        Resource
            .getDefault()
            .toBuilder()
            .put("service.name", config.serviceName)
            .put("service.version", config.serviceVersion)
            .put("device.model.identifier", Build.MODEL)
            .put("os.version", Build.VERSION.RELEASE)
            .build()
}
