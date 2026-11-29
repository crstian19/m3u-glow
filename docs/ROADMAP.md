# M3U Glow roadmap

Work needed to take M3U Glow from a local fork to a published app. Each phase lands as its
own branch and pull request, with tests, in the order below. Tick items as they merge.

Status on 2026-11-26: fixes (`fix/fork-fixes`) and rebrand (`feat/rebrand-m3u-glow`) are
committed locally. Nothing is pushed yet.

## Phase 0 — Repository

- [ ] Create `crstian19/m3u-glow` on GitHub (links in the app and README already point there).
- [ ] Push `fix/fork-fixes` and `feat/rebrand-m3u-glow`, open one PR each, run `/code-review` first.
- [x] CI: remove the Telegram upload step in `.github/workflows/android.yml` (it posts to the
      upstream channel with `BOT_TOKEN`, `CHAT_ID`, `API_ID`, `API_HASH`).
- [x] CI: point nightly/release links at the new repo, and run the workflows on `main`.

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

**Codec packs: decided — bundle them.** Release APKs used to strip FFmpeg and download it at
runtime from the archived `oxyroid/M3UAndroid` repo. That system (native-load plugin, codec
pack screen, `native-packs/`) is removed; FFmpeg ships inside the APK, and
`testing/bin/verify-release-codecs.sh` (run in CI) fails if a release APK lacks it. This also
keeps the app eligible for F-Droid, which rejects apps that download code.

- [x] Media3 1.9.1 → 1.11.1 together with `nextLib` 1.9.1-0.10.1 → 1.11.1-0.19.0
      (`MediaExtractorCompat` moved to the new `media3-inspector` module).
- [ ] Test playback by hand in a release build: live channels, VOD, PiP, casting and the TV
      player.
- [x] Clean up the Material3 1.5 deprecation warnings. Left on purpose:
      `rememberModalBottomSheetState` (8 sheets) and the TV extension secret field, which
      still uses `BasicTextField` with `PasswordVisualTransformation` for its D-pad handling.

## Phase 2 — Target Android 16 (required by Google Play)

Done on `feat/target-sdk-36`: both apps target API 36.

- [x] `foregroundServiceType="dataSync"` on WorkManager's `SystemForegroundService` (data
      module manifest) and typed `ForegroundInfo` in the refresh, backup and restore workers,
      guarded by `DataSyncForegroundTest`.
- [x] Edge-to-edge (`enableEdgeToEdge()` in every activity) and predictive back
      (`OnBackPressedDispatcher`/`BackHandler` everywhere) were already in place.
- [x] Wi-Fi marked optional on TV (Ethernet boxes). `requestLegacyExternalStorage` was dropped
      here by mistake and restored in phase 4: Android 10 still needs it to save pictures.
- [x] `lintRelease` passes for both apps (Compose 1.13 resource/locale checks fixed).
- [ ] Test by hand on Android 14, 15 and 16: playlist refresh notification, backup and
      restore, status/navigation bar insets on every screen, back gesture, TV remote back key.
- [ ] Android 16 ignores orientation locks on large screens (≥600dp): check the player on a
      tablet/foldable.
- [x] Pre-existing bug, fixed: the "Retry" action on the playlist refresh error notification uses an
      empty `Intent()` and does nothing (`SubscriptionWorker.retryAction`). Now a non-exported
      `SubscriptionRetryReceiver` enqueues the same input again (`SubscriptionRetryTest`).
- [ ] Optional: PiP auto-enter (`setAutoEnterEnabled`) as lint recommends for API 31+.

## Phase 3 — Release signing and builds

- [ ] Create an upload/release keystore, keep it out of the repo (password manager + GitHub
      secrets). The Gradle side is ready: `release` builds use the upload key when
      `M3U_GLOW_KEYSTORE_PATH`, `M3U_GLOW_KEYSTORE_PASSWORD`, `M3U_GLOW_KEY_ALIAS` and
      `M3U_GLOW_KEY_PASSWORD` are set (`releaseSigning` in `buildSrc`, tests in
      `buildSrc/src/test`).
