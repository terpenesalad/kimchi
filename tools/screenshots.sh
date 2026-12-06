#!/usr/bin/env bash
# Drives the debug build on a running emulator and saves screenshots to ./shots.
set -u
PKG=app.kimchi.debug
mkdir -p shots
exec > >(tee shots/log.txt) 2>&1

shot() { sleep "${2:-1.5}"; adb exec-out screencap -p > "shots/$1.png"; echo "shot $1"; }

# Tap the centre of the first on-screen node whose text or content-desc matches.
tap() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
want = sys.argv[1]
for n in ET.parse('/tmp/ui.xml').iter('node'):
    if n.get('text') == want or n.get('content-desc') == want:
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
  if [ -z "$xy" ]; then echo "not found: $1"; return 1; fi
  adb shell input tap $xy
}
back() { adb shell input keyevent KEYCODE_BACK; sleep 1; }
scroll() { adb shell input swipe 540 1700 540 600 400; }

adb install -r app/build/outputs/apk/debug/app-debug.apk
python3 tools/sample_data.py > /tmp/sample.json
adb shell am start -W -n $PKG/app.kimchi.MainActivity >/dev/null; sleep 3
adb shell am force-stop $PKG
adb push /tmp/sample.json /data/local/tmp/sample.json
adb shell chmod 644 /data/local/tmp/sample.json
adb shell run-as $PKG cp /data/local/tmp/sample.json files/kimchi.json
adb shell run-as $PKG ls -la files
adb shell am start -W -n $PKG/app.kimchi.MainActivity >/dev/null

shot 01-today 3
scroll; shot 02-today-scrolled
tap "Add another check-in" && shot 03-checkin
tap "Okay"; tap "Calm"; shot 04-checkin-selected 1
back
tap "Add goal" && shot 05-goal-editor; back
tap "Journal" && shot 06-journal
tap "With a prompt" && shot 07-entry-editor; back
tap "Breathe" && shot 08-breathe
tap "Begin" && shot 09-breathe-session 6
back
tap "Insights" && shot 10-insights 2
scroll; shot 11-insights-scrolled
scroll; shot 12-insights-bottom
tap "Today"; sleep 1
adb shell input swipe 540 600 540 1800 300; adb shell input swipe 540 600 540 1800 300
tap "Settings" && shot 13-settings
back
tap "Previous day" && shot 14-yesterday
# A fresh install, to see the empty state.
adb shell pm clear $PKG >/dev/null
adb shell am start -W -n $PKG/app.kimchi.MainActivity >/dev/null
shot 15-empty-today 3
ls shots
