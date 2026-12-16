#!/usr/bin/env python3
"""Download the catalogued stock OTA to local ignored storage; never install or redistribute."""
import argparse, hashlib, hmac, json, os, re, tempfile, urllib.request, urllib.parse, zipfile
from pathlib import Path
try:
    from .firmware import inspect
except ImportError:
    from firmware import inspect

MAX_BYTES=1024*1024*1024
SOURCE=Path(__file__).resolve().parents[1]/"firmware-sources/ricefish-239.json"

def check_url(url, expected_path=None):
    u=urllib.parse.urlsplit(url)
    initial=expected_path is None
    host=u.hostname or ""
    trusted=host=="android.googleapis.com" or (not initial and (
        host in {"ota.googlezip.net","ota-cache1.googlezip.net","ota-cache3.googlezip.net","redirector.gvt1.com"}
        or re.fullmatch(r"r{1,2}[0-9]+---sn-[a-z0-9-]+\.gvt1\.com",host)))
    paths={expected_path,expected_path.replace("/packages/","/packages/data/",1)} if not initial else set()
    if (u.scheme!="https" or not trusted or u.port not in (None,443)
            or u.username or u.password or u.fragment or (initial and u.query)
            or (not initial and u.path not in paths)
            or not re.fullmatch(r"/packages/(?:data/)?ota-api/package/[a-f0-9]{40}\.zip",u.path)):
        raise ValueError("Unexpected download URL host or path: "+host+u.path)

class RestrictedRedirect(urllib.request.HTTPRedirectHandler):
    def __init__(self,path):self.path=path
    def redirect_request(self,req,fp,code,msg,headers,newurl):
        check_url(newurl,self.path)
        return super().redirect_request(req,fp,code,msg,headers,newurl)

def fetch(source,output,expected_hash=None,opener=None):
    if expected_hash is not None and not re.fullmatch(r"[a-fA-F0-9]{64}",expected_hash):
        raise ValueError("Expected SHA-256 must contain 64 hexadecimal characters")
    output=Path(output)
    if output.exists() or output.is_symlink():raise ValueError("Output already exists")
    check_url(source["url"])
    output.parent.mkdir(parents=True,exist_ok=True)
    path=urllib.parse.urlsplit(source['url']).path
    opener=opener or urllib.request.build_opener(RestrictedRedirect(path))
    with tempfile.TemporaryDirectory(prefix=".stock-",dir=output.parent) as directory:
        temp=Path(directory)/"stock.zip"
        h=hashlib.sha256();size=0
        with opener.open(source["url"],timeout=60) as r,temp.open("wb") as f:
            check_url(r.geturl(),path)
            while True:
                chunk=r.read(1024*1024)
                if not chunk:break
                size+=len(chunk)
                if size>MAX_BYTES:raise ValueError("OTA exceeds download limit")
                h.update(chunk);f.write(chunk)
        sha=h.hexdigest()
        if expected_hash and not hmac.compare_digest(sha,expected_hash.lower()):
            raise ValueError("SHA-256 mismatch")
        meta=inspect(temp)["metadata"]
        if (meta.get("pre-device")!=source["device"] or meta.get("post-build")!=source["fingerprint"]
                or meta.get("ota-type")!="BLOCK" or meta.get("pre-build") or meta.get("pre-build-incremental")):
            raise ValueError("Downloaded OTA does not match expected full ricefish build")
        # Hard link publishes atomically without replacing an existing file.
        os.link(temp,output)
    return {"path":str(output),"bytes":size,"sha256":sha,"fingerprint":source["fingerprint"],
            "independent_sha256_matched":expected_hash is not None,"signature_verified":False,"flashable":False}

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--output",type=Path,default=Path("firmware/stock.zip"))
    p.add_argument("--expected-sha256",help="Independently trusted checksum, if available")
    a=p.parse_args()
    try:print(json.dumps(fetch(json.loads(SOURCE.read_text()),a.output,a.expected_sha256),indent=2))
    except (ValueError,OSError,KeyError,zipfile.BadZipFile) as e:p.exit(1,f"{e}\n")
