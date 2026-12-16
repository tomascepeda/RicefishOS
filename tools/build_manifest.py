#!/usr/bin/env python3
"""Create checksum manifest for debug APK artifacts, not an OTA or trusted update."""
import argparse, hashlib, json, re
from pathlib import Path

def manifest(apk,version,commit):
    apk=Path(apk)
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+-dev",version) or not re.fullmatch(r"[a-f0-9]{40}",commit):
        raise ValueError("Invalid version or commit")
    if not apk.is_file() or apk.is_symlink() or apk.suffix!=".apk":raise ValueError("Expected APK")
    h=hashlib.sha256()
    with apk.open("rb") as f:
        for data in iter(lambda:f.read(1024*1024),b""):h.update(data)
    return {"format":"ricefish-debug-build-v1","version":version,"commit":commit,"file":apk.name,
            "bytes":apk.stat().st_size,"sha256":h.hexdigest(),"type":"debug-apk","flashable":False,
            "trusted_update":False,"hardware_validated":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("apk",type=Path)
    p.add_argument("--version",required=True);p.add_argument("--commit",required=True)
    a=p.parse_args();print(json.dumps(manifest(a.apk,a.version,a.commit),indent=2,sort_keys=True))
