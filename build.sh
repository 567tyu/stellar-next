#!/bin/bash
# Fast debug build. One daemon, one worker pool, cached, offline: a no-op rebuild is a minute
# or so, a real change a couple of minutes.
set -e
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$HOME/jdk21}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
./gradlew :manager:assembleDebug --console=plain --build-cache --offline "$@"
echo "APK: manager/build/outputs/apk/debug/"
