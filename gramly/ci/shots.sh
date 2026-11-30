#!/usr/bin/env bash
cd "$(dirname "$0")/.."
gradle --no-daemon -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true connectedDebugAndroidTest
code=$?
mkdir -p screenshots
adb pull /data/local/tmp/shots/. screenshots/ || true
adb logcat -d -s "SHOTS:*" "SHOTS_TREE_*:*" > screenshots/log.txt || true
exit 0
