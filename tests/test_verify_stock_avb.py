import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

from tools.verify_stock_avb import assess, stage, verify_staged


class StockAvbTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.ota = self.root / "stock.zip"
        self.images = self.root / "images"
        self.images.mkdir()
        for part in ("system", "vendor"):
            (self.images / (part + ".lab.img")).write_bytes(b"synthetic")
        self.staged = self.root / "stage"
        self.staged.mkdir()

    def test_stages_only_partition_images(self):
        with zipfile.ZipFile(self.ota, "w") as zipf:
            zipf.writestr("vbmeta.img", b"example")
            zipf.writestr("boot.img", b"example")
            zipf.writestr("nested/ignored.img", b"example")
        self.assertEqual(stage(self.ota, self.images, self.staged),
                         ["boot.img", "system.img", "vbmeta.img", "vendor.img"])
        self.assertEqual((self.staged / "system.img").read_bytes(), b"synthetic")

    def test_refuses_unpinned_stock(self):
        self.ota.write_bytes(b"not the catalogued file")
        with self.assertRaisesRegex(ValueError, "pinned research sample"):
            assess(self.ota, self.images, self.root / "verifier")

    def test_reports_exact_inputs_and_rejects_mutation(self):
        import hashlib
        with zipfile.ZipFile(self.ota, "w") as zipf:
            zipf.writestr("vbmeta.img", b"stock metadata")
            zipf.writestr("boot.img", b"stock boot")
        modified = self.root / "modified.img"
        modified.write_bytes(b"different")
        stock = {"matches_embedded_avb": True, "exit_code": 0}
        rejected = {"matches_embedded_avb": False, "exit_code": 1}
        with patch("tools.verify_stock_avb.STOCK_SHA256",
                   hashlib.sha256(self.ota.read_bytes()).hexdigest()):
            with patch("tools.verify_stock_avb.verify_staged", side_effect=[stock, rejected]):
                report = assess(self.ota, self.images, self.root / "verifier", modified)
            self.assertEqual(report["modified_system_input_sha256"],
                             hashlib.sha256(b"different").hexdigest())
            self.assertEqual(report["stock_input_sha256"]["system.img"],
                             hashlib.sha256(b"synthetic").hexdigest())
            def mutate(tool, vbmeta):
                (vbmeta.parent / "system.img").write_bytes(b"tampered!")
                return stock
            with patch("tools.verify_stock_avb.verify_staged", side_effect=mutate):
                with self.assertRaisesRegex(ValueError, "Stock input changed"):
                    assess(self.ota, self.images, self.root / "verifier")

    def test_refuses_substituted_verifier(self):
        tool = self.root / "verifier"
        tool.write_text("not AOSP")
        with self.assertRaisesRegex(ValueError, "AOSP"):
            verify_staged(tool, self.root / "vbmeta.img")

    def test_refuses_unsigned_metadata_even_if_the_verifier_would_pass(self):
        tool, vbmeta = self.root / "verifier", self.root / "vbmeta.img"
        tool.write_text("pass")
        vbmeta.write_bytes(b"AVB0" + bytes(252))
        with patch("tools.verify_stock_avb.digest", return_value=                   "cdd9bfcbaece2f8fd851ff36c5c65a202f00dee597e712491aeadc58cc7837fa"):
            with self.assertRaisesRegex(ValueError, "Unsigned"):
                verify_staged(tool, vbmeta)


if __name__ == "__main__":
    unittest.main()
