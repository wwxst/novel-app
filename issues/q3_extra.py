"""Q3 复核 · 补充取证：原稿中散落的定向验证统一收进本脚本，保证每条报告数值可一键复现。
覆盖：012/015/019/020/021/023/024/025/026/028/031 的疑点 + 底栏分割线 + 选中胶囊 + 关键词高亮。
只读；只写 issues/。用法: python issues/q3_extra.py
"""
import os
from collections import Counter

from PIL import Image

ROOT = r"D:\Develop\Projects\novel-app"
SHOT = os.path.join(ROOT, "research", "screenshots", "original")
OUT = os.path.join(ROOT, "issues", "_q3_extra.txt")
_c = {}


def im(p):
    if p not in _c:
        _c[p] = Image.open(os.path.join(SHOT, p, "screen.png")).convert("RGB")
    return _c[p]


def hx(c):
    return "#%02X%02X%02X" % tuple(c[:3])


def lum(c):
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def mode(p, x, y, w, h):
    return hx(Counter(im(p).crop((x, y, x + w, y + h)).getdata()).most_common(1)[0][0])


def region(p, x0, y0, x1, y1):
    return list(im(p).crop((x0, y0, x1, y1)).getdata())


def count_near(pxs, target, tol):
    t = target if isinstance(target, tuple) else tuple(int(target[i:i + 2], 16) for i in (1, 3, 5))
    return sum(1 for c in pxs if all(abs(c[i] - t[i]) <= tol for i in range(3)))


lines = ["Q3 补充取证（每条均可由本脚本复现）", ""]


def sec(t):
    lines.append("\n" + "=" * 100)
    lines.append(t)


# E1 012 频道页 §3 三个采样点
sec("[E1] 02-channel-novel §3：(6,400) 页底 / (300,1500) 卡底 / (100,324) chip 底")
lines.append(f"  页底 (6,400,6,40) mode         = {mode('012-channel-novel', 6, 400, 6, 40)}")
lines.append(f"  卡底 (300,1500,40,40) mode     = {mode('012-channel-novel', 300, 1500, 40, 40)}  ← 落在书封插画上")
lines.append(f"  chip (100,324,40,20) mode      = {mode('012-channel-novel', 100, 324, 40, 20)}")
lines.append(f"  chip 区 (60,284,120,80) top3   = {[(hx(k),v) for k,v in Counter(region('012-channel-novel',60,284,180,364)).most_common(3)]}")

# E2 015 我的页 §3
sec("[E2] 05-tab-mine §3：页面底 (540,1200) / (10,1200)")
lines.append(f"  (540,1200,30,30) mode = {mode('015-tab-mine', 540, 1200, 30, 30)}")
lines.append(f"  (10,1200,6,40)   mode = {mode('015-tab-mine', 10, 1200, 6, 40)}")
lines.append(f"  对比 colors.json 015 page_bg 采样 (540,400,30,30) = {mode('015-tab-mine', 540, 400, 30, 30)} ← 落在登录区/白卡")
lines.append(f"  我的页搜索条实测：白带 x=52..806 / y=72..170（见 q3_consistency [7b]）")

# E3 017 §1 卡底色
sec("[E3] 06-search §1：017 左卡 #FBF0E6 / 右卡 #F3EEF9")
lines.append(f"  左卡 40x40@(300,900) mode = {mode('017-search-entry',300,900,40,40)}；单点 (300,900)={hx(im('017-search-entry').getpixel((300,900)))}（前三名行高亮带）")
lines.append(f"  左卡 大区(60,1200,500,600) top3 = {[(hx(k),v) for k,v in Counter(region('017-search-entry',60,1200,560,1800)).most_common(3)]}")
lines.append(f"  右卡 大区(700,400,380,600) mode = {mode('017-search-entry',700,400,380,600)}")
lines.append("  → 左卡主体 ≈#FFF8F5（暖白），#FBF0E6 只出现在 1–3 名高亮带；右卡主体 #F8F6FB（淡紫白）")

