#!/usr/bin/env python3
"""Cross-check fresh offline firmware lab artifacts; never creates installable images."""
import argparse
import hashlib
import json
from pathlib import Path
from .firmware_preflight import EXPECTED_BYTES, FINGERPRINT

STOCK_SHA256 = "4c7cd55592b2e90523f3b6fee37e709e579db27b374ab3c5dc30dc5f70eb0156"


def sha256(path):
    if not path.is_file() or path.is_symlink():
        raise ValueError("Expected a regular local file: " + path.name)
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def read_json(path):
    if not path.is_file() or path.is_symlink() or path.stat().st_size > 1024 * 1024:
        raise ValueError("Missing or oversized report: " + path.name)
    value = json.loads(path.read_text())
    if not isinstance(value, dict):
        raise ValueError("Expected report object: " + path.name)
    return value


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify(ota, images, modified, apk, reports):
    extraction = read_json(reports / "extraction.json")
    patch = read_json(reports / "modified.json")
    avb = read_json(reports / "avb-comparison.json")
    require(sha256(ota) == STOCK_SHA256, "Wrong OTA bytes")
    require(extraction.get("format") == "ricefish-lab-images-v1"
            and extraction.get("fingerprint") == FINGERPRINT
            and extraction.get("source_sha256") == STOCK_SHA256
            and extraction.get("flashable") is False, "Extraction provenance mismatch")
    entries = extraction.get("images")
    require(isinstance(entries, list) and all(isinstance(e, dict) for e in entries),
            "Invalid extraction manifest")
    parts = {entry.get("partition"): entry for entry in entries}
    require(len(parts) == len(entries) and set(parts) == {"system", "vendor"},
            "Unexpected or duplicate partition set")
    verified = {}
    for name in ("system", "vendor"):
        entry = parts[name]
        path = images / (name + ".lab.img")
        digest = sha256(path)
        require(entry.get("file") == path.name and entry.get("sha256") == digest
                and entry.get("bytes") == path.stat().st_size == EXPECTED_BYTES[name],
                "Reconstructed image mismatch: " + name)
        verified[name] = {"sha256": digest, "bytes": path.stat().st_size}
    modified_hash, apk_hash = sha256(modified), sha256(apk)
    require(patch.get("format") == "ricefish-ext4-lab-v1"
            and patch.get("source_sha256") == verified["system"]["sha256"]
            and patch.get("apk_sha256") == apk_hash
            and patch.get("image_sha256") == modified_hash
            and modified_hash != verified["system"]["sha256"]
            and patch.get("bytes") == modified.stat().st_size == EXPECTED_BYTES["system"]
            and patch.get("destination") in ("/system/app/RicefishBridge", "/app/RicefishBridge")
            and patch.get("filesystem_checked") is True
            and patch.get("flashable") is False, "Modified image provenance mismatch")
    require(avb.get("format") == "ricefish-stock-avb-research-v1"
            and avb.get("flashable") is False
            and avb.get("independently_trusted_boot_key") is False
            and avb.get("bootability_verified") is False, "Unexpected AVB evidence")
    avb_inputs = avb.get("stock_input_sha256")
    require(isinstance(avb_inputs, dict)
            and all(avb_inputs.get(name + ".img") == verified[name]["sha256"]
                    for name in ("system", "vendor"))
            and avb.get("modified_system_input_sha256") == modified_hash,
            "AVB report does not describe these exact image bytes")
    stock_result, patched_result = avb.get("stock"), avb.get("modified_system")
    require(isinstance(stock_result, dict) and stock_result.get("matches_embedded_avb") is True
            and type(stock_result.get("exit_code")) is int and stock_result["exit_code"] == 0,
            "Stock AVB verification did not pass")
    require(isinstance(patched_result, dict) and patched_result.get("matches_embedded_avb") is False
            and type(patched_result.get("exit_code")) is int and patched_result["exit_code"] != 0,
            "Modified system was not rejected by stock AVB")
    return {"format": "ricefish-lab-evidence-v1", "ota_sha256": STOCK_SHA256,
            "fingerprint": FINGERPRINT, "reconstructed": verified,
            "modified_system_sha256": modified_hash, "apk_sha256": apk_hash,
            "stock_matches_embedded_avb": True, "modified_matches_embedded_avb": False,
            "artifact_consistency_verified": True,
            "hardware_validated": False, "flashable": False,
            "note": "Cross-checks local provenance and fresh lab reports; does not establish OEM trust or flash safety."}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for name in ("ota", "images", "modified", "apk", "reports"):
        p.add_argument("--" + name, type=Path, required=True)
    args = p.parse_args()
    try:
        print(json.dumps(verify(args.ota, args.images, args.modified, args.apk, args.reports), indent=2))
    except (OSError, ValueError, TypeError) as exc:
        p.exit(1, "Lab evidence failed: " + str(exc) + "\n")


if __name__ == "__main__":
    main()
