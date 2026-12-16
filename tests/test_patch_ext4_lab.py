import shutil,subprocess,tempfile,unittest
from pathlib import Path
from tools.patch_ext4_lab import insert
from tools.extract_block_ota import digest

@unittest.skipUnless(all(shutil.which(x) for x in ("mke2fs","debugfs","e2fsck")),"e2fsprogs required")
class Ext4Test(unittest.TestCase):
    def test_insert_copy(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);tree=root/"tree";(tree/"system/app").mkdir(parents=True)
            source=root/"stock.img"
            subprocess.run(["mke2fs","-q","-F","-t","ext4","-d",str(tree),str(source),"8192"],check=True,capture_output=True)
            apk=root/"sample.apk";apk.write_bytes(b"synthetic test payload")
            original=digest(source);out=root/"modified.lab.img"
            result=insert(source,apk,out)
            self.assertEqual(digest(source),original);self.assertFalse(result["flashable"])
            self.assertEqual(result["image_sha256"],digest(out))
            with self.assertRaises(ValueError):insert(out,apk,root/"duplicate.img")
