"""Q3 独立质疑 · 检查 2/4：bounds→dp 复核 + 字号/字宽断言复现。
- dp：直接读 research/runtime/ui-*.tree.txt 的 bounds，用 /2.625 与规范文档的 dp 值对比。
- 字号：复现 C 组 measure_text.py 的墨迹算法（背景中位数 + luma<bg-35），对比 visual-spec §2 的「墨迹高」；
        并对 022 正文做「逐字 advance / 逐字 ink 宽」测量，检验「字宽实测 63px」。
只读；只写 issues/。用法: python issues/q3_text.py
"""
import os
import re
import statistics

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
RT = os.path.join(ROOT, "research", "runtime")
OUT = os.path.join(ROOT, "issues", "_q3_text.txt")
D = 2.625
_c = {}


def img(p):
    if p not in _c:
        _c[p] = Image.open(os.path.join(SHOT, p, "screen.png")).convert("RGB")
    return _c[p]


def h(c):
    return "#%02X%02X%02X" % tuple(c[:3])


# ---------------- UI 树解析 ----------------
NODE = re.compile(r"^(\s*)(\S+) id=(\S*) b=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\](.*)$")


def parse_tree(name):
    out = []
    path = os.path.join(RT, name)
    with open(path, encoding="utf-8", errors="replace") as f:
        for ln in f:
            m = NODE.match(ln.rstrip("\n"))
            if m:
                out.append({
                    "depth": len(m.group(1)), "cls": m.group(2), "id": m.group(3),
                    "b": tuple(int(m.group(i)) for i in range(4, 8)),
                    "raw": ln.strip(),
                })
    return out


def find(nodes, id_=None, b=None, nth=0):
    hits = [n for n in nodes if (id_ is None or n["id"] == id_) and (b is None or n["b"] == b)]
    return hits[nth] if len(hits) > nth else None


# ---------------- 检查2：10 个 bounds 的 dp 换算 ----------------
DP_CASES = [
    # (标签, 树文件, 定位, 文档出处, 文档声称的 dp（起点x,起点y,终点x,终点y）或单值)
    ("010 榜单行 normal_book", "ui-010-home-recommend.tree.txt", ("id", "normal_book"),
     "01-home §2 「[73,433][541,606] → 27.8,164.9 → 206.1,230.9（178.3×65.9dp）」",
     (27.8, 164.9, 206.1, 230.9), (178.3, 65.9)),
    ("010 榜单书封 book_cover", "ui-010-home-recommend.tree.txt", ("id", "book_cover"),
     "01-home §2 「[73,433][189,606] → 27.8,164.9 → 72,230.9（44.2×65.9dp）」",
     (27.8, 164.9, 72.0, 230.9), (44.2, 65.9)),
    ("010 底部 Tab 热区", "ui-010-home-recommend.tree.txt", ("id", "bottom_tab_bookstore"),
     "01-home §2 「[21,2284][281,2400] → 8,870.1 → 107,914.3（99×44.2dp）」",
     (8.0, 870.1, 107.0, 914.3), (99.0, 44.2)),
    ("010 悬浮球 trigger_layout", "ui-010-home-recommend.tree.txt", ("id", "trigger_layout"),
     "01-home §2 「[933,2126][1049,2242] → 355.4,809.9 → 399.6,853.6（44.2dp 圆）」",
     (355.4, 809.9, 399.6, 853.6), (44.2, 44.2)),
    ("017 搜索头 search_head", "ui-017-search-entry.tree.txt", ("id", "search_head"),
     "06 §2 「[0,63][1080,183] → 24 → 69.7（45.7dp）」",
     (0.0, 24.0, 411.4, 69.7), (411.4, 45.7)),
    ("020 空态按钮 book_mall_entrance", "ui-020-search-empty.tree.txt", ("id", "book_mall_entrance"),
     "06 §3 「[393,533][687,637] → 149.7,203 → 261.7,242.7（112×39.6dp）」",
     (149.7, 203.0, 261.7, 242.7), (112.0, 39.6)),
    ("022 阅读器顶栏 container", "ui-022-reader-page.tree.txt", ("id", "container"),
     "visual-spec §7 「阅读器顶栏 高44.2dp」/ reader-spec §1 [0,0][1080,116]",
     (0.0, 0.0, 411.4, 44.2), (411.4, 44.2)),
    ("022 阅读器页脚 layout_container", "ui-022-reader-page.tree.txt", ("id", "layout_container"),
     "visual-spec §7 「阅读器页脚 [0,2303][1080,2400] 高37dp」",
     (0.0, 877.3, 411.4, 914.3), (411.4, 37.0)),
    ("023 菜单底栏 menu_layout", "ui-023-reader-menu.tree.txt", ("id", "menu_layout"),
     "visual-spec §7 「[0,2073][1080,2400] 高124.6dp」",
     (0.0, 789.7, 411.4, 914.3), (411.4, 124.6)),
    ("024 目录 Tab catalog_sliding_tab", "ui-024-reader-catalog.tree.txt", ("id", "catalog_sliding_tab"),
     "reader-spec §5 「[0,382][519,487] → 40dp 高」",
     (0.0, 145.5, 197.7, 185.5), (197.7, 40.0)),
    ("025 A- 胶囊 text_size_minus_bg", "ui-025-reader-settings.tree.txt", ("id", "text_size_minus_bg"),
     "08 §4 「[148,1441][365,1524] → 82.7×31.6dp」",
     (56.4, 549.0, 139.0, 580.6), (82.7, 31.6)),
    ("031 左侧栏 ScrollView", "ui-031-rank-full.tree.txt", ("bounds", (0, 539, 210, 2400)),
     "09 §2 「左侧栏 [0,539][210,2400] 宽80dp」",
     (0.0, 205.3, 80.0, 914.3), (80.0, 709.0)),
]


