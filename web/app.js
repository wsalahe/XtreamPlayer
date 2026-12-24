/* Kasb player for the TV browser.
 * One file, no framework: the LG browser is slow and old, so everything here is plain DOM,
 * and the catalogue is never held in memory as a parsed object graph.
 */
'use strict';

var STORE = 'xtream.servers.v1';
var STORE_OLD = 'kasb.servers.v1'; /* a line saved under the old name is carried over, not lost */
var S = {
  servers: [],
  server: null,
  tab: 'live',
  cats: [],
  counts: {},
  items: [],
  folder: null,
  stack: [],
  focus: null,
  listText: null,      // the section's raw JSON text, kept only while a scan needs it
  listTextTab: null
};

/* ---------- helpers ---------- */
function $(id) { return document.getElementById(id); }
function el(tag, cls, txt) {
  var n = document.createElement(tag);
  if (cls) n.className = cls;
  if (txt != null) n.textContent = txt;
  return n;
}
function show(id) {
  var all = document.querySelectorAll('.screen');
  for (var i = 0; i < all.length; i++) all[i].classList.remove('on');
  var s = $(id);
  if (s) s.classList.add('on');
}
function toast(msg, ms) {
  var t = $('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  clearTimeout(toast._t);
  toast._t = setTimeout(function () { t.classList.add('hidden'); }, ms || 3200);
}
function fmt(n) {
  if (n == null) return '';
  return String(n).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}
function clock() {
  var d = new Date();
  $('clock').textContent = ('0' + d.getHours()).slice(-2) + ':' + ('0' + d.getMinutes()).slice(-2);
}
setInterval(clock, 20000); clock();

/* ---------- remote focus ---------- */
function focusables() {
  var out = [];
  var nodes = document.querySelectorAll('.focusable');
  for (var i = 0; i < nodes.length; i++) {
    var n = nodes[i];
    if (n.offsetParent === null || n.disabled) continue;
    out.push(n);
  }
  return out;
}
function setFocus(node, silent) {
  var cur = document.querySelector('.focused');
  if (cur) cur.classList.remove('focused');
  if (!node) return;
  node.classList.add('focused');
  S.focus = node;
  if (!silent && node.scrollIntoView) {
    try { node.scrollIntoView({ block: 'nearest', inline: 'nearest' }); } catch (e) { node.scrollIntoView(false); }
  }
}
function firstFocus() {
  var f = focusables();
  if (f.length) setFocus(f[0]);
}
function box(n) { return n.getBoundingClientRect(); }
function move(dir) {
  var all = focusables();
  if (!all.length) return;
  var cur = document.querySelector('.focused') || all[0];
  var c = box(cur);
  var cx = c.left + c.width / 2, cy = c.top + c.height / 2;
  var best = null, bestScore = 1e9;
  for (var i = 0; i < all.length; i++) {
    var n = all[i];
    if (n === cur) continue;
    var b = box(n);
    var x = b.left + b.width / 2, y = b.top + b.height / 2;
    var dx = x - cx, dy = y - cy;
    var ok = false, along = 0, across = 0;
    if (dir === 'left') { ok = dx < -8; along = -dx; across = Math.abs(dy); }
    if (dir === 'right') { ok = dx > 8; along = dx; across = Math.abs(dy); }
    if (dir === 'up') { ok = dy < -8; along = -dy; across = Math.abs(dx); }
    if (dir === 'down') { ok = dy > 8; along = dy; across = Math.abs(dx); }
    if (!ok) continue;
    var score = along + across * 2.2;
    if (score < bestScore) { bestScore = score; best = n; }
  }
  if (best) setFocus(best);
}

/* ---------- servers ---------- */
var STORE_LAST = 'xtream.place.v1';
function loadServers() {
  try { S.servers = JSON.parse(localStorage.getItem(STORE) || '[]'); } catch (e) { S.servers = []; }
  if (!S.servers.length) {
    try {
      var old = JSON.parse(localStorage.getItem(STORE_OLD) || '[]');
      if (old && old.length) { S.servers = old; saveServers(); }
    } catch (e) {}
  }
}
/* Where he was: the line, the tab, and the folder. Kept on the TV only. */
function savePlace(p) {
  try { localStorage.setItem(STORE_LAST, JSON.stringify(p)); } catch (e) {}
}
function loadPlace() {
  try { return JSON.parse(localStorage.getItem(STORE_LAST) || 'null'); } catch (e) { return null; }
}
function saveServers() {
  try { localStorage.setItem(STORE, JSON.stringify(S.servers)); } catch (e) {}
}
function serverById(id) {
  for (var i = 0; i < S.servers.length; i++) if (S.servers[i].id === id) return S.servers[i];
  return null;
}

/* ---------- xtream ---------- */
/* The page is served over https; a plain-http line is blocked before the request
   leaves, and the panel sends no CORS headers either. When a middle layer is
   configured in config.js every line request goes through it. */
var PROXY = (window.XTREAM_PROXY || '').replace(/\/+$/, '');
function via(u) {
  if (!PROXY) return u;
  if (u.indexOf('http') !== 0) return u;
  return PROXY + '/p?u=' + encodeURIComponent(u);
}
function lineIsHttp() { return !!(S.server && /^http:/i.test(S.server.base)); }
function netHint(e) {
  if (e && e.tooBig) return 'قايمة الأقسام على سيرفرك أكبر من اللي الوصلة بتشيله دلوقتي. مش مشكلة في السيرفر، هتتحل من عندنا.';
  if (location.protocol === 'https:' && lineIsHttp() && !PROXY)
    return 'الصفحة شغالة على https وسيرفرك على http، فالمتصفح رافض الطلب قبل ما يوصله. محتاج الوصلة الوسيطة.';
  return e && e.message ? e.message : 'الشبكة مش راضية';
}

function apiUrl(action, extra) {
  var s = S.server;
  var q = 'username=' + encodeURIComponent(s.user) + '&password=' + encodeURIComponent(s.pass);
  if (action) q += '&action=' + action;
  if (extra) q += '&' + extra;
  return via(s.base + '/player_api.php?' + q);
}
/* Streams are the one thing a proxy handles badly: the panel answers with a
   redirect to its own stream server, and that server is a different machine.
   On an https page the browser would refuse the plain-http stream outright, so
   it has to go through the middle layer. On an http page there is nothing to
   refuse: the browser follows the panel's redirect itself, exactly as the phone
   app does, and the stream never touches the proxy. */
function streamIsDirect(proto) { return (proto || location.protocol) !== 'https:'; }
function streamUrl(item) {
  var s = S.server;
  var cred = encodeURIComponent(s.user) + '/' + encodeURIComponent(s.pass);
  var raw;
  if (item.tab === 'live') raw = s.base + '/live/' + cred + '/' + item.id + '.m3u8';
  else if (item.tab === 'movies') raw = s.base + '/movie/' + cred + '/' + item.id + '.' + (item.ext || 'mp4');
  else raw = s.base + '/series/' + cred + '/' + item.id + '.' + (item.ext || 'mp4');
  return streamIsDirect() ? raw : via(raw);
}
function actionFor(tab) {
  return tab === 'live' ? 'get_live_streams' : tab === 'movies' ? 'get_vod_streams' : 'get_series';
}
function catsAction(tab) {
  return tab === 'live' ? 'get_live_categories' : tab === 'movies' ? 'get_vod_categories' : 'get_series_categories';
}

/* counts without building the object graph: the same scan the phone app uses */
function countFromText(text) {
  var counts = {}, art = {}, total = 0, i = 0, key = '"category_id"';
  while ((i = text.indexOf(key, i)) >= 0) {
    var j = i + key.length;
    while (j < text.length && (text[j] === ':' || text[j] === ' ' || text[j] === '"')) j++;
    var st = j;
    while (j < text.length && text[j] !== '"' && text[j] !== ',' && text[j] !== '}') j++;
    if (j > st) {
      var id = text.substring(st, j).trim();
      if (id) {
        counts[id] = (counts[id] || 0) + 1; total++;
        // the folder card shows the poster of its first entry: stream_icon (or cover on a
        // series) is written just before category_id inside the same object
        if (!art[id]) { var a = artBefore(text, i); if (a) art[id] = a; }
      }
    }
    i = j;
  }
  return { counts: counts, art: art, total: total };
}

function artBefore(text, before) {
  var from = Math.max(0, before - 4000);
  var seg = text.substring(from, before);
  var k = Math.max(seg.lastIndexOf('"stream_icon"'), seg.lastIndexOf('"cover"'));
  if (k < 0) return '';
  var j = seg.indexOf(':', k);
  if (j < 0) return '';
  j++;
  while (j < seg.length && (seg[j] === ' ' || seg[j] === '\t')) j++;
  if (seg[j] !== '"') return '';
  j++;
  var st = j;
  while (j < seg.length && seg[j] !== '"') j++;
  var v = seg.substring(st, j);
  return (v.indexOf('http') === 0 || v.indexOf('data:image') === 0) ? v : '';
}

function getText(url) {
  return fetch(url, { cache: 'no-store' }).then(function (r) {
    if (r.status === 413) { var big = new Error('TOO_BIG'); big.tooBig = true; throw big; }
    if (!r.ok) throw new Error('HTTP ' + r.status);
    return r.text();
  });
}
function getJson(url) {
  return getText(url).then(function (t) { return JSON.parse(t); });
}

/* ---------- entry ---------- */
function renderServers() {
  var list = $('server-list');
  list.innerHTML = '';
  S.servers.forEach(function (s) {
    var row = el('div', 'row focusable');
    var left = el('div');
    left.appendChild(el('div', null, s.name || 'السيرفر'));
    left.appendChild(el('small', null, s.base));
    row.appendChild(left);
    row.appendChild(el('small', null, s.kind === 'm3u' ? 'لينك m3u' : 'اكستريم'));
    row.addEventListener('click', function () { openServer(s.id); });
    row.dataset.act = 'server:' + s.id;
    list.appendChild(row);
  });
  show('screen-servers');
  S.stack = ['screen-servers'];
  $('where').textContent = '';
  var tabs = $('tabs');
  if (tabs) tabs.style.visibility = S.server ? 'visible' : 'hidden';
  firstFocus();
}

function openServer(id, tab) {
  S.server = serverById(id);
  if (!S.server) return;
  $('where').textContent = S.server.name || 'السيرفر';
  var tabs = $('tabs');
  if (tabs) tabs.style.visibility = 'visible';
  openTab(tab || 'live');
}

/* ---------- folders ---------- */
function openTab(tab, onReady) {
  S.tab = tab;
  if (S.server) savePlace({ serverId: S.server.id, tab: tab });
  S.folder = null;
  S.items = [];
  S.cats = [];
  S.counts = {};
  S.listText = null;
  var titles = { live: 'القنوات', movies: 'أفلام', series: 'مسلسلات' };
  $('folders-title').textContent = titles[tab];
  show('screen-folders');
  S.stack = ['screen-servers', 'screen-folders'];
  $('folder-grid').innerHTML = '<div class="row">بيحمّل…</div>';

  if (S.server.kind === 'm3u') return foldersFromM3u();

  getJson(apiUrl(catsAction(tab))).then(function (cats) {
    S.cats = (cats || []).map(function (c) { return { id: String(c.category_id), name: c.category_name }; });
    renderFolders();
    return getText(apiUrl(actionFor(tab)));
  }).then(function (text) {
    var r = countFromText(text);
    S.counts = r.counts;
    S.art = r.art;
    renderFolders();
    if (onReady) onReady();
  }).catch(function (e) {
    toast('مش عارف أجيب الأقسام: ' + netHint(e), 5000);
  });
}

function foldersFromM3u() {
  getText(S.server.playlist).then(function (text) {
    var cats = {}, items = [];
    var lines = text.split('\n');
    for (var i = 0; i < lines.length; i++) {
      var line = lines[i].trim();
      if (line.indexOf('#EXTINF') !== 0) continue;
      var name = line.substring(line.lastIndexOf(',') + 1).trim();
      var g = /group-title="([^"]*)"/.exec(line);
      var logo = /tvg-logo="([^"]*)"/.exec(line);
      var id = /tvg-id="([^"]*)"/.exec(line);
      var url = '';
      for (var k = i + 1; k < lines.length && k < i + 4; k++) {
        if (lines[k] && lines[k][0] !== '#') { url = lines[k].trim(); break; }
      }
      var cat = g ? g[1] : 'عام';
      if (!cats[cat]) cats[cat] = { id: cat, name: cat, n: 0 };
      cats[cat].n++;
      items.push({ id: id ? id[1] : url, name: name, icon: logo ? logo[1] : '', cat: cat, url: url, tab: 'live' });
    }
    S.m3uItems = items;
    S.cats = Object.keys(cats).map(function (k) { return cats[k]; });
    S.art = {};
    S.cats.forEach(function (c) {
      var first = items.filter(function (i) { return i.cat === c.id && i.icon; })[0];
      if (first) S.art[c.id] = first.icon;
    });
    S.counts = {};
    S.cats.forEach(function (c) { S.counts[c.id] = c.n; });
    renderFolders();
  }).catch(function (e) { toast('اللينك مش راضي يفتح: ' + netHint(e), 5000); });
}

