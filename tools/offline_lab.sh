#!/usr/bin/env bash
# Local laboratory pipeline. No ADB, no root, no flashing, no vendor binaries uploaded.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ $# -ne 3 ]]; then
  echo "Usage: bash tools/offline_lab.sh OTA.zip APK.apk TRUSTED_CERT_SHA256" >&2; exit 2
fi
ota="$1"; apk="$2"; cert="$3"
fingerprint=$(python3 -c 'import json;print(json.load(open("firmware-sources/ricefish-239.json"))["fingerprint"])')
if [[ -e firmware/lab-images || -e firmware/system-modified.lab.img ]]; then
  echo "Lab outputs already exist; preserve or move them first." >&2; exit 1
fi
mkdir -p firmware
python3 tools/verify_ota_signature.py "$ota" --trusted-cert-sha256 "$cert" > firmware/signature-report.json
python3 -m tools.research_stock "$ota" > firmware/research-report.json
python3 -m tools.reconstruct_lab "$ota" --fingerprint "$fingerprint" --output firmware/lab-images
system=firmware/lab-images/system.lab.img
test -f "$system"
# Select an existing system app root; reject ambiguous or absent layout.
parent=""
for dir in /system/app /app; do
  if debugfs -R "stat $dir" "$system" 2>&1 | grep -q 'Type: directory'; then
    if [[ -n "$parent" ]]; then echo "Ambiguous layout" >&2; exit 1; fi
    parent="$dir"
  fi
done
test -n "$parent"
python3 -m tools.patch_ext4_lab --system "$system" --apk "$apk" --parent "$parent" \
  --output firmware/system-modified.lab.img > firmware/modified-report.json
echo "Offline image candidate generated. NOT FLASHABLE; no SELinux/AVB/device verification."
