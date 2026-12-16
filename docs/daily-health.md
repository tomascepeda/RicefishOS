# Daily health v0.29

Opt-in user-started foreground service, maximum 24 hours. Android TYPE_STEP_COUNTER counts deltas from first observed sample; reset, day boundary, clock jumps and implausible changes establish new baselines rather than guess. Day crossing can undercount. No backfill or guaranteed coverage; no auto restart, wakelock or exact alarm. Android may delay sensor delivery or terminate the process. Store daily partial steps and up to 100 valid heart-rate samples per day, with timestamps, retain 31 days on writes. Optional heart sampling requests a window of up to 30 seconds roughly every 15 minutes, not continuous ECG or heart-rate monitoring. No medical interpretation or alarm. Settings require activity recognition and body sensor permission as applicable. Stop or clear from UI.

Today's steps ring selects daily observed count instead of adding workout count; minutes and workout rings still use saved sessions. Seven-day daily health screen separate from saved-session statistics. No daily data exported to HealthKit, avoiding overlap with existing workout samples.

Optional movement hint: sustained step rate across observed intervals (50 steps/min or more, at least three minutes and 150 steps, max one hint per hour). Heuristic only, false positives and missed exercise possible; no automatic workout creation or medical inference. User chooses to start a workout.

Sleep diary: user marks bedtime and wake time, stores up to 60 intervals, displays elapsed time between marks, not detected sleep, stages or awakenings. No sleep export. Automatic sleep tracking is still pending.

Sensor inventory: lists standard steps, heart, accelerometer and significant-motion sensor availability, and name-based candidates for manufacturer oxygen sensors. No candidate activation, guessed units, fabricated SpO2 measurement or raw PPG processing. Verify Mobvoi sensor interface, permissions and accuracy on actual E3 before implementation. Android standard sensor docs: https://developer.android.com/reference/android/hardware/Sensor ; Wear OS Health Services capabilities: https://developer.android.com/health-and-fitness/health-services/compatibility .

Tests: baseline/reset/midnight/clock changes and movement hint. Physical acceptance: screen-off step collection, background sensor permissions and delivery, clock/zone change, reboot, cancellation, daily ring and workout overlap, battery, heart sampling quality, notification suggestions, diary persistence and deletion, sensor inventory. No physical validation or clinical claims.
