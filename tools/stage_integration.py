#!/usr/bin/env python3
"""Prepare a reproducible system integration candidate. Never repack or flash images."""
import argparse
import hashlib
import json
import re
import zipfile
from pathlib import Path
from .extract_block_ota import digest

MAX_APK=64*1024*1024

def stage(apk, images, output):
    apk,images,output=map(Path,(apk,images,output))
    if output.exists():raise ValueError("Output already exists")
    manifest=json.loads((images/"manifest.json").read_text())
    if manifest.get("format")!="ricefish-offline-extraction-v1" or manifest.get("flashable") is not False:
        raise ValueError("Expected offline extraction manifest")
    fp=manifest.get("fingerprint","")
    if not re.fullmatch(r"[A-Za-z0-9_.:/-]{20,256}",fp) or not fp.lower().startswith("mobvoi/ricefish/ricefish:"):
        raise ValueError("Not a ricefish fingerprint")
    entries=manifest.get("images",[])
    if not isinstance(entries,list) or not entries:raise ValueError("Missing extracted images")
    verified={}
    for entry in entries:
        part=entry["partition"]
        if not re.fullmatch(r"[A-Za-z0-9_]+",part) or entry["file"]!=part+".img" or part in verified:
            raise ValueError("Invalid or duplicate image")
        path=images/entry["file"]
        if path.is_symlink() or not path.is_file() or path.stat().st_size!=entry["bytes"] or digest(path)!=entry["sha256"]:
            raise ValueError("Image differs from extraction manifest: "+part)
        verified[part]=entry["sha256"]
    if "system" not in verified:raise ValueError("Missing system image")
    if not 0<apk.stat().st_size<=MAX_APK:raise ValueError("APK size outside limits")
    data=apk.read_bytes()
    import io
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        names=z.namelist()
        if len(names)!=len(set(names)) or not {"AndroidManifest.xml","classes.dex"}.issubset(names):
            raise ValueError("Invalid APK container")
    # This is a staging tree, not an Android update package.
    metadata={"format":"ricefish-integration-stage-v1","fingerprint":fp,"stock_sha256":manifest.get("source_sha256"),
              "image_sha256":verified,"apk_sha256":hashlib.sha256(data).hexdigest(),
              "signature_verified":False,"flashable":False,
              "next_gate":"Verify APK signing and package identity, OEM firmware, filesystem layout, permissions, SELinux and AVB before image integration."}
    payload={"stage/system/app/RicefishBridge/RicefishBridge.apk":data,
             "integration.json":json.dumps(metadata,sort_keys=True,indent=2)+"\n",
             "NOT_FLASHABLE.txt":"Offline integration candidate. No update-binary, boot image, modified partition, or recovery installer.\n"}
    with output.open("xb") as stream,zipfile.ZipFile(stream,"w",compression=zipfile.ZIP_DEFLATED) as z:
        for name,value in sorted(payload.items()):
            info=zipfile.ZipInfo(name,(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
            info.external_attr=0o100644<<16
            z.writestr(info,value)
    return metadata

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--apk",required=True,type=Path)
    p.add_argument("--images",required=True,type=Path);p.add_argument("--output",required=True,type=Path)
    a=p.parse_args()
    try:print(json.dumps(stage(a.apk,a.images,a.output),indent=2))
    except (ValueError,OSError,KeyError,TypeError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
