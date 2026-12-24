/*
 * Middle layer between the player page (https) and a line that speaks plain http.
 * Two jobs: mixed content, and the CORS headers an Xtream panel does not send.
 *
 * Locked down on purpose: one path (/p), an optional host allowlist, an Xtream
 * path allowlist, GET/HEAD only, and a size cap. It is not an open proxy.
 *
 * Deploy: see worker/README.md. Then set window.XTREAM_PROXY in web/config.js.
 */

const XTREAM_PATHS = [
  /^\/player_api\.php$/i,
  /^\/panel_api\.php$/i,
  /^\/get\.php$/i,
  /^\/xmltv\.php$/i,
  /^\/live\/[^/]+\/[^/]+\/[^/]+$/i,
  /^\/movie\/[^/]+\/[^/]+\/[^/]+$/i,
  /^\/series\/[^/]+\/[^/]+\/[^/]+$/i,
  /^\/timeshift\/[^/]+\/[^/]+\/[^/]+\/[^/]+$/i
];

function corsFor(req, env) {
  const allowed = (env.ALLOWED_ORIGINS || 'https://wsalahe.github.io')
    .split(',').map(s => s.trim()).filter(Boolean);
  const origin = req.headers.get('Origin');
  const h = new Headers();
  h.set('Access-Control-Allow-Methods', 'GET, HEAD, OPTIONS');
  h.set('Access-Control-Allow-Headers', 'Range, Content-Type');
  h.set('Access-Control-Expose-Headers', 'Content-Length, Content-Range, Accept-Ranges');
  h.set('Access-Control-Max-Age', '86400');
  h.set('Vary', 'Origin');
  if (origin && allowed.includes(origin)) {
    h.set('Access-Control-Allow-Origin', origin);
    h.set('Access-Control-Allow-Credentials', 'false');
  } else if (!origin && allowed.includes('*')) {
    h.set('Access-Control-Allow-Origin', '*');
  }
  return h;
}

function deny(headers, why, code) {
  const h = new Headers(headers);
  h.set('Content-Type', 'text/plain; charset=utf-8');
  return new Response(why, { status: code || 400, headers: h });
}

export default {
  async fetch(req, env) {
    const cors = corsFor(req, env);
    const origin = req.headers.get('Origin');
    const allowed = (env.ALLOWED_ORIGINS || 'https://wsalahe.github.io')
      .split(',').map(s => s.trim()).filter(Boolean);
    if (origin && !allowed.includes(origin) && !allowed.includes('*')) {
      return deny(cors, 'origin not allowed', 403);
    }
    if (req.method === 'OPTIONS') return new Response(null, { status: 204, headers: cors });
    if (req.method !== 'GET' && req.method !== 'HEAD') return deny(cors, 'method not allowed', 405);

    const url = new URL(req.url);
    if (url.pathname !== '/p') return deny(cors, 'not found', 404);

    const raw = url.searchParams.get('u');
    if (!raw) return deny(cors, 'missing u', 400);

    let target;
    try { target = new URL(raw); } catch (e) { return deny(cors, 'bad url', 400); }
    if (target.protocol !== 'http:' && target.protocol !== 'https:') return deny(cors, 'bad scheme', 400);

    const hosts = (env.ALLOWED_HOSTS || '').split(',').map(s => s.trim().toLowerCase()).filter(Boolean);
    if (hosts.length && !hosts.includes(target.hostname.toLowerCase())) {
      return deny(cors, 'host not allowed', 403);
    }
    if (!XTREAM_PATHS.some(re => re.test(target.pathname))) return deny(cors, 'path not allowed', 403);

    const upstreamHeaders = new Headers();
    const range = req.headers.get('Range');
    if (range) upstreamHeaders.set('Range', range);
    upstreamHeaders.set('User-Agent', req.headers.get('User-Agent') || 'Mozilla/5.0');

    let up;
    try {
      up = await fetch(target.toString(), { method: req.method, headers: upstreamHeaders, redirect: 'follow' });
    } catch (e) {
      return deny(cors, 'upstream failed: ' + (e && e.message ? e.message : 'network'), 502);
    }

    const maxBytes = Number(env.MAX_BYTES || 0);
    const len = Number(up.headers.get('Content-Length') || 0);
    if (maxBytes && len && len > maxBytes) return deny(cors, 'response too large', 413);

    const out = new Headers(cors);
    for (const k of ['Content-Type', 'Content-Length', 'Content-Range', 'Accept-Ranges', 'Last-Modified', 'ETag']) {
      const v = up.headers.get(k);
      if (v) out.set(k, v);
    }
    if (!out.has('Content-Type')) out.set('Content-Type', 'application/octet-stream');
    out.set('Cache-Control', 'no-store');

    const isApi = /player_api\.php$|panel_api\.php$|get\.php$|xmltv\.php$/i.test(target.pathname);
    if (isApi) {
      const body = await up.text();
      if (body.length > 4 * 1024 * 1024) return deny(cors, 'api response too large', 413);
      return new Response(body, { status: up.status, headers: out });
    }
    return new Response(req.method === 'HEAD' ? null : up.body, { status: up.status, headers: out });
  }
};
