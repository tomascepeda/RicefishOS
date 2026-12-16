# Travel suite v0.24

Eleven private native activities, accessible from the Ricefish catalog, favorites and recents. No payment integration. Designed for the round watch; physical usability has not been established.

| Tool | Current scope |
|---|---|
| Translator | Nine languages, ML Kit text translation on-device after Wi-Fi model downloads, seven built-in offline phrases, optional system voice dictation with consent. Models consume storage; voice provider may process audio remotely. |
| Ticket holder | Up to 12 genuine QR payloads or original image imports via Android document picker, app-private storage, display-only brightness boost, deletion. Images limited to 2 MB, 2048 px per side and 4 MP. No PDF/PKPass parsing or generation of boarding credentials. Verify scanner readability and airline acceptance. |
| Expenses | Up to 200 manual records, totals per currency, configurable budget in one currency, converted total using existing cached daily USD reference rates; date and staleness shown. Not historical transaction exchange rates. |
| Weather | Manual city search/selection, current conditions, apparent temperature, next six hours, three days, daily UV and optional US AQI. Last result stored with fetch timestamp. Open-Meteo/CAMS attribution. Free endpoints only for non-commercial use; review terms for distribution. |
| Compass | Magnetic heading from rotation-vector sensor if present; one explicit GPS lookup with timeout and accuracy check; optional altitude, save/delete hotel coordinates and open official Maps. No background location. |
| Itinerary | Up to 100 manually entered hotels, transfers, flights, tours or activities; offset-aware dates sorted by instant. Offline, no email/calendar import. |
| Emergency | Local user-entered country, phone, contact, medical and insurance details. Presets EU 112, UK 999, US 911; verify local numbers before travel. Opens system dialer if available; no automatic call or SOS. |
| Units | Twelve directional conversions: temperature, distance, weight, length, speed, US gallons. Offline. |
| Jet lag | User-chosen destination sleep and wake times compared in origin timezone. Rejects ambiguous/nonexistent local times. No medical or circadian treatment recommendation. |
| Tips | Percentage and per-person bill split, offline decimal arithmetic. |
| Travel mode | Local and reference clock, pinned flight countdown, links to all tools and Maps. Not a system power or connectivity mode. |

## Sources and dependencies
- ML Kit Android translation: https://developers.google.com/ml-kit/language/translation/android (17.0.3); models downloaded by ML Kit, text translated locally. Voice input uses the device's speech activity if available.
- ZXing core 3.5.3, QR code rendering only.
- Open-Meteo: https://open-meteo.com/en/docs ; https://open-meteo.com/en/docs/geocoding-api ; https://open-meteo.com/en/docs/air-quality-api ; https://open-meteo.com/en/terms . City text/selected coordinates sent on explicit lookup; no GPS sent automatically. Forecast and air quality are model estimates.
- Emergency presets checked 2026-12-16: https://digital-strategy.ec.europa.eu/en/policies/112 ; https://www.gov.uk/guidance/999-and-112-the-uks-national-emergency-numbers ; https://www.911.gov/calling-911/ . Limited directory, no auto-detection or assurance of call capability.

## Verification
Pure Java arithmetic, unit conversion and DST tests run through tools/test.sh. Physical acceptance: check ML Kit model download/offline behavior and RAM/storage on E3, voice availability, QR scan from round display, image picker and deletion, offline budgets, weather network errors, compass accuracy/rotation, GPS timeout and permission, itinerary sorting, emergency dialer without actually calling emergency services, and layout/accessibility. External provider uptime and actual device runtime are not guaranteed. No real credentials or private user data are included in source.
