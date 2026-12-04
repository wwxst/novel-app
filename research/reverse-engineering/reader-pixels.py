# -*- coding: utf-8 -*-
"""Reader typography measurement from screenshots (E-group reader). No external network."""
import sys, json
from PIL import Image
import numpy as np

ROOT = r"D:\Develop\Projects\novel-app\research\screenshots\original"

def load(name):
    p = ROOT + "\\" + name + "\\screen.png"
    im = Image.open(p).convert("RGB")
    a = np.asarray(im).astype(np.int16)
    return p, im, a

def bg_color(a, y0, y1):
    # most common color in the region rows y0..y1, all columns except edges
    reg = a[y0:y1, 20:1060].reshape(-1,3)
    colors, counts = np.unique(reg, axis=0, return_counts=True)
    i = int(np.argmax(counts))
    return tuple(int(v) for v in colors[i]), int(counts[i]), int(reg.shape[0])

def hexs(c):
    return "#%02X%02X%02X" % c

def text_bands(a, bg, y0, y1, x0=20, x1=1060, thr=90):
    """Return bands of rows containing text pixels (luma diff from bg > thr)."""
    bgv = np.array(bg, dtype=np.int16)
    diff = np.abs(a[y0:y1, x0:x1] - bgv).sum(axis=2)
    mask = diff > thr
    rowsum = mask.sum(axis=1)
    bands = []
    inb = False
    for i, v in enumerate(rowsum):
        if v > 0 and not inb:
            start = i; inb = True
        elif v == 0 and inb:
            bands.append((y0+start, y0+i-1, i-start)); inb = False
    if inb:
        bands.append((y0+start, y0+y1-y0-1, y1-y0-start))
    return bands, rowsum, mask

def col_bounds(a, bg, y0, y1, thr=90):
    bgv = np.array(bg, dtype=np.int16)
    diff = np.abs(a[y0:y1, :] - bgv).sum(axis=2)
    mask = diff > thr
    cols = mask.sum(axis=0)
    xs = np.nonzero(cols > 0)[0]
    if len(xs) == 0:
        return None
    return int(xs[0]), int(xs[-1])

out = {}
for name in sys.argv[1:]:
    p, im, a = load(name)
    bg, cnt, tot = bg_color(a, 1300, 1500)
    out[name] = {"path": p, "size": im.size, "bg": hexs(bg), "bg_rgb": list(bg)}
    # reading page: content region between top bar (116) and bottom bar (2303)
    bands, rowsum, mask = text_bands(a, bg, 120, 2300)
    merged = []
    for b in bands:
        if merged and b[0] - merged[-1][1] <= 3:
            merged[-1] = (merged[-1][0], b[1], b[1]-merged[-1][0]+1)
        else:
            merged.append(list(b))
    # keep bands taller than 10px (glyph rows)
    text_bands_big = [b for b in merged if b[2] >= 10]
    out[name]["bands"] = text_bands_big
    # pitch between band starts (body lines)
    starts = [b[0] for b in text_bands_big]
    pitches = [starts[i+1]-starts[i] for i in range(len(starts)-1)]
    out[name]["starts"] = starts
    out[name]["pitches"] = pitches
    out[name]["col_bounds_full"] = col_bounds(a, bg, 120, 2300)
    # per-band column bounds (first 6 bands)
    pb = []
    for b in text_bands_big[:6]:
        pb.append({"band": b, "x": col_bounds(a, bg, b[0], b[1]+1)})
    out[name]["band_cols"] = pb
print(json.dumps(out, ensure_ascii=False, indent=1))