function renderFolders() {
  var grid = $('folder-grid');
  grid.innerHTML = '';
  if (!S.cats.length) { grid.appendChild(el('div', 'row', 'مفيش أقسام')); return; }
  S.cats.forEach(function (c) {
    var card = el('div', 'folder focusable');
    var poster = S.art && S.art[c.id];
    if (poster) {
      var art = el('img');
      art.loading = 'lazy';
      art.alt = '';
      art.src = poster;
      card.appendChild(art);
    }
    card.appendChild(el('div', 'veil'));
    var txt = el('div', 'txt');
    txt.appendChild(el('div', 'name', c.name));
    var n = S.counts[c.id];
    txt.appendChild(el('div', 'count', n == null ? '' : fmt(n) + ' عنصر'));
    card.appendChild(txt);
    card.addEventListener('click', function () { openFolder(c); });
    card.dataset.folder = c.id;
    grid.appendChild(card);
  });
  grid.className = 'folders' + (S.cats.length <= 8 ? ' few' : '');
  if (!document.querySelector('.focused')) firstFocus();
}

function openFolder(cat) {
  S.folder = cat;
  if (S.server) savePlace({ serverId: S.server.id, tab: S.tab, catId: cat.id, catName: cat.name });
  $('grid-title').textContent = cat.name;
  show('screen-grid');
  S.stack = ['screen-servers', 'screen-folders', 'screen-grid'];
  $('item-grid').innerHTML = '<div class="row">بيحمّل…</div>';

  if (S.server.kind === 'm3u') {
    var mine = (S.m3uItems || []).filter(function (i) { return i.cat === cat.id; });
    S.items = mine;
    renderItems();
    return;
  }
  getJson(apiUrl(actionFor(S.tab), 'category_id=' + encodeURIComponent(cat.id))).then(function (arr) {
    S.items = (arr || []).map(function (o) {
      return {
        id: String(o.stream_id || o.series_id),
        name: o.name,
        icon: o.stream_icon || o.cover || '',
        ext: o.container_extension || '',
        rating: o.rating,
        year: (o.added ? '' : ''),
        tab: S.tab
      };
    });
    renderItems();
  }).catch(function (e) { toast('القسم مش راضي يفتح: ' + netHint(e), 5000); });
}

