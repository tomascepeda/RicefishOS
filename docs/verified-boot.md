# Verified boot and release readiness

The stock research run reports AVB algorithm type 2, flags 0, rollback index 0. This is metadata, not a verified chain. The modified ext4 lab image must not be treated as flashable: any changes to authenticated data invalidate its existing authentication.

The new AVB inventory reads descriptor names, image/tree sizes and partition footer metadata; it does not sign or verify an AVB chain. The SELinux audit extracts candidate platform file-context rules and existing app-root label information; regex matching is a research aid, not an authoritative Android policy resolver. Neither tool changes labels, keys, bootloader settings or verification flags.

References: [AOSP AVB tool](https://android.googlesource.com/platform/external/avb/+/refs/tags/android-mainline-12.0.0_r8/avbtool.py), [Android SELinux documentation](https://source.android.com/docs/security/features/selinux).

## Release gate

Copy the evidence template and record independently verified results. Run `python3 tools/release_gate.py docs/release-evidence.template.json`. The initial template intentionally fails. Passing this checklist is not an automatic authorization to flash.

A recovery package and OTA signing strategy must be designed after checking actual E3 bootloader/recovery support, partition mapping, device trust keys and a tested restoration procedure. Do not reuse the OEM updater or replace vbmeta/bootloader binaries with an untested alternative. No installer is produced by this branch.
