# Ricefish Companion — prototype

Explicit step-session export/import. **Not automatic Bluetooth syncing.** The watch must have a functioning step counter; a session starts at the first sensor reading, ends on user request and is canceled when leaving the screen. It overwrites one private JSON file; export before starting another session. No private health data belongs in Git.

1. Install the debug watch APK, open RicefishOS → Sesión de pasos, grant permission, start, walk, then finalize.
2. With exactly one authorized watch connected, extract the file locally:
```sh
adb exec-out run-as ar.ricefish.bridge cat files/step-session.json > step-session.json
```
3. Transfer the JSON privately to Files on your iPhone.
4. On macOS with Xcode and XcodeGen installed, run `cd ios && xcodegen generate`. Open the project, select a development team and enable HealthKit capability for your signed app. A compatible Apple development account/device is required. Simulator compilation does not verify HealthKit authorization or saving.
5. Import JSON, check steps and dates, grant HealthKit write access and explicitly save. The session UUID is used as HealthKit sync identifier/version. Do not import overlapping records from another app.

No heart rate, sleep, remote media or background BLE sync yet. Do not store or share personal step JSON publicly. Uninstall the watch app to remove its local export; delete any imported samples in Apple Health if desired.

## Experimental direct Bluetooth transfer (v0.5)
After exporting a session on the watch, open Enviar pasos por BLE, select the already bonded iPhone and leave the screen open. In the iOS companion, select Buscar reloj por Bluetooth, choose the watch, then review and save. The watch grants encrypted reads only to the selected bond; the window closes after 60 seconds or on exit. No automatic/background transfer. If unsuccessful, use the manual file transfer. This flow is not yet tested with real hardware.
