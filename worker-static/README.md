# Static host for the player

The page has to be reachable over plain **http** for the TV route to work: an https
page refuses the panel's http stream, and the panel's stream server hands out a
redirect to a bare IP that no edge proxy can follow. An http page has neither
problem, and the browser follows the panel's 302 itself, like the phone app.

Cloudflare serves `*.workers.dev` over http as well as https, so this Worker is the
cheapest way to get an http origin for the same build. No new account, no domain.

## Deploy

    cd worker-static
    CLOUDFLARE_API_TOKEN=... CLOUDFLARE_ACCOUNT_ID=... npx wrangler@3 deploy

It prints `https://xtream-player-web.<subdomain>.workers.dev`. The TV opens the same
address with `http://` in front. Both work; the http one is the one that can play.

`web/config.js` keeps `window.XTREAM_PROXY` pointing at the API proxy: an http page
may call an https endpoint freely, and the panel sends no CORS headers, so the API
still needs it. Streams do not go through the proxy on an http page.
