"""Q3 复核 · 补充：圆角半径曲线拟合 + 各页 4 个底部 Tab 的墨迹高（选中态是否放大）。
只读；只写 issues/。"""
import math
import os

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
OUT = os.path.join(ROOT, "issues", "_q3_radius_tabs.txt")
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


def is_white(c, thr=250):
    return min(c) >= thr


def fit_radius(page, x0, y0, checker, maxr=80, rows=25):
    """左上角：对每一行 dy 找最左满足 checker 的 x，得到 inset(dy)，再用圆模型拟合 r。"""
    im = img(page)
    meas = []
    for dy in range(0, rows):
        y = y0 + dy
        for x in range(x0, x0 + maxr + 3):
            if checker(im.getpixel((x, y))):
                meas.append((dy, x - x0))
                break
    if len(meas) < 5:
        return None, meas
    best = (1e9, None)
    for r in range(4, maxr):
        err = 0
        for dy, inset in meas:
            # 圆心 (x0+r, y0+r)；该行 y=y0+dy+0.5 处圆的左边界
            yy = dy + 0.5
            if yy > r:
                pred = 0
            else:
                pred = r - math.sqrt(max(0.0, r * r - (y - y0 - r + 0.0) ** 2)) if False else r - math.sqrt(max(0.0, r * r - (r - yy) ** 2))
            err += (pred - inset) ** 2
        if err < best[0]:
            best = (err, r)
    return best, meas


def main():
    lines = ["Q3 补充：圆角拟合 + 底部 Tab 选中态", ""]
    lines.append("=" * 96)
    lines.append("[R] 圆角半径最小二乘拟合（圆模型，左上角）")
    cases = [
        ("010-home-recommend", 31, 284, lambda c: is_white(c, 250), "首页榜单卡（文档 8dp=21px）"),
        ("020-search-empty", 393, 533, lambda c: c[0] > 240 and 100 < c[1] < 170 and c[2] < 110, "空态 CTA（文档 胶囊 r=高/2≈52px）"),
        ("014-tab-bookshelf", 244, 733, lambda c: abs(lum(c) - lum((242, 242, 242))) < 8, "「从本机导入」按钮（文档 胶囊）"),
    ]
    for page, x0, y0, chk, label in cases:
        best, meas = fit_radius(page, x0, y0, chk)
        if best:
            lines.append(f"  {page:<20}{label:<30} 拟合 r={best[1]}px = {best[1]/D:.1f}dp  (SSE={best[0]:.0f})")
            lines.append(f"      实测 inset(dy=0..12)={[m[1] for m in meas[:13]]}")
        else:
            lines.append(f"  {page:<20}{label:<30} 拟合失败 meas={meas[:8]}")
    # 024 弹层顶角：纸色在深色正文上，用「非正文色」判定
    page, x0, y0 = "024-reader-catalog", 0, 115
    im = img(page)
    paper = im.getpixel((540, 900))
    best, meas = fit_radius(page, x0, y0, lambda c: all(abs(c[i] - paper[i]) <= 6 for i in range(3)))
    lines.append(f"  {page:<20}{'目录弹层顶角（文档 16dp=42px / 自称实测 39px）':<30} 拟合 r={best[1]}px = {best[1]/D:.1f}dp  inset0..12={[m[1] for m in meas[:13]]}")

    lines.append("\n" + "=" * 96)
    lines.append("[T] 底部 4 个 Tab 的墨迹高与颜色（框按 UI 树 name_view 外扩 4px；用于判断选中态是否放大字号）")
    import measure_helpers as mh
    boxes = {
        "010-home-recommend": [(109, 2311, 84, 62), (369, 2311, 84, 62), (628, 2311, 84, 62), (888, 2311, 84, 62)],
        "012-channel-novel": [(109, 2311, 84, 62), (369, 2311, 84, 62), (628, 2311, 84, 62), (888, 2311, 84, 62)],
        "014-tab-bookshelf": [(109, 2311, 84, 62), (369, 2311, 84, 62), (623, 2307, 94, 70), (888, 2311, 84, 62)],
        "015-tab-mine": [(109, 2311, 84, 62), (369, 2311, 84, 62), (628, 2311, 84, 62), (883, 2307, 94, 70)],
        "016-mine-scrolled": [(109, 2311, 84, 62), (369, 2311, 84, 62), (628, 2311, 84, 62), (883, 2307, 94, 70)],
        "034-mine-scrolled2": [(109, 2311, 84, 62), (369, 2311, 84, 62), (628, 2311, 84, 62), (883, 2307, 94, 70)],
    }
    names = ["书城", "短剧", "书架", "我的"]
    for page, bs in boxes.items():
        out = []
        for nm, (x, y, w, hh) in zip(names, bs):
            bb = mh.ink_bbox(img(page), x - 4, y - 4, w + 8, hh + 8)
            col = mh.ink_color(img(page), x, y, w, hh)
            if bb:
                out.append(f"{nm}: inkH={bb[3]-bb[1]+1}px inkW={bb[2]-bb[0]+1} 色={h(col)}")
        lines.append(f"  {page:<22}" + " | ".join(out))

    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")


if __name__ == "__main__":
    main()
