#!/usr/bin/env python3
"""Read-only diagnostic: no identifiers, no flash, no root."""
import argparse, json, subprocess
PROPS=("ro.product.device","ro.build.fingerprint","ro.build.version.sdk","ro.boot.slot_suffix","ro.boot.verifiedbootstate","ro.boot.flash.locked")
def report(adb="adb"):
    lines=subprocess.run([adb,"devices"],capture_output=True,text=True,check=True,timeout=15).stdout.splitlines()[1:]
    devices=[line.split() for line in lines if line.strip()]
    if len(devices)!=1 or devices[0][1:]!=["device"]: raise ValueError("Connect exactly one authorized device")
    values={p:subprocess.run([adb,"-s",devices[0][0],"shell","getprop",p],capture_output=True,text=True,check=True,timeout=15).stdout.strip() for p in PROPS}
    if values["ro.product.device"]!="ricefish": raise ValueError("Not ricefish")
    return values
if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--adb",default="adb");a=p.parse_args()
    try: print(json.dumps(report(a.adb),indent=2))
    except (OSError,ValueError,subprocess.SubprocessError) as e: p.exit(1,f"Diagnostic failed: {type(e).__name__}\n")
