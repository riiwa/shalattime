#!/bin/bash
# Unit tests for ShalatTime (0.0.9).
# The app sources need the full AAR classpath + generated R.java, so
# tests run against the classes produced by the manual build:
#   1. ./build-no-gradle.sh  (regenerates R, compiles the app)
#   2. compile only the test sources against build-manual/classes
#   3. JUnitCore over every *Test class
# Run from the repo root. Set ANDROID_SDK_ROOT if the SDK is elsewhere.
export PATH="/home/hatch/kotlinc/bin:$PATH"
set -e

ANDROID_SDK_ROOT=${ANDROID_SDK_ROOT:-~/android-sdk}
ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-34/android.jar"
TEST_LIBS="test-libs"
KOTLIN_STDLIB="/home/hatch/kotlinc/lib/kotlin-stdlib.jar"

if [ ! -d build-manual/classes ] || [ -n "$(find app/src/main -newer build-manual/classes -print -quit 2>/dev/null)" ]; then
    echo "Building the app first (build-no-gradle.sh)..."
    ./build-no-gradle.sh > /tmp/build-for-tests.log 2>&1
fi

echo "Compiling tests..."
rm -rf build/test-classes
mkdir -p build/test-classes
kotlinc -cp "$TEST_LIBS/json-20240303.jar:$ANDROID_JAR:$TEST_LIBS/junit-4.13.2.jar:$KOTLIN_STDLIB:build-manual/classes" \
    -d build/test-classes \
    $(find app/src/test -name "*.kt") 2>&1 | grep -v "w: Language version" | grep -v "^warning" || true
# Two test files are Java, not Kotlin (PrayerCalculatorTest, QiblaTest).
export JAVA_HOME=${JAVA_HOME:-$HOME/.local/share/jdk-21}
"$JAVA_HOME/bin/javac" --release 8 \
    -cp "$TEST_LIBS/json-20240303.jar:$ANDROID_JAR:$TEST_LIBS/junit-4.13.2.jar:$KOTLIN_STDLIB:build-manual/classes:build/test-classes" \
    -d build/test-classes \
    $(find app/src/test -name "*.java") 2>&1 | grep -v "^warning" || true

echo "Running tests..."
java -cp "$TEST_LIBS/json-20240303.jar:$ANDROID_JAR:$TEST_LIBS/junit-4.13.2.jar:$TEST_LIBS/hamcrest-core-1.3.jar:$KOTLIN_STDLIB:build-manual/classes:build/test-classes" \
    org.junit.runner.JUnitCore \
    $(find app/src/test -name "*Test.kt" -o -name "*Test.java" | sed 's|app/src/test/java/||g' | sed 's|/|.|g' | sed -e 's|\.kt$||' -e 's|\.java$||' | tr '\n' ' ')

echo "All tests passed!"
