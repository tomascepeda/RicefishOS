# Offline lab — verification gates

The firmware research workflow downloads the catalogued OTA in temporary runner storage and publishes only a JSON inventory, not vendor binaries. A successful catalog-pin verification is not an independently trusted OEM signature. Read the report before choosing a partition extraction strategy. The stock firmware is never modified by the workflow.

The custom face screen is an application preview with three selectable designs, not a system watch-face provider. A device-compatible watch-face API and picker validation remain required.

## Recovery and release gates

Do not publish a recovery installer or independent OTA for an unverified partition layout. A proper installer requires the exact recovery environment, supported image types, partition sizes, boot/AVB policy, rollback strategy, original trusted recovery image and a hardware-tested backup and restoration procedure. Do not disable AVB or overwrite recovery to get around these prerequisites.

The automated Android builds remain APK-only. A successful CI run does not indicate physical compatibility, HealthKit operation, or a flashable ROM.
