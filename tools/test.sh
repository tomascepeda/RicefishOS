#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
javac --release 17 -d "$work" watch/src/main/java/ar/ricefish/bridge/Ancs.java tests/AncsTest.java watch/src/main/java/ar/ricefish/bridge/AncsAttributes.java tests/AncsAttributesTest.java
java -cp "$work" AncsTest
java -cp "$work" AncsAttributesTest
python3 -m unittest discover -s tests -p 'test_*.py' -v
