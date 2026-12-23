#!/bin/bash
# Usage: build.sh <platform dir with android.jar, 37.1 or later> <build-tools dir, 37 or later>
# Needs tools/get_kotlin.sh and tools/libs.py to have been run once.
set -euo pipefail
JAR="$(realpath "$1")/android.jar"; BT="$(realpath "$2")"
cd "$(dirname "$(realpath "$0")")"
source tools/kotlin.sh
rm -rf out && mkdir -p out/classes out/res
LIBS="$(echo sdk/libs/jars/*.jar | tr ' ' ':')"
# The checks and the build need nothing from each other
./check.sh "$(dirname "$JAR")" > out/check.txt 2>&1 & CHECK=$!
"$BT/aapt2" compile --dir res -o out/res/app.zip
# Those of the libraries never change
for d in sdk/libs/res/*/; do [ -f "${d%/}.zip" ] || "$BT/aapt2" compile --dir "$d" -o "${d%/}.zip"; done
"$BT/aapt2" link -o out/base.apk --java out/gen --extra-packages "$(cat sdk/libs/packages)" --auto-add-overlay --proguard out/keep.pro \
  -c vi,en --no-version-vectors -I "$JAR" --manifest AndroidManifest.xml -A assets $(printf -- '-R %s ' sdk/libs/res/*.zip) out/res/app.zip
javac -nowarn --release 11 -d out/classes $(find out/gen -name R.java)
"$KOTLINC" -no-reflect -jvm-target 11 -Werror -Xwarning-level=PARAMETER_NAME_CHANGED_ON_OVERRIDE:disabled -Xplugin="$(dirname "$STDLIB")/compose-compiler-plugin.jar" -cp "$JAR:out/classes:$LIBS" -d out/kotlin.jar src
(cd out/classes && zip -qr ../r.jar .)
# Its many notes are about marks only compilers read: it is older than this Kotlin
java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 29 --lib "$JAR" --pg-conf tools/r8.pro --pg-conf out/keep.pro \
  $(printf -- '--pg-conf %s ' sdk/libs/rules/*.pro) --output out out/kotlin.jar out/r.jar sdk/libs/jars/*.jar "$STDLIB" > out/r8.txt 2>&1 || { grep -v "^Info\|^Warning" out/r8.txt; exit 1; }
wait $CHECK || { cat out/check.txt; exit 1; }
cat out/check.txt
(cd out && zip -q base.apk classes.dex)
(cd sdk/libs && zip -qr ../../out/base.apk lib)
"$BT/zipalign" -f 4 out/base.apk out/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Local Debug" 2>/dev/null
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --out sleepspot.apk out/aligned.apk
"$BT/apksigner" verify --print-certs sleepspot.apk | head -1
ls -la sleepspot.apk
