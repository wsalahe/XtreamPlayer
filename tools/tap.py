#!/usr/bin/env python3
"""Print the tap point of the first UI node whose text or content-desc contains ARG1."""
import re
import sys
import xml.etree.ElementTree as ET

path, needle = sys.argv[1], sys.argv[2]
fallback = sys.argv[3] if len(sys.argv) > 3 else None
try:
    tree = ET.parse(path)
except Exception:
    print(fallback or "540 800")
    sys.exit(0)

best = None
for node in tree.iter("node"):
    text = (node.get("text") or "") + " " + (node.get("content-desc") or "")
    if needle.lower() in text.lower():
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = (int(v) for v in m.groups())
        if x2 - x1 < 4 or y2 - y1 < 4:
            continue
        best = ((x1 + x2) // 2, (y1 + y2) // 2)
        break

if best:
    print(f"{best[0]} {best[1]}")
else:
    print(fallback or "540 800")
