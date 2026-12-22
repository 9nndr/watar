#!/usr/bin/env bash
set -x
mkdir -p out
APK=$(ls apk/*.apk | head -1)
adb install -r -g "$APK"
adb shell am start -n com.anir.watar/.MainActivity
sleep 25
adb exec-out screencap -p > out/01-home.png

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml "out/$1" >/dev/null 2>&1
}

dump ui1.xml
python3 ci/tap.py out/ui1.xml "بحث" || true
sleep 5
adb exec-out screencap -p > out/02-search.png

dump ui2.xml
python3 ci/tap.py out/ui2.xml "اسم الأغنية" || true
sleep 3
adb shell input text "amr%sdiab"
sleep 2
adb shell input keyevent 66
sleep 12
adb shell input keyevent 4
sleep 2
adb exec-out screencap -p > out/03-results.png

dump ui3.xml
adb shell wm size
adb shell wm density
python3 ci/tap.py out/ui3.xml "Amr" || true
sleep 6
adb shell input keyevent 4
sleep 14
adb exec-out screencap -p > out/04-player.png
adb shell dumpsys media_session | grep -E "state=|metadata|description=" | head -20 > out/playing.txt
adb shell dumpsys media_session | grep -A2 "PlaybackState" | head -20 >> out/playing.txt

adb shell dumpsys media_session > out/media_session.txt 2>&1 || true
adb logcat -d -v brief > out/logcat.txt 2>&1 || true
grep -iE "ExoPlayer|PlaybackException|MediaCodec|AudioTrack|AndroidRuntime" out/logcat.txt | tail -60 > out/errors.txt || true

dump ui4.xml
python3 ci/tap.py out/ui4.xml "المعادل" || true
sleep 5
adb exec-out screencap -p > out/05-equalizer.png

adb shell am force-stop com.anir.watar
sleep 1
adb shell am start -n com.anir.watar/.MainActivity
sleep 12
adb exec-out screencap -p > out/06-relaunch.png
dump ui5.xml
ls -la out
