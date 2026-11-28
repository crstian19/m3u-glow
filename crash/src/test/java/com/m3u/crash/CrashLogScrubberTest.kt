package com.m3u.crash

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.logs.LogRecordBuilder
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.common.CompletableResultCode
import io.opentelemetry.sdk.logs.LogRecordProcessor
import io.opentelemetry.sdk.logs.ReadWriteLogRecord
import io.opentelemetry.sdk.logs.SdkLoggerProvider
import io.opentelemetry.sdk.logs.data.LogRecordData
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CrashLogScrubberTest {
    private val messageKey = AttributeKey.stringKey("exception.message")
    private val stacktraceKey = AttributeKey.stringKey("exception.stacktrace")
    private val threadKey = AttributeKey.stringKey("thread.name")

    @Test
    fun `keeps null and empty values`() {
        assertNull(CrashLogScrubber.scrub(null))
        assertEquals("", CrashLogScrubber.scrub(""))
    }

    @Test
    fun `replaces every url shape with a placeholder`() {
        val cases = listOf(
            "http://host:8080/get.php?username=U&password=P",
            "http://host/live/U/P/123.ts",
            "https://user:pass@host/",
            "http://host/api?token=abc123&key=def456&auth=g7",
            "rtsp://host:554/stream/1",
        )
        for (url in cases) {
            val scrubbed = assertNotNull(
                CrashLogScrubber.scrub("failed to open $url after 3 retries")
            )
            assertTrue(
                scrubbed.contains(CrashLogScrubber.URL_PLACEHOLDER),
                "no placeholder for $url: $scrubbed",
            )
            assertFalse(scrubbed.contains("http"), "url survived: $scrubbed")
            assertFalse(scrubbed.contains("host"), "host survived: $scrubbed")
        }
    }

    @Test
    fun `redacts credential parameters outside urls`() {
        val scrubbed = assertNotNull(
            CrashLogScrubber.scrub("username=demo password=s3cret token=abc key=k auth=x")
        )
        for (secret in listOf("demo", "s3cret", "abc")) {
            assertFalse(scrubbed.contains(secret), "'$secret' survived: $scrubbed")
        }
        for (parameter in listOf("username", "password", "token", "key", "auth")) {
            assertTrue(
                scrubbed.contains("$parameter=${CrashLogScrubber.REDACTED_PLACEHOLDER}"),
                "'$parameter' was not redacted: $scrubbed",
            )
        }
        assertEquals(
            5,
            scrubbed.windowed(CrashLogScrubber.REDACTED_PLACEHOLDER.length)
                .count { it == CrashLogScrubber.REDACTED_PLACEHOLDER },
        )
    }

    @Test
    fun `redacts every credential parameter spelling`() {
        val cases = mapOf(
            "apikey=k1" to "apikey=<redacted>",
            "api_key=k2" to "api_key=<redacted>",
            "apiKey=k3" to "apiKey=<redacted>",
            "authorization=a1" to "authorization=<redacted>",
            "authToken=t1" to "authToken=<redacted>",
            "auth_token=t2" to "auth_token=<redacted>",
            "access_token=t3" to "access_token=<redacted>",
            "refresh_token=t4" to "refresh_token=<redacted>",
            "secret=s1" to "secret=<redacted>",
            "client_secret=s2" to "client_secret=<redacted>",
            "X-Auth-Token=h1" to "X-Auth-Token=<redacted>",
            "passwd=p1" to "passwd=<redacted>",
        )
        for ((input, expected) in cases) {
            assertEquals(expected, CrashLogScrubber.scrub(input), input)
        }
        assertEquals(
            "api_key=<redacted>&refresh_token=<redacted>",
            CrashLogScrubber.scrub("api_key=kk&refresh_token=tt"),
        )
    }

    @Test
    fun `bounds the work on a long keyword token without a value`() {
        // 2300 repeats is 16 100 chars: with an unbounded name class the keyword alternation
        // backtracks quadratically here (measured ~330 ms on a desktop JVM), and this runs on the
        // crashing thread. The bounded pattern stays linear.
        val input = "userkey".repeat(2_300)
        var fastestNanos = Long.MAX_VALUE
        repeat(5) {
            val start = System.nanoTime()
            val scrubbed = CrashLogScrubber.scrub(input)
            fastestNanos = minOf(fastestNanos, System.nanoTime() - start)
            assertEquals(input, scrubbed)
        }
        assertTrue(
            fastestNanos < 50_000_000,
            "scrubbing 16.1 KB of keyword-heavy text took ${fastestNanos / 1_000_000} ms",
        )
    }

    @Test
    fun `redacts the credentials in scheme-less xtream paths`() {
        val cases = mapOf(
            "/live/USER/PASS/123.ts" to "/live/<redacted>/<redacted>/123.ts",
            "/movie/USER/PASS/456.mkv" to "/movie/<redacted>/<redacted>/456.mkv",
            "/series/USER/PASS/789.mp4" to "/series/<redacted>/<redacted>/789.mp4",
            "/timeshift/USER/PASS/60/2026-11-28:20-00/1.ts" to
                "/timeshift/<redacted>/<redacted>/60/2026-11-28:20-00/1.ts",
            "host.example:8080/live/USER/PASS/1.m3u8" to
                "host.example:8080/live/<redacted>/<redacted>/1.m3u8",
            "/LIVE/USER/PASS/1.ts" to "/LIVE/<redacted>/<redacted>/1.ts",
        )
        for ((input, expected) in cases) {
            assertEquals(expected, CrashLogScrubber.scrub(input), input)
        }
    }

    @Test
    fun `truncates long values`() {
        val long = "a".repeat(CrashLogScrubber.MAX_VALUE_LENGTH) + "b".repeat(1_000)
        val scrubbed = assertNotNull(CrashLogScrubber.scrub(long))
        assertEquals(
            CrashLogScrubber.MAX_VALUE_LENGTH + CrashLogScrubber.TRUNCATED_SUFFIX.length,
            scrubbed.length,
        )
        assertTrue(scrubbed.endsWith(CrashLogScrubber.TRUNCATED_SUFFIX))
    }

    /**
     * Generates URLs and messages with credentials in every supported shape and asserts that no
     * secret value survives. The generators bias towards the shapes that leak in practice:
     * Xtream query URLs, path credentials, userinfo and bare credential parameters.
     */
    @Test
    fun `no generated secret survives scrubbing`() {
        val random = Random(20261128)
        repeat(1_000) { iteration ->
            val user = random.secret()
            val password = random.secret()
            val token = random.secret()
            val key = random.secret()
            val auth = random.secret()
            val host = "h${random.nextInt(10_000)}.example.test"
            val port = 1_000 + random.nextInt(60_000)
            val secrets = listOf(user, password, token, key, auth)
            val shapes = listOf(
                "http://$host:$port/get.php?username=$user&password=$password",
                "http://$host:$port/live/$user/$password/${random.nextInt(100_000)}.ts",
                "https://$user:$password@$host:${port}/playlist.m3u",
                "http://$host:$port/api?token=$token&key=$key&auth=$auth",
                "username=$user&password=$password",
                "password=$password token=$token",
                "/live/$user/$password/${random.nextInt(100_000)}.ts",
                "/movie/$user/$password/${random.nextInt(100_000)}.mkv",
                "/series/$user/$password/${random.nextInt(100_000)}.mp4",
                "/timeshift/$user/$password/60/2026-11-28:20-00/1.ts",
                "$host:$port/live/$user/$password/1.m3u8",
                "apikey=$key",
                "api_key=$key",
                "apiKey=$key",
                "authorization=$auth",
                "authToken=$token",
                "auth_token=$token",
                "access_token=$token",
                "refresh_token=$token",
                "secret=$password",
                "client_secret=$password",
                "X-Auth-Token=$token",
            )
            val prefix = random.prefix()
            val suffix = random.suffix()
            val message = "$prefix${shapes.random(random)}$suffix"

            val scrubbed = assertNotNull(
                CrashLogScrubber.scrub(message),
                "null result at iteration $iteration",
            )
            for (secret in secrets) {
                assertFalse(
                    scrubbed.contains(secret),
                    "iteration $iteration leaked '$secret' from '$message': $scrubbed",
                )
            }
        }
    }

    @Test
    fun `exporter scrubs attributes before delegating and keeps the event name`() {
        val captured = mutableListOf<LogRecordData>()
        val provider = SdkLoggerProvider
            .builder()
            .addLogRecordProcessor(
                object : LogRecordProcessor {
                    override fun onEmit(context: Context, logRecord: ReadWriteLogRecord) {
                        captured += logRecord.toLogRecordData()
                    }

                    override fun forceFlush(): CompletableResultCode =
                        CompletableResultCode.ofSuccess()

                    override fun shutdown(): CompletableResultCode =
                        CompletableResultCode.ofSuccess()
                },
            )
            .build()

        provider.get("test").logRecordBuilder()
            .setEventName("app.crash")
            .setAttribute(messageKey, "http://example.test:8080/get.php?username=demo&password=s3cret")
            .setAttribute(stacktraceKey, "at x(y) password=s3cret")
            .setAttribute(threadKey, "main")
            .setBody("token=abc123")
            .emit()

        val scrubbed = ScrubbingLogRecordData(captured.single())
        assertEquals("app.crash", scrubbed.eventName)

        val message = scrubbed.attributes.get(messageKey).orEmpty()
        assertFalse(message.contains("demo"), message)
        assertFalse(message.contains("s3cret"), message)
        assertTrue(message.contains(CrashLogScrubber.URL_PLACEHOLDER), message)

        val stacktrace = scrubbed.attributes.get(stacktraceKey).orEmpty()
        assertFalse(stacktrace.contains("s3cret"), stacktrace)
        assertTrue(stacktrace.contains("at x(y)"), stacktrace)

        assertEquals("main", scrubbed.attributes.get(threadKey))
        assertEquals("token=<redacted>", scrubbed.body.asString())
        // The OTLP exporter serialises the body through getBodyValue(), not getBody().
        assertEquals("token=<redacted>", scrubbed.bodyValue?.asString())
        provider.shutdown()
    }

    @Test
    fun `drops battery and free storage but keeps free heap`() {
        val battery = AttributeKey.doubleKey("battery.percent")
        val storage = AttributeKey.longKey("storage.free")
        val heap = AttributeKey.longKey("heap.free")

        val captured = captureRecord {
            setEventName("app.crash")
            setAttribute(battery, 90.0)
            setAttribute(storage, 48_992_653_312L)
            setAttribute(heap, 49_210_424L)
            setAttribute(threadKey, "main")
        }
        val scrubbed = ScrubbingLogRecordData(captured)

        assertNull(scrubbed.attributes.get(battery))
        assertNull(scrubbed.attributes.get(storage))
        assertEquals(49_210_424L, scrubbed.attributes.get(heap))
        assertEquals("main", scrubbed.attributes.get(threadKey))
        assertEquals(2, scrubbed.totalAttributeCount)
    }

    private fun captureRecord(configure: LogRecordBuilder.() -> Unit): LogRecordData {
        val captured = mutableListOf<LogRecordData>()
        val provider = SdkLoggerProvider
            .builder()
            .addLogRecordProcessor(
                object : LogRecordProcessor {
                    override fun onEmit(context: Context, logRecord: ReadWriteLogRecord) {
                        captured += logRecord.toLogRecordData()
                    }

                    override fun forceFlush(): CompletableResultCode =
                        CompletableResultCode.ofSuccess()

                    override fun shutdown(): CompletableResultCode =
                        CompletableResultCode.ofSuccess()
                },
            )
            .build()

        provider.get("test").logRecordBuilder().apply(configure).emit()
        provider.shutdown()
        return captured.single()
    }

    private fun Random.secret(): String = buildString {
        repeat(8) { append(SECRET_ALPHABET[nextInt(SECRET_ALPHABET.length)]) }
    }

    private fun Random.prefix(): String = PREFIXES.random(this)

    private fun Random.suffix(): String = SUFFIXES.random(this)

    private companion object {
        const val SECRET_ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz"
        val PREFIXES = listOf(
            "",
            "Caused by: java.lang.IllegalStateException: ",
            "java.io.IOException: ",
            "failed to open ",
        )
        val SUFFIXES = listOf("", ".", " after 3 retries", "\n\tat com.example.Player.open(Player.kt:1)")
    }
}
