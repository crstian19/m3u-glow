# Crash reports with OpenTelemetry, local stack

Mirrors the planned cluster pipeline: an OpenTelemetry Collector receives OTLP/HTTP logs, keeps
only `app.crash` events from `m3u-glow` / `m3u-glow-tv`, scrubs URLs and credentials a second
time, and forwards to VictoriaLogs.

Images are pinned: `otel/opentelemetry-collector-contrib:0.166.0` and
`victoriametrics/victoria-logs:v1.55.0`.

## Run

```bash
cd testing/crash-otel
docker compose up -d
docker compose logs -f otel-collector   # wait for "Everything is ready"
```

## Point an Android device at it

```bash
adb reverse tcp:4318 tcp:4318
./gradlew :app:smartphone:installDebug -PcrashReportEndpoint=http://localhost:4318
```

Turn on Settings → "send crash reports", restart the app, then force a crash (debug builds only):

```bash
adb shell am broadcast -a me.crstian.m3uglow.debug.CRASH \
  -n me.crstian.m3uglow/.debug.DebugCrashReceiver
```

The exception message contains a fake Xtream URL with fake credentials, so a green run also
proves the scrubbing.

## Query the logs

```bash
curl -s http://localhost:9428/select/logsql/query -d 'query=*'
```

The stored fields are the log attributes (`exception.message`, `exception.stacktrace`,
`exception.type`, `thread.id`, `thread.name`) plus the stream fields `service.name` and
`service.version`.

## Stop

```bash
docker compose down
```
