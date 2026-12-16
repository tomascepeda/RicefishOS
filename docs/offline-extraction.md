# Offline image reconstruction

The extractor handles only full BLOCK transfers made entirely of explicit new/zero commands covering the entire declared partition. It refuses erase, incremental operations, stash use, incomplete coverage, overlaps and mixed payload layouts. Real vendor OTA support is not established until a real archive has been evaluated. The declared block count must equal the covered target length; some vendor OTA lists use different semantics and will be rejected intentionally.

With a locally obtained OTA, independently trusted SHA-256 and a matching device report:

```sh
python3 -m pip install -r requirements-firmware.txt
python3 tools/extract_block_ota.py firmware/stock.zip --sha256 TRUSTED_SHA256 --device-report device-report.json --output firmware/extracted
```

Outputs raw reconstructed images and a SHA-256 manifest. They are not modified or flashable releases. Do not use fabricated device reports to establish physical compatibility. Work on a local copy only; no binary redistribution. The extractor cannot validate OEM signatures, partition capacity, AVB, or recovery.

The source data is treated as untrusted. Archive paths are not extracted; output names are restricted to partition identifiers. Use a disposable machine with sufficient disk space for large images. The optional Brotli library expands chunks in memory and should not be used on untrusted archives without OS resource limits.