function renderItems() {
  var grid = $('item-grid');
  grid.innerHTML = '';
  if (!S.items.length) { grid.appendChild(el('div', 'row', 'مفيش حاجة في القسم ده')); return; }
  S.items.forEach(function (it, idx) {
    var card = el('div', 'item focusable' + (S.tab === 'live' ? ' wide' : ''));
    var art = el('div', 'art');
    if (it.icon) {
      var img = el('img');
      img.loading = 'lazy';
      img.src = it.icon;
      img.alt = '';
      art.appendChild(img);
    }
    card.appendChild(art);
    var cap = el('div', 'cap');
    cap.appendChild(el('b', null, it.name));
    if (it.rating && it.rating !== '0') cap.appendChild(el('span', null, '★ ' + it.rating));
    card.appendChild(cap);
    it.idx = idx;
    card.addEventListener('click', function () { openItem(it); });
    card.dataset.idx = idx;
    grid.appendChild(card);
  });
  var first = grid.querySelector('.focusable');
  if (first) setFocus(first);
}

/* ---------- detail sheet ---------- */
function openItem(it) {
  if (S.tab === 'series') return openSeries(it);
  if (it.tab === 'live') return play(it);
  $('sheet-title').textContent = it.name;
  var meta = $('sheet-meta');
  meta.innerHTML = '';
  if (it.rating && it.rating !== '0') meta.appendChild(el('span', null, '★ ' + it.rating));
  var art = $('sheet-art');
  art.innerHTML = '';
  if (it.icon) {
    var img = el('img'); img.src = it.icon; img.alt = ''; art.appendChild(img);
  }
  art.appendChild(el('div', 'veil'));
  var plot = it.plot || '';
  $('sheet-plot').textContent = plot ? plot : 'السيرفر مفيش عنده وصف للعنوان ده.';
  $('sheet').classList.remove('hidden');
  var playBtn = $('sheet-play');
  playBtn.onclick = function () { closeSheet(); play(it); };
  setFocus(playBtn);
  S.stack.push('sheet');

  if (!plot && S.server.kind !== 'm3u') {
    getJson(apiUrl('get_vod_info', 'vod_id=' + encodeURIComponent(it.id))).then(function (info) {
      var d = info && info.info;
      if (d) {
        if (d.plot) { $('sheet-plot').textContent = d.plot; }
        if (d.releasedate) meta.appendChild(el('span', null, String(d.releasedate).slice(0, 4)));
        if (d.genre) meta.appendChild(el('span', null, d.genre));
      }
    }).catch(function () {});
  }
}
function closeSheet() {
  $('sheet').classList.add('hidden');
  if (S.stack[S.stack.length - 1] === 'sheet') S.stack.pop();
}

