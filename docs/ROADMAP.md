# M3U Glow roadmap

Work needed to take M3U Glow from a local fork to a published app. Each phase lands as its
own branch and pull request, with tests, in the order below. Tick items as they merge.

Status on 2026-11-26: fixes (`fix/fork-fixes`) and rebrand (`feat/rebrand-m3u-glow`) are
committed locally. Nothing is pushed yet.

## Phase 0 — Repository

- [ ] Create `crstian19/m3u-glow` on GitHub (links in the app and README already point there).
- [ ] Push `fix/fork-fixes` and `feat/rebrand-m3u-glow`, open one PR each, run `/code-review` first.
- [ ] CI: remove the Telegram upload step in `.github/workflows/android.yml` (it posts to the
      upstream channel with `BOT_TOKEN`, `CHAT_ID`, `API_ID`, `API_HASH`).
- [ ] CI: point nightly/release links at the new repo.

## Phase 1 — Safe dependency updates (low risk)

Done on `chore/deps-safe-updates` (everything in the table). Pending: manual smoke test on a
phone and TV, especially the player seek bar (ported to `SliderState`) and phone↔TV remote
control (Ktor/Netty 4.2).

| Dependency | From | To |
|---|---|---|
| Gradle wrapper | 9.3.1 | 9.9.2 |
| Android Gradle Plugin | 9.1.1 | 9.5.3 |
| Kotlin | 2.4.10 | 2.4.21 |
| KSP | 2.3.10 | 2.3.14 |
| Compose BOM | 2026.06.01 | 2026.11.01 |
| material3-adaptive | 1.2.0 | 1.3.0 |
| androidx core / activity / appcompat | 1.17.0 / 1.12.3 / 1.7.1 | 1.19.1 / 1.13.0 / 1.8.0 |
| lifecycle / navigation / paging | 2.10.0 / 2.9.7 / 3.4.0 | 2.11.1 / 2.10.2 / 3.5.3 |
| room / work / hilt | 2.8.4 / 2.11.1 / 1.3.0 | 2.8.5 / 2.12.0 / 1.4.0 |
| androidx.tv | 1.1.0-alpha01 | 1.1.0 (first stable) |
| glance | 1.1.1 | 1.2.0 |
| constraintlayout-compose | 1.1.1 | 1.1.2 |
| benchmark | 1.5.0-alpha07 | 1.5.0 |
| uiautomator | 2.3.0 | 2.4.1 |
| material (views) | 1.13.0 | 1.14.0 |
| dagger | 2.59.2 | 2.60.1 |
| okhttp | 5.3.2 | 5.5.1 |
| kotlinx-coroutines / serialization / datetime | 1.10.2 / 1.10.0 / 0.7.1 | 1.11.0 / 1.13.0 / 0.8.0 |
| ktor-server | 3.4.0 | 3.6.2 |
| kotlinpoet | 2.2.0 | 2.4.0 |
| acra | 5.13.1 | 5.14.2 |
| chucker | 4.3.0 | 4.4.0 |
| backdrop | 2.0.0 | 2.0.1 |
| slf4j / snakeyaml | 2.0.17 / 2.3 | 2.0.20 / 2.7 |

**Media3 is blocked on the codec packs (see below).** Media3 1.9.1 → 1.11.1 must move together
with `nextLib` 1.9.1-0.10.1 → 1.11.1-0.19.0, and release builds download the FFmpeg codec
libraries for that `nextLib` version at runtime (see "Codec packs").

### Codec packs (decide before Media3 and before publishing)

Release APKs strip the FFmpeg libraries (`nextlib-media3ext`, `nextlib-mediainfo`) and download
them on first use from `native-load.yml` → `distribution.repository: oxyroid/M3UAndroid`, ref
`master`, folder `native-packs/`. Downloads are pinned by SHA-256 in `BuildConfig`, so they are
safe, but they depend on an archived repository we do not control, and a new `nextLib` version
would not exist there (FFmpeg formats would stop playing in release builds; debug builds bundle
the libraries and keep working).

