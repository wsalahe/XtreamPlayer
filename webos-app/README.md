# إكستريم بلاير for webOS

The same web build as the browser page, packaged as a webOS app. One codebase:
`build.sh` copies `web/` into a staging directory, drops the fixture harness, adds
`appinfo.json` and the icons, and packs it. Nothing is forked.

- App id: `com.wsalahe.xtreamplayer`
- Output: `dist/com.wsalahe.xtreamplayer_1.0.0_all.ipk`
- Toolchain: `@webos-tools/cli` (`ares-package`), which is LG's own packager
- Target: architecture `all`, a plain web app with `uiRevision: 2`, so webOS 3.0
  (2016 sets) and newer. Nothing in the app needs a newer engine than the TV browser
  already uses.

Inside a package the app runs from its own origin, which is not mixed content, so
`streamIsDirect()` sends streams straight to the panel and the proxy is not in the
stream path. The API still goes through the https middle layer, because the panel
sends no CORS headers and that problem is the same inside a package.

## Build

    ./webos-app/build.sh

## Install on the TV

LG does not accept a sideloaded package without developer mode. What that asks of him:

1. **On the TV:** open LG Content Store, install the free **Developer Mode** app,
   sign in with a free LG developer account (developer.lge.com), switch Developer
   Mode **on**, and note the passphrase it shows. The TV restarts in developer mode.
2. **On a computer on the same network:** install Node.js, then
   `npm install -g @webos-tools/cli`.
3. Register the TV:
   `ares-setup-device` → add → name `tv`, host = the TV's IP, port `9922`,
   passphrase from step 1. Check with `ares-device -i`.
4. Install: `ares-install -d tv com.wsalahe.xtreamplayer_1.0.0_all.ipk`
5. Launch: `ares-launch -d tv com.wsalahe.xtreamplayer`

## What to tell him about developer mode

- The developer-mode session lasts **1000 hours (about 41 days)**, then it must be
  re-enabled from the Developer Mode app, and the passphrase changes.
- The TV and the computer must be on the same network.
- Without developer mode there is no way to install a package LG has not signed.
  The browser page stays available as the no-install route.