function openSeries(it) {
  toast('بيجيب حلقات ' + it.name, 2000);
  getJson(apiUrl('get_series_info', 'series_id=' + encodeURIComponent(it.id))).then(function (info) {
    var eps = [];
    var seasons = (info && info.episodes) || {};
    Object.keys(seasons).forEach(function (k) {
      (seasons[k] || []).forEach(function (e) {
        eps.push({ id: String(e.id), name: (e.title || ('حلقة ' + e.episode_num)), ext: e.container_extension || 'mp4', tab: 'series' });
      });
    });
    if (!eps.length) { toast('مفيش حلقات متاحة', 3000); return; }
    S.items = eps;
    $('grid-title').textContent = it.name + ' · حلقات';
    show('screen-grid');
    renderItems();
  }).catch(function (e) { toast('الحلقات مش راضية تيجي: ' + netHint(e), 4000); });
}

/* ---------- playback ---------- */
var hls = null;
/* A browser can only play HLS. Panels usually serve /live/<user>/<pass>/<id>.m3u8
   for that, and /live/.../<id>.ts when the channel exists only as a transport
   stream, which no browser can decode. Ask for HLS by extension, and when the
   panel only has ts, say so instead of leaving a black screen. */
function tsOnlyHint(it) {
  if (!S.server || S.server.kind === 'm3u' || !it || !it.id) return;
  var cred = encodeURIComponent(S.server.user) + '/' + encodeURIComponent(S.server.pass);
  var tsRaw = S.server.base + '/live/' + cred + '/' + it.id + '.ts';
  var tsUrl = streamIsDirect() ? tsRaw : via(tsRaw);
  var ctl = window.AbortController ? new AbortController() : null;
  fetch(tsUrl, { headers: { Range: 'bytes=0-1' }, signal: ctl ? ctl.signal : undefined })
    .then(function (r) {
      if (ctl) { try { ctl.abort(); } catch (e) {} }
      if (r.ok || r.status === 206) {
        $('player-msg').textContent = 'القناة دي متاحة بصيغة ts بس، والمتصفح مايشغّلهاش. جرّب قناة تانية، أو شغّلها من تطبيق الموبايل.';
      }
    })
    .catch(function () {});
}

