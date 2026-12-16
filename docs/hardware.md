# Physical validation

Use stock firmware and authorized ADB. Run `python3 tools/device_report.py` with exactly one connected watch. Share only the six reported properties, not serials or account details. Record Wear OS version separately.

Download the debug APK and its `build-manifest.json` from the successful **Prototype CI** run for the revision under test. Before connecting a device, run `python3 -m tools.verify_debug_apk path/to/watch-debug.apk path/to/build-manifest.json --commit <CI-checkout-SHA>`. Use the checkout SHA from that run (a pull-request run may use the test merge SHA). This verifies local integrity and archive structure, not the APK's signer, device compatibility or firmware safety. Take both files from the trusted run, not a shared copy.

Install with `adb install -r watch/build/outputs/apk/debug/watch-debug.apk`. Open RicefishOS, select iPhone notifications, grant Bluetooth permission and choose an already bonded iPhone. Do not reset a working pairing just to test.

Check discovery and subscription; new, updated and removed benign notifications; opt-in previews and clearing when disabled; disconnect/retry; leaving the screen clears data; dashboard and app shortcuts. Report errors, never private notification text. Uninstall to revert: `adb uninstall ar.ricefish.bridge`.

Before firmware changes: exact fingerprint, vendor OTA provenance/signature, partition mapping, AVB state and tested restore image. No Pro 3 images. No full image flashing supported.

## v0.3
Enable Mantener conexión, exit the bridge screen, verify generic foreground notification and reconnection after Bluetooth interruption. No private previews outside the bridge. Stop using notification action or screen. Test 60-second solicitation without resetting working pairing. Record whether iPhone discovers the watch; a failed solicitation does not establish incompatibility. Measure idle battery drain and compare to stock.

## Emulator smoke test (not physical validation)
The pull-request CI installs the verified debug APK in a Wear OS emulator, launches DashboardActivity and checks that it stays resumed. To repeat on an already running Wear OS emulator: `bash tools/wear_emulator_smoke.sh path/to/watch-debug.apk emulator-5554`. The script refuses physical-device serials and non-Wear images. BLE pairing with iPhone, sensors, battery, stock vendor behavior, certification and firmware recovery remain physical tests.
