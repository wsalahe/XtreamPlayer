#!/usr/bin/env python3
"""Read a uiautomator dump so the shot script can tap and verify by text, not by guessed pixels.

Subcommands:
  texts <xml>                     one "bounds|text" line per node (diagnostics)
  find <xml> <needle> [index]     print "x y" of the index-th node whose text/desc contains needle
  has <xml> <needle>              exit 0 when any node's text/desc contains needle
  firstcard <xml> [top] [bottom]  print "x y" of the first big clickable card in the content area
"""
import re
import sys
import xml.etree.ElementTree as ET

BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def load(path):
    try:
        return ET.parse(path).getroot()
    except Exception:
        return None


def box(node):
    m = BOUNDS.match(node.get("bounds") or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    if x2 <= x1 or y2 <= y1:
        return None
    return x1, y1, x2, y2


def label(node):
    return ((node.get("text") or "") + " " + (node.get("content-desc") or "")).strip()


def cmd_texts(root):
    if root is None:
        print("!! dump unreadable")
        return
    for node in root.iter("node"):
        b = box(node)
        if not b:
            continue
        text = label(node)
        if not text:
            continue
        print("%d,%d,%d,%d|%s" % (b[0], b[1], b[2], b[3], text.replace("\n", " ")))


def cmd_find(root, needle, index=0):
    """Exact label first, then substring.

    The home search card reads "search channels, movies and series", so a substring
    search for a tab name lands on the search card and silently opens the wrong screen.
    """
    if root is None:
        return
    exact, loose = [], []
    want = needle.strip().lower()
    for node in root.iter("node"):
        b = box(node)
        if not b:
            continue
        text = (node.get("text") or "").strip().lower()
        desc = (node.get("content-desc") or "").strip().lower()
        if text == want or desc == want:
            exact.append(b)
        elif want in text or want in desc:
            loose.append(b)
    hits = exact or loose
    if len(hits) > index:
        b = hits[index]
        print("%d %d" % ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2))


def cmd_has(root, needle):
    if root is None:
        sys.exit(1)
    for node in root.iter("node"):
        if needle.lower() in label(node).lower():
            sys.exit(0)
    sys.exit(1)


def cmd_firstcard(root, top=200, bottom=2100, minh=150):
    """First clickable node that is card-sized and sits in the content area."""
    if root is None:
        return
    best = None
    for node in root.iter("node"):
        if node.get("clickable") != "true":
            continue
        b = box(node)
        if not b:
            continue
        x1, y1, x2, y2 = b
        w, h = x2 - x1, y2 - y1
        if h < minh or w < 120:
            continue
        if y1 < top or y2 > bottom:
            continue
        if best is None or (y1, x1) < (best[1], best[0]):
            best = b
    if best:
        print("%d %d" % ((best[0] + best[2]) // 2, (best[1] + best[3]) // 2))


def cmd_firstlabel(root, miny=700):
    """Topmost labelled node below the filter rail: an item's own title inside its card.

    Tapping a card's title hits the card's click handler, which is what a user does,
    and unlike a blind coordinate it cannot land on the chips above the grid.
    """
    if root is None:
        return
    best = None
    for node in root.iter("node"):
        if not label(node):
            continue
        b = box(node)
        if not b:
            continue
        if b[1] < miny:
            continue
        if best is None or (b[1], b[0]) < (best[1], best[0]):
            best = b
    if best:
        print("%d %d" % ((best[0] + best[2]) // 2, (best[1] + best[3]) // 2))


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        return
    cmd, path = sys.argv[1], sys.argv[2]
    root = load(path)
    if cmd == "texts":
        cmd_texts(root)
    elif cmd == "find":
        cmd_find(root, sys.argv[3], int(sys.argv[4]) if len(sys.argv) > 4 else 0)
    elif cmd == "findlast":
        if root is None:
            return
        hits = []
        want = sys.argv[3].strip().lower()
        for node in root.iter("node"):
            b = box(node)
            if not b:
                continue
            text = (node.get("text") or "").strip().lower()
            desc = (node.get("content-desc") or "").strip().lower()
            if text == want or desc == want:
                hits.append(b)
        if hits:
            b = max(hits, key=lambda r: r[1])
            print("%d %d" % ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2))
    elif cmd == "has":
        cmd_has(root, sys.argv[3])
    elif cmd == "firstlabel":
        cmd_firstlabel(root, int(sys.argv[3]) if len(sys.argv) > 3 else 700)
    elif cmd == "firstcard":
        top = int(sys.argv[3]) if len(sys.argv) > 3 else 200
        bottom = int(sys.argv[4]) if len(sys.argv) > 4 else 2100
        minh = int(sys.argv[5]) if len(sys.argv) > 5 else 150
        cmd_firstcard(root, top, bottom, minh)


main()