/* The control bar fades while a stream runs and comes back on any key press,
   so a channel looks like television rather than a page with a video in it. */
var barTimer = null;
function showBar() {
  var bar = $('player-bar');
  if (!bar) return;
  bar.classList.remove('dim');
  if (barTimer) { clearTimeout(barTimer); barTimer = null; }
}
function barAutoHide() {
  var bar = $('player-bar');
  if (!bar) return;
  showBar();
  barTimer = setTimeout(function () { bar.classList.add('dim'); }, 3500);
}

function play(it, isRetry) {
  var url = it.url || streamUrl(it);
  $('player-title').textContent = it.name;
  $('player-msg').textContent = '';
  $('player').classList.remove('hidden');
  if (!isRetry) {
    S.stack.push('player');
    try { history.pushState({ xtplayer: 1 }, ''); } catch (e) {}
  }
  S.played = it;
  S.playedIdx = (typeof it.idx === 'number') ? it.idx : S.playedIdx;
  barAutoHide();
  var v = $('video');
  if (hls) { try { hls.destroy(); } catch (e) {} hls = null; }
  var native = v.canPlayType('application/vnd.apple.mpegurl');
  var isHls = /\.m3u8(\?|$)/i.test(url);
  var retryBtn = $('player-retry');
  if (retryBtn) retryBtn.classList.add('hidden');
  function fail(msg) {
    if (retryBtn) retryBtn.classList.add('hidden');
    if (location.protocol === 'https:' && lineIsHttp()) {
      msg = 'الصفحة دي https وسيرفرك http، فالمتصفح مش هيسمح بالتشغيل هنا. افتح نسخة http: ' + location.href.replace(/^https:/, 'http:');
    }
    $('player-msg').textContent = msg;
  }
  /* 458 and 401 are the panel's way of saying the line is already in use from
     another device, which is a different problem from a dead channel and has
     its own fix: close the other device, then try again. */
  function busyFail() {
    $('player-msg').textContent = 'الخط مشغول من جهاز تاني. اقفل القناة على الجهاز التاني واضغط جرّب تاني.';
    if (retryBtn) { retryBtn.classList.remove('hidden'); setFocus(retryBtn); }
  }
  if (isHls && !native && window.Hls && window.Hls.isSupported()) {
    hls = new window.Hls({ maxBufferLength: 30, enableWorker: true });
    var manifestOk = false;
    hls.on(window.Hls.Events.ERROR, function (_e, data) {
      if (!data || !data.fatal) return;
      var code = data.response && data.response.code;
      if (code === 458 || code === 401) { busyFail(); return; }
      fail('مش قادر يشغّل القناة دي.');
      /* The ts probe opens a second connection on a line that allows one, so it
         only runs when the line answered and the media still failed: either the
         manifest parsed and the fragments did not, or the m3u8 was simply not
         there (404), which is how a ts-only channel shows up. */
      if (manifestOk || code === 404) tsOnlyHint(it);
    });
    hls.loadSource(url);
    hls.attachMedia(v);
    hls.on(window.Hls.Events.MANIFEST_PARSED, function () { manifestOk = true; v.play().catch(function () {}); });
  } else {
    v.onerror = function () { fail('مش قادر يشغّل القناة دي.'); tsOnlyHint(it); };
    v.src = url;
    v.play().catch(function () { fail('دوس تشغيل من الريموت'); });
  }
  setFocus($('player-close'));
}
function stopPlayback() {
  var v = $('video');
  try { v.pause(); } catch (e) {}
  v.removeAttribute('src');
  if (hls) { try { hls.destroy(); } catch (e) {} hls = null; }
  if (barTimer) { clearTimeout(barTimer); barTimer = null; }
  showBar();
  $('player').classList.add('hidden');
  /* land back on the channel he just watched, not at the top of the grid */
  if (typeof S.playedIdx === 'number') {
    var again = document.querySelector('#item-grid .item[data-idx="' + S.playedIdx + '"]');
    if (again) { setFocus(again); again.scrollIntoView({ block: 'center' }); return; }
  }
}

