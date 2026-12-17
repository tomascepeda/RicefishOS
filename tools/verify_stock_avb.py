#!/usr/bin/env python3
"""Compare stock Ricefish image bytes with Android Verified Boot, offline only."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

AOSP_SHA256 = "cdd9bfcbaece2f8fd851ff36c5c65a202f00dee597e712491aeadc58cc7837fa"
STOCK_SHA256 = "4c7cd55592b2e90523f3b6fee37e709e579db27b374ab3c5dc30dc5f70eb0156"
PARTITION = re.compile(r"[a-z0-9_]+\.img")
MAX_RAW = 128 * 1024 * 1024
MAX_FILE = 2 * 1024 * 1024 * 1024


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def verify_staged(tool, vbmeta):
    if tool.stat().st_size > 1024 * 1024 or digest(tool) != AOSP_SHA256:
        raise ValueError("Unexpected AOSP avbtool bytes")
    with vbmeta.open("rb") as stream:
        header = stream.read(256)
    if len(header) != 256 or header[:4] != b"AVB0" or header[28:32] == b"\0" * 4:
        raise ValueError("Unsigned or invalid top-level vbmeta")
    result = subprocess.run(
        [sys.executable, str(tool), "verify_image", "--image", str(vbmeta),
         "--follow_chain_partitions"],
        stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        encoding="utf-8", errors="replace", timeout=240, check=False,
    )
    return {
        "matches_embedded_avb": result.returncode == 0,
        "exit_code": result.returncode,
        "verifier_output": result.stdout.replace(str(vbmeta.parent) + "/", "")[-16000:],
    }


def stage(ota, images, folder):
    staged = set()
    with zipfile.ZipFile(ota) as stock:
        for entry in stock.infolist():
            name = entry.filename
            if not PARTITION.fullmatch(name):
                continue
            if name in staged or not 0 < entry.file_size <= MAX_RAW:
                raise ValueError("Unexpected raw image entry: " + name)
            staged.add(name)
            with stock.open(entry) as source, (folder / name).open("xb") as target:
                shutil.copyfileobj(source, target)
    for name in ("system", "vendor"):
        image = images / (name + ".lab.img")
        if name + ".img" in staged or not image.is_file() or image.is_symlink():
            raise ValueError("Missing or ambiguous reconstructed image: " + name)
        if not 0 < image.stat().st_size <= MAX_FILE:
            raise ValueError("Unexpected reconstructed size: " + name)
        (folder / (name + ".img")).symlink_to(image.resolve())
        staged.add(name + ".img")
    if "vbmeta.img" not in staged:
        raise ValueError("No vbmeta image")
    return sorted(staged)


def assess(ota, images, tool, modified=None):
    if digest(ota) != STOCK_SHA256:
        raise ValueError("OTA bytes differ from the pinned research sample")
    with tempfile.TemporaryDirectory(prefix="ricefish-avb-") as temp:
        folder = Path(temp)
        names = stage(ota, images, folder)
        stock_digests = {name: digest(folder / name) for name in names}
        stock_result = verify_staged(tool.resolve(), folder / "vbmeta.img")
        if any(digest(folder / name) != value for name, value in stock_digests.items()):
            raise ValueError("Stock input changed during AVB verification")
        modified_digest = None
        modified_result = None
        if modified is not None:
            if (not modified.is_file() or modified.is_symlink()
                    or modified.stat().st_size != (images / "system.lab.img").stat().st_size
                    or modified.samefile(images / "system.lab.img")):
                raise ValueError("Expected a separate, equally sized lab copy of system")
            (folder / "system.img").unlink()
            (folder / "system.img").symlink_to(modified.resolve())
            modified_digest = digest(modified)
            modified_result = verify_staged(tool.resolve(), folder / "vbmeta.img")
            if digest(modified) != modified_digest or any(
                    digest(folder / name) != value for name, value in stock_digests.items()
                    if name != "system.img"):
                raise ValueError("Modified inputs changed during AVB verification")
    return {
        "format": "ricefish-stock-avb-research-v1",
        "staged_images": names,
        "stock_input_sha256": stock_digests,
        "modified_system_input_sha256": modified_digest,
        "stock": stock_result,
        "modified_system": modified_result,
        "independently_trusted_boot_key": False,
        "bootability_verified": False,
        "flashable": False,
        "note": "An embedded-key pass is not proof the TicWatch trusts that key. A rejection is recorded as evidence, not overridden.",
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("ota", type=Path)
    parser.add_argument("--images", type=Path, required=True)
    parser.add_argument("--avbtool", type=Path, required=True)
    parser.add_argument("--modified-system", type=Path)
    args = parser.parse_args()
    try:
        print(json.dumps(assess(args.ota, args.images, args.avbtool, args.modified_system), indent=2))
    except (OSError, ValueError, subprocess.SubprocessError, zipfile.BadZipFile) as exc:
        parser.exit(1, "AVB research failed: " + str(exc) + "\n")


if __name__ == "__main__":
    main()
