# RicefishOS watch interface

Design goal: a familiar watchOS-like interaction model using original artwork, Android fonts and actual device state. Not an exact pixel clone; no Apple assets, Apple Watch emulation or changes to stock Wear OS home.

- Clock: local time/date, actual battery percentage, two selectable digital styles persisted locally. Long press clock or use the sphere picker; analogue designs are previews.
- App drawer: staggered circular icon grid, accessible names, installed apps list with their actual icons. Back returns to the clock.
- Control center: actual battery and links to Wi-Fi, Bluetooth, display settings and iPhone notifications. Blue tiles are shortcut accents, not claims about radio state.
- Notifications: private cards from the existing ANCS session, newest displayed first by insertion order, no sample data; empty state and explicit privacy switches. Secure window flag retained, cards cleared on screen exit.
- Media, activity and sharing screens use the same dark palette and rounded controls. HID commands still depend on a connected selected host.

App-only vertical swipes on the clock open notifications (down) or control shortcuts (up). These are deliberate adaptations: physical buttons and global system gestures remain owned by Wear OS.

## Physical and emulator acceptance

Test at 360 x 360 pixels with the E3's actual density and at increased font size. Confirm round-screen edge clipping, target sizes, TalkBack labels, battery readout, swipe/back behavior, persisted clock style, installed app launch, notification privacy and disabled media buttons. Test both with and without a bonded phone. Check that no mock steps or notification content are shown. Capture screenshots with benign or empty data only.

CI compiles the Android APK and runs existing JVM/Python tests; this does not establish pixel fidelity or runtime rendering. No screenshots have been captured from a physical watch yet.