/* ---------- search over the whole section ---------- */
function searchSection(q) {
  var box = $('search-results');
  box.innerHTML = '<div class="row">بيدوّر…</div>';
  if (S.server.kind === 'm3u') {
    var hits = (S.m3uItems || []).filter(function (i) { return i.name.toLowerCase().indexOf(q.toLowerCase()) >= 0; }).slice(0, 120);
    S.items = hits;
    renderInto(box, hits);
    return;
  }
  var url = apiUrl(actionFor(S.tab));
  var p = (S.listText && S.listTextTab === S.tab) ? Promise.resolve(S.listText) : getText(url);
  p.then(function (text) {
    S.listText = text; S.listTextTab = S.tab;
    var out = [], pos = 0, needle = q.toLowerCase();
    while (out.length < 120) {
      var st = text.indexOf('{', pos);
      if (st < 0) break;
      var en = text.indexOf('},{', st);
      var frag = en < 0 ? text.substring(st) : text.substring(st, en + 1);
      pos = en < 0 ? text.length : en + 2;
      var nm = /"name"\s*:\s*"([^"]*)"/.exec(frag);
      if (!nm || nm[1].toLowerCase().indexOf(needle) < 0) continue;
      var id = /"(stream_id|series_id)"\s*:\s*"?(\d+)"?/.exec(frag);
      var ic = /"(stream_icon|cover)"\s*:\s*"([^"]*)"/.exec(frag);
      if (!id) continue;
      out.push({ id: id[2], name: nm[1], icon: ic ? ic[2] : '', tab: S.tab });
    }
    S.items = out;
    renderInto(box, out);
  }).catch(function (e) {
    box.innerHTML = '';
    box.appendChild(el('div', 'row', 'البحث مش راضي يشتغل: ' + netHint(e)));
  });
}
function renderInto(box, list) {
  box.innerHTML = '';
  if (!list.length) { box.appendChild(el('div', 'row', 'مفيش نتايج')); return; }
  list.forEach(function (it, idx) {
    it.idx = idx;
    var card = el('div', 'item focusable' + (it.tab === 'live' ? ' wide' : ''));
    var art = el('div', 'art');
    if (it.icon) { var img = el('img'); img.loading = 'lazy'; img.src = it.icon; art.appendChild(img); }
    card.appendChild(art);
    var cap = el('div', 'cap');
    cap.appendChild(el('b', null, it.name));
    card.appendChild(cap);
    card.addEventListener('click', function () { openItem(it); });
    box.appendChild(card);
  });
  var first = box.querySelector('.focusable');
  if (first) setFocus(first);
}

