#!/bin/sh
adb install -g jusoor-app/app/build/outputs/apk/debug/app-debug.apk
ffmpeg -loglevel error -y -f lavfi -i testsrc2=size=720x1280:rate=30 -t 8 -pix_fmt yuv420p -c:v libx264 -profile:v baseline -level 3.1 -movflags +faststart /tmp/t.mp4; ls -l /tmp/t.mp4
adb push /tmp/t.mp4 /data/local/tmp/t.mp4
adb shell run-as com.jusoor.app sh -c 'mkdir -p files && cat /data/local/tmp/t.mp4 > files/t.mp4; chmod 644 files/t.mp4; ls -l files'
adb shell am force-stop com.jusoor.app
adb shell am start -n com.jusoor.app/.MainActivity --es demo_route "reels" --es demo_video /data/data/com.jusoor.app/files/t.mp4
sleep 7
adb exec-out screencap -p > shot-reels1.png
sleep 2
adb exec-out screencap -p > shot-reels2.png
adb shell input tap 540 1000
sleep 1
adb exec-out screencap -p > shot-reels-paused.png
