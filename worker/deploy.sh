#!/usr/bin/env bash
# Deploys the proxy as its own Worker on its own workers.dev host.
# No route, no custom domain, nothing on kasb.us.ci: this script never touches a zone.
#
# Needs, from the account that already runs the Kasb Workers:
#   CLOUDFLARE_API_TOKEN   a token with Workers Scripts:Edit
#   CLOUDFLARE_ACCOUNT_ID  the account id
#
#   cd worker && ./deploy.sh
set -euo pipefail
: "${CLOUDFLARE_API_TOKEN:?set CLOUDFLARE_API_TOKEN}"
: "${CLOUDFLARE_ACCOUNT_ID:?set CLOUDFLARE_ACCOUNT_ID}"
cd "$(dirname "$0")"
npx --yes wrangler@3 deploy --name xtream-player-proxy --compatibility-date 2024-11-01
echo
echo "Worker URL is the https://xtream-player-proxy.<your-subdomain>.workers.dev line above."
echo "Put it in web/config.js as window.XTREAM_PROXY, then push."
