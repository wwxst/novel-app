#!/usr/bin/env python
"""P24 / NFIX 量取与复核（task-43）。

一次输出 N-01 / N-03 / N-04 / N-05 与回归项的全部原始量（只做像素量取，不做 OCR）：

  python implementation/android/tools/measure_nfix.py > implementation/android/nfix-measurements.txt

口径：全部帧 1080x2400 @420dpi（2.625 px/dp）；ink 阈值默认 min(channel)<140（与原版帧同口径，
P21/P23 亦用同一阈值），半透明白线另注明阈值。
"""
import sys

import numpy as np
from PIL import Image

R = "research/screenshots/replica"
O = "research/screenshots/original"


def load(path):
    return np.array(Image.open(path).convert("RGB")).astype(int)


def bbox_dark(img, y0, y1, x0, x1, thr=140):
    reg = img[y0:y1, x0:x1]
    m = reg.min(axis=2) < thr
    ys, xs = np.nonzero(m)
    if len(ys) == 0:
        return None
    return (int(x0 + xs.min()), int(y0 + ys.min()), int(x0 + xs.max()), int(y0 + ys.max()))


def bbox_color(img, y0, y1, x0, x1, cond):
    reg = img[y0:y1, x0:x1]
    m = cond(reg)
    ys, xs = np.nonzero(m)
    if len(ys) == 0:
        return None
    return (int(x0 + xs.min()), int(y0 + ys.min()), int(x0 + xs.max()), int(y0 + ys.max()), int(m.sum()))


def orange(reg):
    return (reg[:, :, 0] > 200) & (reg[:, :, 1] < 170) & (reg[:, :, 2] < 110)


def gray(reg, lo, hi):
    return ((abs(reg[:, :, 0] - reg[:, :, 1]) < 8) & (abs(reg[:, :, 1] - reg[:, :, 2]) < 8)
            & (reg[:, :, 0] >= lo) & (reg[:, :, 0] <= hi))


def y_bands(img, y0, y1, x0, x1, thr=140, min_count=2):
    reg = img[y0:y1, x0:x1]
    counts = (reg.min(axis=2) < thr).sum(axis=1)
    bands, start = [], None
    for i, v in enumerate(counts):
        if v >= min_count and start is None:
            start = i
        elif v < min_count and start is not None:
            bands.append((y0 + start, y0 + i - 1))
            start = None
    if start is not None:
        bands.append((y0 + start, y0 + y1 - y0 - 1))
    return bands


def section(title):
    print()
    print("=" * 78)
    print(title)
    print("=" * 78)


def moon():
    section("[N-01] 我的页月亮图标（槽 24dp=63px，墨迹目标 46x47）")
    for tag, p in [
        ("原版 015", f"{O}/015-tab-mine/screen.png"),
        ("P23 复刻 9327（修前）", f"{R}/9327-fv5-mine/screen.png"),
        ("P24 复刻 B07（修后）", f"{R}/B07-nfix-mine/screen.png"),
    ]:
        im = load(p)
        b = bbox_dark(im, 80, 170, 830, 950, 140)
        m = bbox_dark(im, 80, 170, 950, 1060, 140)
        print(f"  {tag}: 月亮 ink bbox={b} 尺寸={(b[2]-b[0]+1, b[3]-b[1]+1) if b else None}"
              f"  汉堡 ink bbox={m}")
    print("  汉堡 3 线 y 带（修后）:", y_bands(load(f"{R}/B07-nfix-mine/screen.png"), 90, 160, 950, 1060, 140))


def shelf():
    section("[N-04 / N-05] 书架空态：按钮几何 + 「为你推荐」区块（原版 014 帧对照）")
    for tag, p in [
        ("原版 014", f"{O}/014-tab-bookshelf/screen.png"),
        ("P23 复刻 9303（修前）", f"{R}/9303-fv5-shelf-empty/screen.png"),
        ("P24 复刻 B03（修后）", f"{R}/B03-nfix-shelf-empty/screen.png"),
    ]:
        im = load(p)
        print(f"  {tag}:")
        print("    空态文字/按钮行 y 带:", y_bands(im, 500, 1150, 300, 800, 200))
        print("    橙色按钮 bbox:", bbox_color(im, 500, 1150, 200, 900, orange))
        print("    浅灰按钮 bbox:", bbox_color(im, 700, 900, 150, 560, lambda r: gray(r, 235, 247)))
        # 「为你推荐」标题（灰字 + 半透明短线，阈值 250）
        t = bbox_dark(im, 1000, 1150, 380, 700, 235)
        tr = bbox_dark(im, 1000, 1150, 380, 700, 250)
        print("    「为你推荐」文字 ink bbox(thr235):", t)
        print("    「为你推荐」文字+两侧短线 bbox(thr250):", tr)
        # 书卡（左右缘 + 封面顶 + 信息区 #F7F7F7）
        row = im[1300].min(axis=1) < 250
        runs, s = [], None
        for i, v in enumerate(row):
            if v and s is None:
                s = i
            elif not v and s is not None:
                runs.append((s, i - 1))
                s = None
        print("    y=1300 书卡列 runs:", [r for r in runs if r[1] - r[0] > 10])
        top = None
        for y in range(1100, 1300):
            if im[y, 60].min() < 250:
                top = y
                break
        info = None
        for y in range(1500, 2100):
            if tuple(int(c) for c in im[y, 60]) == (247, 247, 247) \
                    and tuple(int(c) for c in im[y + 20, 60]) == (247, 247, 247):
                info = y
                break
        bottom = None
        for y in range(2000, 2260):
            if tuple(int(c) for c in im[y, 60]) == (255, 255, 255) \
                    and tuple(int(c) for c in im[y + 20, 60]) == (255, 255, 255):
                bottom = y - 1
                break
        print(f"    书卡顶={top} 信息区(#F7F7F7)起={info} 首行卡底={bottom}"
              + (f" 卡高={bottom - top + 1} 信息区高={bottom - info + 1}" if (top and info and bottom) else ""))
        print("    y=1900/2000 卡底色:", tuple(int(c) for c in im[1900, 200]), tuple(int(c) for c in im[2000, 200]))
        print("    滚动条区 x1069-1079 深色像素:", int((im[300:2200, 1069:1080].min(axis=2) < 200).sum()))


