#!/usr/bin/env python3
"""Check a GitHub CI debug APK against its manifest without a device or Android SDK."""

import argparse
import json
from pathlib import Path
from zipfile import BadZipFile, ZipFile

if __package__:
    from .build_manifest import manifest
else:
    from build_manifest import manifest

MAX_MANIFEST_BYTES = 8192


def verify(apk, manifest_path, expected_commit):
    apk, manifest_path = Path(apk), Path(manifest_path)
    if not manifest_path.is_file() or manifest_path.is_symlink():
        raise ValueError("Expected a regular build-manifest.json file")
    with manifest_path.open("rb") as source:
        encoded = source.read(MAX_MANIFEST_BYTES + 1)
    if len(encoded) > MAX_MANIFEST_BYTES:
        raise ValueError("Build manifest exceeds size limit")
    claimed = json.loads(encoded)
    if not isinstance(claimed, dict):
        raise ValueError("Build manifest must be an object")
    version = claimed.get("version")
    if not isinstance(version, str) or claimed.get("commit") != expected_commit:
        raise ValueError("Build manifest does not match the expected CI checkout SHA")
    actual = manifest(apk, version, expected_commit)
    for key, value in actual.items():
        if type(claimed.get(key)) is not type(value) or claimed[key] != value:
            raise ValueError(f"Build manifest mismatch: {key}")
    with ZipFile(apk) as archive:
        for key in ("AndroidManifest.xml", "classes.dex"):
            entries = [entry for entry in archive.infolist() if entry.filename == key]
            if len(entries) != 1 or not entries[0].file_size:
                raise ValueError(f"Expected one nonempty {key}")
    return actual


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--commit", required=True, help="Exact checkout SHA reported by the trusted CI run")
    args = parser.parse_args()
    try:
        result = verify(args.apk, args.manifest, args.commit)
    except (OSError, ValueError, BadZipFile) as error:
        parser.exit(1, f"APK verification failed: {error}\n")
    print(json.dumps(result, indent=2, sort_keys=True))


if __name__ == "__main__":
    main()
