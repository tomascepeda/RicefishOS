# Offline lab — verification gates

The firmware research workflow downloads the catalogued OTA in temporary runner storage and publishes only a JSON inventory, not vendor binaries. A successful catalog-pin verification is not an independently trusted OEM signature. Read the report before choosing a partition extraction strategy. The stock firmware is never modified by the workflow.

The custom face screen is an application preview with three selectable designs, not a system watch-face provider. A device-compatible watch-face API and picker validation remain required.

## Recovery and release gates

Do not publish a recovery installer or independent OTA for an unverified partition layout. A proper installer requires the exact recovery environment, supported image types, partition sizes, boot/AVB policy, rollback strategy, original trusted recovery image and a hardware-tested backup and restoration procedure. Do not disable AVB or overwrite recovery to get around these prerequisites.

The automated Android builds remain APK-only. A successful CI run does not indicate physical compatibility, HealthKit operation, or a flashable ROM.

## Offline reconstruction and APK insertion
`python3 -m tools.reconstruct_lab` handles full BLOCK lists with new/zero/erase and uses the maximum target range, not the header's write count, for lab image size. Unknown/erased bytes are zero-filled for analysis only. The resulting images are not guaranteed byte-for-byte original partitions. `python3 -m tools.patch_ext4_lab` can insert a signed APK of the expected package into a copy of an inspected raw ext4 system filesystem using e2fsprogs and validates the inserted bytes and filesystem. SELinux and verified boot are not established; output is explicitly non-flashable. Synthetic filesystem tests do not establish compatibility with the vendor image.
