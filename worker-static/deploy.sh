#!/usr/bin/env bash
# Deploys the player itself as static files on workers.dev, http and https.
set -euo pipefail
: "${CLOUDFLARE_API_TOKEN:?set CLOUDFLARE_API_TOKEN}"
: "${CLOUDFLARE_ACCOUNT_ID:?set CLOUDFLARE_ACCOUNT_ID}"
cd "$(dirname "$0")"
npx --yes wrangler@3 deploy
echo
echo "Open the printed workers.dev address with http:// in front for the TV."