def run_dp(lines):
    lines.append("=" * 104)
    lines.append("检查2：UI 树 bounds → dp（÷2.625）与规范文档 dp 值复核")
    lines.append(f"{'元素':<32}{'tree bounds':<24}{'实测 dp':<30}{'文档 dp':<30}判定")
    trees = {}
    npass = nfail = 0
    for label, tf, loc, ref, claim, claim_wh in DP_CASES:
        if tf not in trees:
            trees[tf] = parse_tree(tf)
        nodes = trees[tf]
        if loc[0] == "id":
            n = find(nodes, id_=loc[1])
        else:
            n = find(nodes, b=loc[1])
        if not n:
            lines.append(f"{label:<32}{'未在树中找到':<24}{'':<30}{'':<30}证据不足")
            continue
        x1, y1, x2, y2 = n["b"]
        got = (x1 / D, y1 / D, x2 / D, y2 / D)
        w, hh = (x2 - x1) / D, (y2 - y1) / D
        # 逐项比较，容差 0.2dp（=0.5px）
        diffs = [abs(got[i] - claim[i]) for i in range(4)]
        wdiff = [abs(w - claim_wh[0]), abs(hh - claim_wh[1])]
        ok = max(diffs) <= 0.2 and max(wdiff) <= 0.2
        npass += ok
        nfail += (not ok)
        lines.append(f"{label:<32}{f'[{x1},{y1}][{x2},{y2}]':<24}"
                     f"{f'{got[0]:.1f},{got[1]:.1f},{got[2]:.1f},{got[3]:.1f} ({w:.1f}x{hh:.1f})':<30}"
                     f"{f'{claim[0]},{claim[1]},{claim[2]},{claim[3]} ({claim_wh[0]}x{claim_wh[1]})':<30}"
                     f"{'通过' if ok else '不通过'} maxΔ={max(max(diffs), max(wdiff)):.2f}dp   [{ref}]")
    lines.append(f"\n小计：通过 {npass} / 不通过 {nfail} / 合计 {len(DP_CASES)}")


