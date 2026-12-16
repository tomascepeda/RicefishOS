#!/usr/bin/env python3
"""Inspect the actual system app labels and Android file-context rules, read-only."""
import argparse,json,re,subprocess,tempfile
from pathlib import Path

def debug(image,command):
    r=subprocess.run(["debugfs","-R",command,str(image)],capture_output=True,text=True,timeout=30)
    if r.returncode:raise ValueError("debugfs failed")
    return r.stdout+r.stderr

def audit(image):
    image=Path(image).resolve()
    if not image.is_file():raise ValueError("Missing image")
    parents=[p for p in ("/system/app","/app") if "Type: directory" in debug(image,"stat "+p)]
    if len(parents)!=1:raise ValueError("Ambiguous system app layout")
    parent=parents[0]
    root=debug(image,"ea_list "+parent)
    label=re.search(r'security\.selinux[^\n]*"(u:object_r:[A-Za-z0-9_]+:s0)"',root)
    # Dump fixed file-context paths into a temporary working directory without mounting.
    rules=[];contexts=[]
    with tempfile.TemporaryDirectory() as d:
        for candidate in ("/system/etc/selinux/plat_file_contexts","/etc/selinux/plat_file_contexts"):
            path=Path(d)/"contexts"
            if path.exists():path.unlink()
            if "Type: regular" not in debug(image,"stat "+candidate):continue
            debug(image,"dump "+candidate+" "+str(path))
            if not path.is_file() or path.stat().st_size>8*1024*1024:raise ValueError("Invalid context file")
            contexts.append(candidate)
            for line in path.read_text(errors="strict").splitlines():
                line=line.strip()
                if line and not line.startswith("#") and (line.startswith("/system") or line.startswith("/app")):
                    fields=line.split()
                    if len(fields)<2:continue
                    try:
                        if re.fullmatch(fields[0],"/system/app/RicefishBridge") or re.fullmatch(fields[0],"/system/app/RicefishBridge/RicefishBridge.apk"):
                            rules.append(line)
                    except re.error:continue
    return {"format":"ricefish-selinux-audit-v1","image_app_root":parent,
            "parent_label_candidate":label.group(1) if label else None,"context_files":contexts,
            "matching_platform_rules_candidates":rules,"policy_resolution_verified":False,
            "runtime_enforcement_verified":False,"flashable":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("image",type=Path);a=p.parse_args()
    try:print(json.dumps(audit(a.image),indent=2))
    except (ValueError,OSError,subprocess.SubprocessError) as e:p.exit(1,f"{e}\n")
