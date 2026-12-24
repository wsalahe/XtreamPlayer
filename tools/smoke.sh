#!/usr/bin/env bash
# Launch proof only: install the release build, start it, and prove the app is alive and on screen.
# Deliberately does not add a server or load any catalogue, so a launch regression is the only thing
# this can report.
set -u
PKG=com.wsalahe.xtreamplayer
mkdir -p smoke
: > smoke/steps.txt

log() { echo "$(date -u +%H:%M:%S) $*" | tee -a smoke/steps.txt; }

log "install"
if ! timeout 180 adb install -r app/build/outputs/apk/release/app-release.apk >> smoke/steps.txt 2>&1; then
  log "FAIL install"
  exit 1
fi
log "OK   install"

timeout 60 adb logcat -c 2>/dev/null || true
log "launch"
timeout 60 adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12

pid=$(timeout 30 adb shell pidof "$PKG" 2>/dev/null | tr -d '\r')
if [ -n "$pid" ]; then log "OK   process alive (pid $pid)"; else log "FAIL process is not running"; fi

top=$(timeout 30 adb shell dumpsys activity activities 2>/dev/null | grep -m1 -i "topResumedActivity\|mResumedActivity")
log "INFO activity: ${top:-none}"

timeout 60 adb exec-out screencap -p > smoke/launch.png 2>/dev/null
bytes=$(wc -c < smoke/launch.png 2>/dev/null || echo 0)
log "INFO launch.png bytes=$bytes"

timeout 30 adb logcat -d -b crash > smoke/crash.txt 2>/dev/null || true
crashes=$(wc -c < smoke/crash.txt 2>/dev/null || echo 0)
log "INFO crash buffer bytes=$crashes"

if [ -n "$pid" ] && [ "$bytes" -gt 20000 ] && [ "$crashes" -lt 10 ]; then
  log "OK   launch proof"
else
  log "FAIL launch proof"
  exit 1
fi
