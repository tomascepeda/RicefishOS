import unittest
from tools.play_compat_report import parse_packages,summarize
class PlayCompatTests(unittest.TestCase):
    def test_inventory(self):
        installed=parse_packages("package:com.android.vending\npackage:com.spotify.music\npackage:unrelated.private\n")
        result=summarize(installed,{"com.spotify.music"},{"com.android.vending":"priority=0\ncom.android.vending/.Main"})
        self.assertTrue(result["com.android.vending"]["launcher_resolved"])
        self.assertFalse(result["com.spotify.music"]["enabled"])
        self.assertFalse(result["com.google.android.apps.maps"]["present"])
        self.assertNotIn("unrelated.private",result)
        self.assertIsNone(result["com.google.android.gms"]["launcher_resolved"])
    def test_no_foreign_component(self):
        result=summarize({"com.spotify.music"},set(),{"com.spotify.music":"other.app/.Main"})
        self.assertFalse(result["com.spotify.music"]["launcher_resolved"])
