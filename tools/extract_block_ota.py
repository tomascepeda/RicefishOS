#!/usr/bin/env python3
"""Offline extraction of full new/zero BLOCK OTAs. Does not flash, sign or change firmware."""
import argparse
import hashlib
import json
import re
import shutil
import tempfile
import zipfile
from pathlib import Path

try:
    from .firmware_plan import plan
except ImportError:
    from firmware_plan import plan

BLOCK=4096
MAX_BLOCKS=4*1024*1024
MAX_COMMANDS=200000

def ranges(value, blocks):
    tokens=value.split(",")
    if not all(re.fullmatch(r"[0-9]{1,10}",x) for x in tokens):
        raise ValueError("Invalid range")
    nums=list(map(int,tokens))
    if nums[0]!=len(nums)-1 or nums[0]<2 or nums[0]%2:
        raise ValueError("Invalid range count")
    result=[]
    for a,b in zip(nums[1::2],nums[2::2]):
        if not 0<=a<b<=blocks:raise ValueError("Range outside image")
        if result and a<result[-1][1]:raise ValueError("Unsorted or overlapping ranges")
        result.append((a,b))
    return result

def parse_transfer(text):
    lines=text.splitlines()
    if len(lines)<2 or lines[0] not in {"1","2","3","4"}:
        raise ValueError("Unsupported transfer format")
    version=int(lines[0])
    if not re.fullmatch(r"[0-9]{1,10}",lines[1]):raise ValueError("Invalid block count")
    blocks=int(lines[1])
    if not 1<=blocks<=MAX_BLOCKS:raise ValueError("Image size outside supported bounds")
    header=2 if version==1 else 4
    if len(lines)<header or len(lines)-header>MAX_COMMANDS:raise ValueError("Invalid transfer list size")
    if version>1 and any(not re.fullmatch(r"[0-9]{1,10}",x) or int(x)!=0 for x in lines[2:4]):
        raise ValueError("Stash-based OTA unsupported")
    commands=[]; occupied=[]
    for line in lines[header:]:
        fields=line.split()
        if len(fields)!=2 or fields[0] not in {"new","zero","erase"}:
            raise ValueError("Incremental or unsupported transfer command")
        rr=ranges(fields[1],blocks)
        if fields[0]!="erase":occupied.extend(rr)
        commands.append((fields[0],rr))
    # Erase semantics are device-dependent; reject rather than silently fabricate bytes.
    if any(c=="erase" for c,_ in commands):raise ValueError("Erase transfer command unsupported")
    occupied.sort()
    cursor=0
    for a,b in occupied:
        if a!=cursor:raise ValueError("Incomplete or overlapping target image")
        cursor=b
    if cursor!=blocks:raise ValueError("Incomplete target image")
    return blocks,commands

def copy_exact(source,target,size):
    while size:
        part=source.read(min(size,1024*1024))
        if not part:raise ValueError("Truncated block data")
        target.write(part);size-=len(part)

def reconstruct(transfer,source,target):
    blocks,commands=parse_transfer(transfer)
    target.truncate(blocks*BLOCK)
    zeros=b"\0"*(1024*1024)
    for command,rr in commands:
        for a,b in rr:
            target.seek(a*BLOCK);size=(b-a)*BLOCK
            if command=="new":copy_exact(source,target,size)
            else:
                while size:
                    n=min(size,len(zeros));target.write(zeros[:n]);size-=n
    if source.read(1):raise ValueError("Unexpected trailing block data")
    return blocks*BLOCK

def decode_brotli(source,destination,limit):
    try:import brotli
    except ImportError as e:raise ValueError("Install Brotli using requirements-firmware.txt") from e
    decoder=brotli.Decompressor();total=0
    while True:
        chunk=source.read(4096)
        if not chunk:break
        data=decoder.process(chunk);total+=len(data)
        if total>limit:raise ValueError("Decompressed block data exceeds expected size")
        destination.write(data)
    if not decoder.is_finished():raise ValueError("Truncated Brotli stream")
    destination.seek(0)

def digest(path):
    h=hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda:f.read(1024*1024),b""):h.update(chunk)
    return h.hexdigest()

def extract(ota,sha256,device,output):
    inventory=plan(ota,sha256,device)
    if not inventory["block_partitions"]:raise ValueError("Only full BLOCK OTA supported")
    if inventory["payload_present"]:raise ValueError("Mixed or payload OTA unsupported")
    output=Path(output)
    if output.exists():raise ValueError("Output already exists")
    output.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(prefix=".ricefish-",dir=output.parent) as directory:
        stage=Path(directory);images=stage/"images";images.mkdir();report=[]
        with zipfile.ZipFile(ota) as archive:
            for entry in inventory["block_partitions"]:
                part=entry["partition"]
                transfer=archive.read(entry["transfer_list"]).decode("ascii")
                blocks,commands=parse_transfer(transfer)
                expected=sum((b-a)*BLOCK for cmd,rr in commands if cmd=="new" for a,b in rr)
                image=images/(part+".img")
                with archive.open(entry["data"]) as compressed,image.open("w+b") as target:
                    if entry["data"].endswith(".br"):
                        with tempfile.TemporaryFile() as decoded:
                            decode_brotli(compressed,decoded,expected)
                            reconstruct(transfer,decoded,target)
                    else:reconstruct(transfer,compressed,target)
                report.append({"partition":part,"file":image.name,"bytes":blocks*BLOCK,"sha256":digest(image)})
        manifest={"format":"ricefish-offline-extraction-v1","source_sha256":inventory["sha256"],
                  "fingerprint":inventory["fingerprint"],"images":report,"signature_verified":False,"flashable":False}
        (images/"manifest.json").write_text(json.dumps(manifest,indent=2,sort_keys=True)+"\n")
        images.rename(output)
    return manifest

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path);p.add_argument("--sha256",required=True)
    p.add_argument("--device-report",type=Path,required=True);p.add_argument("--output",type=Path,required=True)
    a=p.parse_args()
    try:print(json.dumps(extract(a.ota,a.sha256,json.loads(a.device_report.read_text()),a.output),indent=2))
    except (OSError,ValueError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
