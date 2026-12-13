#!/usr/bin/env bash
# يلتقط لقطات حقيقية من التطبيق على المحاكي
set -e
OUT=${1:-shots}; mkdir -p "$OUT"
adb install -r matjari/app/build/outputs/apk/debug/app-debug.apk
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
shot() { # screen theme
  adb shell am start -S -n com.matjari.app/.MainActivity --es demo_screen "$1" --ei demo_theme "$2" >/dev/null
  sleep 8
  adb exec-out screencap -p > "$OUT/$1_$2.png"
}
for s in welcome login signup setup options cart checkout success orders publish earn watch wallet; do shot $s 0; done
for t in 0 1 2; do for s in home browse product profile; do shot $s $t; done; done
shot welcome 2; shot earn 1; shot wallet 2; shot cart 1
adb logcat -d -s AndroidRuntime:E > "$OUT/crash.txt" || true
ls "$OUT"