/* ---------- add server ---------- */
function addServer() {
  var name = $('f-name').value.trim() || 'السيرفر';
  var host = $('f-host').value.trim();
  var user = $('f-user').value.trim();
  var pass = $('f-pass').value.trim();
  var msg = $('add-msg');
  msg.textContent = '';
  if (!host) { msg.textContent = 'اكتب اللينك الأول'; return; }
  var isM3u = /\.m3u8?(\?|$)/i.test(host) || /get\.php/i.test(host) || /type=m3u/i.test(host);
  var s = { id: 's' + Date.now(), name: name, base: host.replace(/\/+$/, ''), user: user, pass: pass, kind: isM3u ? 'm3u' : 'xtream' };
  if (isM3u) {
    s.playlist = host;
    S.servers.push(s); saveServers(); renderServers(); openServer(s.id);
    return;
  }
  msg.textContent = 'بيتأكد من السيرفر…';
  fetch(via(s.base + '/player_api.php?username=' + encodeURIComponent(user) + '&password=' + encodeURIComponent(pass)))
    .then(function (r) {
      if (r.status === 404) throw new Error('السيرفر راضي 404 على العنوان ده. لو مكتوبش بورت بعد الاسم، جرّب :8080.');
      if (!r.ok) throw new Error('السيرفر راضي ' + r.status);
      return r.json();
    })
    .then(function (d) {
      if (!d || !d.user_info || String(d.user_info.auth) !== '1') throw new Error('بيانات الدخول مش مظبوطة');
      S.servers.push(s); saveServers(); renderServers(); openServer(s.id);
    })
    .catch(function (e) {
      msg.textContent = 'مش عارف أدخل: ' + netHint(e);
    });
}

/* ---------- wiring ---------- */
document.addEventListener('keydown', function (e) {
  var k = e.key;
  var code = e.keyCode;
  if (!$('player').classList.contains('hidden')) { showBar(); barAutoHide(); }
  if (k === 'ArrowLeft' || code === 37) { move('left'); e.preventDefault(); return; }
  if (k === 'ArrowRight' || code === 39) { move('right'); e.preventDefault(); return; }
  if (k === 'ArrowUp' || code === 38) { move('up'); e.preventDefault(); return; }
  if (k === 'ArrowDown' || code === 40) { move('down'); e.preventDefault(); return; }
  if (k === 'Enter' || code === 13) {
    var cur = document.querySelector('.focused');
    if (cur) { e.preventDefault(); cur.click(); }
    return;
  }
  if (k === 'Escape' || k === 'Backspace' || code === 461 || code === 8) {
    e.preventDefault();
    goBack();
  }
});

window.addEventListener('popstate', function () {
  if (!$('player').classList.contains('hidden')) { stopPlayback(); S.stack.pop(); }
});

