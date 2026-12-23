# Xtream Player

A small, ad-free Android IPTV player for Xtream Codes servers and m3u playlists.
Built for one person's own subscriptions: dark Kasb-style UI, Arabic by default with English,
and an embedded player so nothing is handed off to another app.

## What it does

- **Xtream login**: host, port, username, password. Several servers saved, switch any time.
- **m3u / m3u_plus link**: paste the playlist URL instead of credentials.
- **No giant playlist download**: categories and streams come from the player API
  (`get_live_categories`, `get_live_streams`, `get_vod_categories`, `get_vod_streams`,
  `get_series`, `get_series_info`), so a 90 MB m3u_plus file is never fetched just to show a list.
- **Live / Movies / Series** tabs, category rail, search, favourites.
- **Embedded Media3 ExoPlayer**: HLS (`.m3u8`) and MPEG-TS (`.ts`), automatic fallback from
  m3u8 to ts when a channel refuses HLS. Play/pause, seek bar for VOD, ±10s, fullscreen,
  channel up/down, audio and subtitle track pickers.
- **Resume**: remembers the last position for movies and episodes, and the last channel.
- **Remote friendly**: every control is focusable, D-pad left/right changes channel on live,
  center toggles play, and there is a number pad for jumping to a channel number.
- **No ads, no trackers, no analytics.** Network and wake lock permissions only.

## Install

Download the APK from Releases and install it on the phone or TV box.
Android 6.0 (API 23) or newer. Cleartext HTTP is allowed because most Xtream servers are plain HTTP.

## Build

```bash
./gradlew :app:assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`. GitHub Actions builds and publishes it on
every push to `main`, and attaches the APK to a release when a `v*` tag is pushed.

## Signing

`app/keystore/release.jks` is committed with a public password so release builds stay
updatable without a private keystore. It is a personal app; do not reuse this key for
anything that matters.

## Deep link

Add a server straight from a link:

```
xtreamplayer://add?name=Home&host=example.net:8080&user=USER&pass=PASS
xtreamplayer://add?name=Playlist&kind=m3u&url=http://example.net/get.php?username=U&password=P&type=m3u_plus
```

## LG webOS

`webos/` holds the television version, same design and same Xtream client, packaged as an `.ipk`
and attached to the releases. Install it in developer mode; see `webos/README.md`.

## Legal

This app is a client. It ships with no channels, no playlists and no content of any kind, and it
does not bypass or break any provider's authentication. Use it only with servers you are
entitled to access.
