# Apple Media Service v0.28

Open Música en vivo and choose an already bonded iPhone. The watch is a GATT client of Apple's public AMS, not an audio receiver. It discovers the service, subscribes to Entity Update and (if supported) Remote Command notifications, then requests player, queue and track attributes sequentially. Metadata remains in memory and is cleared on disconnect or exit. Handles truncated attribute notifications via bounded Entity Attribute write/read, with per-attribute revisions; malformed or unsupported data is ignored. Commands are enabled only when the active player advertises them. A successful write is not confirmation that playback changed. Progress is estimated from received elapsed time/rate using the monotonic clock, bounded by reported duration where available. No seek-to-position or fabricated artwork. Player and track changes can arrive in different orders; absent or invalid fields remain unknown.

The session is foreground-only and stops on activity exit. It retries a failed link up to three times, uses timeouts, and rediscovery on service changes exposed by Android. It requires the selected bonded peer, system Bluetooth authorization and iOS exposure of AMS. No private APIs, no persistent metadata or credentials, no Apple Music subscription requirement imposed by RicefishOS. Spotify, Apple Music and other players must each be tested for exposure by the actual iPhone. Existing legacy HID controls and manually shared Apple Music metadata are preserved.

Apple's protocol defines player, queue and track text/numeric attributes, but no artwork image transfer. No background AMS guarantee, cross-app playback streaming, audio routing or phone-side app changes in this release. Concurrent ANCS/AMS links and real-world Bluetooth security/battery behavior require hardware validation.

References:
- https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleMediaService_Reference/Specification/Specification.html
- https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleMediaService_Reference/Appendix/Appendix.html

Acceptance: test service discovery with a bonded iPhone, unavailable AMS and changing services, supported commands and rejected commands, truncated UTF-8, state and track changes, pauses/rewind/fast-forward, duration and volume, switching Apple Music/Spotify, reconnect and leaving the app, coexistence with ANCS and stock Wear OS, battery and round screen. Codec/math tests are not device tests.
