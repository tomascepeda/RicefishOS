# RicefishOS — 0.30.0-dev
Experimental stock-based firmware project for TicWatch E3 (ricefish). **Not a flashable ROM.** No proprietary firmware distributed.

## New in 0.30
- Capability-gated Wear Health Services sleep transitions and possible-fall notifications, manual timed cycling/strength sessions, subjective wellbeing diary. Android 11 minimum. Consolidates prior integration changes.
- Opt-in daily step tracking and periodic heart-rate sampling in a bounded foreground session; movement-based workout suggestions, daily step ring without duplicate session counts, manual sleep diary, and sensor/SpO2 capability inventory. Partial coverage, no automatic sleep stages or validated oxygen reading. See [daily health](docs/daily-health.md).
- Foreground Apple Media Service client on a selected bonded iPhone: player, title, artist, album, duration, playback state, estimated progress and volume; controls gated by advertised supported commands. Bounded recovery for truncated attributes and reconnect; legacy HID/manual metadata remain available. No artwork, audio stream or guaranteed app support. See [AMS](docs/apple-media-service.md).
- Advertised ANCS notification actions across categories, native HFP capability diagnostics, and user-approved batch HealthKit import of up to ten recent records with encrypted UUID receipts after saving. No arbitrary replies, call audio implementation, or background health synchronization. See [iPhone integration](docs/iphone-integration.md).
- User-started ANCS background link with bounded retry backoff, Bluetooth state recovery and bond revocation handling, optional remembered bonded peer and manual resume after process loss. Foreground incoming-call actions use labels actually advertised by iOS, explicit confirmation, and session-scoped UID checks. No call audio, arbitrary text reply, boot startup or guaranteed iOS action availability. See [ANCS calls and reconnect](docs/ancs-calls.md).
- Dedicated foreground iPhone tool session over a selected bonded encrypted BLE peer: user-enabled sound, in-app remote camera capture with explicit photo saving, individual selected phone contacts and calendar event snapshots. Bounded local records, command deadlines, and no cloud or Apple Find My access. See [iPhone tools](docs/iphone-tools.md).
- Native travel suite: translation with downloadable on-device models and offline phrases; private ticket images/QR; multicurrency expenses and budget; Open-Meteo forecast and AQI; magnetic compass and GPS hotel marker; itinerary; user-configured emergency card; unit conversion; jet lag schedule comparison; tips and bill splitting; Travel Mode quick links and dual time. See [travel suite](docs/travel-suite.md). No payment functionality.
- Pin one queried flight leg to the Ricefish digital face and dashboard, cached departure countdown with age indication, optional bounded WorkManager flight change monitoring and private notifications. Requires configured flight gateway. Not an independently selectable Wear OS complication slot; no exact-time or guaranteed real-time alerts.
- Native flight status app with IATA flight-number and local departure-date search, multiple legs, schedule/revised times, departure delay, terminal/gate, manual refresh and local favorites. Includes a private AeroDataBox gateway implementation; credentials and HTTPS deployment required, no live provider access verified. See [flight tracker](docs/flight-tracker.md).
- Native decimal calculator, dual world clock with searchable IANA zones and local saved choices, and 24-currency converter with daily HTTPS reference rates and offline cache. Calculator uses sequential operations; percentages divide the current operand by 100. Exchange rates are indicative and not Argentina-specific blue/MEP/card quotes. No amounts sent to provider. See [native tools](docs/native-tools.md).
- Native access panel for Google Play, Google Maps and Spotify, official store listings, scoped package visibility, enabled/launchable status, refreshed app catalog and read-only ADB compatibility report. The supported starting point is the stock Wear OS firmware with RicefishOS installed as an ordinary app. Google certification, app availability and runtime functionality must be checked on the real E3; no spoofing, APK repackaging or Google service replacement. See [Play compatibility](docs/play-compatibility.md).
- Three customizable daily rings for saved steps, active minutes and workouts, optional adult-reference MET net energy estimate for walking/running, history and period totals, and iPhone review. No stand tracking, all-day monitoring or estimated energy writes to HealthKit.
- User-started optional workout pulse monitoring with bounded sample summaries, optional maximum entered by the user for intensity zones, pause/resume excluding paused steps and time, GPS segments stopped during pause, active duration in statistics/HealthKit and pulse summary review on iPhone. No synthetic heart samples or all-day monitoring.
- Optional GPS for walking/running workouts using foreground location permission, filtered distance, recent segment speed, average speed and average pace, and saved distance in history/HealthKit. Only one coordinate retained in memory; no route files or network upload. GPS gaps, slow movement filtering and sensor/battery behavior require hardware validation.
- Explicitly started foreground workout service with persistent sensor registration while the activity is closed, notification controls to save/discard, monotonic session timing, automatic expiry and local history/legacy export. No boot restart, background heart-rate or all-day tracking. Screen-off delivery and battery behavior require hardware tests.
- Today/7-day/30-day saved-record summaries, daily step bars, recorded minutes/workout counts and average of saved pulse readings; local completion-day attribution and UUID deduplication. Monotonic workout elapsed display, isolated foreground health BLE scans and mutually exclusive music/health transfers. No daily background monitoring or estimated calories.
- Private local history (up to 200 records), explicit heart-rate reading save, user-selected walking/running/other workouts using the existing step-session sensor, per-record encrypted BLE share or JSON import, HealthKit write authorization and sync identifiers. No background monitoring, calories, GPS distance, sleep tracking or guaranteed physical interoperability.
- Persistent app ordering and favorites using stable component IDs, long-press editing with position controls, selectable grid/list layout, favorites and recents dock, and reset confirmation. Grid displays up to 48 apps; list supports up to 256 entries. No app uninstall or stock launcher modification.
- Foreground timer and stopwatch with laps, system alarms shortcut, display flashlight, active network and Bluetooth status, battery saver settings shortcut, native digital/analog face and color/date/seconds preferences. No background alarm guarantee, no fake connectivity status.
- Optional foreground heart-rate measurement with explicit sensor permission and 60-second limit; incoming/missed ANCS call category labels. No heart-rate export, continuous monitoring, or call control yet.
- Native Jetpack Wear OS digital face and system-owned ambient rendering, reversible opt-in HOME alias, and manually shared Apple Music title/artist via encrypted BLE to a selected bonded watch. Hardware support and native picker behavior unverified. No universal Now Playing API, continuous music synchronization or forced launcher replacement.
- Native 2D pannable app lattice with pinch scaling and focus magnification, accessible buttons, real battery complication, in-session recents dock, animated transitions, session step ring and redesigned media transport. No invented track data or daily activity. Wear OS global home and system overlays remain unchanged.
- WatchOS-inspired app shell: black background, original circular glyphs, honeycomb-style app grid, control shortcuts, digital clock themes and private notification cards. Uses Android fonts and original vector artwork, not Apple assets. App-level gestures only; not a stock launcher or system watch face replacement. See [UI verification](docs/ui.md).
- Stock research workflow: download candidate to temporary CI storage, inspect archive and boot headers, verify signature against catalog pin (not independent trust). See [firmware lab](docs/firmware-lab.md).
- Three custom clock design previews and settings shortcut. Not system watch faces.
- Offline BLOCK OTA reconstruction for explicitly covered new/zero ranges; rejects unsupported operations. The [real TicWatch E3 OTA lab](docs/stock-evidence.md) reconstructed and checked stock system/vendor against embedded AVB metadata; the modified system failed the stock hashtree check. OEM key trust, device boot and recovery remain unverified.
- Dashboard tiles, date, battery indicator and opt-in generic background notification alerts.
- Experimental media-only Bluetooth HID remote: play/pause, previous/next and volume, user-selected bonded host, foreground only. Requires HID device profile support on E3 and iOS host acceptance; unverified on hardware. No keyboard or arbitrary HID input.
- Explicit BLE sharing of a captured step session to a selected bonded peer, encrypted read, 60-second window. iOS scans and receives; HealthKit save still requires approval. Physical interoperability unverified.
- Explicit step session capture and manual JSON export, iOS companion with opt-in HealthKit import. See [iOS setup](ios/README.md). No automatic sync.
- Opt-in foreground Bluetooth service with ongoing generic notification, explicit stop and capped exponential retry. Does not restart after process death.
- Time-limited BLE ANCS solicitation on API 29+; pairing remains experimental and OS-controlled.
- Foreground ANCS notification categories and optional title/message previews (off by default, in memory only).
- Serialized Control Point requests, fragmented Data Source decoder, bounded reconnect and discovery retry.
- Clock dashboard and application shortcuts (ordinary app, not replacement system launcher).
- Android CI uses runner SDK instead of obsolete tools package.
- Read-only hardware diagnostic and physical test checklist.

