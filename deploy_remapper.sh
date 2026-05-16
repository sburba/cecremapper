#!/bin/bash

set -o errexit

# Automatically set JAVA_HOME if not already set, using the bundled JBR
if [ -z "$JAVA_HOME" ]; then
    export JAVA_HOME="$(pwd)/android-studio/jbr"
    export PATH="$JAVA_HOME/bin:$PATH"
fi

# Set GRADLE_USER_HOME and ANDROID_USER_HOME to local directories because of sandbox restrictions
export GRADLE_USER_HOME="$(pwd)/.gradle"
export ANDROID_SDK_HOME="$(pwd)"
export ANDROID_USER_HOME="$(pwd)/.android"

# Configuration
DEVICE_IP="192.168.1.168"
PACKAGE_NAME="com.example.cecremapper"
SERVICE_NAME=".CecAccessibilityService"

echo "=== CEC Remapper Deployment & Permission Setup ==="

# 1. Build the APK
echo "[*] Building debug APK..."
./gradlew assembleDebug

# 2. Connect to device
echo "[*] Connecting to $DEVICE_IP..."
adb connect $DEVICE_IP:5555

# 3. Install the APK
echo "[*] Installing APK..."
adb -s $DEVICE_IP:5555 install -r app/build/outputs/apk/debug/app-debug.apk

# 4. Grant Permissions (CRITICAL for polling)
echo "[*] Granting DUMP and READ_LOGS permissions..."
adb -s $DEVICE_IP:5555 shell pm grant $PACKAGE_NAME android.permission.DUMP
adb -s $DEVICE_IP:5555 shell pm grant $PACKAGE_NAME android.permission.READ_LOGS

# 5. Enable the Accessibility Service
echo "[*] Enabling Accessibility Service..."
adb -s $DEVICE_IP:5555 shell settings put secure enabled_accessibility_services $PACKAGE_NAME/$SERVICE_NAME
adb -s $DEVICE_IP:5555 shell settings put secure accessibility_enabled 1

# 6. Force start the service by launching the main activity
echo "[*] Starting app..."
adb -s $DEVICE_IP:5555 shell am start -n $PACKAGE_NAME/.MainActivity

echo "---"
echo "Deployment Complete!"
echo "[*] Clearing old logs and starting logcat (filter: CecRemapperService)..."
adb -s $DEVICE_IP:5555 logcat -c

# Start logcat in the background
adb -s $DEVICE_IP:5555 logcat -s CecRemapperService &
LOGCAT_PID=$!

# Start a background poller for dumpsys (since logcat is blind to CEC on Shield)
echo "[*] Starting Dumpsys Monitor for 44:0D (CEC Back) events..."
LAST_COUNT=$(adb -s $DEVICE_IP:5555 shell "dumpsys hdmi_control | grep '44:0D' | wc -l")

(
  while true; do
    CUR_COUNT=$(adb -s $DEVICE_IP:5555 shell "dumpsys hdmi_control | grep '44:0D' | wc -l")
    if [ "$CUR_COUNT" -gt "$LAST_COUNT" ]; then
      echo ">>> [CEC DETECTED] Back/Exit command (44:0D) recorded! (Count: $CUR_COUNT) <<<"
      LAST_COUNT=$CUR_COUNT
    fi
    sleep 0.5
  done
) &
POLLER_PID=$!

echo ""
echo ">>> MONITORING ACTIVE. PRESS THE CEC BACK BUTTON NOW. <<<"
echo ">>> HIT [ENTER] WHEN FINISHED TO STOP AND CONTINUE DEBUGGING <<<"
read

# Kill background processes
kill $LOGCAT_PID $POLLER_PID 2>/dev/null
echo "[*] Monitoring stopped."
