# iPhone integration v0.27

## Notifications
ANCS actions now cover all notification categories when iOS advertises an action flag and provides a label. The watch requires a visible screen and explicit confirmation of the actual label. It never invents actions or sends arbitrary text replies. A successful GATT write does not prove the action's effect. Session, revision and UID checks reject stale actions; no automatic action execution.

## Call audio
The watch has a read-only diagnostics screen for declared microphone, detected speaker and cached remote HFP Audio Gateway UUID. The remote UUID does not prove that the local HFP Hands-Free role is implemented or that audio is routed. Use the original Bluetooth settings and verify the watch is offered as a call audio output on the actual iPhone. Android BluetoothHeadset public APIs describe the headset service (audio gateway side); they do not turn this app into an HFP hands-free client. Do not force SCO, use hidden APIs, record call audio or modify Bluetooth services without firmware and hardware verification. Actual two-way call audio remains unimplemented.

## Batch Apple Health
Open Historial / Sincronizar Salud on the watch, select a bonded iPhone and approve sharing up to ten latest local records. The phone requests write permission for step count, workouts, walking/running distance and heart rate before scanning. Choose the watch in the companion. A separate encrypted GATT service reads one immutable snapshot at a time and advances only on the exact 16-byte UUID receipt after the HealthKit save succeeds. Original records remain on the watch. Existing stable HealthKit sync identifiers and version are retained; retrying uses the same identifiers. No background sync, cloud service, deletion, synthetic pulse or calorie samples. A canceled or interrupted batch may have already committed records; reattempting is allowed. No claim of deduplication against other apps' records. Three-minute watch sharing window; iOS stops on background/explicit cancellation and limits to ten records. The latest ten can include already imported records; older history remains individually shareable.

## Verification
Java receipt order/duplicate tests and existing HealthRecord/StepSession validation. Physical acceptance: real BLE long reads and writes, UUID byte order, exact matching peer, HealthKit permission denial, duplicate import and retry after interruption, workout distance, heart sample and step import, empty end marker, screen-off behavior, audio route and iOS action availability. No physical test or claim of call audio support.

References: https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html ; https://developer.android.com/reference/android/bluetooth/BluetoothHeadset ; https://developer.apple.com/videos/play/wwdc2020/10184/ .
