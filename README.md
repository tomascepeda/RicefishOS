# RicefishOS — 0.2.0-dev
Experimental stock-based firmware project for TicWatch E3 (ricefish). **Not a flashable ROM.** No proprietary firmware distributed.

## New in 0.2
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
Test the APK on stock first; see [hardware validation](docs/hardware.md). Requires an already bonded iPhone exposing ANCS. No background operation, Apple Watch pairing, replies, Apple Pay, HealthKit or new BLE pairing implemented.

## Firmware
```sh
python3 tools/firmware.py firmware/stock.zip
```
This computes SHA-256 and checks device metadata, not authenticity. The optional Magisk overlay builder requires an exact stock fingerprint and a self-built APK; not recommended to install before device testing. No full ROM or flash instructions yet.

## Next
- Validate pairing, encrypted ANCS link, service changes and previews on hardware.
- Add service solicitation, explicit pairing and opt-in background operation; profile battery.
- Separate iOS HealthKit/media companion.
- Verify matching stock OTA, partition layout, AVB and tested recovery before generating a full image.

References: [ANCS](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/), [ricefish recovery tree](https://github.com/ONE-WearOS/device_mobvoi_ricefish), [OneOS Wear](https://wear.onetm.ovh/en/OneOSWear/downloads/ricefish/). Not affiliated with Apple, Google or Mobvoi.
