#!/usr/bin/env python3
"""Offline stock OTA inspection. Does not extract or flash partitions."""
import argparse, hashlib, json, zipfile
from pathlib import Path

def inspect(path):
    digest = hashlib.sha256()
    with open(path, 'rb') as stream:
        for chunk in iter(lambda: stream.read(1024*1024), b''): digest.update(chunk)
    with zipfile.ZipFile(path) as archive:
        name = 'META-INF/com/android/metadata'
        if archive.namelist().count(name) != 1 or archive.getinfo(name).file_size > 65536:
            raise ValueError('Missing, duplicate or oversized OTA metadata')
        metadata = {}
        for line in archive.read(name).decode('utf-8').splitlines():
            if '=' in line:
                key, value = line.split('=', 1)
                if key in metadata: raise ValueError('Duplicate metadata field: '+key)
                metadata[key] = value
        devices = metadata.get('pre-device', '').split('|')
        if devices != ['ricefish']: raise ValueError('Not an exclusive ricefish OTA: '+str(devices))
        if not metadata.get('post-build'): raise ValueError('Missing post-build fingerprint')
        return {'sha256': digest.hexdigest(), 'metadata': metadata, 'payload_present': 'payload.bin' in archive.namelist(), 'signature_verified': False}

if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__); p.add_argument('ota', type=Path)
    a = p.parse_args()
    try: print(json.dumps(inspect(a.ota), indent=2))
    except (ValueError, OSError, zipfile.BadZipFile) as exc: p.exit(1, f'{exc}\n')