## Build
JDK 17, Gradle 8.9, Android SDK 35, Python 3.
```sh
bash tools/test.sh
gradle :watch:assembleDebug
```
Test the APK on stock first; see [hardware validation](docs/hardware.md). Requires an already bonded iPhone exposing ANCS. No confirmed direct pairing, Apple Watch pairing, replies, Apple Pay or automatic HealthKit sync yet. Private previews only while the bridge screen is open.

## Firmware
The original OTA source is registered in [firmware-sources](firmware-sources/README.md). Download locally with `python3 tools/fetch_stock.py`; the proprietary ZIP is not committed. Verify its signature and provenance independently before use.

```sh
python3 tools/firmware.py firmware/stock.zip
```
This computes SHA-256 and checks device metadata, not authenticity. The optional Magisk overlay builder requires an exact stock fingerprint and a self-built APK; not recommended to install before device testing. No full ROM or flash instructions yet. See [stock firmware candidate](docs/stock-firmware.md).

## Next
- Validate pairing, encrypted ANCS link, service changes and previews on hardware.
- Verify service solicitation and opt-in background operation on hardware; profile battery, test pairing and service changes.
- Validate the manual iOS HealthKit companion and encrypted BLE transfer on hardware; verify media HID on the physical watch.
- Verify matching stock OTA, partition layout, AVB and tested recovery before generating a full image.

References: [ANCS](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/), [ricefish recovery tree](https://github.com/ONE-WearOS/device_mobvoi_ricefish), [OneOS Wear](https://wear.onetm.ovh/en/OneOSWear/downloads/ricefish/). Not affiliated with Apple, Google or Mobvoi.

## Project documentation and Codex handoff

- [Project mission and requirements](docs/PROJECT.md)
- [Verified project status](docs/PROJECT_STATUS.md) and [development history](docs/HISTORY.md)
- [Technical architecture](docs/ARCHITECTURE.md), [decisions](docs/DECISIONS.md) and [prioritized roadmap](docs/ROADMAP.md)
- [Engineering and testing guide](docs/ENGINEERING.md)
- [Agent instructions (AGENTS.md)](AGENTS.md) and [Codex initialization prompt](docs/CODEX_INIT.md)

The status document is a dated cross-branch snapshot; check the current Git and CI revisions before treating it as live. The final goal is a recoverable, bootable TicWatch E3 firmware, not merely the prototype APK.
