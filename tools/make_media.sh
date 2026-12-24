#!/usr/bin/env bash
# Generates the fake channel logos, posters and test streams the mock server serves.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p media
FONT="../app/src/main/res/font/cairo_bold.ttf"

ffmpeg -y -loglevel error -f lavfi -i "testsrc2=size=1280x720:rate=25" -f lavfi -i "sine=frequency=440:sample_rate=44100" \
  -t 40 -c:v libx264 -preset ultrafast -pix_fmt yuv420p -g 50 -c:a aac -b:a 64k \
  -f hls -hls_time 4 -hls_list_size 0 -hls_segment_filename media/seg%03d.ts media/live.m3u8

ffmpeg -y -loglevel error -f lavfi -i "testsrc2=size=1280x720:rate=25" -f lavfi -i "sine=frequency=330:sample_rate=44100" \
  -t 30 -c:v libx264 -preset ultrafast -pix_fmt yuv420p -c:a aac -b:a 64k -f mpegts media/live.ts

ffmpeg -y -loglevel error -f lavfi -i "testsrc2=size=1280x720:rate=25" -f lavfi -i "sine=frequency=220:sample_rate=44100" \
  -t 30 -c:v libx264 -preset ultrafast -pix_fmt yuv420p -c:a aac -b:a 64k -movflags +faststart media/movie.mp4

# A poster that behaves like real catalogue artwork: high contrast, busy, and with big type of its
# own. A smooth gradient hides a sheet title that cannot survive a noisy poster, so the test art
# must be noisy on purpose.
poster() {
  ffmpeg -y -loglevel error -f lavfi -i "gradients=s=400x600:c0=$2:c1=$3:d=1" -frames:v 1 \
    -vf "noise=alls=64:allf=t+u,drawbox=x=0:y=90:w=400:h=70:color=0xFFE9A8@0.75:t=fill,drawbox=x=40:y=300:w=320:h=54:color=black@0.55:t=fill,drawbox=x=0:y=470:w=400:h=130:color=0xD9694C@0.65:t=fill,drawtext=fontfile=$FONT:text='$4':fontcolor=white:fontsize=54:x=(w-text_w)/2:y=108:borderw=4:bordercolor=black,drawtext=fontfile=$FONT:text='$5':fontcolor=0xFFE9A8:fontsize=30:x=(w-text_w)/2:y=498:borderw=3:bordercolor=black" \
    "media/poster$1.png"
}
poster 0 0x1b2a4a 0x6d5efc "Desert Run" "2019"
poster 1 0x2b1b3a 0x3b82f6 "The Last" "2021"
poster 2 0x0e2f2b 0x5eead4 "Cairo Nights" "2018"
poster 3 0x3a1b2b 0xf472b6 "Two Left Feet" "2022"
poster 4 0x1b2a4a 0x3b82f6 "Steel Horizon" "2020"
poster 5 0x2f1b0e 0xfbbf24 "Family Weekend" "2023"

logo() {
  ffmpeg -y -loglevel error -f lavfi -i "gradients=s=400x240:c0=$2:c1=$3:d=1" -frames:v 1 \
    -vf "drawtext=fontfile=$FONT:text='$4':fontcolor=white:fontsize=52:x=(w-text_w)/2:y=(h-text_h)/2" \
    "media/live$1.png"
}
logo 0 0x101827 0x1e40af "beIN 1"
logo 1 0x101827 0x6d28d9 "beIN 2"
logo 2 0x1a1005 0xb45309 "SSC"
logo 3 0x0d1a12 0x047857 "Action"
logo 4 0x1a0d0d 0x991b1b "AJ"
logo 5 0x0d1620 0x155e75 "News"

echo "media ready"
