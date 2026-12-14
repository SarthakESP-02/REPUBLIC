#!/usr/bin/env bash
# Installs the free toolchain needed to build REPUBLIC on a Linux machine.
# JDK 17 + Android SDK (command line tools) + Gradle 8.9.
set -euo pipefail

JDK_DIR=${JDK_DIR:-/opt/jdk}
SDK_DIR=${SDK_DIR:-/opt/android-sdk}
GRADLE_DIR=${GRADLE_DIR:-/opt/gradle}

mkdir -p "$JDK_DIR" "$SDK_DIR/cmdline-tools" "$GRADLE_DIR"

curl -sL -o /tmp/jdk.tar.gz "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.12%2B7/OpenJDK17U-jdk_x64_linux_hotspot_17.0.12_7.tar.gz"
tar xzf /tmp/jdk.tar.gz -C "$JDK_DIR" --strip-components=1

curl -sL -o /tmp/cmdline.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -q -o /tmp/cmdline.zip -d "$SDK_DIR/cmdline-tools"
mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest" 2>/dev/null || true

yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --licenses >/dev/null
"$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" \
    "platform-tools" "platforms;android-34" "build-tools;34.0.0"

curl -sL -o /tmp/gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
unzip -q -o /tmp/gradle.zip -d "$GRADLE_DIR"

echo "export JAVA_HOME=$JDK_DIR" > local.properties
cat >> local.properties <<EOF
export ANDROID_HOME=$SDK_DIR
export PATH=\$JAVA_HOME/bin:\$ANDROID_HOME/platform-tools:$GRADLE_DIR/gradle-8.9/bin:\$PATH
EOF
echo "Toolchain ready. Run: source local.properties && ./gradlew assembleDebug"
