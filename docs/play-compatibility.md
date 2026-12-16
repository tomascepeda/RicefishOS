# Wear OS application compatibility (v0.20)

## Supported design
Install the RicefishOS APK on the unmodified, supported Mobvoi Wear OS firmware first. Keep Google Play Store, Google Play services, Google account setup, Mobvoi companion pairing, permissions, audio, networking, GPS, original launcher and OS updates intact. RicefishOS is an ordinary application with an optional HOME alias; never disable or replace the original launcher to force the alias. Do not unlock the bootloader or flash a modified image merely to use this app. The reconstructed lab images are not installable releases.

Google Play and Google Maps and Spotify are launched as their native installed applications. The Wear OS apps panel uses targeted package queries for com.android.vending, com.google.android.gms, com.google.android.apps.maps and com.spotify.music. Missing Maps or Spotify can be opened in the original Play Store via market://details; installation and updates remain controlled by Google Play and the user. Other compatible apps with launcher activities appear in the ordinary catalog. No APK bundling, silent installations, signature changes, certification spoofing or substitution of Google components. Package presence and enabled state are not proof of a working account, certification, correct signatures or successful launch.

## Vendor requirements
- Google Play with iPhone: both watch and phone on Wi-Fi; Google account on watch; not every Wear OS app supports iPhone. https://support.google.com/googleplay/answer/7314788
- Maps: Wear OS 3+ for independent navigation features, subject to model, network and location permission. https://support.google.com/maps/answer/6056852
- Spotify: Wear OS 2.2/Android 9 or newer according to Spotify; account and compatible device; Premium for offline albums/playlists. https://support.spotify.com/article/spotify-on-wear-os/
- Modified OS or unlocked bootloader can fail Play Protect certification. https://support.google.com/android/answer/7165974

## Required acceptance before claiming compatibility
1. On stock firmware, with original pairing and a Google account configured, manually check Play Store's certification status if exposed; install or update Maps, Spotify and one additional Wear OS app. Record results locally, without account identifiers.
2. Install the RicefishOS APK without modifying system partitions. Confirm app catalog refresh, native launch, back navigation, optional HOME selection and removal without losing the original launcher.
3. Maps: check location, initiate navigation directly on watch, verify directions, app switching and permission denial. Phone-to-watch handoff on iOS is a separate test, not assumed.
4. Spotify: sign in using the official app, check playback and Spotify Connect against the iPhone, Bluetooth headphones, offline music if subscribed and app switching.
5. Play Store: verify search, install, update and launch an additional watch-compatible app. Repeat after reboot. Verify that no Google or vendor component is disabled or removed.
6. For a future modified firmware build repeat these tests and certification checks, plus the existing firmware release gate. A failed test blocks claims of compatibility. Do not bypass certification to pass a test.

Optional read-only diagnostic (Wi-Fi ADB, exactly one authorized E3):
```sh
python3 tools/play_compat_report.py
```
Reports only selected package states and launcher resolution, SDK and device codename; not full package list, identifiers or accounts. It does not start apps, alter permissions, install or remove anything. Certification and actual runtime are explicitly marked not checked. Tests and CI are not substitutes for physical validation.
