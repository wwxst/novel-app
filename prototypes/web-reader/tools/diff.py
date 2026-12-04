#!/usr/bin/env python3
"""
像素级 diff + 版面几何对比（Python + Pillow + numpy）。

对比对象：
  A = Android 端已采集的阅读器截图  runtime/run-20261123-192457/screen.png（1080×2400）
  B = Web 原型截图                  prototypes/web-reader/screen.png（1080×2400）

做三件事：
  1. 用同一套「背景色 + 墨迹带检测」算法分别量 A / B 的行带、行 pitch、左右墨迹边界、
     首行 ink 顶偏移 —— 这是"分页/排版精度"的几何证据（不受字体形状影响）；
  2. 逐像素 diff（max channel diff > 8 记 changed），给出总百分比、分区域百分比、
     逐行 changed 热区、以及"允许整体平移后"的最小 changed（区分「版面错位」与「字形差异」）；
  3. 输出热力图 out/diff.png 与结构化结果 out/diff.json。

用法：python tools/diff.py
"""
from __future__ import annotations

import json
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent                     # prototypes/web-reader
REPO = ROOT.parents[1]                 # 仓库根
ANDROID = REPO / "runtime" / "run-20261123-192457" / "screen.png"
OUT = ROOT / "out"
OUT.mkdir(exist_ok=True)

THRESHOLD = 8        # max channel diff > 8 视为「变了」（与常见 changed_gt8 口径一致）
LUMA_THR = 90        # 墨迹判定：|luma - bg_luma| > 90（同 reader-spec 的测量脚本）
MIN_INK = 3          # 一行至少 3 个墨迹像素才算行带开始


# --------------------------------------------------------------------------- 基础工具
def load(path: Path) -> np.ndarray:
    img = Image.open(path).convert("RGB")
    return np.asarray(img, dtype=np.int16)


def luma(arr: np.ndarray) -> np.ndarray:
    return 0.299 * arr[..., 0] + 0.587 * arr[..., 1] + 0.114 * arr[..., 2]


def bg_color(arr: np.ndarray) -> tuple[int, int, int]:
    """背景色 = 全图众数颜色。"""
    flat = arr.reshape(-1, 3).astype(np.int32)
    packed = (flat[:, 0] << 16) | (flat[:, 1] << 8) | flat[:, 2]
    vals, counts = np.unique(packed, return_counts=True)
    v = int(vals[counts.argmax()])
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def bands(arr: np.ndarray, bg: tuple[int, int, int], y_from: int = 0, y_to: int | None = None,
          x_from: int = 0, x_to: int | None = None) -> list[dict]:
    """墨迹行带检测：返回 [{top,bottom,height,inkLeft,inkRight,inkPx}]（绝对坐标）。"""
    h, w = arr.shape[:2]
    y_to = h if y_to is None else min(y_to, h)
    x_to = w if x_to is None else min(x_to, w)
    sub = arr[y_from:y_to, x_from:x_to]
    bg_l = float(luma(np.array(bg, dtype=np.int16)[None, :])[0])
    ink = np.abs(luma(sub) - bg_l) > LUMA_THR
    row_ink = ink.sum(axis=1)
    has = row_ink >= MIN_INK
    out: list[dict] = []
    i = 0
    n = len(has)
    while i < n:
        if not has[i]:
            i += 1
            continue
        j = i
        while j + 1 < n and has[j + 1]:
            j += 1
        seg = ink[i:j + 1]
        cols = np.where(seg.any(axis=0))[0]
        out.append({
            "top": int(i + y_from),
            "bottom": int(j + y_from),
            "height": int(j - i + 1),
            "inkLeft": int(cols[0] + x_from) if len(cols) else None,
            "inkRight": int(cols[-1] + x_from) if len(cols) else None,
            "inkPx": int(seg.sum()),
        })
        i = j + 1
    return out