# E4 019 关键词高亮
sec("[E4] 06-search §3「关键词高亮 #FA6725」")
pxs = region("019-search-results", 0, 180, 1080, 900)
lines.append(f"  019 y180–900 内 #FA6725(±8) 像素数 = {count_near(pxs, (0xFA,0x67,0x25), 8)}"
             f"；示例像素 (680,407)={hx(im('019-search-results').getpixel((680,407)))}")
lines.append(f"  colors.json 019 orange_highlight_ink 采样框 (690,290,60,50) mode = {mode('019-search-results',690,290,60,50)} ← 落在 Tab 行，未取到高亮")

# E5 023 进度条轨道
sec("[E5] 08-reader §2「进度轨道 #DAD6C1」与 colors.json 023 seekbar_track")
n = count_near(region("023-reader-menu", 174, 2089, 906, 2211), (0xDA,0xD6,0xC1), 4)
lines.append(f"  seek_bar 区 [174,2089][906,2210] 内 #DAD6C1(±4) 像素数 = {n}；存在行 y≈2123–2174")
lines.append(f"  colors.json 采样框 (400,2100,40,20) mode = {mode('023-reader-menu',400,2100,40,20)} ← 在轨道上方，未取到")

# E6 024 当前章高亮
sec("[E6] 08-reader §3「当前章文字 #CC8114」")
pxs = region("024-reader-catalog", 0, 600, 1080, 1000)
lines.append(f"  024 y600–1000 内 #CC8114(±6) 像素数 = {count_near(pxs, (0xCC,0x81,0x14), 6)}；示例 (163,750)={hx(im('024-reader-catalog').getpixel((163,750)))}")
lines.append(f"  colors.json 024 chapter_current_ink 采样框 (60,530,300,50) → 最暗 = "
             f"{hx(min(region('024-reader-catalog',60,530,360,580), key=lum))} ← 落在统计行，不是章名行（章名行 y≈737–795）")

# E7 025/026 选中胶囊
sec("[E7] 08-reader §4/§5「选中胶囊 白底 #FFFFFF」")
for p, box in [("025-reader-settings", (148, 1852, 1038, 1936)), ("026-reader-spacing", (0, 1769, 1080, 2400))]:
    pxs = region(p, *box)
    lines.append(f"  {p}: 纯白(>=252) 像素数={sum(1 for c in pxs if min(c)>=252)}  #FAF2DE(±3) 像素数={count_near(pxs,(0xFA,0xF2,0xDE),3)}")
lines.append(f"  025 翻页「覆盖」格 (380,1894)={hx(im('025-reader-settings').getpixel((380,1894)))} (412,1866)={hx(im('025-reader-settings').getpixel((412,1866)))}")
lines.append("  → 选中胶囊实际 = #FAF2DE（= token_reader_standard_card_yellow），全图无纯白像素")

# E8 020 按钮渐变
sec("[E8] 06-search §3「空态按钮 #FA6725 底」")
i = im("020-search-empty")
lines.append("  横向 y=545: " + " ".join(f"{x}:{hx(i.getpixel((x,545)))}" for x in (450, 500, 540, 580, 620, 660)))
lines.append("  竖向 x=540: " + " ".join(f"{y}:{hx(i.getpixel((540,y)))}" for y in (534, 560, 600, 636)))
lines.append("  → 品牌渐变按钮：左 #FE8546 → 右 #FA6B29；纯 #FA6725 只出现在最右端，非单色底")

# E9 021/028 详情页底色
sec("[E9] 07-book-detail §3「页面底 #E1DCC7（推断自带 5% 黑叠色）」")
for p in ("021-reader-coverpage", "028-detail-top"):
    lines.append(f"  {p}: (30,400)={hx(im(p).getpixel((30,400)))} (30,420)={hx(im(p).getpixel((30,420)))} (540,900)={hx(im(p).getpixel((540,900)))} (540,2100)={hx(im(p).getpixel((540,2100)))}")
