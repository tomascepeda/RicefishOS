import unittest
from tools.release_gate import assess,GATES
class ReleaseGateTest(unittest.TestCase):
    def test_fail_closed(self):
        r=assess({"device":"ricefish","gates":{}})
        self.assertEqual(len(r["missing"]),len(GATES));self.assertFalse(r["flash_authorized"])
        r=assess({"device":"ricefish","gates":{g:{"passed":True,"evidence":" "} for g in GATES}})
        self.assertFalse(r["all_documented"])
        r=assess({"device":"ricefish","gates":{g:{"passed":True,"evidence":"test"} for g in GATES}})
        self.assertTrue(r["all_documented"]);self.assertFalse(r["automatically_certified"])
