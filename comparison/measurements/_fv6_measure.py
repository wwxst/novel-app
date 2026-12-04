#!/usr/bin/env python
"""P25 / fv6 independent final-acceptance measurement (task-44).

All measurements are produced by the verifier from frames captured in this round
(research/screenshots/replica/F6x-fv6-*) and compared against ORIGINAL frames
(research/screenshots/original) plus prior-round dev frames as *calibration only*.

Usage:
    python comparison/measurements/_fv6_measure.py > comparison/measurements/p25-fv6-finalverify.txt

Frames are 1080x2400 @420dpi. Ink threshold: min(channel) < 140 unless noted.
"""
import hashlib
import sys

import numpy as np
from PIL import Image

R = "research/screenshots/replica"
O = "research/screenshots/original"


def load(path):
    return np.array(Image.open(path).convert("RGB")).astype(int)


def band_rows(mask, y0, min_count=2):
    bands, start = [], None
    rows = mask.sum(axis=1)
    for i, v in enumerate(rows):
        if v >= min_count and start is None:
            start = i
        elif v < min_count and start is not None:
            bands.append((y0 + start, y0 + i - 1))
            start = None
    if start is not None:
        bands.append((y0 + start, y0 + mask.shape[0] - 1))
    return bands


def col_runs(mask, x0, min_count=2, merge_gap=0):
    runs, start = [], None
    cols = mask.sum(axis=0)
    for i, v in enumerate(cols):
        if v >= min_count and start is None:
            start = i
        elif v < min_count and start is not None:
            runs.append([x0 + start, x0 + i - 1])
            start = None
    if start is not None:
        runs.append([x0 + start, x0 + mask.shape[1] - 1])
    if merge_gap:
        merged = []
        for r in runs:
            if merged and r[0] - merged[-1][1] <= merge_gap:
                merged[-1][1] = r[1]
            else:
                merged.append(r)
        runs = merged
    return runs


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


def sha(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


def section(t):
    print()
    print("=" * 78)
    print(t)
    print("=" * 78)


def changed_gt8(a, b):
    if a.shape != b.shape:
        return None
    d = np.abs(a - b).max(axis=2) > 8
    return 100.0 * d.mean()


def moon():
    section("[P24-1] 我的页月亮墨迹（目标 46x47，原版 015 基准）")
    for tag, p in [
        ("原版 015", f"{O}/015-tab-mine/screen.png"),
        ("P23 9327 (P23 修前)", f"{R}/9327-fv5-mine/screen.png"),
        ("P24 B07 (开发组自验)", f"{R}/B07-nfix-mine/screen.png"),
        ("P25 F66 (本轮独立)", f"{R}/F66-fv6-mine/screen.png"),
    ]:
        im = load(p)
        b = bbox_dark(im, 80, 170, 830, 950, 140)
        m = bbox_dark(im, 80, 170, 950, 1060, 140)
        size = (b[2] - b[0] + 1, b[3] - b[1] + 1) if b else None
        print(f"  {tag:26s} 月亮 ink={b} 尺寸={size} 汉堡 ink={m}")
    im = load(f"{R}/F66-fv6-mine/screen.png")
    print("  F66 汉堡 3 线 y 带:", band_rows((im[90:160, 950:1060].min(axis=2) < 140), 90))
    print("  F66 月亮区 x 带(thr140):", col_runs((im[80:170, 830:950].min(axis=2) < 140), 830))


def shelf_empty():
    section("[P24-2/4] 书架空态：按钮几何 + 「为你推荐」feed（原版 014 基准）")
    for tag, p in [
        ("原版 014", f"{O}/014-tab-bookshelf/screen.png"),
        ("P23 9303 (P23 修前)", f"{R}/9303-fv5-shelf-empty/screen.png"),
        ("P24 B03 (开发组自验)", f"{R}/B03-nfix-shelf-empty/screen.png"),
        ("P25 F63 (本轮独立)", f"{R}/F63-fv6-shelf-empty/screen.png"),
    ]:
        im = load(p)
        print(f"  {tag}:")
        print("    空态文字/按钮行 y 带(thr200):",
              band_rows((im[500:1150, 300:800].min(axis=2) < 200), 500))
        print("    橙色按钮 bbox:", bbox_color(im, 500, 1150, 200, 900, orange))
        print("    浅灰按钮 bbox:",
              bbox_color(im, 700, 900, 150, 560,
                         lambda r: ((abs(r[:, :, 0] - r[:, :, 1]) < 8)
                                    & (abs(r[:, :, 1] - r[:, :, 2]) < 8)
                                    & (r[:, :, 0] >= 235) & (r[:, :, 0] <= 247))))
        print("    「为你推荐」文字 ink(thr235):", bbox_dark(im, 1000, 1150, 380, 700, 235))
        print("    「为你推荐」文字+短线(thr250):", bbox_dark(im, 1000, 1150, 380, 700, 250))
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
              + (f" 卡高={bottom - top + 1} 信息区高={bottom - info + 1}"
                 if (top and info and bottom) else ""))
        print("    滚动条区 x1069-1079 深色像素:",
              int((im[300:2200, 1069:1080].min(axis=2) < 200).sum()))


