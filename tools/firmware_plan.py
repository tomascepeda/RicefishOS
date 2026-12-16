#!/usr/bin/env python3
"""Generate a read-only stock firmware inventory; never modifies or flashes an image."""
import argparse, hashlib, hmac, json, re, zipfile
from pathlib import Path
try:
    from .firmware import inspect
except ImportError:
    from firmware import inspect

def plan(ota, expected_sha256, device):
    if not re.fullmatch(r"[0-9a-fA-F]{64}", expected_sha256):
        raise ValueError("An independently obtained SHA-256 is required")
    if device.get("ro.product.device") != "ricefish":
        raise ValueError("Device report is not ricefish")
    info=inspect(ota)
    if not hmac.compare_digest(info["sha256"],expected_sha256.lower()):
        raise ValueError("OTA SHA-256 mismatch")
    metadata=info["metadata"]
    fp=metadata.get("post-build")
    if device.get("ro.build.fingerprint")!=fp:
        raise ValueError("OTA and running firmware fingerprints differ")
    if not fp or not fp.lower().startswith("mobvoi/ricefish/ricefish:"):
        raise ValueError("Unexpected fingerprint")
    if metadata.get("pre-build") or metadata.get("pre-build-incremental"):
        raise ValueError("Incremental OTA is not supported")
    with zipfile.ZipFile(ota) as z:
        names=z.namelist()
        if len(names)!=len(set(names)): raise ValueError("Duplicate ZIP entries")
        block=[]
        for entry in z.infolist():
            name=entry.filename
            if re.fullmatch(r"[A-Za-z0-9_]+\.transfer\.list",name):
                part=name.split(".")[0]
                if entry.file_size>16*1024*1024: raise ValueError("Oversized transfer list")
                raw=z.read(name).decode("ascii").splitlines()
                if len(raw)<2 or raw[0] not in {"1","2","3","4"} or not raw[1].isdigit():
                    raise ValueError("Invalid block transfer list")
                data=[n for n in (part+".new.dat",part+".new.dat.br") if n in names]
                if len(data)!=1: raise ValueError("Missing or ambiguous partition data")
                block.append({"partition":part,"transfer_list":name,"data":data[0],"declared_blocks":int(raw[1]),"data_bytes":z.getinfo(data[0]).file_size})
        raw_images=[{"name":n,"size":z.getinfo(n).file_size} for n in names if re.fullmatch(r"[A-Za-z0-9_]+\.img",n)]
        if not block and not raw_images and not info["payload_present"]: raise ValueError("Unknown OTA image layout")
    return {"format":"ricefish-firmware-inventory-v1","fingerprint":fp,"sha256":info["sha256"],
            "ota_type":metadata.get("ota-type","unknown"),"block_partitions":block,"raw_images":raw_images,
            "payload_present":info["payload_present"],"device_report":{k:device.get(k) for k in ("ro.product.device","ro.build.fingerprint","ro.boot.slot_suffix","ro.boot.verifiedbootstate","ro.boot.flash.locked")},
            "signature_verified":False,"flashable":False,
            "next_gate":"Verify OEM signature, recovery compatibility, partition mapping and restore on hardware before any modification."}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path);p.add_argument("--sha256",required=True);p.add_argument("--device-report",type=Path,required=True)
    a=p.parse_args()
    try: print(json.dumps(plan(a.ota,a.sha256,json.loads(a.device_report.read_text())),indent=2))
    except (OSError,ValueError,zipfile.BadZipFile) as exc:p.exit(1,f"{exc}\n")
