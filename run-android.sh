#!/bin/bash

# Navigate to the Android project directory
# Get the directory where the script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ANDROID_PROJECT_DIR="$SCRIPT_DIR/PrayerTimePlusAndroid"

if [ ! -d "$ANDROID_PROJECT_DIR" ]; then
    echo "Error: Android project directory not found at $ANDROID_PROJECT_DIR"
    exit 1
fi

cd "$ANDROID_PROJECT_DIR"

echo "Building and installing debug APK..."
# Use ./gradlew from the Android project directory
if [ ! -f "./gradlew" ]; then
   echo "Error: gradlew not found in $(pwd)"
   exit 1
fi

./gradlew installDebug

if [ $? -eq 0 ]; then
    echo "Build successful. Launching the app..."
    # Launch Main Activity
    adb shell am start -n app.prayertimeplus.com/.MainActivity
else
    echo "Build failed."
    exit 1
fi
