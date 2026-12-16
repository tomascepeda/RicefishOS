#!/usr/bin/env python3
"""Read AVB descriptors and footers; never write or weaken verified boot."""
import argparse, hashlib, json, re, struct, zipfile
from pathlib import Path
TAGS={0:"property",1:"hashtree",2:"hash",3:"kernel_cmdline",4:"chain_partition"}

def name_at(data,start,n):
    if not 0<n<=128 or start+n>len(data):raise ValueError("Invalid partition name length")
    name=data[start:start+n].decode("ascii")
    if not re.fullmatch(r"[A-Za-z0-9_.-]+",name):raise ValueError("Invalid partition name")
    return name

def descriptors(data):
    if len(data)<256 or data[:4]!=b"AVB0":raise ValueError("Invalid vbmeta header")
    auth,aux=struct.unpack_from(">QQ",data,12)
    offset,size=struct.unpack_from(">QQ",data,96)
    if 256+auth+aux>len(data) or offset+size>aux:raise ValueError("Invalid auxiliary block")
    start=256+auth+offset;end=start+size;out=[]
    while start<end:
        if end-start<16:raise ValueError("Truncated descriptor")
        tag,n=struct.unpack_from(">QQ",data,start)
        if n%8 or n>end-start-16:raise ValueError("Invalid descriptor size")
        d=data[start:start+16+n];row={"tag":tag,"type":TAGS.get(tag,"unknown"),"bytes":len(d)}
        if tag==1:
            if len(d)<180:raise ValueError("Short hashtree")
            image,tree_offset,tree_size=struct.unpack_from(">QQQ",d,20)
            plen,slen,dlen,flags=struct.unpack_from(">IIII",d,104)
            if 180+plen+slen+dlen>len(d):raise ValueError("Truncated hashtree payload")
            row.update(partition=name_at(d,180,plen),image_bytes=image,tree_offset=tree_offset,
                       tree_bytes=tree_size,algorithm=d[72:104].rstrip(b"\0").decode("ascii"),flags=flags)
        elif tag==2:
            if len(d)<132:raise ValueError("Short hash")
            image=struct.unpack_from(">Q",d,16)[0];plen,slen,dlen,flags=struct.unpack_from(">IIII",d,56)
            if 132+plen+slen+dlen>len(d):raise ValueError("Truncated hash payload")
            row.update(partition=name_at(d,132,plen),image_bytes=image,
                       algorithm=d[24:56].rstrip(b"\0").decode("ascii"),flags=flags)
        elif tag==4:
            if len(d)<92:raise ValueError("Short chain descriptor")
            loc,plen,klen=struct.unpack_from(">III",d,16)
            if 92+plen+klen>len(d):raise ValueError("Truncated chain payload")
            row.update(partition=name_at(d,92,plen),rollback_location=loc,
                       key_sha256=hashlib.sha256(d[92+plen:92+plen+klen]).hexdigest())
        out.append(row);start+=len(d)
    return out

def footer(path):
    size=path.stat().st_size
    if size<64:return None
    with path.open("rb") as f:
        f.seek(-64,2);data=f.read(64)
        if data[:4]!=b"AVBf":return None
        major,minor,original,offset,length=struct.unpack_from(">IIQQQ",data,4)
        if original>offset or offset+length>size-64 or length>1024*1024:raise ValueError("Invalid AVB footer")
        f.seek(offset);vb=f.read(length)
    return {"version":[major,minor],"original_bytes":original,"vbmeta_offset":offset,
            "vbmeta_bytes":length,"descriptors":descriptors(vb)}

def inspect(ota,images):
    with zipfile.ZipFile(ota) as z:
        if z.namelist().count("vbmeta.img")!=1 or z.getinfo("vbmeta.img").file_size>1024*1024:
            raise ValueError("Missing or oversized vbmeta")
        top=descriptors(z.read("vbmeta.img"))
    parts={p.name:footer(p) for p in sorted(images.glob("*.lab.img")) if p.is_file() and not p.is_symlink()}
    return {"format":"ricefish-avb-inventory-v1","top_level_descriptors":top,"partition_footers":parts,
            "cryptographic_avb_validation":False,"flashable":False,
            "note":"Changing verified partition bytes requires a compatible trusted signing and boot policy. No verification bypass is generated."}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path);p.add_argument("--images",required=True,type=Path);a=p.parse_args()
    try:print(json.dumps(inspect(a.ota,a.images),indent=2))
    except (ValueError,OSError,UnicodeError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
