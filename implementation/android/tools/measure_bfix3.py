#!/usr/bin/env python
"""P21 / BFIX3 设备帧像素复核（task-40）。

复用方式（Windows）：
  python implementation/android/tools/measure_bfix3.py shelf       research/screenshots/replica/A02-bfix3-shelf-empty/screen.png
  python implementation/android/tools/measure_bfix3.py mine        research/screenshots/replica/A0x-bfix3-mine-icons/screen.png
  python implementation/android/tools/measure_bfix3.py search      research/screenshots/replica/A1x-bfix3-search-entry/screen.png
  python implementation/android/tools/measure_bfix3.py reader      research/screenshots/replica/A1x-bfix3-reader-error/screen.png
  python implementation/android/tools/measure_bfix3.py home        research/screenshots/replica/A1x-bfix3-home-font130/screen.png
  python implementation/android/tools/measure_bfix3.py multiselect research/screenshots/replica/A0x-bfix3-shelf-multiselect/screen.png

口径：所有帧 1080x2400 @420dpi（2.625 px/dp）；只做像素证据量取，不做 OCR 推断。
"""
import sys

import numpy as np
from PIL import Image


def load(path):
    return np.array(Image.open(path).convert("RGB")).astype(int)


def y_bands(img, y0, y1, x0, x1, thr=120, min_count=2):
    """按行扫描 ink 带（min channel < thr 的像素数 >= min_count）。"""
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
        bands.append((y0 + start, y0 + len(counts) - 1))
    return bands


def x_bands(img, y0, y1, x0, x1, thr=120, min_count=2):
    """按列扫描 ink 带。"""
    reg = img[y0:y1, x0:x1]
    counts = (reg.min(axis=2) < thr).sum(axis=0)
    bands, start = [], None
    for i, v in enumerate(counts):
        if v >= min_count and start is None:
            start = i
        elif v < min_count and start is not None:
            bands.append((x0 + start, x0 + i - 1))
            start = None
    if start is not None:
        bands.append((x0 + start, x0 + len(counts) - 1))
    return bands


def merge(bands, gap):
    """把间距 <= gap 的相邻带合并成一个（同一行文本的字间空隙）。"""
    out = []
    for b in bands:
        if out and b[0] - out[-1][1] <= gap:
            out[-1] = (out[-1][0], b[1])
        else:
            out.append(tuple(b))
    return out


def bbox_dark(img, y0, y1, x0, x1, thr=120):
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


def gray(reg, lo, hi):
    return ((abs(reg[:, :, 0] - reg[:, :, 1]) < 8) & (abs(reg[:, :, 1] - reg[:, :, 2]) < 8)
            & (reg[:, :, 0] >= lo) & (reg[:, :, 0] <= hi))


def orange(reg):
    return (reg[:, :, 0] > 200) & (reg[:, :, 1] < 170) & (reg[:, :, 2] < 110)


def mode_shelf(img):
    print("[shelf] 子 Tab / header 图标（原版 014 UI 树：书架 x42–136、历史 x178–262、收藏 x304–388、")
    print("        圈子 x430–514；搜索 [880,79][943,142]、⋮ [964,79][1027,142]，ink 中心 y105.5）")
    print("  子 Tab ink y 带:", y_bands(img, 63, 140, 30, 640, 120))
    print("  子 Tab ink x 带(合并 20px):", merge(x_bands(img, 63, 140, 20, 700, 120), 20))
    print("  右侧图标 dark bbox 搜索区:", bbox_dark(img, 70, 150, 850, 950, 140))
    print("  右侧图标 dark bbox ⋮ 区:", bbox_dark(img, 70, 150, 950, 1045, 140))
    print("  空态文字 y 带:", y_bands(img, 500, 1150, 300, 800, 200))
    print("  空态橙色按钮 bbox:", bbox_color(img, 500, 1150, 200, 900, orange))
    print("  空态浅灰按钮 bbox:", bbox_color(img, 700, 900, 150, 560, lambda r: gray(r, 235, 247)))