def category_pill():
    section("[P24-3] 首页右上「22分类」：1.0x 几何 vs 1.30x 单行（不换行/不裁切）")
    for tag, p in [
        ("P23 9302 (1.0x 基线)", f"{R}/9302-fv5-home-normal/screen.png"),
        ("P24 B02 (1.0x 自验)", f"{R}/B02-nfix-home-normal/screen.png"),
        ("P25 F62 (1.0x 独立)", f"{R}/F62-fv6-home-normal/screen.png"),
        ("P23 9314 (1.30x 修前)", f"{R}/9314-fv5-home-font130/screen.png"),
        ("P24 B08 (1.30x 自验)", f"{R}/B08-nfix-home-font130/screen.png"),
        ("P25 F79 (1.30x 独立,深色)", f"{R}/F79-fv6-home-font130/screen.png"),
        ("P25 F80 (1.30x 独立,浅色)", f"{R}/F80-fv6-home-font130-light/screen.png"),
    ]:
        im = load(p)
        reg = im[40:200, 800:1080]
        m = reg.min(axis=2) < 160
        xs = np.nonzero(m.any(axis=0))[0]
        print(f"  {tag:24s} 标签 ink y 带={band_rows(m, 40)} x=({800 + xs.min()},{800 + xs.max()})")
    print("  白色分类胶囊 bbox（纯白 >=250，区域 x815-1080 y50-180，仅浅色帧）:")
    for tag, p in [("P24 B02 (1.0x)", f"{R}/B02-nfix-home-normal/screen.png"),
                   ("P25 F62 (1.0x)", f"{R}/F62-fv6-home-normal/screen.png"),
                   ("P24 B08 (1.30x)", f"{R}/B08-nfix-home-font130/screen.png"),
                   ("P25 F80 (1.30x)", f"{R}/F80-fv6-home-font130-light/screen.png")]:
        im = load(p)
        b = bbox_color(im, 50, 180, 815, 1080,
                       lambda r: (r[:, :, 0] >= 250) & (r[:, :, 1] >= 250) & (r[:, :, 2] >= 250))
        print(f"    {tag:16s} 白胶囊 bbox={b}")


def home_channel_row():
    section("[回归] 1.0x 首页频道行（8 带，对照 P23/P24 逐值）")
    for tag, p in [
        ("P23 9302 1.0x", f"{R}/9302-fv5-home-normal/screen.png"),
        ("P24 B02 1.0x", f"{R}/B02-nfix-home-normal/screen.png"),
        ("P25 F62 1.0x", f"{R}/F62-fv6-home-normal/screen.png"),
    ]:
        im = load(p)
        reg = im[175:280, 20:1075]
        m = reg.min(axis=2) < 190
        runs = col_runs(m, 20, min_count=2)
        merged = []
        for r in runs:
            if merged and r[0] - merged[-1][1] <= 26:
                merged[-1][1] = r[1]
            else:
                merged.append(list(r))
        print(f"  {tag}: x 带数={len(merged)} 带={[(a, b) for a, b in merged]}")
    for tag, p in [
        ("P23 9302", f"{R}/9302-fv5-home-normal/screen.png"),
        ("P25 F62", f"{R}/F62-fv6-home-normal/screen.png"),
    ]:
        im = load(p)
        print(f"  {tag} 首页 changed_gt8 vs 原版 010 全页: "
              f"{changed_gt8(im, load(f'{O}/010-home-recommend/screen.png')):.2f}%")


def whole_page_diffs():
    section("[口径] 整页 changed_gt8（仅浅色同分辨率帧；mock 内容差异计入数值）")
    for tag, a, b in [
        ("首页 010 ↔ F62", f"{O}/010-home-recommend/screen.png",
         f"{R}/F62-fv6-home-normal/screen.png"),
        ("书架空态 014 ↔ F63", f"{O}/014-tab-bookshelf/screen.png",
         f"{R}/F63-fv6-shelf-empty/screen.png"),
        ("我的 015 ↔ F66", f"{O}/015-tab-mine/screen.png",
         f"{R}/F66-fv6-mine/screen.png"),
    ]:
        print(f"  {tag}: {changed_gt8(load(a), load(b)):.2f}%")
    print("  对照 P23/P24 值：首页 41.85%(P23) / 41.84%(P25)；书架空态与我的 v6 无单列值，"
          "沿用 comparison/visual-comparison-v6 口径（我的 63.09%）")


