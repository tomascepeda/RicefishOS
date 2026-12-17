import subprocess
import unittest
from tools.firmware_preflight import assess, probe, EXPECTED_BYTES, FINGERPRINT


def record():
    return {"format": "ricefish-device-preflight-v1", "properties": {
        "ro.product.device": "ricefish", "ro.build.fingerprint": FINGERPRINT,
        "ro.build.version.sdk": "30", "ro.boot.slot_suffix": "",
        "ro.boot.verifiedbootstate": "green", "ro.boot.flash.locked": "1"},
        "partition_capacity_bytes": dict(EXPECTED_BYTES)}


class PreflightTest(unittest.TestCase):
    def test_complete_not_flashable(self):
        result = assess(record())
        self.assertTrue(result["compatibility_observations_complete"])
        self.assertFalse(result["flash_authorized"])
        self.assertFalse(result["bootability_verified"])

    def test_mismatch_unknown_and_undersize(self):
        r = record()
        r["properties"]["ro.build.fingerprint"] = "other"
        r["partition_capacity_bytes"]["system"] = 512
        r["partition_capacity_bytes"]["boot"] = None
        result = assess(r)
        self.assertFalse(result["compatibility_observations_complete"])
        self.assertEqual(set(result["blockers"]), {
            "stock_fingerprint_mismatch", "system_too_small", "boot_capacity_unknown"})

    def test_wrong_device_and_invalid_size(self):
        r = record()
        r["properties"]["ro.product.device"] = "other"
        with self.assertRaises(ValueError):
            assess(r)
        r = record()
        r["partition_capacity_bytes"]["system"] = True
        with self.assertRaises(ValueError):
            assess(r)

    def test_read_only_probe_redacts_serial(self):
        r = record()["properties"]
        calls = []
        def fake(adb, args):
            calls.append(args)
            if args == ["devices"]:
                return "List of devices attached\nPRIVATE_SERIAL device"
            command, *rest = args[3:]
            if command == "getprop":
                return r.get(rest[0], "")
            if command == "readlink":
                part = rest[-1].rsplit("/", 1)[-1]
                return "/dev/block/mmcblk0p" + str(list(EXPECTED_BYTES).index(part) + 1)
            if command == "cat":
                return "3145728"
            raise AssertionError(command)
        result = probe(run=fake)
        self.assertNotIn("PRIVATE_SERIAL", str(result))
        self.assertEqual(result["partition_capacity_bytes"]["system"], 1610612736)
        self.assertTrue(all(c == ["devices"] or c[3] in {"getprop", "readlink", "cat"} for c in calls))

    def test_alias_collision_cannot_show_valid_capacities(self):
        props = record()["properties"]
        def fake(adb, args):
            if args == ["devices"]:
                return "List of devices attached\na device"
            if args[3] == "getprop":
                return props.get(args[4], "")
            if args[3] == "readlink":
                return "/dev/block/mmcblk0p12"
            return "3145728"
        self.assertTrue(all(value is None for value in probe(run=fake)["partition_capacity_bytes"].values()))

    def test_wrong_device_multiple_and_unauthorized_rejected(self):
        for listing in ("List of devices attached\na unauthorized",
                        "List of devices attached\na device\nb device"):
            with self.assertRaises(ValueError):
                probe(run=lambda adb, args: listing)
        def fake(adb, args):
            if args == ["devices"]:
                return "List of devices attached\na device"
            return "other"
        with self.assertRaises(ValueError):
            probe(run=fake)

    def test_inaccessible_capacity_is_unknown(self):
        props = record()["properties"]
        def fake(adb, args):
            if args == ["devices"]:
                return "List of devices attached\na device"
            if args[3] == "getprop":
                return props.get(args[4], "")
            raise subprocess.CalledProcessError(1, args)
        self.assertTrue(all(value is None for value in probe(run=fake)["partition_capacity_bytes"].values()))

    def test_unknown_slot_no_partition_probe(self):
        props = record()["properties"]
        props["ro.boot.slot_suffix"] = "unknown"
        def fake(adb, args):
            if args == ["devices"]:
                return "List of devices attached\na device"
            if args[3] == "getprop":
                return props.get(args[4], "")
            raise AssertionError("Must not probe an unknown slot")
        self.assertIn("unknown_slot", assess(probe(run=fake))["blockers"])
