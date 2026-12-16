# Stock firmware candidate — not validated

A public OTA catalog lists an Android 11 full BLOCK OTA for ricefish, build RMKB.240228.004, incremental 239, built 2024-03-18, approximately 758 MB.
- [OTA catalog / download link](https://otachecker.com/ota/5811/Mobvoi-ricefish-RMKB.240228.004-239-full)
- Expected candidate fingerprint: `Mobvoi/ricefish/ricefish:11/RMKB.240228.004/239:user/release-keys`
- [Mobvoi upgrade history](https://www.mobvoi.com/uk/pages/upgrade-history)

The candidate was downloaded and its whole-file signature matched the catalog certificate pin. See [stock research evidence](stock-evidence.md). Independent OEM certificate trust and hardware compatibility are still unverified. The catalog links to a Google Android distribution host; that alone does not establish compatibility or authenticity. OneOS Wear's PMKB.211102.002 is an older base and must not be mixed with this Android 11 OTA.

With a locally obtained OTA and an independently trusted checksum, generate a read-only inventory:
```sh
python3 tools/device_report.py > device-report.json
python3 tools/firmware_plan.py firmware/stock.zip --device-report device-report.json --sha256 TRUSTED_SHA256 > firmware-plan.json
```

The planner rejects mismatched device/fingerprint/hash and incremental updates, inventories block transfer lists and raw images, and explicitly marks signature verification and flashing unsupported. It does not extract partitions or create firmware. A checksum calculated from the same untrusted download is not an independent integrity check.

Remaining gates: vendor signature, actual partition map, boot/recovery and verified boot state, suitable recovery image, backup/restore tested on the exact physical device, and reproducible image integration. Do not publish or flash an image before these gates.

## Whole-file signature verification (offline)
The catalog exposes a [certificate record](https://otachecker.com/cert/fb071680698dc784f0382d557eae5bca169ba6d895a848e59e33d0f50e7e6d1d) and points to a [Google-hosted candidate ZIP](https://android.googleapis.com/packages/ota-api/package/90efaed5c5decc03c670cd40d63d2df9681f604d.zip). Its reported certificate SHA-256 is `fb071680698dc784f0382d557eae5bca169ba6d895a848e59e33d0f50e7e6d1d`. These are research leads, not independent trust anchors. Obtain the trusted certificate pin separately (e.g. from verified stock recovery trust material). With OpenSSL installed, run `python3 tools/verify_ota_signature.py firmware/stock.zip --trusted-cert-sha256 TRUSTED_CERT_SHA256`. This validates the Android recovery whole-file CMS signature and matches the actual signer certificate to the supplied pin. It does not establish provenance of that pin or compatibility with the device. The real OTA was verified against the catalog pin; this is not independent OEM authentication.
