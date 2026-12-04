#!/usr/bin/env python3
"""从 out/diff.json 生成 Android ↔ Web 逐行墨迹带对照表（并写回 diff.json 的 bandTable）。

用法：python tools/band_table.py
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "out"

d = json.loads((OUT / "diff.json").read_text(encoding="utf-8"))
a = d["android"]["bodyBands"]
w = d["web"]["screen-calibrated.png"]["bodyBands"]

rows = []
for i in range(max(len(a), len(w))):
    x = a[i] if i < len(a) else {}
    y = w[i] if i < len(w) else {}
    rows.append({
        "i": i,
        "android": x,
        "web": y,
        "dTop": (y.get("top", 0) - x.get("top", 0)) if x and y else None,
        "dLeft": (y.get("inkLeft", 0) - x.get("inkLeft", 0)) if x and y else None,
        "dRight": (y.get("inkRight", 0) - x.get("inkRight", 0)) if x and y else None,
        "dHeight": (y.get("height", 0) - x.get("height", 0)) if x and y else None,
    })

d["bandTable"] = rows
(OUT / "diff.json").write_text(json.dumps(d, ensure_ascii=False, indent=2), encoding="utf-8")

hdr = f'{"i":>2} {"topA":>5} {"topW":>5} {"dTop":>5} {"LA":>4} {"LW":>4} {"RA":>5} {"RW":>5} {"dR":>4} {"hA":>3} {"hW":>3}'
print(hdr)
for r in rows:
    x, y = r["android"], r["web"]
    print(f'{r["i"]:>2} {x.get("top",""):>5} {y.get("top",""):>5} {r["dTop"]:>5} '
          f'{x.get("inkLeft",""):>4} {y.get("inkLeft",""):>4} '
          f'{x.get("inkRight",""):>5} {y.get("inkRight",""):>5} {r["dRight"]:>4} '
          f'{x.get("height",""):>3} {y.get("height",""):>3}')
