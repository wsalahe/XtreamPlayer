#!/usr/bin/env bash
# Manual-add proof + navigation proof, driven by the UI tree instead of guessed pixels.
# Every tap is located from a fresh uiautomator dump and every step asserts the screen it expects.
# A step that cannot be proven writes shots/fail-<label>.txt with what was on screen.
set -uo pipefail
PKG=com.wsalahe.xtreamplayer
mkdir -p shots
: "${XT_HOST:?secret missing: XT_HOST must come from the repo secret}"

UI="python3 tools/ui.py"
STEPS="shots/steps.txt"
: > "$STEPS"

log() { echo "$(date -u +%H:%M:%S) $*" | tee -a "$STEPS"; }

shot() { timeout 30 adb exec-out screencap -p > "shots/$1.png"; }

dump() {
  timeout 30 adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
  timeout 30 adb pull /sdcard/u.xml "$1" >/dev/null 2>&1
}

# A system dialog (ANR / crash / permission) steals taps. Only ever press "Wait" or "OK".
clear_dialogs() {
  dump /tmp/d.xml
  if $UI has /tmp/d.xml "isn't responding"; then
    local p
    p=$($UI find /tmp/d.xml "Wait")
    [ -n "$p" ] && { timeout 30 adb shell input tap $p; sleep 3; log "  (cleared ANR dialog)"; }
  fi
  if $UI has /tmp/d.xml "has stopped"; then
    local p
    p=$($UI find /tmp/d.xml "Close app")
    [ -n "$p" ] && { timeout 30 adb shell input tap $p; sleep 3; log "  (cleared crash dialog)"; }
  fi
}

has_text() { dump /tmp/h.xml; $UI has /tmp/h.xml "$1"; }

wait_text() { # needle, seconds
  local needle="$1" secs="${2:-15}" i
  for ((i = 0; i < secs; i++)); do
    dump /tmp/w.xml
    if $UI has /tmp/w.xml "$needle"; then return 0; fi
    sleep 1
  done
  return 1
}

expect_any() { # label, needles...
  local label="$1"; shift
  local n
  for n in "$@"; do
    if wait_text "$n" 12; then log "OK   $label ($n)"; return 0; fi
  done
  log "FAIL $label (none of: $*)"
  dump /tmp/f.xml
  $UI texts /tmp/f.xml > "shots/fail-$label.txt"
  return 1
}

expect() { # needle, label
  if wait_text "$1" 15; then
    log "OK   $2"
  else
    log "FAIL $2 (screen never showed '$1')"
    dump /tmp/f.xml
    $UI texts /tmp/f.xml > "shots/fail-$2.txt"
  fi
}

tap_text_after_scroll() { # needle, label
  local needle="$1" label="$2" i
  if tap_text "$needle" "$label" 0; then return 0; fi
  # the home tiles are tall, so one swipe often stops a screen short of the last tile
  for i in 1 2 3 4 5; do
    timeout 30 adb shell input swipe 540 1600 540 700 240
    sleep 2
    if tap_text "$needle" "$label" 0; then return 0; fi
  done
  log "MISS $label (not found after scrolling)"
  return 1
}

tap_text() { # needle, label, [index]
  local needle="$1" label="$2" idx="${3:-0}" i pt
  for i in 1 2 3; do
    clear_dialogs
    dump /tmp/t.xml
    pt=$($UI find /tmp/t.xml "$needle" "$idx")
    if [ -n "$pt" ]; then
      timeout 30 adb shell input tap $pt
      log "TAP  $label at $pt"
      return 0
    fi
    sleep 2
  done
  log "MISS $label (no '$needle' on screen)"
  $UI texts /tmp/t.xml > "shots/miss-$label.txt"
  return 1
}

tap_item() { # label, min y of the item area
  local label="$1" miny="${2:-700}" i pt
  for i in 1 2 3; do
    clear_dialogs
    dump /tmp/i.xml
    pt=$($UI firstlabel /tmp/i.xml "$miny")
    if [ -n "$pt" ]; then
      timeout 30 adb shell input tap $pt
      log "TAP  $label at $pt"
      return 0
    fi
    sleep 2
  done
  log "MISS $label (no item label below y=$miny)"
  $UI texts /tmp/i.xml > "shots/miss-$label.txt"
  return 1
}

tap_card() { # label — first card-sized clickable node in the content area
  local label="$1" i pt
  for i in 1 2 3; do
    clear_dialogs
    dump /tmp/c.xml
    pt=$($UI firstcard /tmp/c.xml 200 2050 120)
    if [ -n "$pt" ]; then
      timeout 30 adb shell input tap $pt
      log "TAP  $label at $pt"
      return 0
    fi
    sleep 2
  done
  log "MISS $label (no card found)"
  $UI texts /tmp/c.xml > "shots/miss-$label.txt"
  return 1
}

