#!/usr/bin/env bash
# Install and launch only on an explicitly selected Wear OS emulator.
set -euo pipefail
apk=${1:?Usage: wear_emulator_smoke.sh APK emulator-NNNN}
serial=${2:?Pass an emulator serial}
[[ "$serial" =~ ^emulator-[0-9]+$ ]] || { echo "Refusing a non-emulator serial" >&2; exit 1; }
device() { adb -s "$serial" "$@"; }
[[ "$(device shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo "Not an Android emulator" >&2; exit 1; }
device shell pm has-feature android.hardware.type.watch | tr -d '\r' | grep -qx true || { echo "Not a Wear OS image" >&2; exit 1; }
package=ar.ricefish.bridge
component="$package/.DashboardActivity"
device install -r "$apk"
launch=$(device shell am start -W -n "$component" | tr -d '\r')
printf '%s\n' "$launch"
grep -qx 'Status: ok' <<< "$launch"
# A launch acknowledgment alone also occurs when the process crashes just after startup.
# Check the same resumed dashboard more than once.
for _ in 1 2 3; do
  sleep 2
  device shell pidof "$package" >/dev/null
  state=$(device shell dumpsys activity activities)
  grep -Eq '(mResumedActivity|topResumedActivity).*ar\.ricefish\.bridge/(ar\.ricefish\.bridge\.)?\.?DashboardActivity' <<< "$state"
done
echo "RicefishOS dashboard opened in the Wear OS emulator"
