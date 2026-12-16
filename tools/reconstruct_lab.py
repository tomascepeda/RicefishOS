#!/usr/bin/env python3
"""Reconstruct full BLOCK OTA data for filesystem analysis, never for flashing."""
import argparse, json, re, tempfile, zipfile
from pathlib import Path
from .extract_block_ota import BLOCK,MAX_BLOCKS,MAX_COMMANDS,ranges,copy_exact,decode_brotli,digest
from .firmware import inspect

def parse_lab(text):
    lines=text.splitlines()
    if len(lines)<2 or lines[0] not in {"1","2","3","4"}:raise ValueError("Unsupported version")
    header=2 if lines[0]=="1" else 4
    if len(lines)<header or len(lines)-header>MAX_COMMANDS:raise ValueError("Bad header")
    if not re.fullmatch(r"[0-9]{1,10}",lines[1]):raise ValueError("Bad write count")
    declared=int(lines[1])
    if any(not re.fullmatch(r"0+",x) for x in lines[2:header]):raise ValueError("Stash unsupported")
    commands=[];occupied=[];written=0;highest=0
    for line in lines[header:]:
        f=line.split()
        if len(f)!=2 or f[0] not in {"new","zero","erase"}:raise ValueError("Incremental/unsupported command")
        rr=ranges(f[1],MAX_BLOCKS)
        commands.append((f[0],rr))
        occupied.extend((a,b) for a,b in rr)
        highest=max(highest,rr[-1][1])
        if f[0]!="erase":written+=sum(b-a for a,b in rr)
    if not highest or written!=declared:raise ValueError("Write count mismatch")
    occupied.sort()
    if any(b>c for (_,b),(c,_) in zip(occupied,occupied[1:])):raise ValueError("Overlapping ranges")
    return highest,commands

def reconstruct(transfer,source,target):
    size,commands=parse_lab(transfer)
    target.truncate(size*BLOCK)
    target.seek(size*BLOCK-1);target.write(b"\0");target.seek(0)
    zeros=b"\0"*(1024*1024)
    for cmd,rr in commands:
        for a,b in rr:
            if cmd=="erase":continue # Unspecified content is represented by holes in a NEW output file.
            target.seek(a*BLOCK);left=(b-a)*BLOCK
            if cmd=="new":copy_exact(source,target,left)
            else:
                while left:
                    n=min(left,len(zeros));target.write(zeros[:n]);left-=n
    if source.read(1):raise ValueError("Trailing new data")
    return size*BLOCK

def lab(ota,fingerprint,out):
    info=inspect(ota)
    meta=info["metadata"]
    if meta.get("post-build")!=fingerprint or meta.get("ota-type")!="BLOCK" or meta.get("pre-build") or meta.get("pre-build-incremental") or info["payload_present"]:
        raise ValueError("Expected full BLOCK candidate")
    out=Path(out)
    if out.exists():raise ValueError("Output already exists")
    out.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(dir=out.parent) as temp:
        stage=Path(temp)/"images";stage.mkdir();entries=[]
        with zipfile.ZipFile(ota) as z:
            names=z.namelist()
            if len(set(names))!=len(names):raise ValueError("Duplicate entries")
            for item in names:
                if not re.fullmatch(r"[A-Za-z0-9_]+\.transfer\.list",item):continue
                if z.getinfo(item).file_size>16*1024*1024:raise ValueError("Oversized transfer list")
                part=item.split(".")[0]
                choices=[n for n in (part+".new.dat",part+".new.dat.br") if n in names]
                if len(choices)!=1:raise ValueError("Missing or ambiguous data")
                transfer=z.read(item).decode("ascii");size,commands=parse_lab(transfer)
                expected=sum((b-a)*BLOCK for c,rr in commands if c=="new" for a,b in rr)
                p=stage/(part+".lab.img")
                with z.open(choices[0]) as stream,p.open("w+b") as dest:
                    if choices[0].endswith(".br"):
                        with tempfile.TemporaryFile() as decoded:
                            decode_brotli(stream,decoded,expected);reconstruct(transfer,decoded,dest)
                    else:reconstruct(transfer,stream,dest)
                entries.append({"partition":part,"file":p.name,"bytes":p.stat().st_size,"sha256":digest(p)})
        if not entries:raise ValueError("No block partitions")
        result={"format":"ricefish-lab-images-v1","fingerprint":fingerprint,"source_sha256":info["sha256"],"images":entries,
                "unknown_blocks_zero_filled":True,"partition_size_verified":False,"signature_verified":False,"flashable":False}
        (stage/"manifest.json").write_text(json.dumps(result,indent=2)+"\n");stage.rename(out)
    return result

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path);p.add_argument("--fingerprint",required=True);p.add_argument("--output",required=True,type=Path)
    a=p.parse_args()
    try:print(json.dumps(lab(a.ota,a.fingerprint,a.output),indent=2))
    except (OSError,ValueError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
