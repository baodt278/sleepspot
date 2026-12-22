#!/bin/bash
# Usage: check.sh <platform dir with android.jar>
# The checks that need no phone: the rules between the layers, the texts of every language, then the unit tests. build.sh runs this first.
set -euo pipefail
JAR="$(realpath "$1")/android.jar"
cd "$(dirname "$(realpath "$0")")"
python3 tools/check_layers.py
python3 tools/check_lang.py
OUT="$(mktemp -d)"; trap 'rm -rf "$OUT"' EXIT
javac -nowarn --release 11 -cp "$JAR" -d "$OUT" src/vn/local/sleepspot/core/*.java src/vn/local/sleepspot/data/Prefs.java $(find test -name '*.java')
java -cp "$OUT:$JAR" vn.local.sleepspot.Check
