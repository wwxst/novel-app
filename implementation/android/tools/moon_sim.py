#!/usr/bin/env python
"""P24 / N-01 月亮图标几何仿真（仅研究用，不参与构建）。

复刻 `MineMoonGlyphView` 的自绘路径参数：以原版 015 帧墨迹实测为准
（bbox x867..912 / y97..143 = 46×47px，槽 24dp=63px @420dpi，描边 5px）。

用法（Windows）：
  python implementation/android/tools/moon_sim.py

输出：
  research/screenshots/replica/B0-nfix-analysis/moon-sim.png  （左=复刻仿真，右=原版帧裁切）
  stdout：路径墨迹 bbox / 尺寸。
"""
import math
import os

import numpy as np
from PIL import Image

OUT = "research/screenshots/replica/B0-nfix-analysis"
ORIG = "research/screenshots/original/015-tab-mine/screen.png"

# ---- 与 MineIconSpec.MOON_* 常量对应的绝对 px（槽=24dp=63px @420dpi）----
STROKE = 4.6
HOOK_END = (906.0, 107.0)
HOOK_CTRL = (899.0, 100.0)
CUSP = (893.0, 99.0)
C1 = (872.9, 103.9, 19.92)   # 上/左弧（原版帧拟合，误差 <1px）
C2 = (891.6, 122.4, 18.98)   # 下/右弧（原版帧拟合，误差 <1.3px）
C1_START, C1_SWEEP = -13.7, 115.7     # 终点 102°
C2_START, C2_SWEEP = 185.0, -210.0    # 终点 -25°


def quad(p0, pc, p1, n=60):
    out = []
    for i in range(n + 1):
        t = i / n
        a = (1 - t) ** 2
        b = 2 * (1 - t) * t
        c = t * t
        out.append((a * p0[0] + b * pc[0] + c * p1[0], a * p0[1] + b * pc[1] + c * p1[1]))
    return out


def arc(c, start_deg, sweep_deg, n=240):
    cx, cy, r = c
    out = []
    for i in range(n + 1):
        th = math.radians(start_deg + sweep_deg * i / n)
        out.append((cx + r * math.cos(th), cy + r * math.sin(th)))
    return out


def polyline():
    pts = []
    pts += quad(HOOK_END, HOOK_CTRL, CUSP)
    pts += arc(C1, C1_START, C1_SWEEP)
    pts += arc(C2, C2_START, C2_SWEEP)
    return pts


def ink_mask(w=1080, h=2400):
    """把路径按 5px 描边（圆角 join/cap）栅格化成 mask。"""
    pts = np.array(polyline())
    yy, xx = np.mgrid[0:h, 0:w]
    mask = np.zeros((h, w), dtype=bool)
    rad = STROKE / 2.0
    for (x0, y0), (x1, y1) in zip(pts[:-1], pts[1:]):
        # 线段距离（线段外接矩形内才计算，控制开销）
        xlo = int(max(0, math.floor(min(x0, x1) - rad - 1)))
        xhi = int(min(w - 1, math.ceil(max(x0, x1) + rad + 1)))
        ylo = int(max(0, math.floor(min(y0, y1) - rad - 1)))
        yhi = int(min(h - 1, math.ceil(max(y0, y1) + rad + 1)))
        sx = xx[ylo:yhi + 1, xlo:xhi + 1] - x0
        sy = yy[ylo:yhi + 1, xlo:xhi + 1] - y0
        dx, dy = x1 - x0, y1 - y0
        seg = dx * dx + dy * dy
        t = np.clip((sx * dx + sy * dy) / seg, 0.0, 1.0) if seg > 0 else np.zeros_like(sx)
        dist = np.hypot(sx - t * dx, sy - t * dy)
        mask[ylo:yhi + 1, xlo:xhi + 1] |= dist <= rad
    return mask


def main():
    mask = ink_mask()
    ys, xs = np.nonzero(mask)
    bbox = (xs.min(), ys.min(), xs.max(), ys.max())
    print("sim ink bbox:", bbox, "w", bbox[2] - bbox[0] + 1, "h", bbox[3] - bbox[1] + 1)
    # 目标：原版 015 帧墨迹 bbox (867,97)-(912,143) = 46x47
    print("orig ink bbox: (867, 97, 912, 143) w 46 h 47")
    orig = np.array(Image.open(ORIG).convert("RGB")).astype(int)
    crop_orig = orig[93:147, 863:917]
    sim_img = np.full((54, 54, 3), 244, dtype=np.uint8)
    sub = mask[93:147, 863:917]
    sim_img[sub] = (30, 30, 30)
    left = Image.fromarray(sim_img).resize((54 * 8, 54 * 8), Image.NEAREST)
    right = Image.fromarray(crop_orig.astype(np.uint8)).resize((54 * 8, 54 * 8), Image.LANCZOS)
    combo = Image.new("RGB", (54 * 16 + 16, 54 * 8), (255, 255, 255))
    combo.paste(left, (0, 0))
    combo.paste(right, (54 * 8 + 16, 0))
    os.makedirs(OUT, exist_ok=True)
    combo.save(f"{OUT}/moon-sim.png")
    print("saved", f"{OUT}/moon-sim.png", "(left=sim, right=orig 015 crop)")


if __name__ == "__main__":
    main()
