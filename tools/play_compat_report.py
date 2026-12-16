#!/usr/bin/env python3
"""Read-only on-device package inventory. Never certifies Google Play or starts apps."""
import argparse,json,subprocess
PACKAGES=("com.android.vending","com.google.android.gms","com.google.android.gsf","com.google.android.apps.maps","com.spotify.music")
LAUNCH=("com.android.vending","com.google.android.apps.maps","com.spotify.music")
def shell(adb,serial,*args):
    return subprocess.run([adb,"-s",serial,"shell",*args],capture_output=True,text=True,check=True,timeout=15).stdout.strip()
def parse_packages(output):
    return {line.strip()[8:] for line in output.splitlines() if line.strip().startswith("package:")}
def summarize(installed,disabled,resolved):
    return {p:{"present":p in installed,"enabled":p in installed and p not in disabled,
               "launcher_resolved":(any(line.strip().startswith(p+"/") for line in resolved.get(p,"").splitlines()) if p in LAUNCH else None)}
            for p in PACKAGES}
def report(adb):
    lines=subprocess.run([adb,"devices"],capture_output=True,text=True,check=True,timeout=15).stdout.splitlines()[1:]
    devices=[line.split() for line in lines if line.strip()]
    if len(devices)!=1 or devices[0][1:]!=["device"]:raise ValueError("Connect exactly one authorized watch")
    serial=devices[0][0]
    if shell(adb,serial,"getprop","ro.product.device")!="ricefish":raise ValueError("Not ricefish")
    installed=parse_packages(shell(adb,serial,"pm","list","packages"))
    disabled=parse_packages(shell(adb,serial,"pm","list","packages","-d"))
    resolved={}
    for p in LAUNCH:
        if p in installed and p not in disabled:
            resolved[p]=shell(adb,serial,"cmd","package","resolve-activity","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER","-p",p)
    return {"device":"ricefish","sdk":shell(adb,serial,"getprop","ro.build.version.sdk"),"packages":summarize(installed,disabled,resolved),
            "play_protect_certification":"not_checked","account_access":"not_checked","runtime":"not_checked"}
if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument("--adb",default="adb");a=parser.parse_args()
    try:print(json.dumps(report(a.adb),indent=2))
    except (OSError,ValueError,subprocess.SubprocessError) as e:parser.exit(1,f"Diagnostic failed: {type(e).__name__}\n")
