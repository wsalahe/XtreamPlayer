#!/usr/bin/env python3
"""Print the centre points of the visible EditText nodes, top to bottom."""
import re
import sys
import xml.etree.ElementTree as ET

path = sys.argv[1]
tree = ET.parse(path)
out = []
for node in tree.iter("node"):
    cls = node.get("class") or ""
    if "EditText" in cls:
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = (int(v) for v in m.groups())
        if y2 - y1 < 20:
            continue
        out.append(((x1 + x2) // 2, (y1 + y2) // 2))
# Compose exposes a field's inner and outer node at the same place; keep one of each position
seen = set()
for p in out:
    if p in seen:
        continue
    seen.add(p)
    print("%d %d" % p)
