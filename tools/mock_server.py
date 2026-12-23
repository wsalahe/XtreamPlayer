#!/usr/bin/env python3
"""Local Xtream Codes stand-in used for the CI screenshot run and manual testing."""
import http.server
import json
import os
import socketserver
import urllib.parse

PORT = 8099
ROOT = os.path.dirname(os.path.abspath(__file__))
MEDIA = os.path.join(ROOT, "media")

LIVE_CATS = [
    {"category_id": "1", "category_name": "Sports", "parent_id": "0"},
    {"category_id": "2", "category_name": "News", "parent_id": "0"},
    {"category_id": "3", "category_name": "Kids", "parent_id": "0"},
    {"category_id": "4", "category_name": "Music", "parent_id": "0"},
    {"category_id": "5", "category_name": "Documentary", "parent_id": "0"},
]

_live_names = [
    ("1", "beIN SPORTS 1 HD", 101), ("1", "beIN SPORTS 2 HD", 102), ("1", "SSC 1 HD", 103),
    ("1", "MBC Action Sports", 104), ("2", "Al Jazeera Arabic", 201), ("2", "Sky News Arabia", 202),
    ("2", "BBC World News", 203), ("3", "Cartoon Network Arabic", 301), ("3", "Spacetoon", 302),
    ("4", "Rotana Clip", 401), ("4", "Mazzika", 402), ("5", "National Geographic Abu Dhabi", 501),
]

LIVE = [
    {
        "num": str(num), "name": name, "stream_type": "live", "stream_id": 1000 + i,
        "stream_icon": "http://10.0.2.2:8099/img/live%d.png" % (i % 6),
        "epg_channel_id": None, "added": "1700000000", "category_id": cat,
        "custom_sid": "", "tv_archive": 0, "direct_source": "", "tv_archive_duration": 0,
    }
    for i, (cat, name, num) in enumerate(_live_names)
]

VOD_CATS = [
    {"category_id": "10", "category_name": "Action", "parent_id": "0"},
    {"category_id": "11", "category_name": "Comedy", "parent_id": "0"},
]

_vod = [("10", "Desert Run", 2019), ("10", "The Last Convoy", 2021), ("11", "Cairo Nights", 2018),
        ("11", "Two Left Feet", 2022), ("10", "Steel Horizon", 2020), ("11", "Family Weekend", 2023)]

VOD = [
    {
        "num": str(i + 1), "name": name, "stream_type": "movie", "stream_id": 2000 + i,
        "stream_icon": "http://10.0.2.2:8099/img/poster%d.png" % (i % 6),
        "rating": "7.%d" % (i % 9), "rating_5based": 3.5, "added": "1700000000",
        "category_id": cat, "container_extension": "mp4", "custom_sid": None,
        "direct_source": "",
    }
    for i, (cat, name, year) in enumerate(_vod)
]

SERIES_CATS = [{"category_id": "20", "category_name": "Drama", "parent_id": "0"}]

SERIES = [
    {"num": "1", "name": "Nile Street", "series_id": 3001, "cover": "http://10.0.2.2:8099/img/poster0.png",
     "plot": "A family drama set in downtown Cairo.", "cast": "", "director": "", "genre": "Drama",
     "releaseDate": "2022-03-01", "last_modified": "1700000000", "rating": "8.1", "rating_5based": 4.0,
     "backdrop_path": [], "youtube_trailer": "", "episode_run_time": "45", "category_id": "20"},
    {"num": "2", "name": "The Workshop", "series_id": 3002, "cover": "http://10.0.2.2:8099/img/poster1.png",
     "plot": "Six friends, one garage, too many ideas.", "cast": "", "director": "", "genre": "Drama",
     "releaseDate": "2023-01-10", "last_modified": "1700000000", "rating": "7.4", "rating_5based": 3.7,
     "backdrop_path": [], "youtube_trailer": "", "episode_run_time": "40", "category_id": "20"},
]


