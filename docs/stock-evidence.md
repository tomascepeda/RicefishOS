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
