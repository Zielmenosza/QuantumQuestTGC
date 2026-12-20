#!/usr/bin/env bash
set -eu
adb install quest.apk
adb shell am start -W -n za.quantumquest.fracture061/.Game
for attempt in {1..12}; do
  if adb shell uiautomator dump /sdcard/qqtest.xml >/dev/null && adb shell cat /sdcard/qqtest.xml | grep -qi 'Start duel'; then
    echo "WebView setup reached"
    exit 0
  fi
  sleep 1
done
adb logcat -d -s AndroidRuntime:E chromium:E
exit 1
