# Xtream Player for LG webOS

The same player, rebuilt for LG televisions. webOS runs packaged HTML/JS/CSS apps, so this shares
the design, the data model and the Xtream API client with the Android app rather than the APK.

## What it does

- Server list with the provider's own status (active, days left, connections used against max).
- Add a server on the television itself: name, host, port, username, password.
- Live / Movies / Series tabs, category rail, grids with the provider's artwork.
- Playback in an HTML5 video element: webOS plays HLS (`.m3u8`) natively, so no extra library.
- Remote control only: arrows move focus with a visible highlight, Enter selects and toggles
  play, left/right on the player change channel, Back returns, red button opens Add server.

## Install on his own television (developer mode)

1. On the TV: install the **Developer Mode** app from the LG Content Store, sign in with an LG
   account, and switch Developer Mode on. Note the TV's IP and the passphrase it shows.
2. On a computer with Node.js:
   ```bash
   npm install -g @webosose/ares-cli
   ares-setup-device --add tv --info "host=<TV-IP> port=9922 user=prisoner"
   ares-setup-device --default tv
   ares-install --device tv XtreamPlayer.ipk
   ```
3. Launch it from the TV's app list. Developer mode expires after 1000 hours; re-enable it there.

## Package it

```bash
ares-package webos -o dist
```
That writes `dist/com.wsalahe.xtreamplayer_1.0.0_all.ipk`.

## LG Content Store

Not submitted. LG Seller Lounge needs an individual seller account, a UX scenario, a self
checklist and their own QA, and an IPTV client is a category they review closely. The
developer-mode package above needs none of that and runs on his own TV today.
