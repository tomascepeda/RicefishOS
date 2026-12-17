import json
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile

from tools.build_manifest import manifest
from tools.verify_debug_apk import verify


class VerifyDebugApkTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.apk = Path(directory.name) / "watch-debug.apk"
        self.receipt = self.apk.with_name("build-manifest.json")
        self.commit = "a" * 40
        self.write_apk()

    def write_apk(self, include_dex=True):
        with ZipFile(self.apk, "w") as archive:
            archive.writestr("AndroidManifest.xml", b"manifest fixture")
            if include_dex:
                archive.writestr("classes.dex", b"dex fixture")
        self.claimed = manifest(self.apk, "0.30.0-dev", self.commit)
        self.receipt.write_text(json.dumps(self.claimed), encoding="utf-8")

    def test_valid_manifest_is_not_hardware_evidence(self):
        actual = verify(self.apk, self.receipt, self.commit)
        self.assertEqual(actual, self.claimed)
        self.assertFalse(actual["hardware_validated"])

    def test_wrong_commit_and_modified_apk_are_rejected(self):
        with self.assertRaisesRegex(ValueError, "checkout SHA"):
            verify(self.apk, self.receipt, "b" * 40)
        data = bytearray(self.apk.read_bytes())
        data[40] ^= 1
        self.apk.write_bytes(data)
        with self.assertRaisesRegex(ValueError, "sha256"):
            verify(self.apk, self.receipt, self.commit)

    def test_matching_checksum_does_not_turn_other_zip_into_apk(self):
        self.write_apk(include_dex=False)
        with self.assertRaisesRegex(ValueError, "classes.dex"):
            verify(self.apk, self.receipt, self.commit)

    def test_manifest_cannot_claim_hardware_validation(self):
        self.claimed["hardware_validated"] = True
        self.receipt.write_text(json.dumps(self.claimed), encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "hardware_validated"):
            verify(self.apk, self.receipt, self.commit)
