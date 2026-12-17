# Firmware integration milestone — v0.31 development

This work prepares a reproducible stock-based firmware investigation, not a ROM
release. The target is the Mobvoi TicWatch E3 (ricefish), specifically the pinned
Android 11 RMKB.240228.004 OTA already investigated in the repository.

## Offline lab

The Real stock image lab reconstructs the stock filesystems, validates the
catalog-pinned OTA, builds the APK, checks the modified copy using ext4 tools
and compares stock and modified inputs with AOSP AVB. It now records hashes
of the images actually presented to the AVB verifier and checks that they
are unchanged during verification. The final evidence step cross-checks the
source OTA, reconstruction manifest, actual stock/modified files, APK,
and verification reports. Unexpected stock failure, modified pass, missing
report, stale hashes, unrecognized partition set or changed bytes fail the lab.

The artifact contains JSON only. It deliberately reports that the modified
system does not match the embedded stock AVB authentication. A successful lab
means reproducible research, not successful boot, OEM trust or flashability.

## Read-only physical preflight

With exactly one authorized E3 connected through ADB, run:

```sh
python3 tools/firmware_preflight.py > ricefish-preflight.json
```

The tool reads eight selected system/boot properties and attempts to resolve the
five known OTA partition names, using Linux sysfs capacity in 512-byte sectors.
It does not use root, read raw partitions, enter fastboot, change boot policy,
install anything or flash. It rejects other devices, ambiguous aliases and
unrecognized slot values. A denied or inaccessible observation is reported as
null, not guessed. No device serial is written. Review the JSON before sharing.

The comparison uses observed OTA image byte lengths as **minimum fit checks**.
A larger physical capacity is not proof of a correct layout or image placement.
The pinned fingerprint and SDK must match. Exit 0 means these limited
observations are complete; 1 identifies unknown/mismatched observations; 2 means
the probe or report was invalid. To re-assess a saved report without a watch:

```sh
python3 tools/firmware_preflight.py --report ricefish-preflight.json
```

## Remaining hardware-dependent gates

- Confirm actual partition identities and exact stock build, independent trust
  in OEM signing material, and verified boot policy.
- Establish a known-compatible recovery and a tested restoration/rollback path.
- Validate the APK and sensors on stock, then validate an authorized boot route,
  SELinux labels and modified system boot with a recoverable test environment.

No proprietary images are committed, no stock authentication is reused for
modified images, and no bootable/flashable ROM is claimed.
