#!/bin/sh
adb install -g jusoor-app/app/build/outputs/apk/debug/app-debug.apk
for r in chat home messages profile wallet settings login welcome; do
  adb shell am force-stop com.jusoor.app
  adb shell am start -n com.jusoor.app/.MainActivity --es demo_route "$r"
  sleep 9
  adb exec-out screencap -p > "shot-$r.png"
done