# ---------------- 检查4：墨迹测量（复现 measure_text.py 算法） ----------------
def bg_of(im, x, y, w, h):
    pix = im.load()
    pts = []
    for xx in range(x, x + w, 4):
        pts.append(pix[xx, y][:3]); pts.append(pix[xx, y + h - 1][:3])
    for yy in range(y, y + h, 4):
        pts.append(pix[x, yy][:3]); pts.append(pix[x + w - 1, yy][:3])
    return (statistics.median(p[0] for p in pts),
            statistics.median(p[1] for p in pts),
            statistics.median(p[2] for p in pts))


def ink_bbox(im, x, y, w, h, thr=35):
    pix = im.load()
    br, bg, bb = bg_of(im, x, y, w, h)
    bl = 0.2126 * br + 0.7152 * bg + 0.0722 * bb
    minx, miny, maxx, maxy = 10 ** 9, 10 ** 9, -1, -1
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            r, g, b = pix[xx, yy][:3]
            if 0.2126 * r + 0.7152 * g + 0.0722 * b < bl - thr:
                minx = min(minx, xx); maxx = max(maxx, xx)
                miny = min(miny, yy); maxy = max(maxy, yy)
    if maxx < 0:
        return None
    return minx, miny, maxx, maxy, bl


# (标签, 页面, 框, 文档声称 ink 高, 文档声称 sp, 出处, 是否数字文本)
TEXT_CASES = [
    ("底部 Tab 选中「书城」", "010-home-recommend", (104, 2307, 94, 70), 41, 16, "visual-spec §2", False),
    ("底部 Tab 未选「短剧」", "010-home-recommend", (369, 2311, 84, 62), 40, 16, "visual-spec §2", False),
    ("频道 Tab 选中「推荐」", "010-home-recommend", (32, 183, 94, 69), 45, 18, "visual-spec §2", False),
    ("频道 Tab 未选「小说」", "010-home-recommend", (168, 191, 84, 61), 40, 16, "visual-spec §2", False),
    ("榜单卡 Tab「推荐榜」", "010-home-recommend", (73, 326, 126, 65), 36, 15, "visual-spec §2", False),
    ("榜单第 1 名序号「1」", "010-home-recommend", (189, 438, 58, 51), 26, 14, "visual-spec §2", True),
    ("榜单书名", "010-home-recommend", (247, 438, 294, 54), 35, 14, "visual-spec §2", False),
    ("榜单元信息", "010-home-recommend", (247, 502, 137, 45), 30, 12, "visual-spec §2", False),
    ("首页爆款卡书名", "010-home-recommend", (58, 2074, 180, 53), 35, 14, "visual-spec §2", False),
    ("首页爆款卡评分 9.9分", "010-home-recommend", (58, 1987, 76, 45), 39, 16, "visual-spec §2", True),
    ("搜索框提示词", "010-home-recommend", (138, 87, 440, 52), 35, 14, "visual-spec §2", False),
    ("「搜索」按钮", "017-search-entry", (954, 82, 84, 62), 40, 16, "visual-spec §2", False),
    ("「番茄热搜榜」标题", "017-search-entry", (73, 353, 225, 66), 44, 18, "visual-spec §2", False),
    ("空态提示 没有找到相关书籍", "020-search-empty", (392, 426, 296, 54), 35, 14, "visual-spec §2 + 资源", False),
    ("完整榜单大标题", "031-rank-full", (330, 175, 420, 80), 80, 32, "visual-spec §2", False),
    ("完整榜单左侧分类", "031-rank-full", (42, 460, 200, 70), 40, 16, "visual-spec §2", False),
    ("完整榜单列表书名(09 §2 称16sp)", "031-rank-full", (467, 619, 571, 53), 35, 14, "visual-spec §2 14sp vs 09 §2 16sp", False),
    ("完整榜单列表元信息", "031-rank-full", (467, 672, 571, 56), 30, 12, "visual-spec §2", False),
    ("阅读器章标题(按实际带宽 40,140)", "022-reader-page", (40, 140, 700, 90), 66, 27, "visual-spec §2", False),
    ("阅读器顶栏章节名", "022-reader-page", (97, 34, 500, 53), 34, 14, "visual-spec §2", False),
    ("阅读器页脚 1/8696", "022-reader-page", (63, 2327, 115, 49), 29, 12, "visual-spec §2（资源=14sp！）", True),
    ("目录章节名", "024-reader-catalog", (84, 737, 305, 58), 38, 15, "visual-spec §2", False),
    ("目录「共566章 已完结」", "024-reader-catalog", (42, 528, 200, 45), 31, 12, "visual-spec §2（资源=12sp）", False),
    ("菜单「加入书架」", "023-reader-menu", (517, 63, 176, 116), 42, 16, "visual-spec §2", False),
    ("菜单底栏「目录」标签", "023-reader-menu", (182, 2306, 52, 39), 24, 10, "visual-spec §2（资源=10sp）", False),
]


