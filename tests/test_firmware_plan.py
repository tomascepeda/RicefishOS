import hashlib, tempfile, unittest, zipfile
from pathlib import Path
from tools.firmware_plan import plan

class FirmwarePlanTest(unittest.TestCase):
    def test_block_ota(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"stock.zip"
            fp="Mobvoi/ricefish/ricefish:11/RMKB.240228.004/239:user/release-keys"
            with zipfile.ZipFile(p,"w") as z:
                z.writestr("META-INF/com/android/metadata",f"pre-device=ricefish\npost-build={fp}\nota-type=BLOCK\n")
                z.writestr("system.transfer.list","4\n1\n0\n0\nnew 2,0,1\n")
                z.writestr("system.new.dat.br",b"sample")
            sha=hashlib.sha256(p.read_bytes()).hexdigest()
            report={"ro.product.device":"ricefish","ro.build.fingerprint":fp}
            result=plan(p,sha,report)
            self.assertFalse(result["flashable"]);self.assertFalse(result["signature_verified"])
            self.assertEqual(result["block_partitions"][0]["partition"],"system")
            with self.assertRaises(ValueError):plan(p,"0"*64,report)
            with self.assertRaises(ValueError):plan(p,sha,{**report,"ro.build.fingerprint":"different"})
            with self.assertRaises(ValueError):plan(p,sha,{**report,"ro.product.device":"rover"})
