import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from tools.firmware_preflight import FINGERPRINT
from tools.verify_lab_evidence import verify, sha256


class LabEvidenceTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        root = Path(temp.name)
        self.ota, self.modified, self.apk = (root / x for x in ("stock.zip", "modified.img", "app.apk"))
        self.ota.write_bytes(b"ota")
        self.modified.write_bytes(b"changed")
        self.apk.write_bytes(b"apk")
        self.images, self.reports = root / "images", root / "reports"
        self.images.mkdir()
        self.reports.mkdir()
        self.stock = self.images / "system.lab.img"
        self.stock.write_bytes(b"system1")
        vendor = self.images / "vendor.lab.img"
        vendor.write_bytes(b"vendor")
        self.extraction = {
            "format": "ricefish-lab-images-v1", "fingerprint": FINGERPRINT,
            "source_sha256": sha256(self.ota), "flashable": False,
            "images": [{"partition": p, "file": f.name, "bytes": f.stat().st_size, "sha256": sha256(f)}
                       for p, f in (("system", self.stock), ("vendor", vendor))],
        }
        self.modified_report = {
            "format": "ricefish-ext4-lab-v1", "source_sha256": sha256(self.stock),
            "apk_sha256": sha256(self.apk), "image_sha256": sha256(self.modified),
            "bytes": 7, "destination": "/system/app/RicefishBridge",
            "filesystem_checked": True, "flashable": False,
        }
        self.avb = {
            "format": "ricefish-stock-avb-research-v1", "flashable": False,
            "independently_trusted_boot_key": False, "bootability_verified": False,
            "stock_input_sha256": {"system.img": sha256(self.stock), "vendor.img": sha256(vendor)},
            "modified_system_input_sha256": sha256(self.modified),
            "stock": {"matches_embedded_avb": True, "exit_code": 0},
            "modified_system": {"matches_embedded_avb": False, "exit_code": 1},
        }

    def verify(self):
        for name, item in (("extraction", self.extraction), ("modified", self.modified_report),
                           ("avb-comparison", self.avb)):
            (self.reports / (name + ".json")).write_text(json.dumps(item))
        with patch("tools.verify_lab_evidence.STOCK_SHA256", sha256(self.ota)), \
             patch("tools.verify_lab_evidence.EXPECTED_BYTES", {"system": 7, "vendor": 6}):
            return verify(self.ota, self.images, self.modified, self.apk, self.reports)

    def test_complete_consistency_is_not_flashability(self):
        result = self.verify()
        self.assertTrue(result["artifact_consistency_verified"])
        self.assertFalse(result["flashable"])
        self.assertFalse(result["hardware_validated"])

    def test_changed_blob_fails(self):
        self.modified.write_bytes(b"modified")
        with self.assertRaisesRegex(ValueError, "Modified image provenance"):
            self.verify()

    def test_stale_avb_report_fails(self):
        self.avb["modified_system_input_sha256"] = "0" * 64
        with self.assertRaisesRegex(ValueError, "exact image bytes"):
            self.verify()

    def test_unexpected_stock_failure(self):
        self.avb["stock"]["matches_embedded_avb"] = False
        with self.assertRaisesRegex(ValueError, "Stock AVB"):
            self.verify()

    def test_unexpected_modified_pass(self):
        self.avb["modified_system"]["matches_embedded_avb"] = True
        with self.assertRaisesRegex(ValueError, "not rejected"):
            self.verify()

    def test_duplicate_manifest_entry(self):
        self.extraction["images"].append(self.extraction["images"][0])
        with self.assertRaisesRegex(ValueError, "duplicate"):
            self.verify()

    def test_changed_apk_fails(self):
        self.apk.write_bytes(b"apk2")
        with self.assertRaisesRegex(ValueError, "Modified image provenance"):
            self.verify()
