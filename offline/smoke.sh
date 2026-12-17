#!/usr/bin/env bash
set -eu
apk=$(find offline/build/outputs/apk/debug -name '*.apk' -print -quit)
test -n "$apk"
adb install -r "$apk"
adb shell am start -W -n com.example.quantumquest.offline/com.example.quantumquest.OfflineActivity
for attempt in {1..10}; do
  if adb shell uiautomator dump /sdcard/quest.xml >/dev/null && adb shell cat /sdcard/quest.xml | grep -q 'Start duel'; then
    echo "Setup screen verified"
    exit 0
  fi
  sleep 1
done
adb logcat -d -s AndroidRuntime:E
exit 1
