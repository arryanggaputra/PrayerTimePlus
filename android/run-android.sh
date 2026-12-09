#!/bin/bash

# Script now lives inside the android/ project directory itself
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

cd "$SCRIPT_DIR"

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
