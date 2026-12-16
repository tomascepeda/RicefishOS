# Physical validation

Use stock firmware and authorized ADB. Run `python3 tools/device_report.py` with exactly one connected watch. Share only the six reported properties, not serials or account details. Record Wear OS version separately.

Build or download the debug APK from successful CI. Install with `adb install -r watch/build/outputs/apk/debug/watch-debug.apk`. Open RicefishOS, select iPhone notifications, grant Bluetooth permission and choose an already bonded iPhone. Do not reset a working pairing just to test.

Check discovery and subscription; new, updated and removed benign notifications; opt-in previews and clearing when disabled; disconnect/retry; leaving the screen clears data; dashboard and app shortcuts. Report errors, never private notification text. Uninstall to revert: `adb uninstall ar.ricefish.bridge`.

Before firmware changes: exact fingerprint, vendor OTA provenance/signature, partition mapping, AVB state and tested restore image. No Pro 3 images. No full image flashing supported.

## v0.3
Enable Mantener conexión, exit the bridge screen, verify generic foreground notification and reconnection after Bluetooth interruption. No private previews outside the bridge. Stop using notification action or screen. Test 60-second solicitation without resetting working pairing. Record whether iPhone discovers the watch; a failed solicitation does not establish incompatibility. Measure idle battery drain and compare to stock.
