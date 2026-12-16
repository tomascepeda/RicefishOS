#!/usr/bin/env python3
"""Package a systemless Magisk overlay, not a flashable full ROM."""
import argparse, json, re, zipfile
from pathlib import Path

def build(apk, fingerprint, output):
    if not re.fullmatch(r'[A-Za-z0-9_.:/-]{20,256}', fingerprint) or 'ricefish' not in fingerprint.split('/')[:3]:
        raise ValueError('Exact ricefish build fingerprint required')
    with zipfile.ZipFile(apk) as z:
        if 'AndroidManifest.xml' not in z.namelist() or 'classes.dex' not in z.namelist(): raise ValueError('Invalid APK structure')
    guard = '''#!/system/bin/sh
[ "$(getprop ro.product.device)" = "ricefish" ] || abort "Unsupported device"
[ "$(getprop ro.build.fingerprint)" = "FINGERPRINT" ] || abort "Firmware fingerprint mismatch"
ui_print "RicefishOS experimental systemless overlay"
'''.replace('FINGERPRINT', fingerprint)
    entries = {
        'module.prop': 'id=ricefishos\nname=RicefishOS experimental overlay\nversion=0.1.0-dev\nversionCode=1\nauthor=RicefishOS contributors\ndescription=Systemless stock-based ANCS bridge prototype\n',
        'customize.sh': guard,
        'system/app/RicefishBridge/RicefishBridge.apk': Path(apk).read_bytes(),
        'ricefish-build.json': json.dumps({'device':'ricefish','fingerprint':fingerprint,'type':'systemless-overlay'}, sort_keys=True)+'\n',
    }
    with zipfile.ZipFile(output, 'w', compression=zipfile.ZIP_DEFLATED) as z:
        for name, content in sorted(entries.items()):
            info=zipfile.ZipInfo(name, (2020,1,1,0,0,0)); info.compress_type=zipfile.ZIP_DEFLATED
            info.external_attr=(0o100755 if name.endswith('.sh') else 0o100644)<<16
            z.writestr(info, content)

if __name__ == '__main__':
    p=argparse.ArgumentParser(description=__doc__); p.add_argument('--apk',type=Path,required=True); p.add_argument('--fingerprint',required=True); p.add_argument('--output',type=Path,required=True)
    a=p.parse_args()
    try: build(a.apk,a.fingerprint,a.output)
    except (ValueError,OSError,zipfile.BadZipFile) as exc: p.exit(1,f'{exc}\n')
