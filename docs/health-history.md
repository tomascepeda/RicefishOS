# Health history v0.14

- Record steps or select a walking, running or other workout before starting a session. The existing step-counter baseline and one-hour cap apply. No GPS, distance, energy or inferred workout detection.
- Heart rate is measured only in the foreground for at most 60 seconds. Save a valid reading explicitly. This is not continuous or medical-grade monitoring.
- History stores at most 200 individual records in app-private files, with UUID identifiers and atomic writes. It rejects new entries when full rather than silently discarding records. Delete a record via the history screen; deleting locally does not delete data already imported into Apple Health.
- From History, select one record and a bonded phone. Existing encrypted GATT read transfer remains limited to 60 seconds, one selected peer and at most 512 bytes. JSON import also supports the same records.
- iPhone checks type, UUID, timestamp, numeric limits and workout category. HealthKit requests only the write permissions needed for the record. Steps and workouts are written as separate HealthKit objects with distinct sync identifiers; no workout sample association is claimed. A heart record represents a single timestamped reading. No HealthKit read permission or background sync is requested.
- Auto-save applies only to a single plain step session explicitly selected in the foreground. Workouts and pulse always require review and confirmation.
- Do not import overlapping records already tracked by other apps. UUID sync metadata is provided for deduplication; verify actual HealthKit behavior on hardware.

## Physical acceptance
Verify real step and pulse sensor availability, permission rejection, screen exit, save failure/full history, deletion, reboot persistence, selected-peer BLE transfer, corrupted payload handling, and Apple Health authorization/save/duplicate behavior. Confirm timestamps against device time and test with the iPhone and watch together. No claims of sleep tracking, automatic workout detection, or continuous health sync.
