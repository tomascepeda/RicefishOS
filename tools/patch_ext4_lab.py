#!/usr/bin/env python3
"""Insert APK into a COPY of a raw ext4 filesystem for local analysis. NOT FLASHABLE."""
import argparse,hashlib,json,os,re,shutil,subprocess,tempfile
from pathlib import Path
from .extract_block_ota import digest

def execute(*args):
    p=subprocess.run(args,capture_output=True,text=True,timeout=180,check=False)
    if p.returncode!=0:raise ValueError(Path(args[0]).name+" failed: "+p.stderr[-500:])
    return p.stdout+p.stderr

def insert(stock,apk,output,parent="/system/app"):
    stock,apk,output=map(Path,(stock,apk,output))
    if parent not in {"/system/app","/app"}:raise ValueError("Choose an inspected system app directory")
    if output.exists() or output.is_symlink():raise ValueError("Output exists")
    if stock.is_symlink() or not stock.is_file() or stock.stat().st_size>16*1024**3:raise ValueError("Expected a local raw image")
    if apk.is_symlink() or not apk.is_file():raise ValueError("Expected a regular APK file")
    # Uncompressed native dependencies may make the signed debug APK larger than its CI ZIP.
    size=apk.stat().st_size
    if not 0<size<=128*1024**2:raise ValueError(f"APK size {size} exceeds the 128 MiB lab limit or is empty")
    with stock.open("rb") as f:
        f.seek(1080)
        if f.read(2)!=b"\x53\xef":raise ValueError("Only raw ext4 supported")
    source_hash=digest(stock)
    execute("e2fsck","-fn",str(stock))
    output.parent.mkdir(parents=True,exist_ok=True)
    dest=parent+"/RicefishBridge"
    with tempfile.TemporaryDirectory(prefix=".ricefish-lab-",dir=output.parent) as d:
        work=Path(d);image=work/"copy.img";local=work/"bridge.apk";dump=work/"check.apk"
        # Paths in debugfs commands are fixed relative names; avoid quoting caller paths in commands.
        shutil.copyfile(stock,image);shutil.copyfile(apk,local)
        def debug(command,write=False):
            args=["debugfs"]
            if write:args.append("-w")
            args.extend(["-R",command,"copy.img"])
            p=subprocess.run(args,cwd=work,capture_output=True,text=True,timeout=60)
            if p.returncode:raise ValueError("debugfs failed")
            return p.stdout+p.stderr
        if "Type: directory" not in debug("stat "+parent):raise ValueError("App directory not found")
        if "File not found" not in debug("stat "+dest):raise ValueError("Destination exists or cannot be inspected")
        debug("mkdir "+dest,True)
        debug("write bridge.apk "+dest+"/RicefishBridge.apk",True)
        for name,mode in [(dest,"040755"),(dest+"/RicefishBridge.apk","0100644")]:
            debug("set_inode_field "+name+" mode "+mode,True)
            debug("set_inode_field "+name+" uid 0",True)
            debug("set_inode_field "+name+" gid 0",True)
        debug("dump "+dest+"/RicefishBridge.apk check.apk")
        if not dump.is_file() or digest(dump)!=digest(apk):raise ValueError("Inserted APK verification failed")
        execute("e2fsck","-fn",str(image))
        if image.stat().st_size!=stock.stat().st_size or digest(stock)!=source_hash:raise ValueError("Unexpected source or size change")
        result={"format":"ricefish-ext4-lab-v1","source_sha256":source_hash,"apk_sha256":digest(apk),
                "image_sha256":digest(image),"bytes":image.stat().st_size,"destination":dest,
                "filesystem_checked":True,"selinux_verified":False,"avb_verified":False,"flashable":False}
        os.link(image,output)
    return result

def verify_apk(apk,apksigner,aapt):
    execute(apksigner,"verify",str(apk))
    info=execute(aapt,"dump","badging",str(apk))
    if not re.search(r"^package: name='ar\.ricefish\.bridge'(?:\s|$)",info,re.MULTILINE):
        raise ValueError("Wrong package identity")

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--system",required=True,type=Path)
    p.add_argument("--apk",required=True,type=Path);p.add_argument("--output",required=True,type=Path)
    p.add_argument("--parent",choices=["/system/app","/app"],required=True)
    p.add_argument("--apksigner",default="apksigner");p.add_argument("--aapt",default="aapt")
    a=p.parse_args()
    try:
        verify_apk(a.apk,a.apksigner,a.aapt)
        print(json.dumps(insert(a.system,a.apk,a.output,a.parent),indent=2))
    except (ValueError,OSError,subprocess.SubprocessError) as e:p.exit(1,f"{e}\n")
