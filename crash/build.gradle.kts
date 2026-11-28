plugins {
    alias(libs.plugins.com.android.library)
}

android {
    namespace = "com.m3u.crash"
}

dependencies {
    implementation(project(":core:foundation"))

    // Only the RUM core and the crash instrumentation. Session, activity, network, ANR,
    // slow-render and the bundled agent are deliberately left out.
    implementation(libs.opentelemetry.android.core)
    implementation(libs.opentelemetry.android.agent.api)
    implementation(libs.opentelemetry.android.instrumentation)
    implementation(libs.opentelemetry.android.crash)

    // OTLP/HTTP logs exporter (pulls the OkHttp sender).
    implementation(libs.opentelemetry.exporter.otlp)

    testImplementation(kotlin("test-junit"))
}
