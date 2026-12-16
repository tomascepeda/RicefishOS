import hashlib,tempfile,unittest
from pathlib import Path
from tools.build_manifest import manifest
class BuildManifestTest(unittest.TestCase):
    def test_manifest(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"watch.apk";p.write_bytes(b"demo")
            r=manifest(p,"0.8.0-dev","a"*40)
            self.assertEqual(r["sha256"],hashlib.sha256(b"demo").hexdigest())
            self.assertFalse(r["flashable"]);self.assertFalse(r["trusted_update"])
            with self.assertRaises(ValueError):manifest(p,"release","a"*40)