- [x] `release` build type: use that signing config instead of the debug key (both apps). One
      shared policy in the root `build.gradle.kts`; without the variables it still falls back to
      the debug key so local release builds work.
- [x] CI builds signed release APKs on tags and attaches them to GitHub Releases
      (`.github/workflows/release.yml`); releaser-pleaser owns the version, the tag and the
      changelog (`.github/workflows/releaser-pleaser.yml`).
- [ ] Publish per-ABI APKs next to the universal one: with FFmpeg bundled the universal
      release APK is ~70 MB (~55 MB of it native code for 4 ABIs); an arm64-only APK is
      ~28 MB. ABI splits exist but only turn on for `richCodec` task names. Google Play gets
      an AAB, which it splits per device by itself.
- [x] Reset the version for M3U Glow: both apps read `appVersionName` (1.0.0) from the line marked
      with `x-releaser-pleaser-version` in the root `build.gradle.kts`, which releaser-pleaser
      rewrites; `versionCode` is major * 10000 + minor * 100 + patch (10000), above the inherited
      145, so test installs update in place. Published APKs are `m3u-glow-<version>.apk` and
      `m3u-glow-tv-<version>.apk`. Test: `AppVersionTest`.
- [ ] With per-ABI APKs, give each ABI its own versionCode (e.g. code * 10 + ABI index).
- [x] Note for testers: debug builds must be uninstalled once before installing a signed release
      (`docs/releasing.md`).

## Phase 4 — Larger dependency changes (one PR each)

Done on stacked branches `refactor/coil-3` → `refactor/haze-2` → `refactor/drop-accompanist`
→ `chore/drop-wire`.

- [x] **Coil 2.7 → 3.6.3**: `coil3` package, `coil-network-okhttp` added (Coil 3 has no network
      loading on its own; `CoilNetworkFetcherTest` guards it, and the release APKs were checked
      to still create the network fetcher after R8).
- [x] **Haze removed** instead of upgraded: screens registered `hazeSource` but nothing drew a
      `hazeEffect` since the upstream redesign.
- [x] **Accompanist permissions replaced** by a small `RuntimePermission` helper on the Activity
      result API; decision logic covered by `PermissionActionTest`.
- [x] **Wire removed** instead of upgraded: no module applied the plugin or used the runtime;
      the extension protocol is JSON with kotlinx.serialization.
- [x] Restored `requestLegacyExternalStorage` (`ManifestStorageTest`).
- [ ] Manual checks: channel logos, covers and the blurred "For you" header load on phone and
      TV; "Save picture" on Android 10 and 13+; notification permission prompt on refresh;
      programme reminder.
- [ ] Regenerate baseline profiles on a device (they still list Haze classes; harmless).

## Phase 5 — Security and quality checks before publishing

- [x] LAN remote-control server (`fix/remote-server-security`). Before: no authentication,
      the 6-digit pin was broadcast in plain mDNS TXT records and never checked, and CORS
      allowed any origin, so any LAN device (or a web page opened on the LAN) could add
      playlists and press D-pad keys on the TV. Now: the pin stays on screen, `POST /pair`
      trades it for a random bearer token, every other route and the WebSocket require it,
      the pin is single use and rotates after 5 wrong guesses, CORS is gone.
      Tests: `PairingAuthorityTest`, `TvServerModuleTest`.
- [x] Rotating the pin did not slow a guesser (same odds every guess), so a LAN device could
      pair within minutes. After 5 wrong pins every attempt is now refused for 30 s, doubling
      up to 15 min; a successful pairing resets it. Test: `PairingAuthorityTest`.
- [ ] Known limits of the LAN protocol: plain HTTP, so a LAN sniffer can read the token and
      Xtream credentials sent to the TV; tokens live in memory (re-pair after the TV app
      restarts); a LAN device can keep the TV locked out of pairing by sending wrong pins.
- [ ] The phone sends the pin to the first `_m3u-server._tcp` service that answers and never
      checks it is the real TV, so a rogue LAN device can take the pin or receive pushed
      playlists (Xtream credentials). Fix: the TV proves it knows the pin (HMAC of a phone
      nonce, or a PAKE), and the phone shows the TV name before sending anything.
