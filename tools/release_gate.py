#!/usr/bin/env python3
"""Check a release evidence record; does not sign, install or certify a ROM."""
import argparse,json,re
from pathlib import Path
GATES=("oem_certificate_independently_trusted","device_fingerprint_matched","partition_layout_verified",
       "apk_runtime_verified","selinux_enforcing_tested","verified_boot_chain_validated",
       "recovery_compatible","backup_restore_tested","modified_image_boot_tested","rollback_tested")
def assess(record):
    if record.get("device")!="ricefish":raise ValueError("Expected ricefish evidence")
    evidence=record.get("gates",{})
    missing=[]
    for gate in GATES:
        item=evidence.get(gate)
        if not isinstance(item,dict) or item.get("passed") is not True or not isinstance(item.get("evidence"),str) or not item["evidence"].strip():
            missing.append(gate)
    return {"missing":missing,"all_documented":not missing,
            "automatically_certified":False,"flash_authorized":False,
            "note":"Evidence records are declarations, not independent verification. Human review is required."}
if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("record",type=Path);a=p.parse_args()
    try:
        r=assess(json.loads(a.record.read_text()));print(json.dumps(r,indent=2));raise SystemExit(1 if r["missing"] else 0)
    except (ValueError,OSError,TypeError,AttributeError) as e:p.exit(2,f"{e}\n")