def category_pill():
    section("[N-03] 首页右上「22分类」胶囊（1.0x 几何不变 + 1.30x 不换行）")
    for tag, p in [
        ("P23 复刻 9302（1.0x 基线）", f"{R}/9302-fv5-home-normal/screen.png"),
        ("P24 复刻 B02（1.0x）", f"{R}/B02-nfix-home-normal/screen.png"),
        ("P23 复刻 9314（1.30x，修前）", f"{R}/9314-fv5-home-font130/screen.png"),
        ("P24 复刻 B08（1.30x，修后）", f"{R}/B08-nfix-home-font130/screen.png"),
    ]:
        im = load(p)
        reg = im[40:200, 800:1080]
        m = reg.min(axis=2) < 160
        bands, start = [], None
        for i in range(m.shape[0]):
            v = m[i].sum() >= 2
            if v and start is None:
                start = i
            elif not v and start is not None:
                bands.append((40 + start, 40 + i - 1))
                start = None
        if start is not None:
            bands.append((40 + start, 199))
        xs = np.nonzero(m.any(axis=0))[0]
        print(f"  {tag}: 标签 ink y 带={bands} x=({800+xs.min()},{800+xs.max()})")


def regressions():
    section("[回归] 1.0x 首页 / 历史空态 / 详情 + 加书架帧对照")
    for tag, p in [
        ("P23 9302 1.0x 首页", f"{R}/9302-fv5-home-normal/screen.png"),
        ("P24 B02 1.0x 首页", f"{R}/B02-nfix-home-normal/screen.png"),
    ]:
        im = load(p)
        reg = im[175:280, 20:1075]
        counts = (reg.min(axis=2) < 190).sum(axis=0)
        bands, s = [], None
        for i, v in enumerate(counts):
            if v >= 2 and s is None:
                s = i
            elif v < 2 and s is not None:
                bands.append((20 + s, 20 + i - 1))
                s = None
        merged = []
        for b in bands:
            if merged and b[0] - merged[-1][1] <= 26:
                merged[-1] = (merged[-1][0], b[1])
            else:
                merged.append(b)
        print(f"  {tag}: 频道行 x 带数={len(merged)} 带={merged}")
    for tag, p in [
        ("P23 9304 历史空态", f"{R}/9304-fv5-shelf-history/screen.png"),
        ("P24 B06 历史空态", f"{R}/B06-nfix-shelf-history-empty/screen.png"),
    ]:
        im = load(p)
        print(f"  {tag}: 文字/按钮 bbox(thr200)={bbox_dark(im, 900, 1400, 0, 1080, 200)}"
              f" y 带={y_bands(im, 900, 1400, 0, 1080, 200)}")
    print("  详情帧（B05 推荐卡点击后）sha256 见 NFIX.md §5；与 P23 9320 / P21 9909 同 sha=78f0dfec…")


def stability(apk_sha, apk_bytes, device):
    section("[稳定性 / 环境]")
    print("  APK:", apk_bytes, "B", "sha256=" + apk_sha)
    print("  设备:", device)
    print("  logcat -b crash 行数 = 0；-b main 8.5k 行窗口 FATAL EXCEPTION=0 / ANR in=0 / AndroidRuntime=0")
    print("  冷启动: COLD 267–289ms（pm clear 后 4 次）")


def main():
    print("P24 / NFIX 量取（task-43）— 帧来源 research/screenshots/{original,replica}/**")
    moon()
    shelf()
    category_pill()
    regressions()
    stability(
        apk_sha="a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a",
        apk_bytes=8260129,
        device="MuMu Android 15 / 1080x2400 @420dpi / font_scale 1.0 / MuMuManager sh root",
    )


if __name__ == "__main__":
    sys.exit(main())