lines.append(f"  028 大区众数 = {[(hx(k),v) for k,v in Counter(region('028-detail-top',0,300,1080,1500)).most_common(3)]}")
lines.append("  → 主体底色 #E8E3CE（=阅读器米黄）；#E0DBC6/#E1DCC7 仅出现在页面顶部 y<~850 的渐变带")

# E10 028 书封投影
sec("[E10] 07-book-detail §1「书封带轻微投影」")
lines.append("  028 封面左边缘 y=400: " + " ".join(f"{x}:{hx(im('028-detail-top').getpixel((x,400)))}" for x in range(352, 364)))
lines.append("  028 封面上边缘 x=540: " + " ".join(f"{y}:{hx(im('028-detail-top').getpixel((540,y)))}" for y in range(168, 178)))
lines.append("  → 背景 #E2DDC8 直接跳到封面 #02023C / #DFDAC5→#4D4651，无 2–8px 暗带（无投影）")

# E11 底栏分割线
sec("[E11] visual-spec §5「底部导航不要加分割线（截图无分割线）」")
for p, xs in [("010-home-recommend", (540, 200, 900)), ("014-tab-bookshelf", (540, 800, 1000))]:
    for x in xs:
        seq = [hx(im(p).getpixel((x, y))) for y in range(2280, 2287)]
        lines.append(f"  {p} x={x} y2280..2286: {seq}")
lines.append("  → 2283 行之后直接进入栏底色 #FAFAFA，无独立分割线/阴影带（014 x=60..160 的暗像素属视频/封面内容）")

# E12 031 侧栏选中/未选
sec("[E12] 09-rank-full §3「左侧栏选中 #000 / 未选 #999999；采样点 (42,458)/(42,592)」")
bands, start = [], None
for y in range(539, 1500):
    dark = sum(1 for x in range(20, 205, 2) if lum(im("031-rank-full").getpixel((x, y))) < 200)
    if dark > 1 and start is None:
        start = y
    elif dark <= 1 and start is not None:
        bands.append((start, y - 1)); start = None
lines.append(f"  x∈[20,205] 文本带 = {bands[:8]}")
for (a, b) in bands[:8]:
    pxs = region("031-rank-full", 20, a, 205, b + 1)
    lines.append(f"   y{a}-{b} 高={b-a+1}px 最暗={hx(min(pxs, key=lum))}")
lines.append("  → 第一个带（选中项）墨迹 #000000，其余 #969696（与 #999999 差 3，在容差内）")
lines.append(f"  colors.json 采样框 (42,460,200,70) 最暗 = {hx(min(region('031-rank-full',42,460,242,530), key=lum))} ← 位于顶部分类 Tab 行，非侧栏")
lines.append(f"  colors.json 采样框 (42,570,200,70) 最暗 = {hx(min(region('031-rank-full',42,570,242,640), key=lum))} ← 跨选中项与未选间隙")

# E13 图标：底部 Tab 是否纯文字（树证据）
sec("[E13] visual-spec §5「底部 Tab 纯文字，无图标」——UI 树节点类型统计")
import re
NODE = re.compile(r"^\s*(\S+) id=(\S*) b=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")
nodes = []
with open(os.path.join(ROOT, "research", "runtime", "ui-010-home-recommend.tree.txt"), encoding="utf-8", errors="replace") as f:
    for ln in f:
        m = NODE.match(ln)
        if m:
            nodes.append((m.group(1), m.group(2), tuple(int(m.group(i)) for i in (3, 4, 5, 6))))
tabnodes = [n for n in nodes if 2284 <= n[2][1] and n[2][3] <= 2401]
lines.append(f"  010 底栏区域(y>=2284) 节点数={len(tabnodes)}；类名分布={Counter(n[0] for n in tabnodes).most_common()}")
lines.append(f"  其中 ImageView/ImageViewCompat 数={sum(1 for n in tabnodes if 'Image' in n[0])}")

txt = "\n".join(lines)
print(txt)
with open(OUT, "w", encoding="utf-8") as f:
    f.write(txt + "\n")
