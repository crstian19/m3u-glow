# The OTLP HTTP exporter finds its OkHttp sender through ServiceLoader.
-keep class io.opentelemetry.sdk.common.export.HttpSenderProvider { *; }
-keep class io.opentelemetry.sdk.common.export.GrpcSenderProvider { *; }
-keep class io.opentelemetry.exporter.sender.okhttp.internal.** { *; }