def band_geometry(bs: list[dict]) -> dict:
    tops = [b["top"] for b in bs]
    diffs = [tops[i + 1] - tops[i] for i in range(len(tops) - 1)]
    lefts = [b["inkLeft"] for b in bs if b["inkLeft"] is not None]
    rights = [b["inkRight"] for b in bs if b["inkRight"] is not None]
    return {
        "bandCount": len(bs),
        "tops": tops,
        "heights": [b["height"] for b in bs],
        "pitchDiffs": diffs,
        "inkLeft": lefts,
        "inkRightMax": max(rights) if rights else None,
        "inkLeftMin": min(lefts) if lefts else None,
        "inkLeftMax": max(lefts) if lefts else None,
        "indentApprox": (max(lefts) - min(lefts)) if lefts else None,
    }


# --------------------------------------------------------------------------- diff
def changed_mask(a: np.ndarray, b: np.ndarray) -> np.ndarray:
    d = np.abs(a - b).max(axis=2)
    return d > THRESHOLD


def pct(mask: np.ndarray) -> float:
    return round(float(mask.mean()) * 100.0, 4)


def region_pcts(mask: np.ndarray, regions: dict[str, tuple[int, int]]) -> dict:
    return {name: pct(mask[y0:y1, :]) for name, (y0, y1) in regions.items()}


def row_profile(mask: np.ndarray, min_frac: float = 0.02) -> list[dict]:
    """逐行 changed 占比，返回连续"热点"行段。"""
    frac = mask.mean(axis=1)
    hot = frac > min_frac
    out = []
    i, n = 0, len(hot)
    while i < n:
        if not hot[i]:
            i += 1
            continue
        j = i
        while j + 1 < n and hot[j + 1]:
            j += 1
        out.append({"y0": int(i), "y1": int(j), "peakPct": round(float(frac[i:j + 1].max()) * 100, 2),
                    "meanPct": round(float(frac[i:j + 1].mean()) * 100, 2)})
        i = j + 1
    out.sort(key=lambda r: -r["meanPct"] * (r["y1"] - r["y0"]))
    return out[:12]


def _shifted_changed_pct(a: np.ndarray, b: np.ndarray, y0: int, y1: int, dy: int, dx: int) -> float:
    """把 B 整体平移 (dy,dx) 后，与 A 在 [y0,y1) 段内的 changed 百分比。"""
    h, w = a.shape[:2]
    sy0, sy1 = max(0, y0 + dy), min(h, y1 + dy)
    if sy1 - sy0 < 100:
        return 100.0
    if dx >= 0:
        ax0, ax1 = 0, w - dx
        bx0, bx1 = dx, w
    else:
        ax0, ax1 = -dx, w
        bx0, bx1 = 0, w + dx
    ay = a[sy0:sy1, ax0:ax1]
    by = b[sy0 - dy:sy1 - dy, bx0:bx1]
    return pct(changed_mask(ay, by))


def best_shift(a: np.ndarray, b: np.ndarray, y0: int, y1: int) -> dict:
    """粗搜 dy（步长 2）→ 围绕最优点细搜 (dy,dx)（步长 1），返回最小 changed 位置。"""
    base = _shifted_changed_pct(a, b, y0, y1, 0, 0)
    best = {"dy": 0, "dx": 0, "changedPct": base}
    coarse = []
    for dy in range(-90, 91, 2):
        c = _shifted_changed_pct(a, b, y0, y1, dy, 0)
        coarse.append((c, dy))
    coarse.sort()
    for _, dy0 in coarse[:3]:
        for dy in range(dy0 - 2, dy0 + 3):
            for dx in range(-8, 9, 2):
                c = _shifted_changed_pct(a, b, y0, y1, dy, dx)
                if c < best["changedPct"]:
                    best = {"dy": int(dy), "dx": int(dx), "changedPct": c}
    for dy in range(best["dy"] - 1, best["dy"] + 2):
        for dx in range(best["dx"] - 1, best["dx"] + 2):
            c = _shifted_changed_pct(a, b, y0, y1, dy, dx)
            if c < best["changedPct"]:
                best = {"dy": int(dy), "dx": int(dx), "changedPct": c}
    return best


def save_heatmap(a: np.ndarray, mask: np.ndarray, path: Path) -> None:
    base = (luma(a) * 0.35 + 255 * 0.65).astype(np.uint8)       # 淡化原图
    rgb = np.stack([base, base, base], axis=2)
    rgb[mask] = [220, 0, 0]
    Image.fromarray(rgb).save(path)


