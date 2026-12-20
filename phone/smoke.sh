#!/usr/bin/env bash
set -eu
adb install quest.apk
adb shell am start -W -n za.quantumquest.fracture062/.Game
# Tap the actual WebView button regardless of emulator size or density.
for attempt in {1..12}; do
  adb shell uiautomator dump /sdcard/qqtest.xml >/dev/null || continue
  adb shell cat /sdcard/qqtest.xml > /tmp/qqtest.xml
  pos=$(python3 - <<'PY'
import re, xml.etree.ElementTree as ET
for node in ET.parse('/tmp/qqtest.xml').iter('node'):
    if 'Learn with Thorne' in (node.get('text','')+node.get('content-desc','')):
        x,y,r,b=map(int,re.findall(r'\d+',node.get('bounds','')))
        print((x+r)//2,(y+b)//2)
        break
PY
)
  if [[ -n "$pos" ]]; then
    read -r x y <<< "$pos"
    adb shell input tap "$x" "$y"
    sleep 1
    adb shell uiautomator dump /sdcard/qqtest.xml >/dev/null
    if adb shell cat /sdcard/qqtest.xml | grep -qi 'Exit lesson'; then
      echo "Thorne lesson reached"
      exit 0
    fi
  fi
  sleep 1
done
adb logcat -d -s AndroidRuntime:E chromium:E
exit 1