def run_text(lines):
    lines.append("\n" + "=" * 104)
    lines.append("检查4：复现 measure_text.py 墨迹算法 → 对比 visual-spec §2 的「墨迹高/字号」")
    lines.append("（脚本原算法用 ink/2.625/0.90，文档写 ink/0.95；此列同时给出两种反推）")
    lines.append(f"{'文本':<26}{'框':<20}{'文档ink':>7}{'实测ink':>7}{'Δink':>6}{'文档sp':>7}{'@0.95':>7}{'@0.90':>7}  判定")
    n_pass = n_fail = n_amb = 0
    for label, page, (x, y, w, hgt), claim_ink, claim_sp, ref, isdigit in TEXT_CASES:
        im = img(page)
        bb = ink_bbox(im, x, y, w, hgt)
        if not bb:
            lines.append(f"{label:<26}{'':<20}{claim_ink:>7}{'无墨迹':>7}")
            n_amb += 1
            continue
        minx, miny, maxx, maxy, bl = bb
        inkh = maxy - miny + 1
        sp95 = inkh / D / 0.952
        sp90 = inkh / D / 0.90
        # 判定：以「墨迹高」为主（直接测量，容差 ±2px）；sp 是推导值，单独列出口径差
        ok = abs(inkh - claim_ink) <= 2
        sp_gap = sp95 - claim_sp
        if ok:
            n_pass += 1
        else:
            n_fail += 1
        note = "" if abs(sp_gap) <= 0.9 else f" sp口径差={sp_gap:+.1f}sp"
        lines.append(f"{label:<28}{f'({x},{y},{w},{hgt})':<20}{claim_ink:>7}{inkh:>7}{inkh-claim_ink:>6}"
                     f"{claim_sp:>7}{sp95:>7.1f}{sp90:>7.1f}  {'通过' if ok else '不通过'}  inkW={maxx-minx+1}px{note}  {ref}")
    lines.append(f"\n小计：通过 {n_pass} / 不通过 {n_fail} / 无法测 {n_amb}")
    lines.append("提示：@0.95 列 = ink/2.625/0.952（用 no_result 14sp→35px 反推的比率）；@0.90 列 = measure_text.py 实际打印口径。")


