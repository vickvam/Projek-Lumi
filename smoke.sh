#!/usr/bin/env bash
set -euo pipefail
trap 'adb logcat -b crash -d > crashes.txt; adb exec-out screencap -p > launch.png' EXIT
adb install previous/LumiTube.apk
adb install -r LumiTube.apk
adb shell dumpsys package id.lumitube.app > package.txt
grep 'versionCode=20000' package.txt
adb logcat -c
adb shell input keyevent KEYCODE_HOME
sleep 3
launcher=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER id.lumitube.app | tr -d '\r' | tail -1)
echo "Launcher: $launcher"
grep -E 'IconFlowRed|MainActivity|enabled=|stopped=' package.txt | head -20 || true
[[ "$launcher" == id.lumitube.app/* ]]
adb shell am start -W -n "$launcher" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER
sleep 14
adb shell pidof id.lumitube.app
adb shell uiautomator dump --compressed /sdcard/window.xml || true
adb pull /sdcard/window.xml || adb shell dumpsys window > window.xml
grep -q "id.lumitube.app" window.xml
if adb logcat -b crash -d | grep -F 'Process: id.lumitube.app,'; then exit 1; fi
