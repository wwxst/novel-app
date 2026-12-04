"""Q3 独立质疑 · 检查 7 跨页一致性 + 检查 6 圆角/投影反例。
只读；只写 issues/。用法: python issues/q3_consistency.py
"""
import os
import statistics

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
OUT = os.path.join(ROOT, "issues", "_q3_consistency.txt")
D = 2.625
_c = {}


def img(p):
    if p not in _c:
        _c[p] = Image.open(os.path.join(SHOT, p, "screen.png")).convert("RGB")
    return _c[p]


def h(c):
    return "#%02X%02X%02X" % tuple(c[:3])


def lum(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def near(c, t, tol=3):
    return all(abs(c[i] - t[i]) <= tol for i in range(3))


def L(lines, s=""):
    lines.append(s)


def bbox_of_color(page, x0, y0, x1, y1, target, tol):
    im = img(page)
    xs, ys = [], []
    for y in range(y0, y1):
        for x in range(x0, x1):
            if near(im.getpixel((x, y)), target, tol):
                xs.append(x); ys.append(y)
    if not xs:
        return None
    return min(xs), min(ys), max(xs), max(ys)


def corner_radius_left(page, y_top, x_left, color, tol=12, maxr=70):
    """圆角半径：从矩形左上角顶点所在首行开始，逐行找左侧第一个属于 fill 的 x；inset(dy)=x-x_left，
    对圆角 inset(0)≈r。取 inset(0..2) 的均值近似 r。"""
    im = img(page)
    r = []
    for dy in range(0, 3):
        y = y_top + dy
        for x in range(x_left, x_left + maxr + 2):
            if near(im.getpixel((x, y)), color, tol):
                r.append(x - x_left)
                break
    return min(r) if r else None


def main():
    lines = ["Q3 复核 · 跨页一致性 / 圆角 / 投影", ""]

    # ---------- 7a 底部主 Tab ----------
    L(lines, "=" * 100)
    L(lines, "[7a] 底部主 Tab（4 个主 Tab 页）几何与文字：UI 树里 radio_group / bottom_tab_* / name_view")
    trees = {
        "010": "ui-010-home-recommend.tree.txt", "012": "ui-012-channel-novel.tree.txt",
        "014": "ui-014-tab-bookshelf.tree.txt", "015": "ui-015-tab-mine.tree.txt",
        "016": "ui-016-mine-scrolled.tree.txt", "034": "ui-034-mine-scrolled2.tree.txt",
    }
    import re
    NODE = re.compile(r"^\s*(\S+) id=(\S*) b=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")
    summary = {}
    for k, tf in trees.items():
        p = os.path.join(ROOT, "research", "runtime", tf)
        radio = tabs = names = None
        with open(p, encoding="utf-8", errors="replace") as f:
            for ln in f:
                m = NODE.match(ln)
                if not m:
                    continue
                cid, bid = m.group(1), m.group(2)
                b = tuple(int(m.group(i)) for i in (3, 4, 5, 6))
                if bid == "radio_group":
                    radio = b
                if bid.startswith("bottom_tab_") and cid != "TextView":
                    tabs = (tabs or []) + [(bid, b)]
                if bid == "name_view":
                    names = (names or []) + [b]
        summary[k] = (radio, tabs, names)
        L(lines, f"  {k}: radio_group={radio}")
        L(lines, f"      tab 热区={tabs}")
        L(lines, f"      name_view 文本节点={names}")
    rects = [summary[k][0] for k in summary]
    L(lines, f"  → radio_group 全一致: {len(set(rects))==1}  值={set(rects)}")
    tabsets = {k: tuple(summary[k][1]) for k in summary}
    L(lines, f"  → tab 热区全一致: {len(set(tabsets.values()))==1}")

    # 各页所选 tab 的文字 ink 高（选中 vs 未选）
    L(lines, "\n  [7a-2] 各页「选中 Tab」文字墨迹高（框 = 该页选中 tab 的 name_view 外扩 6px）")
    sel = {"010": ("010-home-recommend", "text=书城"), "012": ("012-channel-novel", "text=短剧"),
           "014": ("014-tab-bookshelf", "text=书架"), "015": ("015-tab-mine", "text=我的")}
    import measure_helpers as mh  # 本地辅助（同目录）
    for k in ["010", "014", "015"]:
        page = {"010": "010-home-recommend", "014": "014-tab-bookshelf", "015": "015-tab-mine"}[k]
        boxes = {"010": (104, 2307, 94, 70), "014": (623, 2307, 94, 70), "015": (883, 2307, 94, 70)}
        x, y, w, hh = boxes[k]
        bb = mh.ink_bbox(img(page), x - 4, y - 4, w + 8, hh + 8)
        if bb:
            L(lines, f"    {page:<24} 选中文字 ink 高={bb[3]-bb[1]+1}px 宽={bb[2]-bb[0]+1}px 色={h(mh.ink_color(img(page), x, y, w, hh))}")
    for page, box in [("010-home-recommend", (369, 2311, 84, 62)), ("012-channel-novel", (109, 2311, 84, 62)),
                      ("014-tab-bookshelf", (109, 2311, 84, 62)), ("015-tab-mine", (109, 2311, 84, 62))]:
        bb = mh.ink_bbox(img(page), box[0] - 4, box[1] - 4, box[2] + 8, box[3] + 8)
        if bb:
            L(lines, f"    {page:<24} 未选「书城」ink 高={bb[3]-bb[1]+1}px 宽={bb[2]-bb[0]+1}px 色={h(mh.ink_color(img(page), *box))}")

    # ---------- 7b 顶部搜索条 ----------
    L(lines, "\n" + "=" * 100)
    L(lines, "[7b] 顶部搜索条：010(书城) / 015(我的) / 017(搜索 Activity) 的外框实测")
    L(lines, "  方法：在该页顶部区域找「连续白色(>=250)」的最大矩形（搜索框为纯白胶囊）")
    for page, ys in [("010-home-recommend", (63, 200)), ("015-tab-mine", (63, 210)), ("017-search-entry", (63, 200))]:
        im = img(page)
        # 找白色行带（在 x=400 处）
        rows = [y for y in range(ys[0], ys[1]) if min(im.getpixel((400, y))) >= 250]
        if not rows:
            L(lines, f"  {page:<24} 未找到白色行带")
            continue
        y0, y1 = min(rows), max(rows)
        xr = [x for x in range(0, 1080) if min(im.getpixel((x, (y0 + y1) // 2))) >= 250]
        L(lines, f"  {page:<24} 白带 y={y0}..{y1} 高={y1-y0+1}px  x={min(xr)}..{max(xr)} 宽={max(xr)-min(xr)+1}px"
                 f"  → {(max(xr)-min(xr)+1)/D:.1f}x{(y1-y0+1)/D:.1f}dp")

    # ---------- 7c 双列 feed 卡列宽 ----------
    L(lines, "\n" + "=" * 100)
    L(lines, "[7c] 双列 feed 列宽：以「页面底色列」定位列间 gutter（页底=取 (10,y) 色）")
    for page, band in [("010-home-recommend", (1600, 2200)), ("012-channel-novel", (400, 1200)),
                       ("016-mine-scrolled", (700, 1500)), ("034-mine-scrolled2", (700, 1500)),
                       ("014-tab-bookshelf", (1000, 1500))]:
        im = img(page)
        y0, y1 = band
        pb = im.getpixel((10, (y0 + y1) // 2))
        cols = []
        for x in range(0, 1080):
            n = sum(1 for y in range(y0, y1, 6) if near(im.getpixel((x, y)), pb, 2))
            cols.append(n / len(range(y0, y1, 6)))
        runs, s = [], None
        for x, f in enumerate(cols):
            on = f > 0.9
            if on and s is None:
                s = x
            elif not on and s is not None:
                runs.append((s, x - 1)); s = None
        if s is not None:
            runs.append((s, 1079))
        L(lines, f"  {page:<24} band y{y0}-{y1} 页底色={h(pb)} 全高页底列段={runs}")

    # ---------- 7d 圆角 ----------
    L(lines, "\n" + "=" * 100)
    L(lines, "[7d] 圆角半径实测（首行 inset ≈ 半径；1dp=2.625px）")
    checks = [
        ("020-search-empty", 533, 393, (254, 134, 71), "空态 CTA 胶囊（文档：胶囊=高/2≈19.8dp）", 19.8),
        ("010-home-recommend", 284, 31, (255, 255, 255), "首页榜单卡（文档：8dp）", 8),
    ]
    for page, ytop, xleft, col, label, claim_dp in checks:
        r = corner_radius_left(page, ytop, xleft, col, tol=40 if page.startswith("020") else 6)
        L(lines, f"  {page:<22} {label:<32} 首行 inset={r}px → ≈{r/D if r else '-':.1f}dp  文档={claim_dp}dp")
    # 024 底部弹层顶角（纸色 over scrim/正文）
    im = img("024-reader-catalog")
    paper = im.getpixel((540, 400))
    r = corner_radius_left("024-reader-catalog", 115, 0, paper, tol=6)
    L(lines, f"  {'024-reader-catalog':<22} {'目录弹层顶角（文档：16dp/实测14.9dp）':<32} 首行 inset={r}px → ≈{r/D if r else '-':.1f}dp")

    # ---------- 7e 投影（补充边界扫描） ----------
    L(lines, "\n" + "=" * 100)
    L(lines, "[7e] 投影/描边补充扫描：白色组件边界外 12px 内是否出现「基准→更暗→组件」的过渡")
    tests = [
        ("014-tab-bookshelf", 820, 378, "空态按钮上边缘"),
        ("015-tab-mine", 640, 100, "追漫卡左边缘(扫描 x)"),
        ("019-search-results", 1400, 540, "结果卡分隔 y 向"),
    ]
    for page, coord, fixed, label in tests:
        im = img(page)
        if "x" in label:
            seq = [(x, h(im.getpixel((x, coord)))) for x in range(20, 70)]
            L(lines, f"  {page:<22}{label:<22}" + " ".join(f"{x}:{c}" for x, c in seq[::3]))
        else:
            seq = [(y, h(im.getpixel((fixed, y)))) for y in range(coord - 10, coord + 12)]
            L(lines, f"  {page:<22}{label:<22}" + " ".join(f"{y}:{c}" for y, c in seq))

    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")


def parse_hex(s):
    return tuple(int(s[i:i + 2], 16) for i in (1, 3, 5))


if __name__ == "__main__":
    main()
