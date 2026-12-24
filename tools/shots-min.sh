#!/usr/bin/env bash
# A short capture: install, add the line, open one folder, open one film, photograph the sheet.
# Deliberately small: the long capture flow has been losing the emulator part way through, and a
# screen's layout only needs this much of a run.
set -u
PKG=com.wsalahe.xtreamplayer
UI="python3 tools/ui.py"
OUT=shots-min
mkdir -p "$OUT"
: > "$OUT/steps.txt"

log() { echo "$(date -u +%H:%M:%S) $*" | tee -a "$OUT/steps.txt"; }
dump() { timeout 30 adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; timeout 30 adb pull /sdcard/u.xml "$1" >/dev/null 2>&1; }
shot() { timeout 60 adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null; log "SHOT $1 bytes=$(wc -c < "$OUT/$1.png")"; }
tap_text() { # needle, label
  local pt
  dump /tmp/m.xml
  pt=$($UI find /tmp/m.xml "$1")
  if [ -n "$pt" ]; then timeout 30 adb shell input tap $pt; log "TAP  $2 at $pt"; sleep 3; return 0; fi
  log "MISS $2"
  return 1
}
tap_first() { # label, miny
  local pt
  dump /tmp/m.xml
  pt=$($UI firstlabel /tmp/m.xml "${2:-600}")
  if [ -n "$pt" ]; then timeout 30 adb shell input tap $pt; log "TAP  $1 at $pt"; sleep 4; return 0; fi
  log "MISS $1"
  return 1
}

log "install"
timeout 240 adb install -r app/build/outputs/apk/release/app-release.apk >> "$OUT/steps.txt" 2>&1 || { log "FAIL install"; exit 1; }
log "OK   install"

timeout 60 adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12

tap_text "إضافة سيرفر" "add-server" || true
sleep 2
dump /tmp/f.xml
mapfile -t pts < <(python3 tools/fields.py /tmp/f.xml)
log "INFO fields=${#pts[@]}"
if [ "${#pts[@]}" -lt 5 ]; then log "FAIL form fields"; shot 00-form; exit 1; fi

timeout 30 adb shell input tap ${pts[1]}; sleep 1; timeout 30 adb shell input text "${XT_HOST%%:*}"; sleep 1
timeout 30 adb shell input keyevent KEYCODE_BACK; sleep 1
timeout 30 adb shell input tap ${pts[2]}; sleep 1; timeout 30 adb shell input text "${XT_HOST##*:}"; sleep 1
timeout 30 adb shell input keyevent KEYCODE_BACK; sleep 1
timeout 30 adb shell input tap ${pts[3]}; sleep 1; timeout 30 adb shell input text "$XT_USER"; sleep 1
timeout 30 adb shell input keyevent KEYCODE_BACK; sleep 1
timeout 30 adb shell input tap ${pts[4]}; sleep 1; timeout 30 adb shell input text "$XT_PASS"; sleep 1
timeout 30 adb shell input keyevent KEYCODE_BACK; sleep 1

tap_text "حفظ" "save" || true
sleep 8
shot 01-home

tap_text "أفلام" "movies-tab" || true
sleep 6
shot 02-folders
tap_first "first-folder" 600 || true
sleep 8
shot 03-grid
tap_first "first-film" 600 || true
sleep 8
shot 04-film-sheet

timeout 30 adb logcat -d -b crash > "$OUT/crash.txt" 2>/dev/null || true
log "INFO crash bytes=$(wc -c < "$OUT/crash.txt")"
log "done"
