#!/bin/bash
# Downloads the one Kotlin compiler this app is built with into sdk/kotlin (91 MB, from JetBrains) and checks it.
set -euo pipefail
cd "$(dirname "$(realpath "$0")")/.."
V=2.5.0; SHA=eed3e0c994d7588d27f74e80c5623a97118006d78ed2c5bb756af97903815a27
[ -x sdk/kotlin/kotlinc/bin/kotlinc ] && { echo "already there"; exit 0; }
mkdir -p sdk/kotlin
curl -fsSL -o sdk/kotlin/kc.zip "https://github.com/JetBrains/kotlin/releases/download/v$V/kotlin-compiler-$V.zip"
echo "$SHA  sdk/kotlin/kc.zip" | sha256sum -c -
unzip -q sdk/kotlin/kc.zip -d sdk/kotlin
