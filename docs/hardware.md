# Hardware validation gate

Physical validation is required on the actual TicWatch E3. Start with stock firmware and do not unlock or flash it for this phase. With debugging enabled and ADB authorized, collect only these properties (avoid serials, MAC addresses and account data in public issues):

```sh
adb shell getprop ro.product.device
adb shell getprop ro.build.fingerprint
adb shell getprop ro.build.version.sdk
adb shell getprop ro.boot.slot_suffix
adb shell getprop ro.boot.verifiedbootstate
adb shell getprop ro.boot.flash.locked
```

Confirm `ricefish`. Record Wear OS version from the settings UI. Check current pairing and permissions; don't reset a working pairing just to test the app. Install and open the debug APK, select the already paired iPhone, note service discovery and subscription results. If available, generate a benign notification and check whether category/count appears; verify removal. No notification content should be uploaded. If failing, document the error code and whether ANCS was discovered. Uninstall the app to revert this stage.

Do not assume a Pro 3 (`rubyfish`/`rover`) image is compatible. Before considering any full ROM, obtain exact recovery images and a tested restore path, verify OEM bootloader support, map partition format and check AVB and OTA signatures. No full-image build or flashing is supported by this repository yet.
