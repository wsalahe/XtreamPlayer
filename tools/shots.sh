#!/usr/bin/env bash
# Manual-add proof: everything typed by hand, exactly as a user would.
set -x
mkdir -p shots
PKG=com.wsalahe.xtreamplayer

: "${XT_HOST:?secret missing: XT_HOST must come from the repo secret}"

adb install -r -t app/build/outputs/apk/release/app-release.apk
adb shell pm clear $PKG
adb logcat -c

# 1. cold open, no saved line
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 8
dismiss_dialog
ensure_app
adb exec-out screencap -p > shots/01-empty.png

# 2. open the add form
adb shell uiautomator dump /sdcard/u1.xml >/dev/null 2>&1
adb pull /sdcard/u1.xml /tmp/u1.xml >/dev/null 2>&1
ensure_app
P=$(python3 tools/tap.py /tmp/u1.xml "إضافة سيرفر" "540 2140")
adb shell input tap $P
sleep 3
ensure_app
sleep 4
adb exec-out screencap -p > shots/02-form.png

# 3. type the fields, re-reading the layout before each tap (the keyboard moves them)
fill_field() {
  adb shell uiautomator dump /sdcard/f.xml >/dev/null 2>&1
  adb pull /sdcard/f.xml /tmp/f.xml >/dev/null 2>&1
  local pt
  pt=$(python3 tools/fields.py /tmp/f.xml | sed -n "$1p")
  if [ -z "$pt" ]; then echo "field $1 not found"; return 1; fi
  adb shell input tap $pt
  sleep 1
  adb shell input text "$2"
  sleep 1
}

set +x
fill_field 1 "My%sServer"
fill_field 2 "${XT_HOST%%:*}"
fill_field 3 "${XT_HOST##*:}"
fill_field 4 "$XT_USER"
fill_field 5 "$XT_PASS"
set -x
sleep 2
adb exec-out screencap -p > shots/03-filled.png

# 4. save
adb shell uiautomator dump /sdcard/u3.xml >/dev/null 2>&1
adb pull /sdcard/u3.xml /tmp/u3.xml >/dev/null 2>&1
P=$(python3 tools/tap.py /tmp/u3.xml "حفظ" "540 1300")
adb shell input tap $P
sleep 12
adb exec-out screencap -p > shots/04-after-save.png

# 4b. the rebuilt home screen and its category tiles
sleep 12
adb exec-out screencap -p > shots/11-home.png
tap_text "قنوات" "510 700"
sleep 8
adb exec-out screencap -p > shots/12-tile-live.png
adb shell input keyevent KEYCODE_BACK
sleep 3
tap_text "أفلام" "510 950"
sleep 8
adb exec-out screencap -p > shots/13-tile-movies.png
adb shell input keyevent KEYCODE_BACK
sleep 3
tap_text "الإعدادات" "510 1300"
sleep 6
adb exec-out screencap -p > shots/14-tile-settings.png
adb shell input keyevent KEYCODE_BACK
sleep 3

# 5. live tab
adb shell input tap 966 2237
sleep 10
adb exec-out screencap -p > shots/05-live.png

# 6. play the first channel
adb shell input tap 270 900
sleep 16
adb exec-out screencap -p > shots/06-player.png

# 7. movies: open a title's detail sheet
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input tap 758 2237
sleep 10
adb exec-out screencap -p > shots/08-movies-grid.png
adb shell input tap 270 900
sleep 9
adb exec-out screencap -p > shots/09-movie-detail.png

# 8. series: same for a show, with its seasons
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input tap 324 2237
sleep 10
adb shell input tap 270 900
sleep 9
adb exec-out screencap -p > shots/10-series-detail.png

# 7. relaunch and check it comes back on its own
adb shell am force-stop $PKG
sleep 2
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12
adb exec-out screencap -p > shots/07-relaunch.png

adb logcat -d | grep -iE "xtreamplayer|AndroidRuntime" | grep -viE "$XT_USER|$XT_PASS" | tail -40 > shots/logcat.txt || true
wc -l < shots/logcat.txt
