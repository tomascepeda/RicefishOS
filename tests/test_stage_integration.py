import hashlib,json,tempfile,unittest,zipfile
from pathlib import Path
from tools.stage_integration import stage

class StageTest(unittest.TestCase):
    def test_reproducible_and_tamper_rejection(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);images=root/"images";images.mkdir()
            img=images/"system.img";img.write_bytes(b"stock")
            manifest={"format":"ricefish-offline-extraction-v1","fingerprint":"Mobvoi/ricefish/ricefish:11/test/1:user/release-keys",
                "source_sha256":"a"*64,"flashable":False,"images":[{"partition":"system","file":"system.img","bytes":5,"sha256":hashlib.sha256(b"stock").hexdigest()}]}
            (images/"manifest.json").write_text(json.dumps(manifest))
            apk=root/"bridge.apk"
            with zipfile.ZipFile(apk,"w") as z:
                z.writestr("AndroidManifest.xml",b"sample");z.writestr("classes.dex",b"sample")
            a=root/"a.zip";b=root/"b.zip"
            result=stage(apk,images,a);stage(apk,images,b)
            self.assertEqual(a.read_bytes(),b.read_bytes())
            self.assertFalse(result["flashable"])
            with zipfile.ZipFile(a) as z:self.assertIn("NOT_FLASHABLE.txt",z.namelist())
            img.write_bytes(b"other")
            with self.assertRaises(ValueError):stage(apk,images,root/"bad.zip")
            self.assertFalse((root/"bad.zip").exists())