- [ ] Decide: keep runtime packs from `crstian19/m3u-glow` (point `distribution.repository` at it
      and commit regenerated packs), or bundle the libraries in the APK (bigger APK, no runtime
      download). F-Droid does not accept apps that download executable code, so bundling is
      needed there anyway.
- [ ] Then bump Media3 + `nextLib`, regenerate packs with
      `./gradlew :app:smartphone:generateReleaseNativePacks`, update `pack.id`/`artifacts` in
      `native-load.yml`, and test playback in a release build: live channels, VOD, PiP,
      casting and the TV player. Follow `docs/ai/playbooks/playback-pipeline.md`.

## Phase 2 — Target Android 16 (required by Google Play)

`targetSdk` is 33 in both apps. Play requires 35 since Aug 2025 and 36 since Aug 2026.

- [ ] Declare `foregroundServiceType="dataSync"` for WorkManager's `SystemForegroundService`
      (merge entry in both manifests). Without it, every foreground worker (playlist refresh,
      backup, restore) crashes on Android 14+ with `MissingForegroundServiceTypeException`.
      Add a test that checks the merged manifest.
- [ ] Check every `setForeground` / `ForegroundInfo` passes a matching service type.
- [ ] Android 15 edge-to-edge is enforced: check status/navigation bar insets on every phone
      screen (player, playlist, settings, dialogs) on a real device.
- [ ] Predictive back gesture: check navigation and the player.
- [ ] Drop `requestLegacyExternalStorage` (ignored from targetSdk 30).
- [ ] Raise `targetSdk` to 36 in `app/smartphone` and `app/tv`; test on Android 14, 15 and 16.

## Phase 3 — Release signing and builds

- [ ] Create an upload/release keystore, keep it out of the repo (password manager + GitHub
      secrets).
- [ ] `release` build type: use that signing config instead of the debug key (both apps).
- [ ] CI builds signed release APKs on tags and attaches them to GitHub Releases.
- [ ] Reset `versionCode`/`versionName` for M3U Glow (e.g. 1.0.0) and keep phone and TV in step.
- [ ] Note for testers: debug builds must be uninstalled once before installing a signed release.

## Phase 4 — Larger dependency changes (one PR each)

- [ ] **Coil 2.7 → 3.6** (new artifact `io.coil-kt.coil3`, new API; image loading everywhere).
- [ ] **Haze 1.7 → 2.1** (blur/glass effect, API changes).
- [ ] **Wire 5.5 → 7.2** (protobuf for the extension protocol; compatibility-sensitive, see
      `docs/ai/playbooks/extension-system.md`).
- [ ] **Remove Accompanist permissions** (deprecated) in favour of the platform/Activity APIs.

## Phase 5 — Security and quality checks before publishing

- [ ] `/security-review` of the LAN remote-control server (Ktor, NSD pairing between phone and
      TV): authentication, what it exposes, what it accepts.
- [ ] Crash reports: set `crashReportEmail` (Gradle property) or leave them off.
- [ ] Install an emulator (AVD) and run the androidTest suites at least once, including
      `SubscriptionWorkerSchedulingTest`.
- [ ] Keep `usesCleartextTraffic="true"` (many IPTV streams are plain HTTP); document why.

## Phase 6 — Publishing

- [ ] GitHub Releases first.
- [ ] IzzyOnDroid and/or F-Droid (GPL-3.0 fits; check for non-free dependencies first).
- [ ] Google Play only after Phase 2 and 3; expect extra review for IPTV apps (state clearly
      that no content is included).
- [ ] Store assets are ready in `branding/` (icon-512, feature graphic, TV banner).

## Done

- [x] Cherry-picked fork fixes (crashes, stuck refresh, EPG from playlist header).
- [x] Rebrand: name, application ids, extension permission, strings, credits, crash email.
- [x] Logo: `#` + glowing play, generated from `branding/mark.py`.
- [x] Fixed the "recent channels" launcher shortcut.
