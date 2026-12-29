#!/bin/bash
# Download and setup Gradle wrapper
set -e

GRADLE_VERSION="8.4"
GRADLE_ZIP="gradle-${GRADLE_VERSION}-bin.zip"
GRADLE_URL="https://services.gradle.org/distributions/${GRADLE_ZIP}"

echo "Downloading Gradle ${GRADLE_VERSION}..."
wget -q --show-progress "${GRADLE_URL}" -O /tmp/${GRADLE_ZIP} || {
    echo "ERROR: Failed to download Gradle"
    echo "Try manually: wget ${GRADLE_URL}"
    exit 1
}

echo "Extracting wrapper JAR..."
unzip -q -j /tmp/${GRADLE_ZIP} "gradle-${GRADLE_VERSION}/lib/plugins/gradle-wrapper-*.jar" -d gradle/wrapper/
mv gradle/wrapper/gradle-wrapper-*.jar gradle/wrapper/gradle-wrapper.jar

echo "Cleaning up..."
rm /tmp/${GRADLE_ZIP}

echo "✓ Gradle wrapper installed"
echo "You can now run: ./gradlew --version"