def save_side_by_side(a: np.ndarray, b: np.ndarray, path: Path, scale: float = 0.5) -> None:
    ia = Image.fromarray(a.astype(np.uint8))
    ib = Image.fromarray(b.astype(np.uint8))
    w, h = ia.size
    iw, ih = int(w * scale), int(h * scale)
    canvas = Image.new("RGB", (iw * 2 + 8, ih), (128, 128, 128))
    canvas.paste(ia.resize((iw, ih), Image.LANCZOS), (0, 0))
    canvas.paste(ib.resize((iw, ih), Image.LANCZOS), (iw + 8, 0))
    canvas.save(path)


def ink_disagreement(a: np.ndarray, b: np.ndarray, y0: int, y1: int, thr: float = 160.0) -> dict:
    """区分「结构性差异」（一边有墨、另一边没有）与「光栅化差异」（两边都有墨但灰度不同）。"""
    ia = luma(a[y0:y1]) < thr
    ib = luma(b[y0:y1]) < thr
    both = int((ia & ib).sum())
    only_a = int((ia & ~ib).sum())
    only_b = int((ib & ~ia).sum())
    union = both + only_a + only_b
    changed = changed_mask(a[y0:y1], b[y0:y1])
    total = ia.size
    return {
        "bothInkPctOfRegion": round(both / total * 100, 3),
        "onlyAndroidInkPctOfRegion": round(only_a / total * 100, 3),
        "onlyWebInkPctOfRegion": round(only_b / total * 100, 3),
        "inkUnionPx": union,
        "changedPctOfInkUnion": round(float((changed & (ia | ib)).sum()) / max(union, 1) * 100, 2),
        "changedPctOfRegion": round(float(changed.mean()) * 100, 3),
    }


