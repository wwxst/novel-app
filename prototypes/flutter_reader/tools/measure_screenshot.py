"""对 Edge headless 截图做像素测量（Pillow）。

用法：python tools/measure_screenshot.py screenshots/web-page-2.png [--json out.json]
输出：尺寸、背景色、白色未覆盖区域、正文行带 / 行 pitch / 墨迹左右边界。
"""
import json
import sys
from collections import Counter
from pathlib import Path

from PIL import Image


def luma(px):
    return 0.299 * px[0] + 0.587 * px[1] + 0.114 * px[2]


def main() -> int:
    if len(sys.argv) < 2:
        print("usage: measure_screenshot.py <png> [--json out.json]")
        return 2
    path = Path(sys.argv[1])
    out_json = None
    if "--json" in sys.argv:
        out_json = Path(sys.argv[sys.argv.index("--json") + 1])

    img = Image.open(path).convert("RGB")
    width, height = img.size
    pixels = img.load()

    # 背景色：整图众数（页面底色占绝大多数）。
    counter = Counter(pixels[x, y] for y in range(0, height, 3) for x in range(0, width, 3))
    background = counter.most_common(1)[0][0]
    bg_luma = luma(background)

    # 非背景像素（含白边、文字）。
    def is_ink(x, y, threshold=40.0):
        return abs(luma(pixels[x, y]) - bg_luma) > threshold

    # 白色未覆盖区域（页面外的 body 背景）：接近纯白且整行都是。
    white_rows = []
    for y in range(height):
        row = [pixels[x, y] for x in range(0, width, 7)]
        if all(min(p) > 240 for p in row):
            white_rows.append(y)
    white_top = white_rows[0] if white_rows else None
    white_bottom = white_rows[-1] if white_rows else None

    # 正文区：跳过页眉/页脚，按 x 40%..90% 采样避免左侧页码干扰。
    body_top = int(height * 0.05)
    body_bottom = int(height * 0.95)

    def scan_bands(y0, y1, min_height=8):
        rows = []
        for y in range(y0, y1):
            count = sum(1 for x in range(int(width * 0.05), int(width * 0.98), 2) if is_ink(x, y))
            rows.append((y, count))
        out = []
        start = None
        for y, count in rows:
            if count > 2 and start is None:
                start = y
            elif count <= 2 and start is not None:
                out.append((start, y - 1))
                start = None
        if start is not None:
            out.append((start, rows[-1][0]))
        return [(a, b) for a, b in out if b - a >= min_height]

    ink_rows = []
    for y in range(body_top, body_bottom):
        count = sum(1 for x in range(int(width * 0.05), int(width * 0.98), 2) if is_ink(x, y))
        ink_rows.append((y, count))

    # 行带：连续 count>2 的 y 区间。
    bands = scan_bands(body_top, body_bottom)

    # 行 pitch：相邻 band 起点差，只保留 110..170px（target 138）。
    pitches = []
    for (a1, _), (a2, _) in zip(bands, bands[1:]):
        delta = a2 - a1
        if 100 <= delta <= 180:
            pitches.append(delta)

    # 每行墨迹左右边界。
    band_info = []
    for a, b in bands:
        xs = [x for y in range(a, b + 1) for x in range(0, width, 2) if is_ink(x, y)]
        if xs:
            band_info.append({"top": a, "bottom": b, "left": min(xs), "right": max(xs)})

    def bands_with_bounds(raw_bands):
        out = []
        for a, b in raw_bands:
            xs = [x for y in range(a, b + 1) for x in range(0, width, 2) if is_ink(x, y)]
            if xs:
                out.append({"top": a, "bottom": b, "left": min(xs), "right": max(xs)})
        return out

    top_bar = bands_with_bounds(scan_bands(0, int(height * 0.06), min_height=6))
    footer = bands_with_bounds(scan_bands(int(height * 0.95), height, min_height=6))

    paragraph_gaps = [b - a for (a, _), (b, _) in zip(bands, bands[1:]) if 170 <= b - a <= 210]

    result = {
        "file": str(path),
        "imageSize": [width, height],
        "background": "#%02X%02X%02X" % background,
        "whiteRows": {"top": white_top, "bottom": white_bottom},
        "bandCount": len(bands),
        "bands": band_info,
        "topBar": top_bar,
        "footer": footer,
        "inkBounds": {
            "left": min((band["left"] for band in band_info), default=None),
            "right": max((band["right"] for band in band_info), default=None),
            "top": band_info[0]["top"] if band_info else None,
            "bottom": band_info[-1]["bottom"] if band_info else None,
        },
        "pitchSamplesPx": pitches,
        "paragraphGapSamplesPx": paragraph_gaps,
        "pitchMedianPx": sorted(pitches)[len(pitches) // 2] if pitches else None,
        "pitchMeanPx": round(sum(pitches) / len(pitches), 3) if pitches else None,
    }
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if out_json:
        out_json.parent.mkdir(parents=True, exist_ok=True)
        out_json.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
