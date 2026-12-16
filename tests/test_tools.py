import tempfile, unittest, zipfile
from pathlib import Path
from tools.firmware import inspect
from tools.build_overlay import build

class ToolsTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.addCleanup(self.tmp.cleanup); self.root=Path(self.tmp.name)
    def ota(self, device):
        p=self.root/'ota.zip'
        with zipfile.ZipFile(p,'w') as z:
            z.writestr('META-INF/com/android/metadata',f'pre-device={device}\npost-build=mobvoi/ricefish/ricefish:11/test/1:user/release-keys\n'); z.writestr('payload.bin',b'test')
        return p
    def test_ota_valid(self):
        result=inspect(self.ota('ricefish')); self.assertTrue(result['payload_present']); self.assertFalse(result['signature_verified']); self.assertEqual(len(result['sha256']),64)
    def test_wrong_device(self):
        for device in ['rubyfish','ricefish|rover','']:
            with self.assertRaises(ValueError): inspect(self.ota(device))
    def test_module(self):
        apk=self.root/'app.apk'; a=self.root/'a.zip'; b=self.root/'b.zip'
        with zipfile.ZipFile(apk,'w') as z:
            z.writestr('AndroidManifest.xml',b'test'); z.writestr('classes.dex',b'test')
        fp='mobvoi/ricefish/ricefish:11/test/1:user/release-keys'
        build(apk,fp,a); build(apk,fp,b); self.assertEqual(a.read_bytes(),b.read_bytes())
        with zipfile.ZipFile(a) as z:
            self.assertIn(fp,z.read('customize.sh').decode()); self.assertIn('system/app/RicefishBridge/RicefishBridge.apk',z.namelist())
        with self.assertRaises(ValueError): build(apk, 'mobvoi/rover/rover:11/test/1:user/release-keys',a)
        with self.assertRaises(ValueError): build(apk, fp+';echo injected',a)
