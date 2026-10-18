#!/usr/bin/env bash
# Build debug (or release) APK. Requires ANDROID_HOME and a staged native binary.
set -euo pipefail
APP="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
export ANDROID_HOME JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

cd "$APP"
if [[ ! -f local.properties ]]; then
  echo "sdk.dir=$ANDROID_HOME" > local.properties
fi

JNI="$APP/app/src/main/jniLibs/arm64-v8a/librustdesk_pf.so"
if [[ ! -f "$JNI" ]]; then
  echo "WARN: $JNI missing — running build-native-android.sh first"
  "$APP/scripts/build-native-android.sh"
fi

VARIANT="${1:-assembleDebug}"
./gradlew "$VARIANT" --no-daemon
echo "APK(s):"
find "$APP/app/build/outputs/apk" -name '*.apk' -print 2>/dev/null || true
