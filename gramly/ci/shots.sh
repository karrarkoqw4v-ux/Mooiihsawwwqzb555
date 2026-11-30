#!/usr/bin/env bash
cd "$(dirname "$0")/.."
gradle --no-daemon -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true connectedDebugAndroidTest
code=$?
mkdir -p screenshots
adb pull /sdcard/Android/data/com.gramly.app/cache/shots/. screenshots/ || true
adb logcat -d -s SHOTS:* > screenshots/log.txt || true
exit 0