def run_reader_metrics(lines):
    lines.append("\n" + "=" * 104)
    lines.append("检查4b：022 阅读器正文「字宽实测 63px」与行距/缩进/边距复现")
    im = img("022-reader-page")
    # 背景众数
    from collections import Counter
    bgm = Counter(im.crop((400, 300, 700, 500)).getdata()).most_common(1)[0][0]
    lines.append(f"  正文区背景众数 = {h(bgm)}（文档/资源 #E8E3CE）")
    # 行带扫描（luma 差>90，同 reader-spec/_reader_pixels 口径）
    bl = 0.2126 * bgm[0] + 0.7152 * bgm[1] + 0.0722 * bgm[2]
    bands, start = [], None
    for y in range(100, 2300):
        dark = 0
        for x in range(40, 1040, 2):
            c = im.getpixel((x, y))
            if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                dark += 1
        if dark > 1 and start is None:
            start = y
        elif dark <= 1 and start is not None:
            bands.append((start, y - 1)); start = None
    if start is not None:
        bands.append((start, 2299))
    lines.append(f"  行带数: {len(bands)}  前 8 带: {bands[:8]}")
    pitches = [bands[i + 1][0] - bands[i][0] for i in range(len(bands) - 1)]
    if pitches:
        lines.append(f"  相邻带起点差(px): {pitches}")
    # 逐字：取 ink 横向跨度最大的正文带（满行），做列投影找字形间隔
    body_bands = [b for b in bands if 50 <= b[1] - b[0] + 1 <= 70]

    def band_extent(bb_):
        a, b = bb_
        lo, hi = 10 ** 9, -1
        for y in range(a, b + 1):
            for x in range(20, 1060):
                c = im.getpixel((x, y))
                if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                    lo = min(lo, x); break
            for x in range(1059, 20, -1):
                c = im.getpixel((x, y))
                if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                    hi = max(hi, x); break
        return hi - lo

    if body_bands:
        y0, y1 = max(body_bands, key=band_extent)
        cols = []
        for x in range(40, 1040):
            dark = 0
            for y in range(y0, y1 + 1):
                c = im.getpixel((x, y))
                if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                    dark += 1
            cols.append((x, dark))
        runs, s = [], None
        for x, d in cols:
            if d > 0 and s is None:
                s = x
            elif d == 0 and s is not None:
                runs.append((s, x - 1)); s = None
        if s is not None:
            runs.append((s, 1039))
        widths = [b - a + 1 for a, b in runs]
        starts = [a for a, b in runs]
        gaps = [starts[i + 1] - starts[i] for i in range(len(starts) - 1)]
        lines.append(f"\n  正文带 y{y0}-{y1}（ink 高 {y1-y0+1}px）：字形 run 数={len(runs)}")
        lines.append(f"    ink 宽: min={min(widths)} 中位={statistics.median(widths)} max={max(widths)}  前12={widths[:12]}")
        lines.append(f"    字起点间距(advance): 中位={statistics.median(gaps)}px 众数={Counter(gaps).most_common(3)}")
        lines.append(f"    行首 ink x={runs[0][0]}  行尾 ink x={runs[-1][1]}  行宽={runs[-1][1]-runs[0][0]+1}px")
        lines.append(f"    → 「字宽 63px」若指 advance：实测中位 {statistics.median(gaps)}px；若指单字墨迹宽：实测中位 {statistics.median(widths)}px")
    # 首行缩进 / 左右边距
    lines.append("\n  各带 x 范围（找首行缩进与左右边距）：")
    for (a, b) in bands[:6]:
        xs = []
        for y in range(a, b + 1):
            for x in range(20, 1060):
                c = im.getpixel((x, y))
                if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                    xs.append(x)
                    break
        right = []
        for y in range(a, b + 1):
            for x in range(1059, 20, -1):
                c = im.getpixel((x, y))
                if 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] < bl - 90:
                    right.append(x)
                    break
        if xs and right:
            lines.append(f"    y{a}-{b}: 左 ink x={min(xs)} 右 ink x={max(right)} (左边距={min(xs)}px={min(xs)/D:.1f}dp, 右边距={1080-max(right)}px)")


def main():
    lines = ["Q3 复核 · dp 换算与字号/字宽复现", ""]
    run_dp(lines)
    run_text(lines)
    run_reader_metrics(lines)
    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")


if __name__ == "__main__":
    main()
