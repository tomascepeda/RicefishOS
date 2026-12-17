# Ricefish stock research evidence

Successful GitHub Actions run: https://github.com/tomascepeda/RicefishOS/actions/runs/49804851689
OTA SHA-256 observed: `4c7cd55592b2e90523f3b6fee37e709e579db27b374ab3c5dc30dc5f70eb0156`.

The actual recovery whole-file signature verified against the catalog certificate pin. No independent trust anchor or physical compatibility has yet been established. The download was removed after analysis; only report JSON is retained.

| Partition | Observed target range or raw image bytes |
| --- | ---: |
| system | 393216 blocks (4096 bytes per block) |
| vendor | 131072 blocks |
| boot | 33554432 bytes |
| dtbo | 8388608 bytes |
| vbmeta | 4096 bytes |

The OTA includes Android boot header v1, kernel size 12815778 bytes, zero ramdisk length in the inspected header, proprietary system/vendor images compressed with Brotli, Qualcomm boot-chain images, and recovery updater metadata. It does not contain a separate recovery.img. No boot-chain image is modified or redistributed. The target ranges are not measured physical partition capacities.

The separate lab reconstruction and patch tools require further verification against the actual image and do not create a flashable release.

## Real-image laboratory result — 2026-12-16

[Successful GitHub Actions run 49811248833](https://github.com/tomascepeda/RicefishOS/actions/runs/49811248833) on commit `0eba9b31cc5436125ea6c353aca618b8b88f404c` downloaded the pinned OTA again, verified its signature against the catalog pin, reconstructed system and vendor, passed read-only ext4 checks on both, compiled the debug APK, verified its package identity and signature, and inserted it into a disposable copy of system. It verified the inserted APK's bytes, filesystem integrity, unchanged source image and unchanged output size.

| Lab image | Bytes | SHA-256 |
|---|---:|---|
| system.lab.img | 1610612736 | `78ba7b36049f29437066cddc125eea74abf05a5735153be72c2e684157c35bc9` |
| vendor.lab.img | 536870912 | `31f44b12ce8fe55f80e9f20a952f6d0cdf899c598465909ce54d848112d1d6fc` |
| system-modified.lab.img | 1610612736 | `b24592d98e0fb51300737e843fac83b9ad8e0620513209c334fd2a6a2df23ca6` |

APK SHA-256: `4862e54d93c377ac935c5a7673d8232914f1b46eceb07101fdfe042b59bd289b`. Destination: `/system/app/RicefishBridge/RicefishBridge.apk`.

[Research reports artifact](https://github.com/tomascepeda/RicefishOS/actions/runs/49811248833/artifacts/17005793252) (expires according to CI retention). The binary was deleted from the runner after the experiment; it was not uploaded or committed. These are research copies with unspecified/erased blocks zero-filled, not proven exact flash images. Physical partition sizes, SELinux labels, AVB chain, OEM certificate trust, bootability, recovery and rollback remain unverified. No flashable release was generated.

## AVB comparison on the real stock image — 2026-12-16

[Real stock image lab run 49908977601](https://github.com/tomascepeda/RicefishOS/actions/runs/49908977601) on commit `9f7688581c2e502c581e6f0355a9d23d54f11ade` ran AOSP avbtool on the reconstructed OTA and on the separate system image containing the debug APK. The APK was 82,435,025 bytes; it was inserted successfully after adjusting the bounded lab input limit. Only the [JSON research reports](https://github.com/tomascepeda/RicefishOS/actions/runs/49908977601/artifacts/17050027654) were uploaded.

- **Stock:** avbtool checked the root and system footer signatures against their respective embedded keys, the boot and dtbo hashes, and the system and vendor hashtrees. The tool followed the system chain; no independently expected chained key or rollback slot was supplied. This is not an independently verified device trust chain.
- **Modified:** the same stock metadata rejected the modified system hashtree. The original signature cannot authenticate this modified filesystem. The result does not establish what alternate signing or boot policies the physical E3 supports.

Before installing any ROM, read the matching E3 build, partition map and supported recovery/restore path on the device without writes. Do not reuse stock authentication on altered images. No bootable or flashable ROM was generated.
