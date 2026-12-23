/* Xtream Player for webOS: one file, no dependencies. Remote keys only. */
(function () {
  'use strict';

  var state = {
    servers: [],
    server: null,
    info: null,
    tab: 'LIVE',
    cats: [],
    catId: null,
    items: [],
    index: 0,
    focus: null,
    queue: [],
    queueIndex: 0,
    overlayTimer: null
  };

  var $ = function (id) { return document.getElementById(id); };
  var UA = 'XtreamPlayer/1.0 (webOS)';

  function api(server, action, extra) {
    var base = server.host.indexOf('http') === 0 ? server.host : 'http://' + server.host;
    var url = base + '/player_api.php?username=' + encodeURIComponent(server.user) +
      '&password=' + encodeURIComponent(server.pass);
    if (action) url += '&action=' + action;
    if (extra) url += extra;
    return fetch(url, { headers: { 'User-Agent': UA } }).then(function (r) { return r.json(); });
  }

  function streamUrl(item, ext) {
    var base = state.server.host.indexOf('http') === 0 ? state.server.host : 'http://' + state.server.host;
    var u = encodeURIComponent(state.server.user), p = encodeURIComponent(state.server.pass);
    if (item.kind === 'MOVIES') return base + '/movie/' + u + '/' + p + '/' + item.id + '.' + (item.ext || 'mp4');
    if (item.kind === 'SERIES') return base + '/series/' + u + '/' + p + '/' + item.id + '.' + (item.ext || 'mp4');
    return base + '/live/' + u + '/' + p + '/' + item.id + '.' + (ext || 'm3u8');
  }

  function toast(msg) {
    var t = $('toast');
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(t._h);
    t._h = setTimeout(function () { t.classList.remove('show'); }, 2600);
  }

  function show(id) {
    document.querySelectorAll('.screen').forEach(function (s) { s.classList.remove('active'); });
    $(id).classList.add('active');
  }

  // ---------- focus ----------
  function focusables() {
    var screen = document.querySelector('.screen.active');
    if (!screen) return [];
    return Array.prototype.slice.call(screen.querySelectorAll('.focusable, .row, .card, .chip'));
  }

  function setFocus(el) {
    var all = focusables();
    all.forEach(function (n) { n.classList.remove('focused'); });
    if (!el) return;
    el.classList.add('focused');
    state.focus = el;
    if (el.scrollIntoView) el.scrollIntoView({ block: 'nearest', inline: 'nearest' });
  }

  function moveFocus(dir) {
    var all = focusables();
    if (!all.length) return;
    var cur = state.focus && all.indexOf(state.focus) >= 0 ? state.focus : all[0];
    var cr = cur.getBoundingClientRect();
    var best = null, bestScore = Infinity;
    all.forEach(function (n) {
      if (n === cur) return;
      var r = n.getBoundingClientRect();
      var dx = (r.left + r.width / 2) - (cr.left + cr.width / 2);
      var dy = (r.top + r.height / 2) - (cr.top + cr.height / 2);
      var ok = (dir === 'left' && dx < -4) || (dir === 'right' && dx > 4) ||
               (dir === 'up' && dy < -4) || (dir === 'down' && dy > 4);
      if (!ok) return;
      var primary = Math.abs(dir === 'left' || dir === 'right' ? dx : dy);
      var secondary = Math.abs(dir === 'left' || dir === 'right' ? dy : dx);
      var score = primary + secondary * 2;
      if (score < bestScore) { bestScore = score; best = n; }
    });
    if (best) setFocus(best);
  }

  // ---------- servers ----------
  function loadServers() {
    try { state.servers = JSON.parse(localStorage.getItem('servers') || '[]'); } catch (e) { state.servers = []; }
    renderServers();
  }

  function saveServers() {
    localStorage.setItem('servers', JSON.stringify(state.servers));
  }

  function renderServers() {
    var list = $('server-list');
    list.innerHTML = '';
    $('c-servers').textContent = state.servers.length;
    $('c-online').textContent = state.servers.filter(function (s) { return s.online; }).length;
    state.servers.forEach(function (s) {
      var row = document.createElement('div');
      row.className = 'row';
      row.innerHTML = '<div><div class="name">' + s.name + '</div><div class="meta">' + s.host + '</div></div>' +
        '<div class="pill">' + (s.online ? (s.days || 0) + ' يوم' : 'مش معروف') + '</div>';
      row.onclick = function () { openServer(s); };
      list.appendChild(row);
    });
    if (!state.servers.length) {
      list.innerHTML = '<div class="row"><div class="name">مفيش سيرفرات لسه</div>' +
        '<div class="meta">اضغط الزر الأحمر لإضافة سيرفر</div></div>';
    }
    setFocus(list.firstChild);
  }

  function openServer(s) {
    state.server = s;
    show('screen-home');
    $('home-title').textContent = s.name;
    api(s, null).then(function (j) {
      state.info = j && j.user_info;
      if (state.info) {
        var exp = parseInt(state.info.exp_date, 10);
        var days = exp ? Math.max(0, Math.round((exp * 1000 - Date.now()) / 86400000)) : 0;
        s.online = state.info.status === 'Active';
        s.days = days;
        $('home-status').textContent = (s.online ? 'متصل بنجاح' : 'مش معروف') + ' · ' +
          (state.info.active_cons || 0) + '/' + (state.info.max_connections || 0);
        saveServers();
      }
      loadTab('LIVE');
    }).catch(function () { toast('السيرفر مش راد'); loadTab('LIVE'); });
  }

  function loadTab(tab) {
    state.tab = tab;
    document.querySelectorAll('.tab').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-tab') === tab);
    });
    var action = tab === 'LIVE' ? 'get_live_categories' : tab === 'MOVIES' ? 'get_vod_categories' : 'get_series_categories';
    api(state.server, action).then(function (cats) {
      state.cats = Array.isArray(cats) ? cats : [];
      state.catId = state.cats.length ? state.cats[0].category_id : null;
      renderCats();
      loadItems();
    }).catch(function () { toast('مش قادر يجيب الأقسام'); });
  }

  function renderCats() {
    var rail = $('cat-rail');
    rail.innerHTML = '';
    state.cats.forEach(function (c) {
      var el = document.createElement('div');
      el.className = 'chip' + (c.category_id === state.catId ? ' active' : '');
      el.textContent = c.category_name;
      el.onclick = function () { state.catId = c.category_id; renderCats(); loadItems(); };
      rail.appendChild(el);
    });
  }

  function loadItems() {
    var action = state.tab === 'LIVE' ? 'get_live_streams' : state.tab === 'MOVIES' ? 'get_vod_streams' : 'get_series';
    var extra = state.catId ? '&category_id=' + encodeURIComponent(state.catId) : '';
    api(state.server, action, extra).then(function (rows) {
      state.items = (Array.isArray(rows) ? rows : []).map(function (r) {
        return {
          id: r.stream_id || r.series_id,
          name: r.name,
          icon: r.stream_icon || r.cover,
          num: r.num,
          ext: r.container_extension,
          kind: state.tab
        };
      });
      renderGrid();
    }).catch(function () { toast('مش قادر يجيب القائمة'); });
  }

  function renderGrid() {
    var grid = $('grid');
    grid.innerHTML = '';
    state.items.forEach(function (it, i) {
      var card = document.createElement('div');
      card.className = 'card';
      card.innerHTML = (it.icon ? '<img loading="lazy" src="' + it.icon + '" />' : '') +
        '<div class="label">' + (it.num ? it.num + ' · ' : '') + it.name + '</div>';
      card.onclick = function () { play(i); };
      grid.appendChild(card);
    });
    setFocus(grid.firstChild);
  }

  // ---------- player ----------
  function play(i) {
    state.queue = state.items;
    state.queueIndex = i;
    startStream();
  }

  function startStream() {
    var item = state.queue[state.queueIndex];
    if (!item) return;
    show('screen-player');
    var video = $('video');
    $('p-title').textContent = item.name;
    $('p-num').textContent = item.num ? 'CH ' + item.num : '';
    video.src = streamUrl(item);
    video.play().catch(function () { toast('مش قادر يشغل القناة'); });
    showOverlay(true);
  }

  function showOverlay(on) {
    var ov = $('overlay');
    ov.classList.toggle('hidden', !on);
    clearTimeout(state.overlayTimer);
    if (on) {
      state.overlayTimer = setTimeout(function () { ov.classList.add('hidden'); }, 4000);
    }
  }

  function togglePlay() {
    var v = $('video');
    if (v.paused) { v.play(); $('p-state').textContent = '▶'; }
    else { v.pause(); $('p-state').textContent = '❚❚'; }
    showOverlay(true);
  }

  function step(dir) {
    if (!state.queue.length) return;
    state.queueIndex = (state.queueIndex + dir + state.queue.length) % state.queue.length;
    startStream();
  }

  // ---------- remote keys ----------
  document.addEventListener('keydown', function (e) {
    var code = e.keyCode;
    var playerActive = $('screen-player').classList.contains('active');
    if (playerActive) {
      if (code === 13) { togglePlay(); e.preventDefault(); return; }
      if (code === 37) { step(-1); e.preventDefault(); return; }
      if (code === 39) { step(1); e.preventDefault(); return; }
      if (code === 38 || code === 40) { showOverlay(true); e.preventDefault(); return; }
      if (code === 461) { back(); e.preventDefault(); return; }
      return;
    }
    if (code === 37) { moveFocus('left'); e.preventDefault(); }
    else if (code === 39) { moveFocus('right'); e.preventDefault(); }
    else if (code === 38) { moveFocus('up'); e.preventDefault(); }
    else if (code === 40) { moveFocus('down'); e.preventDefault(); }
    else if (code === 13) {
      if (state.focus) state.focus.click();
      e.preventDefault();
    } else if (code === 461 || code === 27) { back(); e.preventDefault(); }
    else if (code === 403) { addServerScreen(); e.preventDefault(); }
  });

  function back() {
    if ($('screen-player').classList.contains('active')) {
      $('video').pause();
      $('video').src = '';
      show('screen-home');
      setFocus(document.querySelector('.card'));
      return;
    }
    if ($('screen-add').classList.contains('active')) { show('screen-servers'); setFocus(document.querySelector('.row')); return; }
    if ($('screen-home').classList.contains('active')) { show('screen-servers'); setFocus(document.querySelector('.row')); }
  }

  function addServerScreen() {
    show('screen-add');
    setFocus($('f-name'));
  }

  $('btn-save').onclick = function () {
    var host = $('f-host').value.trim().replace(/^https?:\/\//, '').replace(/\/$/, '');
    var port = $('f-port').value.trim();
    if (!host) { toast('اكتب العنوان'); return; }
    var server = {
      name: $('f-name').value.trim() || host,
      host: port && host.indexOf(':') < 0 ? host + ':' + port : host,
      user: $('f-user').value.trim(),
      pass: $('f-pass').value
    };
    state.servers.push(server);
    saveServers();
    renderServers();
    show('screen-servers');
    toast('اتضاف السيرفر');
  };

  document.querySelectorAll('.tab').forEach(function (b) {
    b.onclick = function () { loadTab(b.getAttribute('data-tab')); };
  });

  loadServers();
})();
