#!/usr/bin/env bash
# Prepares a GitHub Codespace for building Mornie Alarm.
# Installs: Android command-line tools, platform 36, build tools 36.0.0, Gradle 8.14.
set -euo pipefail

ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/android-sdk}"
GRADLE_VERSION="8.14"
CMDLINE_TOOLS_ZIP="commandlinetools-linux-11076708_latest.zip"

mkdir -p "$ANDROID_SDK_ROOT/cmdline-tools"
if [ ! -d "$ANDROID_SDK_ROOT/cmdline-tools/latest" ]; then
  echo "==> Installing Android command-line tools"
  curl -fsSL -o /tmp/cmdline-tools.zip "https://dl.google.com/android/repository/$CMDLINE_TOOLS_ZIP"
  unzip -q /tmp/cmdline-tools.zip -d "$ANDROID_SDK_ROOT/cmdline-tools"
  mv "$ANDROID_SDK_ROOT/cmdline-tools/cmdline-tools" "$ANDROID_SDK_ROOT/cmdline-tools/latest"
  rm -f /tmp/cmdline-tools.zip
fi

export PATH="$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export ANDROID_SDK_ROOT

# Licenses are accepted for this disposable build environment only.
yes | sdkmanager --licenses > /dev/null || true
sdkmanager --install "platform-tools" "platforms;android-36" "build-tools;36.0.0" > /dev/null

if [ ! -x "$HOME/gradle-$GRADLE_VERSION/bin/gradle" ]; then
  echo "==> Installing Gradle $GRADLE_VERSION"
  curl -fsSL -o /tmp/gradle.zip "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  unzip -q /tmp/gradle.zip -d "$HOME"
  rm -f /tmp/gradle.zip
fi
export PATH="$HOME/gradle-$GRADLE_VERSION/bin:$PATH"

echo "==> Writing Gradle wrapper"
cd "$(dirname "$0")/.."
gradle wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin

cat > local.properties <<EOF
sdk.dir=$ANDROID_SDK_ROOT
EOF

echo "==> Android build environment ready"
java -version
sdkmanager --version || true
