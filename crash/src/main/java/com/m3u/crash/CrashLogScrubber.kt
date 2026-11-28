package com.m3u.crash

/**
 * Removes credentials and other sensitive free text from crash telemetry before it leaves the
 * device.
 *
 * Playlist and Xtream URLs carry credentials in several shapes, for example
 * `http://host:8080/get.php?username=U&password=P`, `http://host/live/U/P/123.ts` and
 * `https://user:pass@host/`. Stack traces routinely embed those URLs in exception messages.
 *
 * The rules are intentionally broad: any `scheme://...` token becomes [URL_PLACEHOLDER], the two
 * credential segments that follow `live`, `movie`, `series` or `timeshift` become
 * [REDACTED_PLACEHOLDER] (Xtream paths often arrive without a scheme), and any `user`, `username`,
 * `pass`, `password`, `token`, `key` or `auth` parameter loses its value. Over-redacting is
 * acceptable; leaking a credential is not.
 */
object CrashLogScrubber {
    /** Values longer than this are truncated. 16 KB is the limit documented for crash payloads. */
    const val MAX_VALUE_LENGTH: Int = 16 * 1024

    const val URL_PLACEHOLDER: String = "<url>"
    const val REDACTED_PLACEHOLDER: String = "<redacted>"
    const val TRUNCATED_SUFFIX: String = "\n...[truncated]"

    private val schemeUrl = Regex(
        pattern = """(?i)\b[a-z][a-z0-9+.\-]*://[^\s"'`<>\\]+""",
    )

    // Xtream path credentials without a scheme, for example `/live/USER/PASS/1.ts` or
    // `host.example:8080/movie/USER/PASS/1.mkv`. Only the two credential segments are replaced;
    // the host and the rest of the path stay readable.
    private val xtreamPath = Regex(
        pattern = """(?i)(?<![a-z0-9])(live|movie|series|timeshift)/[^/?#&\s"'`<>]+/[^/?#&\s"'`<>]+""",
    )

    private val credentialParameter = Regex(
        pattern = """(?i)(?<![a-z0-9])(username|password|token|auth|user|pass|key)=[^&\s"'`<>]*""",
    )

    private val trailingPunctuation = Regex("""[.,;:!?]+$""")

    fun scrub(value: String?): String? {
        if (value == null) return null
        if (value.isEmpty()) return value

        val withoutUrls = schemeUrl.replace(value) { match ->
            URL_PLACEHOLDER + trailingPunctuation.find(match.value)?.value.orEmpty()
        }
        val withoutXtreamPaths = xtreamPath.replace(withoutUrls) { match ->
            "${match.groupValues[1]}/$REDACTED_PLACEHOLDER/$REDACTED_PLACEHOLDER"
        }
        val withoutCredentials = credentialParameter.replace(withoutXtreamPaths) { match ->
            "${match.groupValues[1]}=$REDACTED_PLACEHOLDER"
        }
        return truncate(withoutCredentials)
    }

    private fun truncate(value: String): String {
        if (value.length <= MAX_VALUE_LENGTH) return value
        return value.take(MAX_VALUE_LENGTH) + TRUNCATED_SUFFIX
    }
}
