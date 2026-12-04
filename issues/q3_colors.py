"""Q3 独立质疑 · 检查 1/6/7：规范声称采样点重采样 + 跨页一致性 + 阴影反例。
复现 C 组自己的取色方法（research/runtime/sample_colors.py：mode=盒内众数，dark=盒内最低亮度像素）。
只读截图；只写 issues/。用法: python issues/q3_colors.py
"""
import json
import os
from collections import Counter

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
OUT = os.path.join(ROOT, "issues", "_q3_colors.txt")
_cache = {}


def img(page):
    if page not in _cache:
        _cache[page] = Image.open(os.path.join(SHOT, page, "screen.png")).convert("RGB")
    return _cache[page]


def px(page, x, y):
    return img(page).getpixel((x, y))


def hexs(c):
    return "#%02X%02X%02X" % tuple(c[:3])


def parse(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def box_mode(page, x, y, w, h):
    crop = img(page).crop((x, y, x + w, y + h))
    return Counter(crop.getdata()).most_common(1)[0]


def box_dark(page, x, y, w, h):
    crop = img(page).crop((x, y, x + w, y + h))
    pts = list(crop.getdata())
    lum = [0.2126 * p[0] + 0.7152 * p[1] + 0.0722 * p[2] for p in pts]
    return pts[lum.index(min(lum))]


def delta(a, b):
    pa, pb = parse(a), parse(b)
    d = max(abs(pa[i] - pb[i]) for i in range(3))
    de = sum((pa[i] - pb[i]) ** 2 for i in range(3)) ** 0.5
    return d, de


# (项ID, 页面, 文档出处, 采样方式, x,y,w,h, 声称 HEX, 说明)
CASES = [
    # ---- 010 / 01-home-recommend.md §3 ----
    ("C01", "010-home-recommend", "01-home §3 状态栏背景", "mode", 500, 20, 40, 20, "#EDF6EB", "(500,20)"),
    ("C02", "010-home-recommend", "01-home §3 页面底", "mode", 4, 600, 6, 60, "#F6F6F6", "(4,600)"),
    ("C03", "010-home-recommend", "01-home §3 页面底", "mode", 4, 1600, 6, 60, "#F6F6F6", "(4,1600)"),
    ("C04", "010-home-recommend", "01-home §3 搜索框底", "mode", 400, 105, 60, 20, "#FFFFFF", "(400,105)"),
    ("C05", "010-home-recommend", "01-home §3 搜索热词", "dark", 200, 95, 60, 40, "#999999", "(200,95) 墨迹"),
    ("C06", "010-home-recommend", "01-home §3 榜单卡底", "mode", 600, 700, 60, 60, "#FFFFFF", "(600,700)"),
    ("C07", "010-home-recommend", "visual-spec §1 bg.card", "mode", 900, 1000, 60, 60, "#FFFFFF", "(900,1000)"),
    ("C08", "010-home-recommend", "visual-spec §1 bg.page", "mode", 6, 1400, 6, 40, "#F6F6F6", "(6,1400)"),
    ("C09", "010-home-recommend", "01-home §3 爆款角标底", "mode", 97, 1407, 20, 20, "#F64623", "(97,1407)"),
    ("C10", "010-home-recommend", "01-home §3 底部栏底", "mode", 540, 2350, 40, 30, "#FAFAFA", "(540,2350)"),
    ("C11", "010-home-recommend", "visual-spec §1 brand.gold", "dark", 247, 502, 120, 45, "#D7A461", "(247,502)"),
    # ---- 014 / 04-tab-bookshelf.md §3 ----
    ("C12", "014-tab-bookshelf", "04 §3 页面底", "mode", 540, 400, 30, 30, "#FEFFFE", "(540,400)"),
    ("C13", "014-tab-bookshelf", "04 §3 登录条底", "mode", 500, 230, 60, 20, "#F3F4EC", "(500,230)"),
    ("C14", "014-tab-bookshelf", "04 §3 空态文字", "dark", 400, 620, 280, 60, "#999999", "(400,640) 墨迹"),
    ("C15", "014-tab-bookshelf", "04 §3 去书城找书按钮底", "mode", 670, 770, 40, 20, "#FA6725", "(670,770)"),
    # ---- 017 / 06-search.md §1 ----
    ("C16", "017-search-entry", "06 §1 页面底", "mode", 540, 300, 40, 40, "#FFFFFF", "未给坐标，取 (540,300)"),
    ("C17", "017-search-entry", "06 §1 页面底", "mode", 10, 400, 6, 40, "#FFFFFF", "(10,400)"),
    ("C18", "017-search-entry", "06 §1 页面底", "mode", 540, 1900, 40, 60, "#FFFFFF", "(540,1900)"),
    ("C19", "017-search-entry", "visual-spec §1 rank.title.ink", "dark", 73, 353, 225, 66, "#000000", "番茄热搜榜标题"),
    ("C20", "017-search-entry", "06 §1 热搜 1-3 名金色", "dark", 52, 480, 60, 60, "#DCAD6D", "(52,480)"),
    ("C21", "017-search-entry", "06 §1 左榜卡底", "mode", 300, 900, 60, 60, "#FBF0E6", "(300,900)"),
    # ---- 020 / 06-search.md §3 ----
    ("C22", "020-search-empty", "06 §3 空态文字", "dark", 392, 426, 296, 54, "#949494", "no_result 文本区"),
    ("C23", "020-search-empty", "06 §3 空态按钮底", "mode", 540, 585, 60, 20, "#FA6725", "book_mall_entrance 中心"),
    # ---- 025 / 08-reader.md §4 ----
    ("C24", "025-reader-settings", "08 §4 面板底", "mode", 540, 2000, 200, 20, "#E8E3CE", "(540,2000) 空白面板"),
    ("C25", "025-reader-settings", "08 §4 分组胶囊底", "mode", 200, 1480, 40, 20, "#DAD6C1", "A- 胶囊内"),
    ("C26", "025-reader-settings", "08 §4 选中胶囊白色", "mode", 560, 1890, 60, 20, "#FFFFFF", "翻页「覆盖」格"),
    # ---- 031 / 09-rank-full.md §3 ----
    ("C27", "031-rank-full", "09 §3 顶部渐变", "mode", 540, 200, 40, 20, "#FAF5F2", "(540,200)"),
    ("C28", "031-rank-full", "09 §3 列表页底", "mode", 700, 900, 40, 40, "#FFFFFF", "(700,900)"),
    ("C29", "031-rank-full", "09 §3 左侧栏未选灰", "dark", 42, 570, 200, 70, "#999999", "(42,592)"),
    ("C30", "031-rank-full", "visual-spec §1 rank.title.ink", "dark", 380, 180, 320, 60, "#592D00", "大标题"),
]


def run_cases(lines):
    lines.append("=" * 108)
    lines.append("检查1：按规范文档自己声称的坐标重采样（容差 RGB 最大差 <=4）")
    lines.append(f"{'ID':<4}{'页面':<22}{'文档出处':<28}{'框':<20}{'声称':<10}{'实测':<10}{'ΔRGB':>5}{'ΔE':>6}  判定")
    npass = nfail = 0
    rows = []
    for cid, page, ref, mode, x, y, w, h, claim, note in CASES:
        if mode == "mode":
            m, _ = box_mode(page, x, y, w, h)
            got = hexs(m)
        else:
            got = hexs(box_dark(page, x, y, w, h))
        d, de = delta(got, claim)
        ok = d <= 4
        npass += ok
        nfail += (not ok)
        lines.append(f"{cid:<4}{page:<22}{ref:<28}{f'({x},{y},{w},{h})':<20}{claim:<10}{got:<10}{d:>5}{de:>6.1f}  {'通过' if ok else '不通过'}")
        rows.append((cid, page, ref, mode, (x, y, w, h), claim, got, d, ok, note))
    lines.append(f"\n小计：通过 {npass} / 不通过 {nfail} / 合计 {len(CASES)}")
    return rows


def run_swatches(lines):
    lines.append("\n" + "=" * 108)
    lines.append("检查1b：阅读器设置 025 的 7 个主题色板（visual-spec §1.1 「与资源 token_reader_* 完全对应」）")
    lines.append("色板 bounds 依据 reader-spec §4「rv_theme 7 item [148,1578]…[1036,1661]，item 84×83，步距 134」")
    claims = [
        ("#F6F6F6", "token_reader_standard_bg_white=#FFF6F6F6"),
        ("#E8E3CE", "token_reader_standard_bg_yellow=#FFE8E3CE（默认）"),
        ("#E4F0D8", "#FFE4F0D8"),
        ("#D8E4F0", "#FFD8E4F0"),
        ("#0E0E0E", "#FF0E0E0E"),
        ("#1A1A1A", "visual-spec 标注 pure/clear 系≈#1C1B23；reader-spec 标 夜间2"),
        ("#262626", "#FF262626"),
    ]
    for k in range(7):
        cx = 148 + 134 * k + 42
        cy = 1578 + 41
        crop = img("025-reader-settings").crop((cx - 10, cy - 10, cx + 10, cy + 10))
        c, cnt = Counter(crop.getdata()).most_common(1)[0]
        got = hexs(c)
        claim = claims[k][0]
        d, de = delta(got, claim)
        lines.append(f"  色板{k+1} 圆心({cx},{cy}) 声称 {claim} 实测 {got}（众数占 {cnt/400:.0%}）ΔRGB={d} ΔE={de:.1f} -> {'通过' if d<=4 else '不通过'}  [{claims[k][1]}]")
    lines.append("  注：色板 6 的实测值 #1A1A1A 与资源最接近的是 pure.black=#1C1B23（ΔRGB=9）与 dark.black=#1F1F1F（ΔRGB=5），")
    lines.append("      二者都超出容差；「完全对应」不成立，且 5/6/7 号的语义（C 组：黑/pure-clear/light；E 组：夜间1/2/3）两文档冲突。")


def run_grids(lines):
    lines.append("\n" + "=" * 108)
    lines.append("检查6：颜色反例 —— 「bg.card=#FFFFFF 适用于榜单卡」与「页面底 #F6F6F6/#FFFFFF」是否成立")
    for page, label, x0, y0, x1, y1 in [
        ("010-home-recommend", "榜单卡区域", 31, 284, 1049, 1335),
        ("017-search-entry", "搜索入口整页", 0, 280, 1080, 1900),
        ("015-tab-mine", "我的页顶部", 0, 63, 1080, 1200),
    ]:
        lines.append(f"\n[{page} · {label}] 9 点采样 + 区域内众数")
        for gy in range(3):
            row = []
            for gx in range(3):
                x = x0 + (x1 - x0) * (gx + 1) // 4
                y = y0 + (y1 - y0) * (gy + 1) // 4
                row.append(f"({x},{y})={hexs(px(page, x, y))}")
            lines.append("   " + "  ".join(row))
        crop = img(page).crop((x0, y0, x1, y1))
        top = Counter(crop.getdata()).most_common(4)
        lines.append("   区域众数: " + ", ".join(f"{hexs(c)}×{n}" for c, n in top))


def find_edge(page, y, x_from, x_to, step=1):
    """返回从 x_from 到 x_to 的亮度 + 色值序列（用于找卡片边界/阴影渐变）。"""
    out = []
    for x in range(x_from, x_to, step):
        c = px(page, x, y)
        lum = 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
        out.append((x, hexs(c), round(lum, 1)))
    return out


def run_shadow(lines):
    lines.append("\n" + "=" * 108)
    lines.append("检查6b：「全局不使用明显投影」反例扫描（在组件边界外逐像素看是否有 2px+ 的暗带）")
    scans = [
        ("010-home-recommend", "悬浮球左缘 x=933, y=2184", 2184, 900, 945),
        ("010-home-recommend", "榜单卡左缘 x=31, y=800", 800, 10, 45),
        ("019-search-results", "结果卡左缘 x=31, y=800", 800, 10, 45),
        ("020-search-empty", "空态按钮左缘 x=393, y=585", 585, 370, 405),
        ("023-reader-menu", "TTS 钮左缘 x=891, y=1947", 1947, 860, 900),
        ("014-tab-bookshelf", "「去书城找书」左缘 x=568, y=780", 780, 545, 580),
    ]
    for page, label, y, x0, x1 in scans:
        seq = find_edge(page, y, x0, x1)
        lum = [s[2] for s in seq]
        base = lum[0]
        minp = min(lum)
        # 暗带：比两侧基准更低且宽度>=2
        band = sum(1 for v in lum if v < base - 2)
        lines.append(f"\n[{page}] {label} 基准亮度={base:.0f} 最低={minp:.0f} 低于基准>2 的像素数={band}")
        lines.append("   " + " ".join(f"{x}:{h}/{l}" for x, h, l in seq[::2]))
    lines.append("\n判读规则：若边界外出现「基准 → 更暗(2~8px) → 组件色」的连续过渡，即为投影/描边；")
    lines.append("          若只是「基准 → 组件色」跳变（无中间暗带），则无投影。")


def run_consistency(lines):
    lines.append("\n" + "=" * 108)
    lines.append("检查7：跨页面相同组件一致性")
    lines.append("\n[7a] 底部主 Tab 栏：底色采样 (540,2350) + 栏顶边界行（从上往下扫描 y 2260..2320 的首个色变）")
    for page in ["010-home-recommend", "012-channel-novel", "014-tab-bookshelf", "015-tab-mine",
                 "019-search-results", "031-rank-full", "033-search-history", "034-mine-scrolled2"]:
        c = px(page, 540, 2350)
        # 找栏顶边界：以 y=2350 的颜色为栏底色，向上找第一行颜色明显不同
        barbg = c
        top = None
        for y in range(2260, 2360):
            cc = px(page, 540, y)
            if max(abs(cc[i] - barbg[i]) for i in range(3)) > 6:
                top = y
                break
        lines.append(f"  {page:<24} (540,2350)={hexs(c)}  栏顶≈{top}  → 栏高≈{2400-top if top else '?'}px")
    lines.append("\n[7b] 首页顶部搜索条 (010) 与 我的页搜索条 (015)：沿 y 扫描白色条带的上下边界")
    for page, x in [("010-home-recommend", 400), ("015-tab-mine", 400)]:
        ys = []
        for y in range(63, 200):
            c = px(page, x, y)
            if min(c) > 250:
                ys.append(y)
        lines.append(f"  {page:<24} x={x} 白色像素 y 范围={min(ys) if ys else None}..{max(ys) if ys else None} 高度={max(ys)-min(ys)+1 if ys else 0}px")
    lines.append("\n[7c] 双列 feed 卡宽一致性：在卡片书名行扫描白色跑道宽度（左卡）")
    for page, y in [("010-home-recommend", 2100), ("012-channel-novel", 900), ("014-tab-bookshelf", 1100),
                    ("016-mine-scrolled", 1400), ("034-mine-scrolled2", 1400)]:
        im = img(page)
        w = im.width
        row = [px(page, x, y) for x in range(w)]
        # 找接近纯白(>=250)的连续段
        runs, start = [], None
        for i, c in enumerate(row):
            white = min(c) >= 248
            if white and start is None:
                start = i
            elif not white and start is not None:
                runs.append((start, i - 1)); start = None
        if start is not None:
            runs.append((start, w - 1))
        runs = [r for r in runs if r[1] - r[0] > 60]
        lines.append(f"  {page:<24} y={y} 白色段={runs}")

    lines.append("\n[7d] 页面底色（同类页应一致）")
    for page in ["010-home-recommend", "014-tab-bookshelf", "015-tab-mine", "016-mine-scrolled",
                 "017-search-entry", "019-search-results", "020-search-empty", "029-home-before-nav",
                 "030-home-after-return", "033-search-history", "034-mine-scrolled2"]:
        pts = [(10, 400), (10, 1000), (1070, 1200), (540, 1500)]
        vals = " ".join(f"{p}={hexs(px(page, *p))}" for p in pts)
        lines.append(f"  {page:<24} {vals}")


def run_state_pngs(lines):
    lines.append("\n" + "=" * 108)
    lines.append("检查5：research/runtime 下未登记 PNG（37 个）的快照特征 —— 是否存在夜间/字体缩放证据")
    rt = os.path.join(ROOT, "research", "runtime")
    for name in sorted(os.listdir(rt)):
        if not name.lower().endswith(".png"):
            continue
        p = os.path.join(rt, name)
        im = Image.open(p).convert("RGB")
        w, h = im.size
        # 主色 + 平均亮度
        crop = im.crop((0, 0, w, h)).resize((54, 120))
        pts = list(crop.getdata())
        mean = sum(0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2] for c in pts) / len(pts)
        top = Counter(pts).most_common(1)[0]
        lines.append(f"  {name:<18} {w}x{h} 平均亮度={mean:6.1f} 主色={hexs(top[0])}({top[1]}/{len(pts)})")
    lines.append("  判读：平均亮度 < 80 视为深色/夜间候选；1080×2400 为同基线分辨率。")


def main():
    lines = [f"Q3 视觉复核 · 取色/一致性实测 · 设备基线 1080x2400@420dpi (1dp=2.625px)", ""]
    rows = run_cases(lines)
    run_swatches(lines)
    run_grids(lines)
    run_shadow(lines)
    run_consistency(lines)
    run_state_pngs(lines)
    txt = "\n".join(lines)
    print(txt)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(txt + "\n")
    # 机器可读备份
    with open(os.path.join(ROOT, "issues", "_q3_colors.json"), "w", encoding="utf-8") as f:
        json.dump([{"id": r[0], "page": r[1], "ref": r[2], "box": r[4], "claim": r[5],
                    "measured": r[6], "dRGB": r[7], "pass": r[8], "note": r[9]} for r in rows],
                  f, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