def mode_mine(img):
    print("[mine] 原版 015：月亮槽 [859,90][922,153]，墨迹 x867–911/y97–143（45×47）；")
    print("       汉堡槽 [975,90][1038,153]，墨迹 x988–1027/y103–138（40×36，3 线厚 5px）")
    print("  月亮 dark bbox:", bbox_dark(img, 80, 170, 830, 950, 140))
    print("  汉堡 dark bbox:", bbox_dark(img, 80, 170, 950, 1060, 140))
    print("  汉堡线 y 带:", y_bands(img, 90, 160, 950, 1060, 140))


def mode_search(img):
    print("[search] 原版 017 / P11：左列热搜 13 条（pitch 143px）、右列漫剧 8 条（pitch 234px）；")
    print("         「查看更多 ›」两列底部各一（展开后对应列 footer 消失）")
    # 左列标题：卡片内 x150–560；标题为深色 14sp，热度行是灰字（thr=120 只取标题）。
    # y 起点 430：跳过卡片标题「热搜榜」ink 带（实测 366–405），只数条目行；
    # y 终点 2399：展开后第 14 行会落到 2300 以下（footer 是灰字，不会混入 thr=120）。
    left = merge(y_bands(img, 430, 2399, 150, 560, 120), 20)
    print("  左列条目行数 =", len(left), " 行带:", left)
    # 右列标题：x850–1075（封面在 x720–810，不进入本列）。
    right = merge(y_bands(img, 430, 2399, 850, 1075, 120), 20)
    print("  右列条目行数 =", len(right), " 行带:", right)
    # 两列 footer（灰字 12sp）：搜索底部区域
    print("  底部灰字 footer y 带:", y_bands(img, 2100, 2400, 150, 1075, 190, min_count=3))


def mode_reader(img):
    print("[reader-error] 首页错误态口径：文案整宽 + 左右 32dp 安全边距 + 最多 3 行；重试 16sp 品牌橙胶囊")
    print("  错误文案 dark/灰 bbox:", bbox_dark(img, 700, 1200, 0, 1080, 190))
    print("  重试按钮橙色 bbox:", bbox_color(img, 700, 1300, 0, 1080, orange))
    print("  错误文案 y 带:", y_bands(img, 700, 1300, 0, 1080, 190, min_count=3))


def mode_home(img):
    print("[home] 频道行 8 项（推荐/小说/经典/知识/听书/看剧/视频/短篇，原版 x42 起 pitch 136–137px）；")
    print("       榜单卡 tab 行 5 项（推荐榜/完本榜/巅峰榜/新书/完整榜单›，25dp 行高）")
    # 频道行：选中项纯黑、未选 #999（灰度 153）→ 阈值取 190 才能把 8 项都算进来。
    ch = merge(x_bands(img, 175, 280, 20, 1075, 190), 26)
    print("  频道行文本 x 带数 =", len(ch), " 带:", ch)
    # 榜单卡 tab 行（选中黑、未选灰）同理阈值 190。
    rank_tabs = merge(x_bands(img, 330, 420, 20, 1000, 190), 26)
    print("  榜单卡 tab x 带数 =", len(rank_tabs), " 带:", rank_tabs)


def mode_multiselect(img):
    print("[shelf-multiselect] ACC-012 ⑦：多选态底部应为「加入书架/删除」两格，且**不得**出现")
    print("        外壳 4 Tab（书城 x≈110 / 分类 x≈380 / 书架 x≈675 / 我的 x≈945）。")
    print("  底部 2284–2400 文本 x 带:", merge(x_bands(img, 2284, 2400, 0, 1080, 160), 40))
    print("  底部 2240–2400 y 带:", y_bands(img, 2240, 2400, 0, 1080, 160))
    print("  y=2285 行底色色值:", [tuple(int(c) for c in img[2285, x]) for x in (60, 540, 1020)])


MODES = {
    "shelf": mode_shelf,
    "mine": mode_mine,
    "search": mode_search,
    "reader": mode_reader,
    "home": mode_home,
    "multiselect": mode_multiselect,
}


def main():
    if len(sys.argv) < 3 or sys.argv[1] not in MODES:
        print(__doc__)
        sys.exit(2)
    img = load(sys.argv[2])
    print("frame:", sys.argv[2], "size:", img.shape[1], "x", img.shape[0])
    MODES[sys.argv[1]](img)


if __name__ == "__main__":
    main()
