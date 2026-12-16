import tempfile,unittest,zipfile
from pathlib import Path
from tools.research_stock import research
class ResearchTest(unittest.TestCase):
    def test_inventory_without_device(self):
        fp="Mobvoi/ricefish/ricefish:11/test/1:user/release-keys"
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"stock.zip"
            with zipfile.ZipFile(p,"w") as z:
                z.writestr("META-INF/com/android/metadata",f"pre-device=ricefish\npost-build={fp}\nota-type=BLOCK\n")
                z.writestr("system.transfer.list","4\n2\n0\n0\nnew 2,3,5\nerase 2,0,3\n")
                z.writestr("system.new.dat",b"x")
            source={"fingerprint":fp,"catalog_certificate_sha256":"0"*64}
            r=research(p,source)
            self.assertEqual(r["transfers"][0]["highest_range_end"],5)
            self.assertEqual(r["transfers"][0]["commands"],{"new":1,"erase":1})
            self.assertFalse(r["flashable"]);self.assertFalse(r["signature"]["independent_trust"])
            with self.assertRaises(ValueError):research(p,{**source,"fingerprint":"wrong"})
