# Finds the Kotlin compiler for check.sh and build.sh: $KOTLINC, or the one in sdk/kotlin, or the one on the PATH.
KOTLINC="${KOTLINC:-}"
[ -n "$KOTLINC" ] || { [ -x sdk/kotlin/kotlinc/bin/kotlinc ] && KOTLINC=sdk/kotlin/kotlinc/bin/kotlinc; } || KOTLINC="$(command -v kotlinc)" \
  || { echo "No Kotlin compiler: run tools/get_kotlin.sh, or set KOTLINC"; exit 1; }
STDLIB="$(dirname "$(realpath "$KOTLINC")")/../lib/kotlin-stdlib.jar"
