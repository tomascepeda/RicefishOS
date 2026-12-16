#!/usr/bin/env python3
"""Read-only boot and AVB metadata inventory for an offline OTA. Does not validate bootability."""
import argparse, hashlib, json, re, struct, zipfile, zlib
from pathlib import Path
MAX_BOOT=64*1024*1024
MAX_KERNEL=64*1024*1024

def boot_metadata(data):
    if len(data)<48 or data[:8]!=b"ANDROID!":raise ValueError("Unsupported Android boot header")
    version=struct.unpack_from("<I",data,40)[0]
    if version not in (0,1,2):raise ValueError("Only legacy boot headers supported")
    kernel,ramdisk=struct.unpack_from("<I",data,8)[0],struct.unpack_from("<I",data,16)[0]
    page=struct.unpack_from("<I",data,36)[0]
    if page not in (2048,4096,8192,16384,32768,65536) or kernel<=0 or page+kernel>len(data):
        raise ValueError("Invalid boot layout")
    raw=data[page:page+kernel]
    kind="raw-or-unknown";decoded=raw
    if raw.startswith(b"\x1f\x8b"):
        kind="gzip"
        d=zlib.decompressobj(31);decoded=d.decompress(raw,MAX_KERNEL+1)
        if len(decoded)>MAX_KERNEL or not d.eof:raise ValueError("Kernel decompression incomplete or exceeds limit")
    elif raw.startswith(b"\x04\x22\x4d\x18"):kind="lz4-frame"
    elif raw.startswith(b"\x02\x21\x4c\x18"):kind="lz4-legacy"
    elif raw.startswith(b"\xfd7zXZ\x00"):kind="xz"
    banner=re.search(rb"Linux version [0-9][\x20-\x7e]{0,240}",decoded)
    return {"header_version":version,"page_size":page,"kernel_bytes":kernel,"ramdisk_bytes":ramdisk,
            "kernel_compression":kind,"kernel_sha256":hashlib.sha256(raw).hexdigest(),
            "linux_version_candidate":banner.group().decode("ascii") if banner else None}

def avb_metadata(data):
    if len(data)<256 or data[:4]!=b"AVB0":raise ValueError("Invalid vbmeta header")
    major,minor,auth,aux,algorithm=struct.unpack_from(">IIQQI",data,4)
    if auth+aux+256>len(data):raise ValueError("Truncated vbmeta")
    rollback,flags,location=struct.unpack_from(">QII",data,112)
    return {"required_libavb":[major,minor],"algorithm_type":algorithm,"authentication_bytes":auth,
            "auxiliary_bytes":aux,"rollback_index":rollback,"flags":flags,"rollback_index_location":location,
            "cryptographic_avb_validation":False}

def inspect(ota):
    with zipfile.ZipFile(ota) as z:
        def read(name,limit):
            if z.namelist().count(name)!=1 or z.getinfo(name).file_size>limit:raise ValueError("Missing or oversized "+name)
            return z.read(name)
        return {"format":"ricefish-boot-inventory-v1","boot":boot_metadata(read("boot.img",MAX_BOOT)),
                "vbmeta":avb_metadata(read("vbmeta.img",1024*1024)),
                "physical_compatibility_verified":False,"flashable":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path);a=p.parse_args()
    try:print(json.dumps(inspect(a.ota),indent=2))
    except (OSError,ValueError,zipfile.BadZipFile,zlib.error) as e:p.exit(1,f"{e}\n")