def night_contrast():
    section("[本轮新发现] 夜间模式下空态次要按钮文字对比度 + 夜间作用域观察")
    from collections import Counter
    for tag, p, (y0, y1, x0, x1), thresh in [
        ("F63 浅色 书架空态灰按钮", f"{R}/F63-fv6-shelf-empty/screen.png", (745, 815, 260, 500), 160),
        ("F91 深色 书架空态灰按钮", f"{R}/F91-fv6-shelf-empty-dark/screen.png", (745, 815, 260, 500), 160),
        ("F78 深色 收藏空态灰按钮", f"{R}/F78-fv6-shelf-favorites-empty/screen.png", (1230, 1300, 260, 500), 160),
    ]:
        im = load(p)
        inner = im[y0:y1, x0:x1]
        c = Counter(map(tuple, inner.reshape(-1, 3)))
        top = [(tuple(int(x) for x in col), n) for col, n in c.most_common(3)]
        dark = int((inner.min(axis=2) < thresh).sum())
        print(f"  {tag}: 主色={top} 深色(<160)像素={dark}")
    print("  → 深色主题下灰按钮底色仍为 #F2F2F2、文字被主题成 #E8E8E8，对比度≈1.06:1（浅色主题为 #000 文字）")
    print("  夜间作用域（F68/F69 已开夜间，采样同一轮）：")
    for tag, p, pts in [
        ("首页 F69", f"{R}/F69-fv6-coldstart-night/screen.png",
         [(300, 900), (1200, 1000), (60, 540)]),
        ("详情 F70", f"{R}/F70-fv6-detail/screen.png", [(300, 900), (1200, 1000)]),
        ("阅读器 F71", f"{R}/F71-fv6-reader-page1/screen.png", [(300, 900), (1200, 1000)]),
    ]:
        im = load(p)
        print(f"    {tag}: " + ", ".join(
            f"({y},{x})={tuple(int(v) for v in im[y, x])}" for y, x in pts))
    print("  → 外壳页为深色（#12/#1E），详情/阅读器仍为米黄纸面 #E8E3CE；原版夜间详情/阅读器未采集，不判缺陷")
    im = load(f"{R}/F91-fv6-shelf-empty-dark/screen.png")
    print("  深色书架空态几何（F91，对照浅色 F63）：")
    print("    橙按钮 bbox:", bbox_color(im, 500, 1150, 200, 900, orange))
    print("    浅灰按钮 bbox:", bbox_color(im, 500, 1150, 150, 560,
                                         lambda r: np.abs(r - np.array([242, 242, 242])).max(axis=2) < 10))
    reg = im[1000:1150, 380:700]
    m = (reg.min(axis=2) > 120) & (reg.min(axis=2) < 230)
    ys, xs = np.nonzero(m)
    print("    「为你推荐」灰字 bbox:", (380 + int(xs.min()), 1000 + int(ys.min()),
                                       380 + int(xs.max()), 1000 + int(ys.max()), int(m.sum())))
    row = im[1300]
    mm = np.abs(row - np.array([18, 18, 18])).max(axis=1) > 10
    runs, s = [], None
    for i, v in enumerate(mm):
        if v and s is None:
            s = i
        elif not v and s is not None:
            runs.append((s, i - 1))
            s = None
    print("    y=1300 书卡列:", [r for r in runs if r[1] - r[0] > 10])


def search():
    section("[回归] 搜索入口：热搜 13 / 漫剧 8（本轮为夜间深色主题，用背景差掩码 + 行分组计数）")
    p = f"{R}/F75-fv6-search-entry/screen.png"
    im = load(p)
    # 每条目在列内产生 2 条文本带（标题 + 热度/副标题）；组内间隙远小于条目间距，
    # 因此按间隙阈值分组，组数 = 条目数。
    for name, (y0, y1, x0, x1, gap) in [
            ("左列热搜(标题+热度)", (430, 2300, 140, 560, 45)),
            ("右列漫剧(标题+副标题)", (430, 2300, 910, 1075, 90))]:
        reg = im[y0:y1, x0:x1]
        bg = np.median(reg.reshape(-1, 3), axis=0)
        m = np.abs(reg - bg).max(axis=2) > 70
        bands = band_rows(m, y0, min_count=2)
        groups = []
        for b in bands:
            if groups and b[0] - groups[-1][1] <= gap:
                groups[-1] = (groups[-1][0], b[1])
            else:
                groups.append(b)
        pitches = [groups[i + 1][0] - groups[i][0] for i in range(len(groups) - 1)]
        print(f"  {name}: 文本带={len(bands)} → 分组={len(groups)} pitch={pitches}")
        print(f"    分组={groups}")