def series_info(series_id):
    base = 4000 + series_id
    episodes = {"1": [], "2": []}
    for season in (1, 2):
        for ep in range(1, 4):
            episodes[str(season)].append({
                "id": str(base + season * 10 + ep),
                "episode_num": ep,
                "title": "Episode %d" % ep,
                "container_extension": "mp4",
                "info": {"plot": "Season %d, episode %d." % (season, ep), "duration": "45 min"},
                "custom_sid": None, "added": "1700000000", "season": season,
                "direct_source": "",
            })
    return {"seasons": [{"season_number": 1}, {"season_number": 2}], "info": SERIES[0], "episodes": episodes}


class Handler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        pass

    def _send(self, body, ctype="application/json", code=200):
        if isinstance(body, str):
            body = body.encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _file(self, name, ctype):
        path = os.path.join(MEDIA, name)
        if not os.path.exists(path):
            self._send("not found", "text/plain", 404)
            return
        with open(path, "rb") as fh:
            data = fh.read()
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        path = parsed.path
        q = urllib.parse.parse_qs(parsed.query)

        if path.endswith("/player_api.php"):
            action = (q.get("action") or [""])[0]
            if action == "":
                return self._send(json.dumps({
                    "user_info": {"username": "demo", "password": "demo", "auth": 1, "status": "Active",
                                  "exp_date": "1999999999", "is_trial": "0", "active_cons": "1",
                                  "created_at": "1700000000", "max_connections": "2", "allowed_output_formats": ["m3u8", "ts"]},
                    "server_info": {"url": "10.0.2.2", "port": "8099", "https_port": "", "server_protocol": "http",
                                    "rtmp_port": "", "timezone": "Africa/Cairo", "timestamp_now": 1700000000,
                                    "time_now": "2023-11-14 00:00:00"},
                }))
            if action == "get_live_categories":
                return self._send(json.dumps(LIVE_CATS))
            if action == "get_live_streams":
                cat = (q.get("category_id") or [""])[0]
                return self._send(json.dumps([s for s in LIVE if not cat or s["category_id"] == cat]))
            if action == "get_vod_categories":
                return self._send(json.dumps(VOD_CATS))
            if action == "get_vod_streams":
                cat = (q.get("category_id") or [""])[0]
                return self._send(json.dumps([s for s in VOD if not cat or s["category_id"] == cat]))
            if action == "get_series_categories":
                return self._send(json.dumps(SERIES_CATS))
            if action == "get_series":
                cat = (q.get("category_id") or [""])[0]
                return self._send(json.dumps([s for s in SERIES if not cat or s["category_id"] == cat]))
            if action == "get_series_info":
                sid = int((q.get("series_id") or ["3001"])[0])
                return self._send(json.dumps(series_info(sid)))
            return self._send("{}")

        if path.startswith("/img/"):
            return self._file(path.split("/")[-1], "image/png")

        if path.startswith("/live/"):
            name = path.split("/")[-1]
            if name.endswith(".m3u8"):
                return self._file("live.m3u8", "application/vnd.apple.mpegurl")
            if name.endswith(".ts"):
                if name.startswith("1000"):
                    return self._file("live.ts", "video/mp2t")
                return self._file("seg000.ts", "video/mp2t")
            return self._send("no", "text/plain", 404)

        if path.startswith("/movie/") or path.startswith("/series/"):
            return self._file("movie.mp4", "video/mp4")

        if path.startswith("/media/"):
            name = path.split("/")[-1]
            ctype = "application/octet-stream"
            if name.endswith(".ts"):
                ctype = "video/mp2t"
            elif name.endswith(".m3u8"):
                ctype = "application/vnd.apple.mpegurl"
            return self._file(name, ctype)

        self._send("not found", "text/plain", 404)


if __name__ == "__main__":
    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.ThreadingTCPServer(("0.0.0.0", PORT), Handler) as httpd:
        print("mock xtream server on", PORT)
        httpd.serve_forever()