- [x] **TLS verification was off app-wide** (trust-all `X509TrustManager`, any hostname)
      for playlists, Xtream, EPG and playback. Fixed on `fix/tls-verification`: certificates
      are verified by default; a per-playlist "Allow invalid certificates" switch (DB v27,
      `allow_insecure_tls`) relaxes only that playlist's hosts, and the player follows the
      channel's playlist. Tests: `InsecureTlsTest` (self-signed HTTPS server),
      `Migration26To27Test` (device).
- [x] The switch only existed for saved playlists, but a new playlist is downloaded before it
      is saved, so a self-signed server could never be added (phone or TV). The add form now
      has the switch; the worker relaxes that host only during the download
      (`InsecureTlsHosts.allowingWhile`) and saves the flag on the playlists it creates. The
      phone sends `allow_insecure_tls` with `/playlists/subscribe`, which covers the TV.
      Still no TV screen to change it later for an existing playlist.
- [x] Review fixes on the switch: EPG links from a playlist's `url-tvg` header no longer join
      the bypass (the header can be forged when the playlist itself is unverified); HTTPS
      Xtream playlists keep the switch (the worker flagged URLs rebuilt with `http`, not the
      saved ones); the player reads the switch from the playback it started, not from a
      lagging flow; plain `rtsp://` no longer gets a TLS socket.
- [ ] Cancelling a request to an opted-in host does not cancel the inner call
      `InsecureTlsRouting` makes on the insecure client, and the insecure client follows
      redirects to other hosts without checks.
- [ ] `channel_media_info` rows are only removed with their playlist; prune rows whose channel
      left the playlist after a refresh.
- [ ] Install an emulator (AVD) and run the androidTest suites at least once, including
      `SubscriptionWorkerSchedulingTest`.
- [ ] Keep `usesCleartextTraffic="true"` (many IPTV streams are plain HTTP); document why.

## Crash reports (OpenTelemetry)

Branch `feat/crash-reports-otel`. Replaces ACRA. Decision record: `docs/decisions/crash-reports.md`.

- [x] Phone and TV depend on the OpenTelemetry Android RUM `core` and the `crash`
      instrumentation only; no session, activity, network, ANR, slow-render, metrics or traces.
- [x] Opt-in "send crash reports" switch on both apps, off by default and hidden when the build
      has no `-PcrashReportEndpoint=...`; the SDK is not created while it is off.
- [x] Device-side scrubbing of URLs and credential parameters, 16 KB value cap, with
      property-style tests. The collector repeats the rules.
- [x] Debug-only crash trigger whose message carries a fake Xtream URL.
- [x] Local collector + VictoriaLogs stack in `testing/crash-otel/`.
- [ ] Deploy the collector and a dedicated VictoriaLogs in the cluster, expose only `/v1/logs`,
      add the Cloudflare per-IP rate limit and keep the 256 KB body cap.
- [ ] Keep each release's `mapping.txt` with its APK; release stack traces are unreadable
      without it.

### Privacy

The privacy policy must mention crash reports: what is sent (exception type, message and stack
trace; thread id and name; free heap bytes; app version; device model and OS version; the
telemetry SDK, scope and severity fields), that the battery percentage and free storage are
removed before sending, that it is off unless the user turns it on, that URLs and credentials are
stripped on the device before sending, and that turning it off again takes effect on the next app
start. This section is the input for that text. The same permission is read from the DataStore
key `crash-reports`, so the text should name the setting as it appears in the app: "send crash
reports".

## Material 3 Expressive with Material You (phone)

Branch `feat/material3-expressive`.

- [x] `MaterialExpressiveTheme` with `MotionScheme.expressive()`.
- [x] Material You (dynamic colors) on by default; Android 11 and older use the brand seed.
- [x] Non-visual deprecations: `AppBarWithSearch`, tooltip position provider, `LocalClipboard`
      (the copied playlist URL is marked sensitive: Xtream URLs carry credentials). The remote
      D-pad arrows stay non-mirrored on purpose.
