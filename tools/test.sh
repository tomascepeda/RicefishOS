#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
javac --release 17 -d "$work" watch/src/main/java/ar/ricefish/bridge/Ancs.java tests/AncsTest.java watch/src/main/java/ar/ricefish/bridge/AncsAttributes.java tests/AncsAttributesTest.java watch/src/main/java/ar/ricefish/bridge/MediaReport.java tests/MediaReportTest.java watch/src/main/java/ar/ricefish/bridge/HoneycombLayout.java tests/HoneycombLayoutTest.java watch/src/main/java/ar/ricefish/bridge/MediaFrames.java tests/MediaFramesTest.java watch/src/main/java/ar/ricefish/bridge/ClockMath.java tests/ClockMathTest.java watch/src/main/java/ar/ricefish/bridge/NotificationPolicy.java tests/NotificationPolicyTest.java watch/src/main/java/ar/ricefish/bridge/AppOrder.java tests/AppOrderTest.java watch/src/main/java/ar/ricefish/bridge/ActivityStatistics.java tests/ActivityStatisticsTest.java watch/src/main/java/ar/ricefish/bridge/WorkoutCounter.java tests/WorkoutCounterTest.java watch/src/main/java/ar/ricefish/bridge/GpsTrack.java tests/GpsTrackTest.java watch/src/main/java/ar/ricefish/bridge/WorkoutPulse.java tests/WorkoutPulseTest.java watch/src/main/java/ar/ricefish/bridge/EnergyEstimate.java tests/EnergyEstimateTest.java watch/src/main/java/ar/ricefish/bridge/CalculatorMath.java watch/src/main/java/ar/ricefish/bridge/CurrencyMath.java tests/NativeToolsTest.java watch/src/main/java/ar/ricefish/bridge/FlightQuery.java tests/FlightQueryTest.java watch/src/main/java/ar/ricefish/bridge/FlightCountdown.java tests/FlightCountdownTest.java watch/src/main/java/ar/ricefish/bridge/TravelMath.java tests/TravelMathTest.java watch/src/main/java/ar/ricefish/bridge/PhoneProtocol.java tests/PhoneProtocolTest.java watch/src/main/java/ar/ricefish/bridge/AncsAction.java watch/src/main/java/ar/ricefish/bridge/AncsActionLabels.java tests/AncsActionTest.java watch/src/main/java/ar/ricefish/bridge/HealthBatch.java tests/HealthBatchTest.java watch/src/main/java/ar/ricefish/bridge/Ams.java watch/src/main/java/ar/ricefish/bridge/AmsPlayback.java tests/AmsTest.java watch/src/main/java/ar/ricefish/bridge/DailyCounter.java watch/src/main/java/ar/ricefish/bridge/MovementHint.java tests/DailyHealthTest.java watch/src/main/java/ar/ricefish/bridge/SleepTransitions.java tests/SleepTransitionsTest.java
java -cp "$work" AncsTest
java -cp "$work" AncsAttributesTest
java -cp "$work" MediaReportTest
java -cp "$work" HoneycombLayoutTest
java -cp "$work" MediaFramesTest
java -cp "$work" ClockMathTest
java -cp "$work" NotificationPolicyTest
java -cp "$work" AppOrderTest
java -cp "$work" ActivityStatisticsTest
java -cp "$work" WorkoutCounterTest
java -cp "$work" GpsTrackTest
java -cp "$work" WorkoutPulseTest
java -cp "$work" EnergyEstimateTest
java -cp "$work" NativeToolsTest
java -cp "$work" FlightQueryTest
java -cp "$work" FlightCountdownTest
java -cp "$work" TravelMathTest
java -cp "$work" PhoneProtocolTest
java -cp "$work" AncsActionTest
java -cp "$work" HealthBatchTest
java -cp "$work" AmsTest
java -cp "$work" DailyHealthTest
java -cp "$work" SleepTransitionsTest
python3 -m unittest discover -s tests -p 'test_*.py' -v
