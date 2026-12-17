#!/usr/bin/env python3
"""Read-only Ricefish hardware inventory and offline stock compatibility comparison.

No root, bootloader commands, partition reads/writes, services, or personal data.
An unavailable observation remains unknown, never inferred from the OTA.
"""
import argparse
import json
import re
import subprocess
from pathlib import Path

FINGERPRINT = "Mobvoi/ricefish/ricefish:11/RMKB.240228.004/239:user/release-keys"
PARTITIONS = ("system", "vendor", "boot", "dtbo", "vbmeta")
EXPECTED_BYTES = {
    "system": 1610612736, "vendor": 536870912, "boot": 33554432,
    "dtbo": 8388608, "vbmeta": 4096,
}
PROPERTIES = (
    "ro.product.device", "ro.build.fingerprint", "ro.build.version.sdk",
    "ro.boot.slot_suffix", "ro.boot.verifiedbootstate", "ro.boot.flash.locked",
    "ro.boot.vbmeta.device_state", "ro.boot.veritymode",
)
BLOCK_PATH = re.compile(r"/dev/block/(?:[A-Za-z0-9_.-]+/)*([A-Za-z0-9_.-]+)")
BLOCK_NAME = re.compile(r"(?:sd[a-z]+[0-9]+|mmcblk[0-9]+p[0-9]+|dm-[0-9]+|nvme[0-9]+n[0-9]+p[0-9]+)")


def adb_text(adb, args):
    result = subprocess.run([adb, *args], capture_output=True, text=True,
                            timeout=15, check=True)
    return result.stdout.strip()


def probe(adb="adb", run=adb_text):
    lines = run(adb, ["devices"]).splitlines()
    if not lines or lines[0] != "List of devices attached":
        raise ValueError("Unexpected ADB device listing")
    rows = [line.split() for line in lines[1:] if line.strip()]
    if len(rows) != 1 or len(rows[0]) != 2 or rows[0][1] != "device":
        raise ValueError("Connect exactly one authorized E3")
    serial = rows[0][0]

    def shell(*args, optional=False):
        try:
            return run(adb, ["-s", serial, "shell", *args])
        except (OSError, subprocess.SubprocessError):
            if optional:
                return None
            raise

    properties = {}
    for key in PROPERTIES:
        value = shell("getprop", key)
        if len(value) > 256 or not re.fullmatch(r"[A-Za-z0-9_./:+-]*", value):
            raise ValueError("Unexpected property format")
        properties[key] = value
    if properties["ro.product.device"] != "ricefish":
        raise ValueError("Not a TicWatch E3 (ricefish)")
    suffix = properties["ro.boot.slot_suffix"]
    # An unknown slot must not be guessed.
    valid_slot = suffix in ("", "_a", "_b")
    sizes = {}
    resolved = {}
    for name in PARTITIONS:
        aliases = [name + suffix] if suffix in ("_a", "_b") else [name]
        found = set()
        if valid_slot:
            for alias in aliases:
                for prefix in ("/dev/block/by-name/", "/dev/block/bootdevice/by-name/"):
                    path = shell("readlink", "-f", prefix + alias, optional=True)
                    match = BLOCK_PATH.fullmatch(path or "")
                    if match and BLOCK_NAME.fullmatch(match[1]):
                        found.add(match[1])
        size = None
        if len(found) == 1:
            block = next(iter(found))
            resolved[name] = block
            sectors = shell("cat", "/sys/class/block/" + block + "/size", optional=True)
            if sectors and re.fullmatch(r"[0-9]{1,12}", sectors):
                n = int(sectors)
                if 0 < n <= 2**43 // 512:
                    size = n * 512  # Linux sysfs reports 512-byte sectors.
        sizes[name] = size
    # A shared block alias cannot establish two separate physical partition sizes.
    for name, block in resolved.items():
        if sum(other == block for other in resolved.values()) != 1:
            sizes[name] = None
    # Serial, raw device links and arbitrary getprop output never enter the JSON.
    return {"format": "ricefish-device-preflight-v1", "properties": properties,
            "partition_capacity_bytes": sizes}


def assess(record):
    if not isinstance(record, dict) or record.get("format") != "ricefish-device-preflight-v1":
        raise ValueError("Expected a ricefish-device-preflight-v1 record")
    props = record.get("properties")
    sizes = record.get("partition_capacity_bytes")
    if not isinstance(props, dict) or not isinstance(sizes, dict):
        raise ValueError("Missing properties or capacities")
    if props.get("ro.product.device") != "ricefish":
        raise ValueError("Report is not for ricefish")
    observations = {}
    for part, minimum in EXPECTED_BYTES.items():
        available = sizes.get(part)
        if available is not None and (type(available) is not int or available <= 0 or available % 512):
            raise ValueError("Invalid partition capacity: " + part)
        observations[part] = {
            "ota_image_bytes": minimum, "observed_capacity_bytes": available,
            "fits": None if available is None else available >= minimum,
        }
    fingerprint_matches = props.get("ro.build.fingerprint") == FINGERPRINT
    sdk_matches = props.get("ro.build.version.sdk") == "30"
    blockers = []
    if not fingerprint_matches:
        blockers.append("stock_fingerprint_mismatch")
    if not sdk_matches:
        blockers.append("stock_sdk_mismatch")
    if props.get("ro.boot.slot_suffix") not in ("", "_a", "_b"):
        blockers.append("unknown_slot")
    for name, status in observations.items():
        if status["fits"] is not True:
            blockers.append(name + ("_capacity_unknown" if status["fits"] is None else "_too_small"))
    return {
        "format": "ricefish-stock-compatibility-v1",
        "fingerprint_matches": fingerprint_matches, "sdk_matches": sdk_matches,
        "partition_comparison": observations,
        "reported_boot_state": {key: props.get(key) for key in PROPERTIES[3:]},
        "compatibility_observations_complete": not blockers,
        "blockers": blockers,
        "bootability_verified": False, "flash_authorized": False,
        "note": "Capacity fit is only a necessary condition. The OTA trust chain, "
                "partition identity, recovery, boot policy and rollback still require independent validation.",
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--report", type=Path, help="Assess a previously captured JSON without ADB")
    args = parser.parse_args()
    try:
        record = json.loads(args.report.read_text()) if args.report else probe(args.adb)
        if args.report and isinstance(record, dict) and "device" in record:
            record = record["device"]
        result = assess(record)
        print(json.dumps({"device": record, "assessment": result}, indent=2))
        return 0 if result["compatibility_observations_complete"] else 1
    except (OSError, ValueError, subprocess.SubprocessError):
        parser.exit(2, "Preflight failed; no device changes were made.\n")


if __name__ == "__main__":
    raise SystemExit(main())
