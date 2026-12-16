#!/usr/bin/env python3
"""Analyze a catalogued OTA without a connected device or fabricated device report."""
import argparse, collections, hashlib, json, re, struct, zipfile
from pathlib import Path
from .firmware import inspect
from .verify_ota_signature import verify

def research(ota,source):
    result=inspect(ota);meta=result["metadata"]
    if meta.get("post-build")!=source["fingerprint"] or meta.get("ota-type")!="BLOCK":
        raise ValueError("Unexpected candidate fingerprint or OTA type")
    if meta.get("pre-build") or meta.get("pre-build-incremental"):
        raise ValueError("Incremental OTA unsupported")
    entries=[]; transfers=[]; boot=[]
    with zipfile.ZipFile(ota) as z:
        if len(set(z.namelist()))!=len(z.namelist()):raise ValueError("Duplicate ZIP entries")
        for item in z.infolist():
            name=item.filename
            entries.append({"name":name,"bytes":item.file_size,"compressed_bytes":item.compress_size})
            if re.fullmatch(r"[A-Za-z0-9_]+\.transfer\.list",name):
                if item.file_size>16*1024*1024:raise ValueError("Oversized transfer list")
                lines=z.read(name).decode("ascii").splitlines()
                if len(lines)<2 or lines[0] not in {"1","2","3","4"}:raise ValueError("Unknown transfer format")
                header=2 if lines[0]=="1" else 4
                if len(lines)<header:raise ValueError("Truncated header")
                commands=collections.Counter()
                max_block=0
                for line in lines[header:]:
                    fields=line.split()
                    if not fields:continue
                    commands[fields[0]]+=1
                    if fields[0] in {"new","zero","erase"} and len(fields)==2:
                        rr=[int(x) for x in fields[1].split(",")]
                        if len(rr)<3 or rr[0]!=len(rr)-1 or rr[0]%2:raise ValueError("Invalid range")
                        max_block=max(max_block,*rr[1:])
                transfers.append({"partition":name.split(".")[0],"version":int(lines[0]),"declared_blocks":int(lines[1]),
                                  "highest_range_end":max_block,"commands":dict(commands)})
            if name in {"boot.img","recovery.img","vendor_boot.img"}:
                with z.open(item) as f:head=f.read(4096)
                entry={"name":name,"magic":head[:8].hex(),"bytes":item.file_size}
                if head.startswith(b"ANDROID!") and len(head)>=44:
                    version=struct.unpack_from("<I",head,40)[0]
                    entry.update(header_version_candidate=version,kernel_bytes=struct.unpack_from("<I",head,8)[0],
                                 ramdisk_bytes=struct.unpack_from("<I",head,12 if version in (3,4) else 16)[0])
                boot.append(entry)
    signature={"verified_against_catalog_pin":False,"independent_trust":False}
    try:
        v=verify(ota,source["catalog_certificate_sha256"])
        signature["verified_against_catalog_pin"]=v["whole_file_signature_verified"]
        signature["signer_sha256"]=v["signer_certificate_sha256"]
    except (ValueError,OSError,KeyError) as e:signature["error"]=str(e)[:500]
    return {"format":"ricefish-stock-research-v1","sha256":result["sha256"],"metadata":meta,
            "entries":entries,"transfers":transfers,"boot_headers":boot,"signature":signature,
            "physical_compatibility_verified":False,"flashable":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path)
    p.add_argument("--source",type=Path,default=Path("firmware-sources/ricefish-239.json"))
    a=p.parse_args()
    try:print(json.dumps(research(a.ota,json.loads(a.source.read_text())),indent=2))
    except (ValueError,OSError,KeyError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
