#!/bin/bash
# Usage: check.sh <platform dir with android.jar>
# The checks that need no phone: the documents, the rules between the layers, the texts of every language, then the unit tests. build.sh runs this first.
# The Kotlin compiler: $KOTLINC, or the one in sdk/kotlin, or the one on the PATH.
set -euo pipefail
JAR="$(realpath "$1")/android.jar"
cd "$(dirname "$(realpath "$0")")"
source tools/kotlin.sh
python3 tools/check_docs.py
python3 tools/check_layers.py
python3 tools/check_lang.py
OUT="$(mktemp -d)"; trap 'rm -rf "$OUT"' EXIT
"$KOTLINC" -nowarn -no-reflect -jvm-target 11 -cp "$JAR" -d "$OUT" src/vn/local/sleepspot/core src/vn/local/sleepspot/data/Prefs.kt test
java -cp "$OUT:$STDLIB:$JAR" vn.local.sleepspot.CheckKt
