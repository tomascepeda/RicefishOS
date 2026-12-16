#!/usr/bin/env python3
"""Verify Android recovery whole-file signature against an explicitly trusted certificate pin."""
import argparse
import hashlib
import json
import re
import shutil
import struct
import subprocess
import tempfile
from pathlib import Path

def run(*args):
    p=subprocess.run(args,stdout=subprocess.PIPE,stderr=subprocess.PIPE,timeout=300,check=False)
    if p.returncode:raise ValueError("OpenSSL verification failed: "+p.stderr.decode(errors="replace")[:600])
    return p.stdout

def split_signed(ota,content,signature):
    with Path(ota).open("rb") as f:
        f.seek(0,2);size=f.tell()
        if size<28:raise ValueError("Not a signed OTA")
        f.seek(-6,2);footer=f.read(6)
        start,marker,comment=struct.unpack("<HHH",footer)
        if marker!=65535 or not 6<start<=comment or comment+22>size:
            raise ValueError("Invalid Android signature footer")
        f.seek(size-comment-22);eocd=f.read(comment+22)
        if eocd[:4]!=b"PK\x05\x06" or eocd[4:].find(b"PK\x05\x06")!=-1:
            raise ValueError("Invalid or ambiguous ZIP end record")
        if struct.unpack_from("<H",eocd,20)[0]!=comment:
            raise ValueError("ZIP comment mismatch")
        f.seek(size-start);signature.write_bytes(f.read(start-6))
        signed_len=size-comment-2;f.seek(0)
        with content.open("wb") as target:
            remaining=signed_len
            while remaining:
                data=f.read(min(1024*1024,remaining))
                if not data:raise ValueError("Truncated OTA")
                target.write(data);remaining-=len(data)

def verify(ota,pin,openssl="openssl"):
    if not re.fullmatch(r"[a-fA-F0-9]{64}",pin):raise ValueError("Trusted certificate SHA-256 required")
    if not shutil.which(openssl):raise ValueError("OpenSSL executable not found")
    with tempfile.TemporaryDirectory() as d:
        root=Path(d);content=root/"signed";sig=root/"signature.der";signer=root/"signer.pem"
        split_signed(ota,content,sig)
        # noverify skips PKI chain trust only; CMS signature/content verification remains enabled.
        run(openssl,"cms","-verify","-binary","-inform","DER","-in",str(sig),"-content",str(content),
            "-noverify","-signer",str(signer),"-out",str(root/"verified"))
        pem=signer.read_bytes()
        if pem.count(b"-----BEGIN CERTIFICATE-----")!=1:raise ValueError("Exactly one signer required")
        der=run(openssl,"x509","-in",str(signer),"-outform","DER")
        actual=hashlib.sha256(der).hexdigest()
        import hmac
        if not hmac.compare_digest(actual,pin.lower()):raise ValueError("Unexpected signer certificate")
        return {"whole_file_signature_verified":True,"signer_certificate_sha256":actual,
                "trust_basis":"caller-supplied certificate pin; provenance must be established independently",
                "flashable":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("ota",type=Path)
    p.add_argument("--trusted-cert-sha256",required=True);a=p.parse_args()
    try:print(json.dumps(verify(a.ota,a.trusted_cert_sha256),indent=2))
    except (ValueError,OSError,subprocess.SubprocessError) as e:p.exit(1,f"{e}\n")
