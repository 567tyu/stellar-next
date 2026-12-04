#!/bin/bash
cd /home/user/stellar-next
export JAVA_HOME=/home/user/jdk21
export ANDROID_HOME=/home/user/android-sdk
./gradlew :manager:assembleDebug --no-daemon --console=plain
echo "BUILD_EXIT=$?"
