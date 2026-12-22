#!/bin/bash
# Usage: build.sh <platform dir with android.jar> <build-tools dir>
set -euo pipefail
JAR="$(realpath "$1")/android.jar"; BT="$(realpath "$2")"
cd "$(dirname "$(realpath "$0")")"
./check.sh "$(dirname "$JAR")"
rm -rf out && mkdir -p out/classes
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk --java out/gen -I "$JAR" --manifest AndroidManifest.xml -A assets out/res.zip
javac -nowarn -parameters --release 11 -cp "$JAR" -d out/classes -Xmaxerrs 500 $(find src -name "*.java") out/gen/vn/local/sleepspot/R.java
"$BT/d8" --min-api 29 --lib "$JAR" --output out $(find out/classes -name '*.class')
(cd out && zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 out/base.apk out/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Local Debug" 2>/dev/null
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --out sleepspot.apk out/aligned.apk
"$BT/apksigner" verify --print-certs sleepspot.apk | head -1
ls -la sleepspot.apk
