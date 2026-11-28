package com.m3u.crash

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.common.Value
import io.opentelemetry.api.common.ValueType
import io.opentelemetry.sdk.common.CompletableResultCode
import io.opentelemetry.sdk.logs.data.Body
import io.opentelemetry.sdk.logs.data.LogRecordData
import io.opentelemetry.sdk.logs.export.LogRecordExporter

/**
 * Scrubs every exported log record, so nothing sensitive leaves the device even if a future
 * caller adds a log record that does not go through the crash instrumentation.
 *
 * The OTel Java SDK copies a record when the batch processor receives it, which happens before
 * any log processor added through [io.opentelemetry.android.OpenTelemetryRumBuilder] runs.
 * Scrubbing at the exporter is therefore the only reliable hook.
 */
internal class ScrubbingLogRecordExporter(
    private val delegate: LogRecordExporter,
) : LogRecordExporter {
    override fun export(logRecords: Collection<LogRecordData>): CompletableResultCode =
        delegate.export(logRecords.map(::scrub))

    override fun flush(): CompletableResultCode = delegate.flush()

    override fun shutdown(): CompletableResultCode = delegate.shutdown()

    private fun scrub(record: LogRecordData): LogRecordData =
        if (record is ScrubbingLogRecordData) record else ScrubbingLogRecordData(record)
}

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
internal class ScrubbingLogRecordData(
    private val delegate: LogRecordData,
) : LogRecordData {
    override fun getResource() = delegate.resource

    override fun getInstrumentationScopeInfo() = delegate.instrumentationScopeInfo

    override fun getTimestampEpochNanos() = delegate.timestampEpochNanos

    override fun getObservedTimestampEpochNanos() = delegate.observedTimestampEpochNanos

    override fun getSpanContext() = delegate.spanContext

    override fun getSeverity() = delegate.severity

    override fun getSeverityText() = delegate.severityText

    // Kotlin's interface delegation does not forward Java default methods, and both of these
    // defaults return null, so they must be forwarded explicitly.
    override fun getEventName(): String? = delegate.eventName

    // The OTLP exporter serialises the body from here, not from getBody(), so it is scrubbed too.
    override fun getBodyValue(): Value<*>? {
        val value = delegate.bodyValue ?: return null
        if (value.type != ValueType.STRING) return value
        val scrubbed = CrashLogScrubber.scrub(value.value as String) ?: return value
        return Value.of(scrubbed)
    }

    override fun getBody(): Body {
        val body = delegate.body
        if (body.type != Body.Type.STRING) return body
        val scrubbed = CrashLogScrubber.scrub(body.asString()) ?: return body
        return Body.string(scrubbed)
    }

    override fun getTotalAttributeCount() = scrubbedAttributes.size()

    override fun getAttributes(): Attributes = scrubbedAttributes

    private val scrubbedAttributes: Attributes by lazy {
        val attributes = delegate.attributes
        if (attributes.isEmpty) return@lazy attributes
        val builder = Attributes.builder()
        attributes.asMap().forEach { (key, value) ->
            if (key.key in DROPPED_ATTRIBUTE_KEYS) return@forEach
            @Suppress("UNCHECKED_CAST")
            val typedKey = key as AttributeKey<Any>
            builder.put(typedKey, scrubValue(value))
        }
        builder.build()
    }

    private fun scrubValue(value: Any): Any {
        if (value !is String) return value
        return CrashLogScrubber.scrub(value) ?: value
    }

    private companion object {
        /**
         * Added by the crash instrumentation's `RuntimeDetailsExtractor`, which has no API to
         * remove extractors. They do not help to debug and the exact free bytes are unnecessary;
         * `heap.free` stays because it helps with out-of-memory crashes.
         */
        val DROPPED_ATTRIBUTE_KEYS = setOf("battery.percent", "storage.free")
    }
}