function goBack() {
  if (!$('player').classList.contains('hidden')) {
    stopPlayback(); S.stack.pop();
    try { if (history.state && history.state.xtplayer) history.back(); } catch (e) {}
    return;
  }
  if (!$('sheet').classList.contains('hidden')) { closeSheet(); restoreFocus(); return; }
  var cur = null;
  for (var i = 0; i < S.stack.length; i++) if ($(S.stack[i]) && $(S.stack[i]).classList.contains('on')) cur = S.stack[i];
  if (cur === 'screen-grid') { show('screen-folders'); firstFocus(); return; }
  if (cur === 'screen-search') { show('screen-folders'); firstFocus(); return; }
  if (cur === 'screen-folders') { renderServers(); return; }
  if (cur === 'screen-add') { renderServers(); return; }
}
function restoreFocus() {
  var f = focusables();
  if (f.length) setFocus(f[0]);
}

document.addEventListener('click', function (e) {
  var t = e.target;
  while (t && t !== document.body) {
    var act = t.dataset && t.dataset.act;
    if (act) {
      if (act === 'add') {
        show('screen-add');
        S.stack = ['screen-servers', 'screen-add'];
        /* the host is not the secret, and typing it on a remote is the worst
           part of first run, so the form starts on the line he actually uses */
        if (!$('f-host').value) $('f-host').value = 'http://blue4k.net:8880';
        firstFocus();
      }
      if (act === 'save') addServer();
      if (act === 'retry') { if (S.played) play(S.played, true); }
      if (act === 'back') goBack();
      return;
    }
    t = t.parentNode;
  }
});

/* tabs live in the header so a remote can reach them from any screen */
(function buildTabs() {
  var bar = $('bar');
  var wrap = el('div');
  wrap.id = 'tabs';
  wrap.style.visibility = 'hidden';
  wrap.style.display = 'flex';
  wrap.style.gap = '14px';
  [['live', 'قنوات'], ['movies', 'أفلام'], ['series', 'مسلسلات'], ['search', 'بحث']].forEach(function (p) {
    var b = el('button', 'btn focusable', p[1]);
    b.dataset.tab = p[0];
    b.style.fontSize = '22px';
    b.style.padding = '12px 22px';
    b.addEventListener('click', function () {
      if (!S.server) { toast('اختار سيرفر الأول', 2500); return; }
      if (p[0] === 'search') { show('screen-search'); S.stack = ['screen-servers', 'screen-folders', 'screen-search']; firstFocus(); return; }
      openTab(p[0]);
    });
    wrap.appendChild(b);
  });
  bar.insertBefore(wrap, $('clock'));
})();

/* The TV browser forgets things, so nothing is typed twice: the line, the
   credentials and the last folder all live in localStorage on the TV itself. */
function prefillForm(srv, note) {
  if (srv) {
    $('f-name').value = srv.name || 'السيرفر';
    $('f-host').value = srv.base || '';
    $('f-user').value = srv.user || '';
    $('f-pass').value = srv.pass || '';
  }
  show('screen-add');
  S.stack = ['screen-add'];
  $('add-msg').textContent = note || '';
  setFocus($('f-host'));
}

function resumeLast() {
  var last = loadPlace();
  var srv = (last && serverById(last.serverId)) || S.servers[S.servers.length - 1];
  if (!srv) { renderServers(); return; }
  if (srv.kind === 'm3u') {
    openServer(srv.id, (last && last.tab) || 'live');
    return;
  }
  var probe = fetch(via(srv.base + '/player_api.php?username=' + encodeURIComponent(srv.user) + '&password=' + encodeURIComponent(srv.pass)))
    .then(function (r) {
      if (r.status === 404) return false;
      if (!r.ok) return false;
      return r.json();
    })
    .then(function (d) { return !!(d && d.user_info && String(d.user_info.auth) === '1'); })
    .catch(function () { return false; });

  probe.then(function (ok) {
    if (!ok) {
      prefillForm(srv, 'بيانات السيرفر محتاجة تحديث. عدّلها واضغط حفظ.');
      return;
    }
    var tab = (last && last.tab && last.tab !== 'search') ? last.tab : 'live';
    openServer(srv.id, tab);
    if (last && last.catId) {
      openTab(tab, function () {
        var cat = null;
        for (var i = 0; i < S.cats.length; i++) if (String(S.cats[i].id) === String(last.catId)) cat = S.cats[i];
        if (cat) openFolder(cat);
      });
    }
  });
}

loadServers();
if (S.servers.length) resumeLast(); else { show('screen-add'); S.stack = ['screen-add']; firstFocus(); }
