#!/bin/bash
# Manual (no-Gradle) build for SalatTime.
# Why: Gradle cannot run in this sandbox — the daemon protocol needs
# cross-process TCP on loopback, which the sandbox blocks (other_tcp = Deny).
# This script does the same job with the raw tools: aapt2 + kotlinc + d8 +
# zipalign + apksigner. Produces a signed release APK.
# Run from ~/workspace/prayer-app. Never prints keystore passwords.
set -e
cd "$(dirname "$0")"

export JAVA_HOME=$HOME/.local/share/jdk-21
export PATH=$JAVA_HOME/bin:$PATH
SDK=/home/hatch/android-sdk
AAPT2=$SDK/build-tools/34.0.0/aapt2
D8=$SDK/build-tools/34.0.0/d8
ZIPALIGN=$SDK/build-tools/34.0.0/zipalign
APKSIGNER=$SDK/build-tools/34.0.0/apksigner
ANDROID_JAR=$SDK/platforms/android-34/android.jar
KOTLINC=/home/hatch/kotlinc/bin/kotlinc
# DEBUG=1 builds a debuggable APK (for Tinydroid --script taps) named
# salattime-debug.apk; default is the release APK.
OUT=build-manual
# Release APKs are named riiwa.shalattime.app.v<version>.apk, version read
# from app/build.gradle.kts (single source of truth, same as CI).
VERSION=$(grep -o 'versionName = "[^"]*"' app/build.gradle.kts | cut -d'"' -f2)
VERSION_CODE=$(grep -o 'versionCode = [0-9]*' app/build.gradle.kts | grep -o '[0-9]*')
APK_NAME=riiwa.shalattime.app.v${VERSION}.apk
MANIFEST_MODE=""
if [ "${DEBUG:-0}" = "1" ]; then
  APK_NAME=shalattime-debug.apk
  MANIFEST_MODE=debug
fi
rm -rf $OUT; mkdir -p $OUT/gen $OUT/classes $OUT/dex

echo "== 1. manifest =="
python3 tools/build-manifest.py app/src/main/AndroidManifest.xml $OUT/AndroidManifest.xml $MANIFEST_MODE

