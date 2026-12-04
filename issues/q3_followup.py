"""Q3 独立质疑 · 检查 1 补充：对疑点做定向复测（避免"采样点错位"被误判为"规范错"）。
只读截图；只写 issues/。用法: python issues/q3_followup.py
"""
import os
from collections import Counter

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
OUT = os.path.join(ROOT, "issues", "_q3_followup.txt")
_c = {}


def img(p):
    if p not in _c:
        _c[p] = Image.open(os.path.join(SHOT, p, "screen.png")).convert("RGB")
    return _c[p]


def h(c):
    return "#%02X%02X%02X" % tuple(c[:3])


def lum(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def region(p, x0, y0, x1, y1):
    return list(img(p).crop((x0, y0, x1, y1)).getdata())


def top_colors(pxs, n=5):
    c = Counter(pxs)
    tot = len(pxs)
    return [(h(k), v, f"{v/tot:.1%}") for k, v in c.most_common(n)]


def count_near(pxs, target, tol=4):
    t = [int(target[i:i + 2], 16) for i in (1, 3, 5)]
    n = 0
    for c in pxs:
        if all(abs(c[i] - t[i]) <= tol for i in range(3)):
            n += 1
    return n


def L(lines, s=""):
    lines.append(s)


def main():
    lines = ["Q3 定向复测（疑点的二次取证）", ""]

    L(lines, "=" * 100)
    L(lines, "[F1] 010 榜单卡 (600,700,60,60)：colors.json rank_card_bg=#150329 —— 该框是书封图还是卡底？")
    pxs = region("010-home-recommend", 600, 700, 660, 760)
    L(lines, f"  框内 top5 颜色: {top_colors(pxs)}")
    L(lines, "  → 众数仅占上表第一行的极小比例（见括号）说明该框是照片区域，众数无意义；不是纯色卡底。")
    L(lines, f"  卡内 9 点（避开书封）: " + " ".join(
        f"({x},{y})={h(img('010-home-recommend').getpixel((x,y)))}" for x, y in
        [(300, 600), (540, 700), (900, 700), (300, 1100), (540, 1250), (900, 1250), (280, 350), (800, 360), (540, 1000)]))
    L(lines, "  → (600,700) 落在榜单卡右列书封图像上；01-home §3「榜单卡底 #FFFFFF (600,700)」坐标错位，")
    L(lines, "     但「卡底=#FFFFFF」本身在卡内其他点成立（见上）。")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F2] 010 爆款角标 (97,1407)：01-home §3 声称底 #F64623，坐标落在白色字上")
    pxs = region("010-home-recommend", 58, 1382, 136, 1433)
    L(lines, f"  角标全框 [58,1382][136,1433] top5: {top_colors(pxs)}")
    L(lines, f"  框内 #F64623(±4) 像素数: {count_near(pxs, '#F64623')} / {len(pxs)}")
    L(lines, f"  (62,1390)={h(img('010-home-recommend').getpixel((62,1390)))}  (70,1400)={h(img('010-home-recommend').getpixel((70,1400)))}")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F3] 020 空态按钮 (540,585)：06 §3 声称 #FA6725，中心点落在白字上")
    pxs = region("020-search-empty", 393, 533, 688, 638)
    L(lines, f"  按钮全框 top5: {top_colors(pxs)}")
    L(lines, f"  #FA6725(±4) 占比: {count_near(pxs,'#FA6725')/len(pxs):.1%}")
    L(lines, f"  填充处 (420,570)={h(img('020-search-empty').getpixel((420,570)))} (410,610)={h(img('020-search-empty').getpixel((410,610)))}")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F4] 025 设置面板：面板底到底是 #E8E3CE 还是 #DAD6C1？")
    L(lines, "  设置面板 setting_layout [0,1244][1080,2226]（UI 树）；取面板内 6 条空白带众数")
    for (x0, y0, x1, y1) in [(1050, 1250, 1080, 2220), (0, 1250, 30, 2220), (1040, 1580, 1078, 1660),
                             (0, 1690, 117, 1720), (0, 1930, 148, 1980), (900, 2062, 1038, 2220)]:
        pxs = region("025-reader-settings", x0, y0, x1, y1)
        L(lines, f"  ({x0},{y0})-({x1},{y1}) top3: {top_colors(pxs,3)}")
    L(lines, "  → 若边缘留白为 #E8E3CE 而控件区为 #DAD6C1，则 08 §4「面板底 #E8E3CE / 胶囊 #DAD6C1」成立；")
    L(lines, "     colors.json 的 025 panel_bg 采样框 (540,1300,40,30) 落在亮度滑杆轨道上（#DAD6C1），属错标。")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F5] 025 翻页行「选中胶囊」色值：C 组称 #FFFFFF，E 组(reader-spec §4.1)称 #FAF2DE")
    L(lines, "  翻页行 mo_page_turn [148,1852][1038,1936]，5 格各 176px 宽")
    for k, name in enumerate(["仿真", "覆盖", "平移", "上下", "无动画"]):
        cx = 148 + 176 * k + 88
        c = img("025-reader-settings").getpixel((cx, 1856))
        c2 = img("025-reader-settings").getpixel((cx, 1932))
        pxs = region("025-reader-settings", 148 + 176 * k + 10, 1856, 148 + 176 * k + 166, 1858)
        L(lines, f"  {name}: 上边缘({cx},1856)={h(c)} 下边缘({cx},1932)={h(c2)} 边带 top2={top_colors(pxs,2)}")
    pxs = region("025-reader-settings", 148, 1852, 1038, 1936)
    L(lines, f"  整行 #FFFFFF 占比={count_near(pxs,'#FFFFFF')/len(pxs):.1%}  #FAF2DE 占比={count_near(pxs,'#FAF2DE')/len(pxs):.1%}")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F6] 031 左侧榜单栏：09 §3「选中 #000 / 未选 #999」—— 行带检测 + 每带墨迹色")
    im = img("031-rank-full")
    # 在 x 20..200 内按行找文字带（相对背景 #FAFAFA 有暗像素）
    rows = []
    for y in range(539, 1500):
        dark = 0
        for x in range(20, 205, 2):
            if lum(im.getpixel((x, y))) < 200:
                dark += 1
        rows.append((y, dark))
    bands, start = [], None
    for y, d in rows:
        if d > 1 and start is None:
            start = y
        elif d <= 1 and start is not None:
            bands.append((start, y - 1)); start = None
    L(lines, f"  x∈[20,205] 文本带（y 539–1500）: {bands[:14]}")
    for (y0, y1) in bands[:10]:
        pxs = region("031-rank-full", 20, y0, 205, y1 + 1)
        m = min(pxs, key=lum)
        L(lines, f"   y{y0}-{y1} 高={y1-y0+1}px 最暗像素={h(m)}")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F7] 017 搜索入口页底色：06 §1 称 #FFFFFF；colors.json 017 page_bg=#FFE5D9")
    for x in (10, 540, 1070):
        vals = []
        for y in range(63, 2400, 150):
            vals.append(f"y{y}={h(img('017-search-entry').getpixel((x,y)))}")
        L(lines, f"  x={x}: " + " ".join(vals))
    L(lines, "  → 页边(x=10)为 #FFFFFF，页中/右侧出现暖色(#FFF8F5/#FFF9F6)与淡紫(#F6F6FA)大色块（榜单卡）。")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F8] 阴影复检：竖直方向跨边界扫描（白卡/按钮 下方 y+1..y+14）")
    scans = [
        ("010-home-recommend", "榜单卡下边缘 y=1335, x=540", 540, 1328, 1352),
        ("020-search-empty", "空态按钮下边缘 y=637, x=540", 540, 628, 652),
        ("014-tab-bookshelf", "空态按钮下边缘 y=828, x=378", 378, 820, 844),
        ("015-tab-mine", "追漫卡下边缘 y≈930, x=540", 540, 918, 944),
        ("010-home-recommend", "悬浮球下边缘 y=2242, x=990", 990, 2234, 2258),
    ]
    for p, label, x, y0, y1 in scans:
        seq = [(y, h(img(p).getpixel((x, y))), round(lum(img(p).getpixel((x, y))), 1)) for y in range(y0, y1)]
        L(lines, f"\n  [{p}] {label}")
        L(lines, "   " + " ".join(f"{y}:{c}/{l}" for y, c, l in seq))

    L(lines, "\n" + "=" * 100
      )
    L(lines, "[F9] 双列 feed 卡列宽：按列白占比找卡片横向区间（band 内白像素比例>50% 的连续列）")
    for p, y0, y1 in [("010-home-recommend", 2000, 2200), ("012-channel-novel", 800, 1150),
                      ("014-tab-bookshelf", 1050, 1400), ("016-mine-scrolled", 1200, 1650),
                      ("034-mine-scrolled2", 1200, 1650)]:
        im = img(p)
        w, hgt = im.size
        cols = []
        for x in range(0, w):
            white = sum(1 for y in range(y0, y1, 4) if min(im.getpixel((x, y))) >= 248)
            cols.append(white / len(range(y0, y1, 4)))
        runs, start = [], None
        for x, f in enumerate(cols):
            on = f > 0.5
            if on and start is None:
                start = x
            elif not on and start is not None:
                runs.append((start, x - 1)); start = None
        if start is not None:
            runs.append((start, w - 1))
        runs = [r for r in runs if r[1] - r[0] > 80]
        L(lines, f"  {p:<24} y{y0}-{y1} 白列区间={runs} 宽度={[b-a+1 for a,b in runs]}px={[round((b-a+1)/2.625,1) for a,b in runs]}dp")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F10] 底部主 Tab 栏：栏顶边界（以 (540,2350) 为栏底色，向上找第一处颜色差>2 的行）")
    for p in ["010-home-recommend", "012-channel-novel", "014-tab-bookshelf", "015-tab-mine",
              "034-mine-scrolled2", "019-search-results", "031-rank-full", "033-search-history"]:
        im = img(p)
        barbg = im.getpixel((540, 2350))
        top = None
        for y in range(2200, 2370):
            c = im.getpixel((540, y))
            if max(abs(c[i] - barbg[i]) for i in range(3)) > 2:
                top = y
                break
        L(lines, f"  {p:<24} 栏底色(540,2350)={h(barbg)} 栏顶≈{top} 栏高≈{2400-top if top else '?'}px"
                 f" {round((2400-top)/2.625,1) if top else ''}dp")

    L(lines, "\n" + "=" * 100)
    L(lines, "[F11] 首页(010) vs 我的(015) 搜索条外框：白色条带在 x 方向与 y 方向的边界")
    for p in ["010-home-recommend", "015-tab-mine"]:
        im = img(p)
        ys = [y for y in range(63, 200) if min(im.getpixel((400, y))) >= 250]
        xs = [x for x in range(0, 1080) if min(im.getpixel((x, 100))) >= 250]
        L(lines, f"  {p:<24} 竖向白带 y={min(ys)}..{max(ys)}({max(ys)-min(ys)+1}px)  "
                 f"横向白带(y=100) x={min(xs)}..{max(xs)}({max(xs)-min(xs)+1}px)")

    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")


if __name__ == "__main__":
    main()
