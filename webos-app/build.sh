#!/usr/bin/env bash
# Builds the webOS package from the same web build the browser page uses.
# One codebase: this script copies web/ into a staging directory, adds the
# webOS metadata, and packs it. Nothing is edited for the package.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
root="$(dirname "$here")"
stage="$here/.stage"
out="$root/dist"

rm -rf "$stage"
mkdir -p "$stage" "$out"

# the app itself, minus the fixture harness that only exists to test the layout
cp -r "$root/web/." "$stage/"
rm -f "$stage/demo.html"
# webOS metadata and icons win over anything with the same name
cp "$here/appinfo.json" "$here/icon.png" "$here/largeIcon.png" "$stage/"

# a package is a self-contained origin, so the page must not ask a proxy for streams
python3 - "$stage/config.js" <<'PY'
import sys
p = sys.argv[1]
open(p, 'w').write(
    "/* packaged build: the app's own origin is not mixed content, so streams go\n"
    "   straight to the panel and the API still uses the https middle layer. */\n"
    "window.XTREAM_PROXY = 'https://xtream-player-proxy.wsalah336699.workers.dev';\n")
PY

cd "$here"
npx --yes --package @webos-tools/cli@3 ares-package "$stage" -o "$out"
ls -1 "$out"/*.ipk