- [x] Visual pass started on a real phone (Mi 9T, Android 15, screenshots in
      `~/Dev/m3uandroid/screens/{before,after}`): settings root, optional features, appearance,
      playlist management, EPG and hidden lists and the channel action sheet use segmented
      list items; switches show a check mark; area loaders use `LoadingIndicator`; channel
      cards sit above the list background with a TV placeholder for missing logos.
- [x] Second round: playlist updates and connection sections, source picker, EPG sources of a
      playlist, sort sheet, extensions toggle, favourites and home cards. The TLS switch turns
      the row red when on.
- [x] Fixed: screen actions (Sort, Add playlist) were unreachable on phones because the search
      bar's "more" icon had no action (`ScreenActionsReachableTest`); favourites cards had no
      end margin; segmented rows lost `Role.Button` (caught by `SubscriptionSourceSelectionTest`).
- [x] Phone UI tests run on a Mi 9T: 20 of 32 pass. Of the rest, 8 need
      `testing/bin/run-smartphone-provider-ui-matrix.sh` (emulator: it changes display size,
      density, font scale and RTL), `MockServerSmokeTest` needs the emulator host 10.0.2.2,
      `FloatingNavigationBehaviorTest` expects a taller landscape screen than this phone has,
      and `ExternalProviderEndToEndTest` timed out on the broker (to look at).
- [x] Third round, checked against the mock server (`./gradlew :testing:mock-server:run`,
      `adb reverse tcp:8080 tcp:8080`, Xtream user and password `m3u`): Xtream panel with a
      localized account date, track sheet with readable labels ("H.264 · 1.9 Mbps" instead of
      four identical "video/avc"), cast sheet and episode list as segmented groups, search
      placeholder kept on one line next to screen actions (Sort and Refresh now show on Xtream
      lists too).
- [x] `MockServerSmokeTest` passes on a phone with `adb reverse tcp:8080 tcp:8080` and
      `-Pm3uMockServerUrl=http://127.0.0.1:8080`.
- [x] Fourth round: app palettes come from `DynamicScheme` (tonal spot, as Material You does)
      instead of the deprecated `Scheme`; password and secret fields use the state-based
      secure field with a show/hide button; every Material button morphs while pressed
      (`ButtonShapesTest` keeps new ones in line); installed extension plugins are segmented
      cards (checked with `:testing:extension-reference` installed on the phone).
- [ ] Still to do: the other text fields still use the `String` API (fine, not deprecated);
      `rememberModalBottomSheetState` stays on purpose; run the UI matrix script on an
      emulator.
- [x] Codec badge on the TV app (channel cards; `ChannelCardCodecBadgeTest`).

## Next: user experience (from tablet testing, 2026-11-29)

Found while using the app on a Xiaomi Pad 5 (Android 16) with a large real playlist.

- [ ] **Icons**: refresh the in-app icons (navigation, settings, player controls) so they
      match the M3U Glow look instead of the upstream set.
- [ ] **Frame rate**: the app feels slow. Measure before changing anything:
  - JankStats or the frame timing in a Macrobenchmark on the tablet;
  - scrolling Home, the channel lists and Settings with a large playlist.

  Then fix the worst screens (`jetpack-compose-performance`).
- [ ] **Casting**: check DLNA end to end against a real renderer (TV or Kodi). Chromecast
      needs the Google Cast SDK (Play services), which conflicts with F-Droid. Decide between
      a separate Play-only flavour and skipping it.
- [ ] **Picture-in-picture**: when the player goes to PiP, the app behind it should return to
      Home instead of staying on the player screen, so the user can keep browsing while
      watching.
- [ ] **Player**: review and improve the player experience:
  - controls and gestures;
  - track and subtitle selection;
  - aspect ratio and zoom;
  - buffering and error states;
  - resume.

  Start with an audit (`playback-pipeline-audit`, `media-playback-footguns`).
