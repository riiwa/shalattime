#!/bin/bash
# Manual build script for SalatTime
# Use this if Gradle fails due to missing SDK components

set -e

export ANDROID_HOME=/home/hatch/android-sdk
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH

echo "=== SalatTime Manual Build Script ==="
echo

# Step 1: Ensure Android SDK components are installed
echo "Step 1: Checking Android SDK..."
if [ ! -d "$ANDROID_HOME/platforms/android-34" ]; then
    echo "ERROR: Android SDK platform 34 not found"
    echo "Install with: sdkmanager 'platforms;android-34' 'build-tools;34.0.0'"
    exit 1
fi

if [ ! -d "$ANDROID_HOME/build-tools/34.0.0" ]; then
    echo "ERROR: Build-tools 34.0.0 not found"
    echo "Install with: sdkmanager 'build-tools;34.0.0'"
    exit 1
fi

echo "✓ Android SDK platform 34 found"
echo "✓ Build-tools 34.0.0 found"
echo

# Step 2: Bootstrap Gradle wrapper if missing
echo "Step 2: Checking Gradle wrapper..."
if [ ! -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    echo "ERROR: gradle-wrapper.jar missing"
    echo "Download from: https://services.gradle.org/distributions/gradle-8.4-bin.zip"
    echo "Extract gradle/lib/plugins/gradle-wrapper-*.jar to gradle/wrapper/gradle-wrapper.jar"
    exit 1
fi

echo "✓ Gradle wrapper found"
echo

# Step 3: Run Gradle build
echo "Step 3: Building with Gradle..."
./gradlew clean assembleDebug assembleRelease --stacktrace

echo
echo "=== Build Complete ==="
echo "Debug APK: app/build/outputs/apk/debug/app-debug.apk"
echo "Release APK: app/build/outputs/apk/release/app-release.apk"