def regressions_other():
    section("[回归] 收藏空态（ScrollView 居中口径）/ 阅读器 / 书架有书推荐隐藏")
    for tag, p in [
        ("P23 9305 收藏空态(浅)", f"{R}/9305-fv5-shelf-favorite/screen.png"),
        ("P25 F78 收藏空态(深)", f"{R}/F78-fv6-shelf-favorites-empty/screen.png"),
    ]:
        im = load(p)
        bg = np.median(im[900:1500, 0:1080].reshape(-1, 3), axis=0)
        print(f"  {tag}: 区域中位色={tuple(int(v) for v in bg)}")
        if bg.min() > 128:
            b = bbox_dark(im, 900, 1600, 0, 1080, 200)
            print("    文字/按钮 bbox(thr200):", b,
                  " y 带:", band_rows((im[900:1600, 0:1080].min(axis=2) < 200), 900))
        else:
            b = bbox_color(im, 900, 1600, 0, 1080, lambda r: r.min(axis=2) > 170)
            print("    亮字 bbox(>170):", b,
                  " y 带:", band_rows((im[900:1600, 0:1080].min(axis=2) > 170), 900))
    p = f"{R}/F74-fv6-shelf-with-book/screen.png"
    im = load(p)
    reg = im[1000:1150, 380:700]
    print("  F74 书架有书：推荐标题区 x380-700 y1000-1150 亮像素(>170, 深色主题):",
          int((reg.min(axis=2) > 170).sum()))
    p = f"{R}/F71-fv6-reader-page1/screen.png"
    im = load(p)
    print("  F71 阅读器第1页: 顶栏 ink y 带:",
          band_rows((im[0:120, 0:1080].min(axis=2) < 140), 0),
          " 底部页码区 bbox(thr140):", bbox_dark(im, 2300, 2400, 0, 1080, 140))
    p = f"{R}/F73-fv6-add-shelf-toast/screen.png"
    im = load(p)
    print("  F73 加书架后顶栏「已在书架」ink bbox:", bbox_dark(im, 60, 130, 400, 720, 140))


def night():
    section("[回归] 夜间模式：帧主色 + 冷启保持")
    for tag, p in [
        ("P24 B07 浅色我的", f"{R}/B07-nfix-mine/screen.png"),
        ("P25 F66 浅色我的(夜间前)", f"{R}/F66-fv6-mine/screen.png"),
        ("P25 F68 设置(深色)", f"{R}/F68-fv6-night-mode/screen.png"),
        ("P25 F69 冷启(深色保持)", f"{R}/F69-fv6-coldstart-night/screen.png"),
        ("P25 F79 1.30x 首页(深色)", f"{R}/F79-fv6-home-font130/screen.png"),
    ]:
        im = load(p)
        bg = np.median(im[1500:2300, 0:1080].reshape(-1, 3), axis=0)
        print(f"  {tag}: 空白区中位色={tuple(int(v) for v in bg)}")


def mouse():
    pass


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except Exception:
        pass
    print("P25 / fv6 independent final-acceptance measurements (task-44)")
    print("APK: 8260129 B  sha256=a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a")
    print("Device: MuMu Android 15 / 1080x2400 @420dpi / font_scale 1.0 / MuMuManager sh root")
    print("Frames: research/screenshots/replica/F60..F92-fv6-* (captured by fv6 this round, 33 dirs)")
    moon()
    shelf_empty()
    category_pill()
    home_channel_row()
    whole_page_diffs()
    night_contrast()
    search()
    regressions_other()
    night()
    section("[sha256] 本轮关键帧")
    for name in ["F62-fv6-home-normal", "F63-fv6-shelf-empty", "F64-fv6-shelf-feed-scrolled",
                 "F65-fv6-shelf-recommend-detail", "F66-fv6-mine", "F68-fv6-night-mode",
                 "F69-fv6-coldstart-night", "F71-fv6-reader-page1", "F73-fv6-add-shelf-toast",
                 "F74-fv6-shelf-with-book", "F75-fv6-search-entry", "F76-fv6-search-results",
                 "F78-fv6-shelf-favorites-empty", "F79-fv6-home-font130",
                 "F80-fv6-home-font130-light", "F81-fv6-final-home-1x",
                 "F82-fv6-final-coldstart", "F83-fv6-final-state",
                 "F84-fv6-search-entry-2", "F87-fv6-search-viewmore",
                 "F88-fv6-shelf-with-book-dark", "F89-fv6-shelf-multiselect-dark",
                 "F90-fv6-shelf-delete-dialog", "F91-fv6-shelf-empty-dark",
                 "F92-fv6-final-restored"]:
        print(f"  {name}: {sha(f'{R}/{name}/screen.png')}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
