#!/usr/bin/env bash
set -euo pipefail
trap 'adb logcat -b crash -d > crashes.txt; adb exec-out screencap -p > launch.png' EXIT
adb install previous/LumiTube.apk
adb install -r LumiTube.apk
adb shell dumpsys package id.lumitube.app > package.txt
grep 'versionCode=20100' package.txt
adb logcat -c
adb shell input keyevent KEYCODE_HOME
sleep 3
launcher=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER id.lumitube.app | tr -d '\r' | tail -1)
echo "Launcher: $launcher"
[[ "$launcher" == id.lumitube.app/* ]]
adb shell am start -W -n "$launcher" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
sleep 14
adb shell pidof id.lumitube.app
capture() {
  adb exec-out screencap -p > "$1.png"
  adb shell rm -f /sdcard/window.xml
  for attempt in 1 2 3; do
    adb shell uiautomator dump --compressed /sdcard/window.xml || true
    if adb pull /sdcard/window.xml "$1.xml"; then return; fi
    sleep 2
  done
  adb shell dumpsys window > "$1.xml"
}
capture welcome
grep -q 'Masuk dengan Google' welcome.xml
grep -q 'Lanjut sebagai tamu' welcome.xml
python3 - <<'PY'
import re, subprocess, xml.etree.ElementTree as ET
for n in ET.parse("welcome.xml").iter("node"):
    if n.get("text")=="Lanjut sebagai tamu" or n.get("content-desc")=="Lanjut sebagai tamu":
        x,y,r,b=map(int,re.findall("[0-9]+",n.get("bounds")))
        subprocess.run(["adb","shell","input","tap",str((x+r)//2),str((y+b)//2)],check=True)
        break
else: raise ValueError("Missing guest button")
PY
sleep 15
capture window
grep -q "id.lumitube.app" window.xml
if grep -q 'Lanjut sebagai tamu' window.xml; then exit 1; fi
adb shell pidof id.lumitube.app
if adb logcat -b crash -d | grep -F 'Process: id.lumitube.app,'; then exit 1; fi