echo "== 2. compile resources =="
"$AAPT2" compile --dir app/src/main/res -o $OUT/compiled-app.zip
COMPILED=("$OUT/compiled-app.zip")
EXTRA_PKGS=()
for d in build-deps-extracted/*/; do
  name=$(basename "$d")
  if [ -d "$d/res" ] && [ -n "$(ls -A "$d/res" 2>/dev/null)" ]; then
    if "$AAPT2" compile --dir "$d/res" -o "$OUT/compiled-$name.zip" 2>"$OUT/aapt2-$name.err"; then
      COMPILED+=("$OUT/compiled-$name.zip")
      pkg=$(grep -o 'package="[^"]*"' "$d/AndroidManifest.xml" | head -n 1 | cut -d'"' -f2)
      [ -n "$pkg" ] && EXTRA_PKGS+=(--extra-packages "$pkg")
    else
      echo "WARN: aapt2 compile failed for $name (see $OUT/aapt2-$name.err)"
    fi
  fi
done
echo "compiled ${#COMPILED[@]} resource sets"

echo "== 3. link =="
LINK_ARGS=()
for c in "${COMPILED[@]}"; do LINK_ARGS+=(-R "$c"); done
"$AAPT2" link -o $OUT/app-unsigned.apk \
  --manifest $OUT/AndroidManifest.xml \
  -I "$ANDROID_JAR" \
  "${LINK_ARGS[@]}" \
  --auto-add-overlay \
  --java $OUT/gen \
  "${EXTRA_PKGS[@]}" \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION"
echo "linked: $OUT/app-unsigned.apk"

echo "== 4. compile Kotlin/Java =="
# classpath: android.jar + all AAR classes.jar + runtime jars.
# Excludes: downloaded kotlin-stdlib 1.8.22 family (kotlinc brings 1.9.22),
# org.jetbrains:annotations and error_prone (kotlinc lib has annotations).
CP="$ANDROID_JAR"
for j in build-deps-extracted/*/classes.jar; do CP="$CP:$j"; done
for j in build-deps/*.jar; do
  case "$j" in
    *kotlin-stdlib*|*annotations-*|*error_prone*) ;;
    *) CP="$CP:$j" ;;
  esac
done
CP="$CP:/home/hatch/kotlinc/lib/kotlin-stdlib.jar:/home/hatch/kotlinc/lib/annotations-13.0.jar"
R_JAVA=$(find $OUT/gen -name 'R.java')
SOURCES=$(find app/src/main/java -name '*.kt' -o -name '*.java')
# shellcheck disable=SC2086
if ! "$KOTLINC" -J-Xmx2g -jvm-target 1.8 -cp "$CP" -d $OUT/classes $SOURCES $R_JAVA > $OUT/kotlinc.log 2>&1; then
  grep -v "^warning" $OUT/kotlinc.log | head -n 60
  echo "kotlinc FAILED (see $OUT/kotlinc.log)"
  exit 1
fi
grep -v "^warning" $OUT/kotlinc.log | head -n 20 || true
# kotlinc resolves .java sources but does not emit .class files for them —
# compile the Java sources AND the generated R.java files with javac.
# (Without this, every R class — app and libraries — is missing from the dex
# and the app crashes on launch with NoClassDefFoundError: androidx.startup.R$string.)
JAVA_SOURCES=$(find app/src/main/java -name '*.java')
"$JAVA_HOME/bin/javac" --release 8 -cp "$OUT/classes" -d $OUT/classes $JAVA_SOURCES $R_JAVA
echo "compiled to $OUT/classes ($(find $OUT/classes -name '*.class' | wc -l) classes)"

echo "== 5. dex =="
# d8 does not accept a bare directory of .class files — jar them first.
(cd $OUT/classes && zip -q -r ../app-classes.jar .)
D8_INPUTS=("$OUT/app-classes.jar")
for j in build-deps-extracted/*/classes.jar; do D8_INPUTS+=("$j"); done
for j in build-deps/*.jar; do
  case "$j" in
    *kotlin-stdlib*|*annotations-*|*error_prone*) ;;
    *) D8_INPUTS+=("$j") ;;
  esac
done
D8_INPUTS+=(/home/hatch/kotlinc/lib/kotlin-stdlib.jar /home/hatch/kotlinc/lib/annotations-13.0.jar)
"$D8" --lib "$ANDROID_JAR" --min-api 21 --release \
  --output $OUT/dex "${D8_INPUTS[@]}"
ls -la $OUT/dex/

echo "== 6. package + sign =="
python3 - "$OUT/app-unsigned.apk" "$OUT/dex" <<'EOF'
import sys, zipfile, glob
apk, dexdir = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_STORED) as z:
    for dex in sorted(glob.glob(dexdir + '/classes*.dex')):
        z.write(dex, dex.split('/')[-1])
print("dex added")
EOF
"$ZIPALIGN" -f -p 4 $OUT/app-unsigned.apk $OUT/app-aligned.apk
# keystore passwords come from keystore.properties (never printed)
KS_PASS=$(grep '^storePassword=' keystore.properties | cut -d= -f2-)
KEY_PASS=$(grep '^keyPassword=' keystore.properties | cut -d= -f2-)
KEY_ALIAS=$(grep '^keyAlias=' keystore.properties | cut -d= -f2-)
"$APKSIGNER" sign --ks app/keystore.jks --ks-pass "pass:$KS_PASS" \
  --key-pass "pass:$KEY_PASS" --ks-key-alias "$KEY_ALIAS" \
  --out $OUT/$APK_NAME $OUT/app-aligned.apk
unset KS_PASS KEY_PASS

echo "== 7. verify =="
"$APKSIGNER" verify --verbose $OUT/$APK_NAME
"$AAPT2" dump badging $OUT/$APK_NAME | head -n 20
ls -la $OUT/$APK_NAME
echo "BUILD DONE: $OUT/$APK_NAME"