# ---------------------------------------------------------------- install + cold open
timeout 30 timeout 120 adb install -r -t app/build/outputs/apk/release/app-release.apk 2>&1 | tee -a "$STEPS"
timeout 30 adb shell pm list packages | grep -q "$PKG" && log "OK   install" || log "FAIL install"
timeout 30 adb shell pm clear $PKG
timeout 30 adb logcat -c
timeout 30 adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
expect "إضافة سيرفر" "01-empty"
[ -s "shots/01-empty.png" ] || { sleep 10; expect "إضافة سيرفر" "01-empty-retry"; }
shot 01-empty

# ---------------------------------------------------------------- add form, typed by hand
tap_text "إضافة سيرفر" "add-server"
expect "حفظ" "02-form"
shot 02-form

hide_keyboard() {
  if timeout 20 adb shell dumpsys input_method 2>/dev/null | grep -q "mInputShown=true"; then
    timeout 30 adb shell input keyevent KEYCODE_BACK
    sleep 1
  fi
}

fill_field() { # index, value
  local i pt
  hide_keyboard
  for i in 1 2 3; do
    clear_dialogs
    dump /tmp/f2.xml
    pt=$(python3 tools/fields.py /tmp/f2.xml | sed -n "$1p")
    [ -n "$pt" ] && break
    sleep 2
  done
  if [ -z "$pt" ]; then log "MISS field $1"; return 1; fi
  timeout 30 adb shell input tap $pt
  sleep 1
  timeout 30 adb shell input text "$2"
  sleep 1
  hide_keyboard
}

verify_credentials() {
  dump /tmp/v.xml
  local n
  n=$(python3 tools/fields.py /tmp/v.xml | wc -l)
  log "INFO fields on the form: $n"
  if grep -q "${XT_USER}${XT_PASS}" /tmp/v.xml; then
    log "FAIL user and password landed in one field"
  else
    log "OK   user and password are separate"
  fi
}

fill_field 1 "My%sServer"
fill_field 2 "${XT_HOST%%:*}"
fill_field 3 "${XT_HOST##*:}"
fill_field 4 "$XT_USER"
fill_field 5 "$XT_PASS"
sleep 2
verify_credentials
shot 03-filled

log "INFO adb=$(timeout 20 adb devices | tail -n +2 | head -1) boot=$(timeout 20 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
tap_text "حفظ" "save"
if ! wait_text "الأقسام" 25; then
  log "FAIL 04-after-save"
  log "INFO after-save adb=$(timeout 20 adb devices | tail -n +2 | head -1) boot=$(timeout 20 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
  timeout 20 adb shell dumpsys activity activities 2>/dev/null | grep -m3 -i "mResumedActivity\|topResumedActivity" | sed 's/^/INFO activity: /' >> "$STEPS"
  timeout 20 adb shell dumpsys meminfo com.wsalahe.xtreamplayer 2>/dev/null | head -12 | sed 's/^/INFO mem: /' >> "$STEPS"
  timeout 20 adb exec-out screencap -p > shots/after-save-raw.png 2>/dev/null
  log "INFO after-save shot bytes=$(wc -c < shots/after-save-raw.png)"
else
  log "OK   04-after-save"
fi
# the tile counts come from the full category lists, so the home frame waits for a real number
for i in $(seq 1 24); do
  dump /tmp/c.xml
  if $UI texts /tmp/c.xml | grep -qE "\\|[0-9٠-٩]{2,}"; then log "OK   counts-loaded"; break; fi
  sleep 3
done
sleep 2
shot 04-after-save
shot 11-home

# ---------------------------------------------------------------- the reported bug: do the tiles navigate?
tap_text "قنوات" "tile-live" 0
expect "الكل" "12-tile-live"
shot 12-tile-live

tap_text "الرئيسية" "back-home-1"
expect "الأقسام" "home-again-1"

tap_text "أفلام" "tile-movies" 0
expect "المفضلة" "13-tile-movies"
shot 13-tile-movies
# sections open on folders now: open one, then pick a film inside it
tap_item "movie-folder" 700
sleep 7
shot 08-movies-grid

# movie detail sheet
tap_item "movie-card" 700
expect_any "09-movie-detail" "القصة" "الأبطال" "تشغيل"
shot 09-movie-detail
tap_text "✕" "close-sheet"
sleep 3

# ---------------------------------------------------------------- series + detail sheet
tap_text "الرئيسية" "back-home-2"
expect "الأقسام" "home-again-2"
tap_text "مسلسلات" "tile-series" 0
expect "المفضلة" "series-grid"
sleep 2
tap_item "series-folder" 700
sleep 7
tap_item "series-card" 700
expect_any "10-series-detail" "الحلقات" "الموسم" "تشغيل"
shot 10-series-detail
tap_text "✕" "close-series-sheet"
sleep 3

