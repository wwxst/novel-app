#!/usr/bin/env python3
"""诊断：行内是否存在「渐进拉伸」（justify/字距）还是「末字字形墨迹差」。

对同一条正文行（Android 与 Web），按 x 分段求最佳水平位移：
  左段 x∈[190,600)、右段 x∈[600,1020)
若左段 dx≈0 而右段 dx≈+7 → 行内被拉伸（字距/两端对齐）；
若两段 dx 都≈0 → 位置一致，差异来自字形墨迹形状。
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

REPO = Path(__file__).resolve().parents[3]
ROOT = Path(__file__).resolve().parents[1]
ANDROID = REPO / "runtime" / "run-20261123-192457" / "screen.png"
WEB = ROOT / "screen-calibrated.png"

a = np.asarray(Image.open(ANDROID).convert("L"), dtype=np.float32)
b = np.asarray(Image.open(WEB).convert("L"), dtype=np.float32)

d = json.loads((ROOT / "out" / "diff.json").read_text(encoding="utf-8"))
bands = d["web"]["screen-calibrated.png"]["bodyBands"]

def best_dx(y0, y1, x0, x1, rng=range(-12, 13)):
    """在给定窗口内搜索让 B 与 A 最接近的水平位移（B 平移 dx）。"""
    best = (None, 1e18)
    A = a[y0:y1, x0:x1]
    for dx in rng:
        sx0, sx1 = max(0, x0 - dx), min(a.shape[1], x1 - dx)
        B = b[y0:y1, sx0:sx1]
        A2 = a[y0:y1, sx0 + dx:sx1 + dx] if False else a[y0:y1, sx0:sx1]
        # 上面写法易混：直接用 A 同窗口 + B 平移
        B = b[y0:y1, x0 - dx:x1 - dx]
        if B.shape != A.shape:
            continue
        err = float(np.abs(A - B).mean())
        if err < best[1]:
            best = (dx, err)
    return best

rows = []
for i, band in enumerate(bands[1:], start=1):
    y0, y1 = band["top"], band["bottom"] + 1
    left = best_dx(y0, y1, band["inkLeft"] + 5, band["inkLeft"] + 410)
    right = best_dx(y0, y1, max(band["inkLeft"], band["inkRight"] - 410), band["inkRight"] + 1)
    rows.append({"i": i, "top": band["top"], "dxLeft": left[0], "dxRight": right[0],
                 "errLeft": round(left[1], 2), "errRight": round(right[1], 2)})
    print(f'line {i:>2} top={band["top"]:>5}  leftHalf dx={left[0]:>3} (err {left[1]:.1f})   '
          f'rightHalf dx={right[0]:>3} (err {right[1]:.1f})')

(ROOT / "out" / "line-align.json").write_text(json.dumps(rows, ensure_ascii=False, indent=2), encoding="utf-8")
