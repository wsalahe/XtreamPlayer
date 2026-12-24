// Local check of the allowlist logic. No network: fetch is stubbed.
import worker from './worker.js';

const seen = [];
globalThis.fetch = async (u, opts) => {
  seen.push(String(u));
  const isApi = /player_api\.php/.test(String(u));
  const body = isApi ? '["News","Sports"]' : 'SEGMENT';
  return new Response(body, {
    status: 200,
    headers: { 'Content-Type': isApi ? 'application/json' : 'video/mp2t', 'Content-Length': String(body.length), 'Accept-Ranges': 'bytes' }
  });
};

const env = {
  ALLOWED_ORIGINS: 'https://wsalahe.github.io',
  ALLOWED_HOSTS: 'sales.vivotv.vip,blue4k.net',
  MAX_BYTES: '0'
};
const P = 'https://proxy.example.workers.dev/p?u=';

async function hit(u, headers = {}) {
  const r = await worker.fetch(new Request(P + encodeURIComponent(u), { headers }), env);
  const body = await r.text();
  return { status: r.status, acao: r.headers.get('access-control-allow-origin'), body: body.slice(0, 40) };
}

const cases = [
  ['api on his host', 'http://sales.vivotv.vip/player_api.php?username=u&password=p', {}, 200],
  ['stream on his host', 'http://sales.vivotv.vip/live/u/p/123.m3u8', {}, 200],
  ['movie path', 'http://sales.vivotv.vip/movie/u/p/9.mp4', {}, 200],
  ['second host', 'http://blue4k.net:8880/player_api.php', {}, 200],
  ['other host', 'http://example.com/player_api.php', {}, 403],
  ['other path', 'http://sales.vivotv.vip/admin/settings', {}, 403],
  ['path traversal-ish', 'http://sales.vivotv.vip/player_api.php/../secret', {}, 403],
  ['wrong origin', 'http://sales.vivotv.vip/player_api.php', { Origin: 'https://evil.example' }, 403],
  ['right origin', 'http://sales.vivotv.vip/player_api.php', { Origin: 'https://wsalahe.github.io' }, 200],
  ['https target ok', 'https://sales.vivotv.vip/player_api.php', {}, 200],
  ['file scheme', 'file:///etc/passwd', {}, 400]
];

let fail = 0;
for (const [name, url, headers, want] of cases) {
  const r = await hit(url, headers);
  const ok = r.status === want;
  if (!ok) fail++;
  console.log((ok ? 'PASS ' : 'FAIL ') + name + ' -> ' + r.status + (r.acao ? ' acao=' + r.acao : ''));
}

// preflight and method
const pre = await worker.fetch(new Request(P + 'x', { method: 'OPTIONS', headers: { Origin: 'https://wsalahe.github.io' } }), env);
console.log((pre.status === 204 ? 'PASS ' : 'FAIL ') + 'preflight -> ' + pre.status);
const post = await worker.fetch(new Request(P + encodeURIComponent('http://sales.vivotv.vip/player_api.php'), { method: 'POST' }), env);
console.log((post.status === 405 ? 'PASS ' : 'FAIL ') + 'POST refused -> ' + post.status);

// range passthrough
const rng = await worker.fetch(new Request(P + encodeURIComponent('http://sales.vivotv.vip/live/u/p/1.ts'), { headers: { Range: 'bytes=0-99' } }), env);
console.log((rng.headers.get('accept-ranges') === 'bytes' ? 'PASS ' : 'FAIL ') + 'range header survives');

console.log(fail === 0 ? 'ALL ALLOWLIST CASES PASS' : fail + ' CASES FAILED');
