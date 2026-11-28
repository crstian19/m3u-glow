# Crash reports over OpenTelemetry

Status: accepted (step 1, app side). Server side pending.

## Context

The fork inherited ACRA with a mail sender: a crash produced a notification, the user had to
attach the report by hand, and nothing arrived unless a maintainer address was compiled in. We
want crash reports that are opt-in, scrubbed on the device and readable without asking the user
to send an email.

## Decision

Send crash reports as OpenTelemetry log records over OTLP/HTTP, from the official OpenTelemetry
Android SDK (RUM `core` plus the `crash` instrumentation only), and run a small OpenTelemetry
Collector in front of VictoriaLogs.

### Why not the alternatives

- **ACRA** (what we remove): report delivery is a solved problem, but the mail/notification path
  needs a human in the middle, and ACRA has no notion of a structured log pipeline. Keeping it
  would mean maintaining a second crash handler next to the OTel one.
- **Crashlytics**: needs Firebase, Google Play services and a Google account; adds a vendor
  dependency and a console we do not control. The plan is a self-hosted homelab, so this is out.
- **GlitchTip / Sentry**: a good fit for grouping, but it is another service to run, another
  SDK, and its own DSN-based protocol. OpenTelemetry is already the wire format we want for the
  rest of the homelab (logs and metrics), and the collector lets us drop, scrub and route later
  without touching the app.
- **A custom HTTP endpoint**: zero dependencies, but we would write the batching, retry, disk
  buffering and schema ourselves.

OpenTelemetry also keeps the app side boring: the crash instrumentation is maintained upstream,
and the collector config mirrors what a cluster deployment will use.

## What is sent

One log record per crash, named `app.crash`, with the semantic-convention attributes:

| Field | Example |
|---|---|
| `event_name` (OTLP field) | `app.crash` |
| `exception.type` | `java.lang.IllegalStateException` |
| `exception.message` | `deliberate debug crash: <url>` |
| `exception.stacktrace` | the top ~1000 frames |
| `thread.id`, `thread.name` | `1`, `main` |
| `heap.free` | `49210424` (bytes) |
| resource `service.name` | `m3u-glow` or `m3u-glow-tv` |
| resource `service.version` | the version name |
| resource `device.model.identifier` | `Mi 9T` |
| resource `os.version` | `15` |

The SDK always adds `telemetry.sdk.*`, `scope.*` and `severity_*` fields to the record. The crash
instrumentation's `RuntimeDetailsExtractor` also adds `battery.percent` and `storage.free`; the
exporter drops both before export (the instrumentation only exposes `addAttributesExtractor`, no
way to remove its built-ins), because they do not help to debug and the exact free bytes are
unnecessary. `heap.free` stays for out-of-memory reports. The collector deletes the two dropped
keys again.

The SDK's default resource is not used: it would add `app.installation.id`, a per-install UUID.
No user, account, playlist or install identifier is sent. Sessions, network attributes, screen
attributes, traces and metrics are disabled in `OtelRumConfig`, so the only producer of telemetry
is the crash instrumentation.

## Scrubbing

Playlist and Xtream URLs carry credentials in several shapes
(`?username=&password=`, `/live/U/P/1.ts`, `https://user:pass@host/`, `?token=`). Two layers:

1. **On the device**, before anything is handed to the exporter: every `scheme://...` token
   becomes `<url>`, the two path segments after `live|movie|series|timeshift` become
   `<redacted>` (Xtream paths often arrive without a scheme, for example
   `host:8080/live/USER/PASS/1.ts`), and any parameter whose name contains one of the credential
   words `user`, `pass`, `token`, `key`, `auth` or `secret` loses its value. That covers the
   common spellings (`api_key`, `apiKey`, `authorization`, `authToken`, `auth_token`,
   `access_token`, `refresh_token`, `client_secret`, `X-Auth-Token`), at the cost of redacting
   innocent names that happen to contain a word. Values longer than 16 KB are truncated.
   Implemented as a `LogRecordExporter` wrapper (`ScrubbingLogRecordExporter`) because the batch
   processor snapshots records before later log processors run; the exporter is the last hook
   that sees plain strings.
2. **In the collector**, the same three rules run again (`transform` processor), over the log
   body and every string attribute value, not only `exception.message` and
   `exception.stacktrace`: `replace_all_patterns(log.attributes, "value", ...)` and
   `replace_pattern(log.body.string, ...)`, so a tampered client or a future producer cannot
   bypass them.

Tests: `CrashLogScrubberTest` generates a thousand URLs and messages with credentials in every
supported shape and asserts that no generated secret survives; `CrashReportsTest` covers the
bounded start-up read (`crash/src/test`).

## Opt-in

The setting ("send crash reports") is off by default, on the phone under Settings → app info and
on the TV settings screen. It is hidden when the build has no `crashReportEndpoint` Gradle
property. When it is off, the SDK is not created: no handler, thread or exporter exists. The
value is read once at start-up, so a change applies on the next app start (the description says
so).

The handler is installed on the first line of `Application.onCreate`, **before**
`super.onCreate()`, so a crash during Hilt initialisation or the start-up work (WorkManager
enqueues, extension bootstrap) is reported too. `installIfEnabled` reads the DataStore through
the `context.settings` extension and needs nothing that Hilt injects. The read is bounded with
`withTimeout(2_000)`: a DataStore that does not answer in time counts as "off", so it cannot
keep the app from starting.

The endpoint comes from `-PcrashReportEndpoint=https://crash.example.com` (logical logs go to
`<endpoint>/v1/logs`). No real endpoint is committed.

## Planned server pipeline

```
app (OTLP/HTTP) -> /v1/logs on Cloudflare -> collector
  receivers: otlp (http only, :4318, max_request_body_size: 256 KB)
  processors: memory_limiter -> filter (only app.crash from the two service names)
              -> transform (scrub) -> batch
  exporters: otlphttp to a dedicated VictoriaLogs
```

- Dedicated VictoriaLogs instance (own retention and storage), not shared with other apps.
- Public route exposes `/v1/logs` only; the collector's own metrics/health stay private.
- Per-IP rate limit at Cloudflare, plus the 256 KB body cap on the receiver.
- VictoriaLogs stream fields: `service.name,service.version`; message field:
  `exception.message`.
- R8 renames frames in release builds, so reading a release stack trace needs that release's
  `mapping.txt` (kept with the release artifacts, not in the repo).

Same pipeline locally: `testing/crash-otel/` runs the collector and VictoriaLogs in Docker with
pinned images.

## Open risks

- **Anyone can send fake crashes.** The endpoint is public by design; a filter and a rate limit
  keep the volume sane, but there is no authentication. Treat the store as untrusted input.
- **Stack traces need the mapping file.** Without `mapping.txt` for the exact release, obfuscated
  frames are unreadable; keep one per release.
- **A scrubber is a heuristic.** A credential in an unusual shape (a path that does not start
  with `live`, `movie`, `series` or `timeshift`, or a non-string attribute value) is not covered.
  The collector repeats the same rules, so the limit is shared. Extend both together.
- **The setting is read synchronously at start-up** with `runBlocking` on the DataStore, only
  when an endpoint is configured and only once, on the first line of `onCreate`. That is an
  accepted cost: a single small preferences file, which the app reads right after anyway. The
  read gives up after 2 s; a failure or a timeout counts as "off".
- **No delivery guarantee.** A crash flushes the batch processor on the crashing thread (10 s
  timeout from the SDK) before the process dies; if the network is down, that report is lost.
  Disk buffering is available in the SDK but not enabled yet.
