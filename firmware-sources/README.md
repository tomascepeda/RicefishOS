# Original firmware source

This directory records the original stock OTA location without redistributing proprietary firmware. The 757.84 MB binary is not committed. The source is the public OTA catalog's ricefish build 239 and Google Android package URL. It has not been downloaded by this project; the catalog certificate hash is not an independently trusted certificate.

From the repository root:

```sh
python3 tools/fetch_stock.py
python3 tools/firmware.py firmware/stock.zip
```

The download script checks HTTPS host/path, maximum size, ZIP metadata and exact fingerprint, computes SHA-256 and saves locally to the git-ignored `firmware/stock.zip`. It refuses to overwrite existing files. Supply `--expected-sha256` if you have an independently trusted checksum. Run the existing whole-file signature verifier with an independently trusted certificate pin before treating the OTA as authentic. The project does not claim the binary is present or safe to flash. See [firmware documentation](../docs/stock-firmware.md).
