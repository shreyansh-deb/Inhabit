#!/usr/bin/env bash
set -euo pipefail

# Repeatable live screenshot capture script for Inhabit (com.inhabit.app).
# Captures raw lossless PNGs over wireless ADB into tools/store-screenshots/raw/.
# Usage: bash tools/store-screenshots/capture.sh [device_serial]

SERIAL="${1:-127.0.0.1:5555}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RAW_DIR="$SCRIPT_DIR/raw"
mkdir -p "$RAW_DIR"

echo "=== Device metrics ($SERIAL) ==="
adb -s "$SERIAL" shell wm size
adb -s "$SERIAL" shell wm density
adb -s "$SERIAL" shell dumpsys window displays | grep -E "mDisplayId|statusBars|navigationBars|DisplayCutout" | head -n 12

echo "=== Entering best-effort System UI Demo Mode ==="
adb -s "$SERIAL" shell settings put global sysui_demo_allowed 1 || true
adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null || true
adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941 >/dev/null || true
adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null || true
adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4 >/dev/null || true
adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null || true

cleanup_demo() {
  adb -s "$SERIAL" shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null 2>&1 || true
  adb -s "$SERIAL" shell rm -f /sdcard/inhabit_ui.xml >/dev/null 2>&1 || true
}
trap cleanup_demo EXIT

tap_label() {
  local target="$1"
  adb -s "$SERIAL" shell uiautomator dump /sdcard/inhabit_ui.xml >/dev/null
  local xy
  xy="$(adb -s "$SERIAL" shell cat /sdcard/inhabit_ui.xml | python3 -c "
import sys, re, xml.etree.ElementTree as ET
root = ET.fromstring(sys.stdin.read())
for n in root.iter('node'):
    if n.attrib.get('text') == '$target':
        nums = list(map(int, re.findall(r'\d+', n.attrib['bounds'])))
        print((nums[0]+nums[2])//2, (nums[1]+nums[3])//2)
        break
")"
  if [[ -n "$xy" ]]; then
    adb -s "$SERIAL" shell input tap $xy
    return 0
  fi
  return 1
}

adb -s "$SERIAL" shell am start -W -n com.inhabit.app/.MainActivity >/dev/null
sleep 1.5
adb -s "$SERIAL" shell input swipe 600 700 600 2100 250
sleep 0.8
adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_today.png"

if tap_label "Reports"; then
  sleep 1.2
  tap_label "Weekly" || true
  sleep 1.0
  adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_reports.png"

  if tap_label "Story"; then
    sleep 1.5
    adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_story.png"
    adb -s "$SERIAL" shell input keyevent 4
    sleep 0.7
  fi

  adb -s "$SERIAL" shell input swipe 600 2000 600 500 400
  sleep 1.0
  adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_reports_hydration.png"
  adb -s "$SERIAL" shell input keyevent 4
  sleep 0.8
fi

tap_label "Shields" || adb -s "$SERIAL" shell input tap 731 2473
sleep 1.0
adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_shields.png"

tap_label "Settings" || adb -s "$SERIAL" shell input tap 994 2473
sleep 1.0
adb -s "$SERIAL" exec-out screencap -p > "$RAW_DIR/raw_appearance.png"

echo "=== Captured raw PNGs ==="
ls -lh "$RAW_DIR"/raw_*.png
