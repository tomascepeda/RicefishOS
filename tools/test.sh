#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
javac --release 17 -d "$work" watch/src/main/java/ar/ricefish/bridge/Ancs.java tests/AncsTest.java
java -cp "$work" AncsTest
python3 -m unittest discover -s tests -p 'test_*.py' -v
