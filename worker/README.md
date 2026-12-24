# Middle layer for the TV web player

The page is served over https; his line speaks plain http. A browser refuses that
request before it leaves the machine, and an Xtream panel usually sends no CORS
headers either, so the page cannot call it directly from any https origin.

This worker takes one request shape, `/p?u=<encoded target url>`, fetches the
target, and returns the body with the CORS headers the panel does not send.

## What it refuses

- any path outside the Xtream surface: `player_api.php`, `panel_api.php`,
  `get.php`, `xmltv.php`, and the `live/`, `movie/`, `series/`, `timeshift/` stream paths
- any host outside `ALLOWED_HOSTS`
- any origin outside `ALLOWED_ORIGINS`
- anything but GET, HEAD and the preflight
- an API body over 4 MB; set `MAX_BYTES` to cap stream responses too

## Deploy

Needs a Cloudflare account (the free plan is enough).

    cd worker
    npx wrangler login
    npx wrangler deploy

Then copy the printed `https://xtream-player-proxy.<account>.workers.dev` into
`web/config.js`:

    window.XTREAM_PROXY = 'https://xtream-player-proxy.<account>.workers.dev';

One value, one place. Leave it empty and the page talks to the line directly,
which is what happens when the page is opened over http.
