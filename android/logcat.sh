#!/bin/bash
PACKAGE_NAME="app.prayertimeplus.com"

echo "Waiting for device..."
adb wait-for-device

echo "Clearing old logs..."
adb logcat -c

while true; do
    PID=$(adb shell pidof -s $PACKAGE_NAME)
    if [ -n "$PID" ]; then
        echo "Process found: $PID. Streaming logs..."
        adb logcat --pid=$PID -v color
    else
        # Optional: verify device is still connected
        adb wait-for-device
        echo "App not running. Waiting for process..."
        sleep 1
    fi
done
