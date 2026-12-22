#!/usr/bin/env bash
# Installs the Android command line tools and the SDK packages this project needs.
set -euo pipefail

ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip"

if [ ! -d "$ANDROID_HOME/cmdline-tools/latest" ]; then
  echo "Installing Android command line tools into $ANDROID_HOME ..."
  tmp="$(mktemp -d)"
  curl -fsSL "$CMDLINE_TOOLS_URL" -o "$tmp/cmdline-tools.zip"
  unzip -q "$tmp/cmdline-tools.zip" -d "$tmp"
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rm -rf "$tmp"
fi

export ANDROID_HOME
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

# Accept all SDK licenses so Gradle can also download missing packages by itself.
yes | sdkmanager --licenses > /dev/null || true

sdkmanager "platform-tools" "platforms;android-37.1" "build-tools;36.0.0" > /dev/null

# Make the SDK available in new terminals.
if ! grep -q "ANDROID_HOME" "$HOME/.bashrc"; then
  {
    echo ""
    echo "export ANDROID_HOME=$ANDROID_HOME"
    echo "export PATH=\$ANDROID_HOME/cmdline-tools/latest/bin:\$ANDROID_HOME/platform-tools:\$PATH"
  } >> "$HOME/.bashrc"
fi

echo "Android SDK is ready. Try: ./gradlew assembleDebug"