- [ ] **Tablet layout**: use the width of large screens instead of phone layouts:
  - grid columns that adapt to the width;
  - list and detail side by side where it fits;
  - reading widths instead of narrow centred columns;
  - the search field no longer a small island.

  Use the `adaptive` skill, with screenshots in portrait and landscape.
- [ ] **Interface size on TV**: the phone app has Small to Extra large (#14). Decide whether the
      TV app needs the same.
- [ ] **"Compact Dimension" setting**: check whether it overlaps with the new interface size,
      and merge or remove it.
- [ ] **Atomic playlist refresh**: imports now commit in batches (#13), so a refresh that is
      interrupted while saving leaves a partial playlist until the next refresh. Write to a
      shadow playlist and swap it in at the end.
- [ ] **Import progress follow-ups** (#15):
  - let the user dismiss a failed import shown on a playlist row;
  - make the Home empty-state button open the add form directly;
  - give the provider refresh notification the same step texts.

## Phase 6 — Publishing

Order: GitHub Releases → IzzyOnDroid → F-Droid → Google Play (optional).

- [ ] **GitHub Releases**: needs Phase 0 and 3 (repo + release signing).
- [ ] **IzzyOnDroid**: ships our signed APKs from GitHub Releases; request inclusion on their
      tracker. No identity or address needed.
- [ ] **F-Droid**: builds from source and checks everything is free software. In our favour:
      no Google Play Services/Firebase, GPL-3.0, no runtime code download. Possible blockers:
      prebuilt FFmpeg inside `nextlib` (may need building from source) and the RTMP client
      from JitPack (may need a source build or an F-Droid flavour without RTMP).
- [ ] **Google Play** (optional, only after Phase 2 and 3):
  - One-time $25 developer account, identity verified privately with Google.
  - New personal accounts must run a closed test with 12+ testers opted in for 14
    consecutive days before production access.
  - IPTV policy risk: state that no content is included, no paid channels in screenshots,
    no "free TV" wording. Rejection or later removal is still possible.
- [ ] **Android developer verification** (Google, global rollout planned for 2027): even
      outside Play, register in the Android Developer Console (ID kept private by Google) and
      register `me.crstian.m3uglow` / `me.crstian.m3uglow.tv`, or certified devices will
      refuse to install the app.

### Privacy rules for publishing

- Keep the app free: no paid version, no in-app purchases, no ads. Monetising on Play makes
  the legal name and address public.
- In the EU Digital Services Act question on Play, declare **not a trader**.
- Use a brand developer name and a dedicated contact email alias, never the personal one.
- Donations, if any, only through external links (GitHub Sponsors, Ko-fi).
- Store assets: the icon (512x512) and the feature graphic (1024x500) are in
  `fastlane/metadata/android/en-US/images/`; the TV banner ships as the app's launcher
  banner resources (`app/tv/src/main/res/mipmap-*/ic_launcher.png`).

### Google Play removal risk

- Play removes apps that facilitate unauthorised streaming. IPTV players without bundled
  content (TiviMate, IPTV Smarters, OTT Player…) stay listed for years; removals usually
  follow bundled lists/channels, links to sellers, paid channels or "free TV" in the listing,
  or a rights-holder complaint.
- Never ship playlists or channels (debug-only bootstrap stays debug-only), never link to
  list sellers, use neutral screenshots (own test streams, no sports/films/paid channels),
  and say "no content included" in the description.
- If removed: installed copies keep working, only Play updates stop. GitHub, IzzyOnDroid and
  F-Droid are not affected, so Play stays an extra, never the main channel.
- Repeated removals can terminate the developer account: use a **separate Google account only
  for Play**, unrelated to the personal Gmail, photos or phone.
- Android developer verification (2027) is identity-only per Google's announcement, not a
  content review; watch for policy changes.

## Done

- [x] Cherry-picked fork fixes (crashes, stuck refresh, EPG from playlist header).
- [x] Rebrand: name, application ids, extension permission, strings, credits, crash email.
- [x] Logo: `#` + glowing play (the icon in `fastlane/metadata/android/en-US/images/`).
- [x] Fixed the "recent channels" launcher shortcut.
