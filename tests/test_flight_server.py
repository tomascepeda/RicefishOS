import importlib.util
import pathlib
import unittest
spec=importlib.util.spec_from_file_location("flight_server",pathlib.Path(__file__).resolve().parents[1]/"flight-server/server.py")
module=importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
class FlightServerTest(unittest.TestCase):
    def test_validation(self):
        self.assertEqual(module.validate("ar 1300","2026-12-16"),("AR1300","2026-12-16"))
        for number,date in [("AR/1","2026-12-16"),("1234","2026-12-16"),("AR1","2026-02-30")]:
            with self.assertRaises(ValueError):
                module.validate(number,date)
    def test_normalize(self):
        flight={"number":"AR 1300","status":"Expected","departure":{"airport":{"iata":"EZE"},"scheduledTime":{"local":"2026-12-16 10:00-03:00","utc":"2026-12-16 13:00Z"},"revisedTime":{"utc":"2026-12-16 13:25Z"}},"arrival":{"airport":{"iata":"JFK"}}}
        result=module.normalize([flight,dict(flight,number="AR 999")],"AR1300","2026-12-16")
        self.assertEqual(len(result["flights"]),1)
        self.assertEqual(result["flights"][0]["departureDelayMinutes"],25)
        self.assertIsNone(result["flights"][0]["arrivalScheduled"])
        self.assertEqual(module.normalize([flight],"AR1300","2026-12-17")["flights"],[])
    def test_empty(self):
        self.assertEqual(module.normalize([],"AR1300","2026-12-16")["flights"],[])
