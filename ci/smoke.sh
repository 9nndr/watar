#!/usr/bin/env bash
set -x
mkdir -p out
APK=$(ls apk/*.apk | head -1)
adb install -r -g "$APK"

shot() { adb exec-out screencap -p > "out/$1.png"; }

# 0) first launch with no extras: the start screen, Arabic then English
adb shell pm clear com.anir.watar >/dev/null 2>&1 || true
adb shell am start -n com.anir.watar/.MainActivity
sleep 14
shot 13-start-ar
adb shell pm clear com.anir.watar >/dev/null 2>&1 || true
adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_lang en
sleep 14
shot 14-start-en

# 0b) answering the first screen must leave it: youtube goes home, spotify opens its screen
adb shell pm clear com.anir.watar >/dev/null 2>&1 || true
adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_start youtube
sleep 14
shot 15-after-youtube
adb shell pm clear com.anir.watar >/dev/null 2>&1 || true
adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_start spotify
sleep 16
shot 16-after-spotify


open() {
  # $1 = screenshot name, $2 = screen id the app understands, $3 = seconds to wait
  adb shell am force-stop com.anir.watar
  sleep 2
  adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_screen "$2"
  sleep "${3:-14}"
  shot "$1"
}

# 1) audio playback through the real player, no YouTube needed
adb shell am force-stop com.anir.watar
sleep 2
adb shell am start -n com.anir.watar/.MainActivity \
  --es watar_debug_audio "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3" \
  --es watar_debug_title "اختبار الصوت" --es watar_debug_screen player
sleep 22
adb shell uiautomator dump /sdcard/ui0.xml >/dev/null 2>&1
adb pull /sdcard/ui0.xml out/ui-player.xml >/dev/null 2>&1
python3 ci/tap.py out/ui-player.xml "اختبار" || true
sleep 4
shot 00-player
adb shell dumpsys media_session | grep -E "state=PlaybackState|metadata|description=" | head -14 > out/playback_state.txt
adb logcat -d -v brief | grep -E "Watar|ExoPlayerImpl|AudioTrack" | tail -30 >> out/playback_state.txt

# 1b) real YouTube proof: search, resolve with po_token, fetch the first bytes
probe() {
  adb shell am force-stop com.anir.watar
  sleep 2
  adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_probe "$1"
  sleep 30
}
probe "عمرو دياب تملي معاك"
probe "Amr Diab album"
probe "بودكاست"
adb logcat -d -v brief | grep -E "WatarProof" | tail -40 > out/proof.txt

# 2) every screen, one launch each
open 01-home home 24
open 02-search search 16
open 03-library library 16
open 04-profile profile 16
open 05-settings settings 16
open 06-equalizer equalizer 18
open 07-lyrics lyrics 16
open 08-dj dj 16

# 3) a real search and play, if the runner can reach YouTube
adb shell am force-stop com.anir.watar
sleep 2
adb shell am start -n com.anir.watar/.MainActivity --es watar_debug_screen search
sleep 12
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml out/ui-search.xml >/dev/null 2>&1
python3 ci/tap.py out/ui-search.xml "ابحث عن أغنية" || true
sleep 2
adb shell input text "amr%sdiab"
sleep 1
adb shell input keyevent 66
sleep 18
shot 09-results
adb shell uiautomator dump /sdcard/ui2.xml >/dev/null 2>&1
adb pull /sdcard/ui2.xml out/ui-results.xml >/dev/null 2>&1
python3 ci/tap.py out/ui-results.xml "تملي" || true
sleep 22
shot 10-playing
adb shell dumpsys media_session | grep -E "state=|metadata|description=" | head -20 > out/playing.txt

adb shell dumpsys media_session > out/media_session.txt 2>&1 || true
adb logcat -d -v brief > out/logcat.txt 2>&1 || true
grep -iE "ExoPlayer|PlaybackException|MediaCodec|AudioTrack|AndroidRuntime|Watar" out/logcat.txt | tail -80 > out/errors.txt || true
ls -la out

# 4) Spotify screen: the row must not say the app is unconfigured
open 11-spotify spotify 16
adb shell uiautomator dump /sdcard/uis.xml >/dev/null 2>&1
adb pull /sdcard/uis.xml out/ui-spotify.xml >/dev/null 2>&1
grep -o 'text="[^"]*"' out/ui-spotify.xml | sed 's/text="//;s/"$//' | grep -v '^$' > out/spotify.txt || true

# 5) Spotify sign-in: tapping the button must open Spotify's authorize page
python3 ci/tap.py out/ui-spotify.xml "تسجيل الدخول" || true
sleep 10
adb logcat -d -v brief | grep -E "WatarSpotify" | tail -5 > out/spotify-auth.txt
adb shell dumpsys activity activities 2>/dev/null | grep -E "mResumedActivity|dat=" | head -6 >> out/spotify-auth.txt
adb exec-out screencap -p > out/12-spotify-auth.png