# --------------------------------------------------------------------------- 主流程
def main() -> None:
    measure = json.loads((OUT / "measure.json").read_text(encoding="utf-8"))
    spec = measure["spec"]
    top_inset = spec["topInsetPx"]
    bottom_inset = spec["bottomInsetPx"]
    content_bottom = 2400 - bottom_inset
    title_block = spec["titleBlockHeightPx"]

    android = load(ANDROID)
    a_bg = bg_color(android)
    a_h, a_w = android.shape[:2]

    regions = {
        "topBar_0_116": (0, top_inset),
        "title_116_319": (top_inset, top_inset + title_block),
        "body_319_2303": (top_inset + title_block, content_bottom),
        "footer_2303_2400": (content_bottom, 2400),
        "bodyAll_116_2303": (top_inset, content_bottom),
    }

    # Android 行带：正文区（顶栏下沿 ~ 底栏上沿）
    a_body_bands = bands(android, a_bg, top_inset, content_bottom)
    a_geo = band_geometry(a_body_bands)

    results = {
        "android": {
            "path": str(ANDROID.relative_to(REPO)),
            "size": [a_w, a_h],
            "bg": "#%02X%02X%02X" % a_bg,
            "bodyBands": a_body_bands,
            "geometry": a_geo,
            "allBands": bands(android, a_bg),
        },
        "web": {},
        "spec": spec,
        "regions": {k: list(v) for k, v in regions.items()},
        "threshold": THRESHOLD,
    }

    for name in ["screen.png", "screen-title-replica.png", "screen-nochrome.png", "screen-calibrated.png"]:
        p = ROOT / name
        if not p.exists():
            continue
        web = load(p)
        w_bg = bg_color(web)
        w_body_bands = bands(web, w_bg, top_inset, content_bottom)
        mask = changed_mask(android, web)
        entry = {
            "path": name,
            "size": list(web.shape[1::-1]),
            "bg": "#%02X%02X%02X" % w_bg,
            "bodyBands": w_body_bands,
            "geometry": band_geometry(w_body_bands),
            "changedPct": pct(mask),
            "changedPctByRegion": region_pcts(mask, regions),
            "hotRowRanges": row_profile(mask),
            "bestShiftInBody": best_shift(android, web, top_inset + title_block, content_bottom),
            "inkDisagreementInBody": ink_disagreement(android, web, top_inset + title_block, content_bottom),
        }
        results["web"][name] = entry
        if name == "screen.png":
            save_heatmap(android, mask, OUT / "diff.png")
        if name == "screen-calibrated.png":
            save_heatmap(android, mask, OUT / "diff-calibrated.png")
            save_side_by_side(android, web, OUT / "side-by-side.png")
            results["web"][name]["inkDisagreementInBodyWhole"] = ink_disagreement(android, web, top_inset, content_bottom)

    # ---- 几何对比（同一算法，A vs B） ----
    cmp = {}
    if "screen.png" in results["web"]:
        w_geo = results["web"]["screen.png"]["geometry"]
        cmp = {
            "androidBodyBandCount": a_geo["bandCount"],
            "webBodyBandCount": w_geo["bandCount"],
            "androidFirstInkTop": a_geo["tops"][0] if a_geo["tops"] else None,
            "webFirstInkTop": w_geo["tops"][0] if w_geo["tops"] else None,
            "androidPitchDiffs": a_geo["pitchDiffs"],
            "webPitchDiffs": w_geo["pitchDiffs"],
            "androidInkLeftMin": a_geo["inkLeftMin"],
            "webInkLeftMin": w_geo["inkLeftMin"],
            "androidIndentApprox": a_geo["indentApprox"],
            "webIndentApprox": w_geo["indentApprox"],
            "androidInkRightMax": a_geo["inkRightMax"],
            "webInkRightMax": w_geo["inkRightMax"],
        }
        results["geometryCompare"] = cmp

    # ---- 逐行墨迹带对照（Android vs 校准版），作为"分页精度"的直接证据 ----
    calib = results["web"].get("screen-calibrated.png")
    if calib:
        a_b = results["android"]["bodyBands"]
        w_b = calib["bodyBands"]
        table = []
        for i in range(max(len(a_b), len(w_b))):
            x = a_b[i] if i < len(a_b) else {}
            y = w_b[i] if i < len(w_b) else {}
            table.append({
                "i": i,
                "android": x,
                "web": y,
                "dTop": (y["top"] - x["top"]) if x and y else None,
                "dLeft": (y["inkLeft"] - x["inkLeft"]) if x and y else None,
                "dRight": (y["inkRight"] - x["inkRight"]) if x and y else None,
                "dHeight": (y["height"] - x["height"]) if x and y else None,
            })
        results["bandTable"] = table

    (OUT / "diff.json").write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")

    # ---- 控制台摘要 ----
    print(f"ANDROID {ANDROID.name} {a_w}x{a_h} bg={results['android']['bg']}")
    print(f"  body bands: {a_geo['bandCount']}  tops={a_geo['tops']}")
    print(f"  pitchDiffs={a_geo['pitchDiffs']}")
    print(f"  inkLeftMin={a_geo['inkLeftMin']} inkLeftMax={a_geo['inkLeftMax']} "
          f"indentApprox={a_geo['indentApprox']} inkRightMax={a_geo['inkRightMax']}")
    for name, e in results["web"].items():
        print(f"\nWEB {name} {e['size'][0]}x{e['size'][1]} bg={e['bg']}")
        g = e["geometry"]
        print(f"  body bands: {g['bandCount']} tops={g['tops']}")
        print(f"  pitchDiffs={g['pitchDiffs']}")
        print(f"  inkLeftMin={g['inkLeftMin']} inkLeftMax={g['inkLeftMax']} "
              f"indentApprox={g['indentApprox']} inkRightMax={g['inkRightMax']}")
        print(f"  changed>{THRESHOLD}: total={e['changedPct']}%  byRegion={e['changedPctByRegion']}")
        print(f"  bestShiftInBody: dy={e['bestShiftInBody']['dy']} dx={e['bestShiftInBody']['dx']} "
              f"-> {e['bestShiftInBody']['changedPct']}%")
        dis = e["inkDisagreementInBody"]
        print(f"  inkDisagreement(body): both={dis['bothInkPctOfRegion']}% "
              f"onlyAndroid={dis['onlyAndroidInkPctOfRegion']}% onlyWeb={dis['onlyWebInkPctOfRegion']}% "
              f"changed/inkUnion={dis['changedPctOfInkUnion']}%")
        print(f"  hotRowRanges(top3)={e['hotRowRanges'][:3]}")
    print("\nwrote out/diff.json, out/diff.png, out/diff-calibrated.png, out/side-by-side.png")


if __name__ == "__main__":
    main()
