#!/bin/bash
# Android SDK setup script for SalatTime
# Run this when network access is available

set -e

export ANDROID_HOME=/home/hatch/android-sdk
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH

echo "=== Android SDK Setup for SalatTime ==="
echo "ANDROID_HOME: $ANDROID_HOME"
echo "JAVA_HOME: $JAVA_HOME"
echo

# Step 1: Accept licenses
echo "Step 1: Accepting Android SDK licenses..."
yes | sdkmanager --licenses || true
echo

# Step 2: Install required SDK components
echo "Step 2: Installing SDK platform 34..."
sdkmanager "platforms;android-34"
echo

echo "Step 3: Installing build-tools 34.0.0..."
sdkmanager "build-tools;34.0.0"
echo

# Step 3: Verify installation
echo "Step 4: Verifying installation..."
if [ -d "$ANDROID_HOME/platforms/android-34" ]; then
    echo "✓ Platform android-34 installed"
else
    echo "✗ Platform android-34 NOT found"
    exit 1
fi

if [ -d "$ANDROID_HOME/build-tools/34.0.0" ]; then
    echo "✓ Build-tools 34.0.0 installed"
else
    echo "✗ Build-tools 34.0.0 NOT found"
    exit 1
fi

echo
echo "=== SDK Setup Complete ==="
echo "You can now run: ./gradlew assembleDebug"