# ---------------------------------------------------------------- settings tile
tap_text "الرئيسية" "back-home-3"
expect "الأقسام" "home-again-3"
if tap_text_after_scroll "الإعدادات" "tile-settings"; then
  expect "اللغة" "14-tile-settings"
  shot 14-tile-settings
else
  log "SKIP 14-tile-settings (tile not reachable this run)"
fi

# ---------------------------------------------------------------- live + player
tap_text "قنوات" "bar-live" 0
expect "الكل" "05-live"
sleep 4
shot 05-live
tap_item "first-channel" 700
sleep 14
shot 06-player
leave_player() {
  local i
  for i in 1 2 3 4; do
    timeout 30 adb shell input keyevent KEYCODE_BACK
    sleep 3
    dump /tmp/lp.xml
    if $UI has /tmp/lp.xml "الأقسام" || $UI has /tmp/lp.xml "الرئيسية"; then
      log "OK   left-player (try $i)"
      return 0
    fi
  done
  log "WARN still in the player, relaunching the app"
  timeout 30 adb shell am force-stop com.wsalahe.xtreamplayer
  sleep 2
  timeout 30 adb shell monkey -p com.wsalahe.xtreamplayer -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 8
}
leave_player
sleep 4

# ---------------------------------------------------------------- search
tap_text "الرئيسية" "home-for-search"
expect "الأقسام" "home-for-search-ok"
timeout 30 adb shell input tap 102 264
log "TAP  open-search at 102 264"
sleep 4
dump /tmp/s.xml
log "INFO search screen: $($UI texts /tmp/s.xml | head -3 | tr '\n' ' ')"
shot 17-search
log "INFO 17-search bytes=$(wc -c < shots/17-search.png 2>/dev/null)"
tap_text "›" "close-search"
sleep 3

# ---------------------------------------------------------------- downloads, with the quality sheet
tap_text "الرئيسية" "home-for-downloads"
expect "الأقسام" "home-for-downloads-ok"
tap_text "أفلام" "tile-movies-2" 0
expect "المفضلة" "movies-for-download"
sleep 2
tap_item "movie-folder-2" 700
sleep 7
tap_item "movie-for-download" 700
expect_any "detail-for-download" "القصة" "الأبطال" "تشغيل"
tap_text "نزّل" "detail-download" 0
expect "اختار جودة التحميل" "15-download-quality"
shot 15-download-quality
tap_last() { # needle, label
  local needle="$1" label="$2" pt
  dump /tmp/l.xml
  pt=$($UI findlast /tmp/l.xml "$needle")
  if [ -n "$pt" ]; then timeout 30 adb shell input tap $pt; log "TAP  $label at $pt"; else log "MISS $label"; fi
}
tap_last "نزّل" "picker-start"
sleep 6
tap_text "✕" "close-detail-after-download"
sleep 3
tap_text "التحميلات" "tab-downloads"
expect "التحميلات" "16-downloads"
shot 16-downloads

# ---------------------------------------------------------------- relaunch keeps the line
timeout 30 adb shell am force-stop $PKG
sleep 2
timeout 30 adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12
shot 07-relaunch
expect "الأقسام" "07-relaunch"

# ---- cache proof: after a restart the films grid must paint from disk before the line answers
tap_text "أفلام" "cached-movies" 0
sleep 1
shot 18-movies-cached
log "SHOT 18-movies-cached (one second after tapping films, before any network answer)"


# ---------------------------------------------------------------- deterministic pass for the screens above can miss
settle_home() {
  timeout 30 adb shell am force-stop $PKG
  sleep 2
  timeout 30 adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 12
  expect "الأقسام" "settle-home"
}

settle_home
timeout 30 adb shell input tap 68 176
sleep 4
shot 17-search
log "SHOT 17-search (taken without a text wait: the search field's hint is not in the UI tree)"
timeout 30 adb shell input keyevent KEYCODE_BACK
sleep 3

tap_text "أفلام" "movies-again" 0
expect "المفضلة" "movies-again-ok"
sleep 3
tap_item "movie-card" 700
expect_any "detail-again" "تشغيل" "القصة" "الأبطال"
sleep 2
if tap_text "نزّل" "download-btn"; then
  expect "اختار جودة التحميل" "15-download-quality"
  shot 15-download-quality
else
  log "SKIP 15-download-quality (no download button on this sheet)"
fi

timeout 30 adb logcat -d -b crash > shots/crash.txt || true
timeout 30 adb logcat -d | grep -viE "$XT_USER|$XT_PASS" | tail -400 > shots/logcat.txt || true
grep -c "^OK" "$STEPS" || true
grep -c "^FAIL\|^MISS" "$STEPS" || true
