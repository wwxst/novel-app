#!/usr/bin/env python
"""qa-replica comparison helper: crop / stack / measure original-vs-replica screenshots.

Usage:
  python comparison/tools/qa_compare.py points <img> x,y [x,y ...]
      print RGB + hex at sample points

  python comparison/tools/qa_compare.py stack <a.png> <b.png> <out.png> --crop x0 y0 x1 y1 [--scale 1]
      original crop on top, replica crop below, with a 24px label strip each

  python comparison/tools/qa_compare.py rowscan <img> [--x0 0 --x1 1080 --y0 0 --y1 2400 --th 10]
      print rows where the row-mean colour jumps vs the previous row (structural boundaries)

  python comparison/tools/qa_compare.py colscan <img> [--x0 0 --x1 1080 --y0 0 --y1 2400 --th 10]
      print columns where the column-mean colour jumps (vertical margins / tab hot zones)

  python comparison/tools/qa_compare.py inkbbox <img> --crop x0 y0 x1 y1 [--bg 248,246,246] [--tol 40]
      ink bounding box inside a crop (text extent measurement), relative to the crop
"""
import sys
from PIL import Image, ImageDraw
import numpy as np


def load(p):
    return Image.open(p).convert('RGB')


def hx(px):
    return '#%02X%02X%02X' % (px[0], px[1], px[2])


def arg(opts, name, default=None, cast=str):
    if name in opts:
        return cast(opts[name])
    return default


def cmd_points(img, pts):
    im = load(img)
    for p in pts:
        x, y = [int(v) for v in p.split(',')]
        px = im.getpixel((x, y))
        print(f'{x},{y}\t{hx(px)}')


def cmd_stack(a, b, out, opts):
    x0, y0, x1, y1 = [int(v) for v in opts['crop'].split(',')] if 'crop' in opts and isinstance(opts['crop'], str) else [int(v) for v in opts['crop']]
    scale = float(arg(opts, 'scale', '1'))
    ia, ib = load(a).crop((x0, y0, x1, y1)), load(b).crop((x0, y0, x1, y1))
    w = int(ia.width * scale)
    h = int(ia.height * scale)
    ia = ia.resize((w, h))
    ib = ib.resize((w, h))
    strip = 26
    canvas = Image.new('RGB', (w, h * 2 + strip * 2), (25, 25, 25))
    d = ImageDraw.Draw(canvas)
    d.text((6, 6), 'ORIGINAL  ' + a, fill=(255, 220, 80))
    canvas.paste(ia, (0, strip))
    d.text((6, strip + h + 6), 'REPLICA   ' + b, fill=(120, 255, 120))
    canvas.paste(ib, (0, strip + h + strip))
    canvas.save(out)
    print(f'wrote {out} {canvas.width}x{canvas.height}')


def _scan(arr, axis, th):
    # mean colour per row (axis=0) or per column (axis=1)
    prof = arr.mean(axis=axis)
    jumps = []
    for i in range(1, len(prof)):
        d = float(np.abs(prof[i] - prof[i - 1]).max())
        if d >= th:
            jumps.append((i, round(d, 1)))
    return jumps


def cmd_rowscan(img, opts):
    im = load(img)
    x0, x1 = int(arg(opts, 'x0', '0')), int(arg(opts, 'x1', str(im.width)))
    y0, y1 = int(arg(opts, 'y0', '0')), int(arg(opts, 'y1', str(im.height)))
    th = float(arg(opts, 'th', '10'))
    arr = np.asarray(im.crop((x0, y0, x1, y1)), dtype=np.float32)
    for i, d in _scan(arr, 1, th):
        mean = arr[i].mean(axis=0).astype(int)
        print(f'y={y0 + i}\tdelta={d}\tmean={hx(mean)}')


def cmd_colscan(img, opts):
    im = load(img)
    x0, x1 = int(arg(opts, 'x0', '0')), int(arg(opts, 'x1', str(im.width)))
    y0, y1 = int(arg(opts, 'y0', '0')), int(arg(opts, 'y1', str(im.height)))
    th = float(arg(opts, 'th', '10'))
    arr = np.asarray(im.crop((x0, y0, x1, y1)), dtype=np.float32)
    for i, d in _scan(arr, 0, th):
        mean = arr[:, i].mean(axis=0).astype(int)
        print(f'x={x0 + i}\tdelta={d}\tmean={hx(mean)}')


def cmd_inkbbox(img, opts):
    im = load(img)
    x0, y0, x1, y1 = [int(v) for v in opts['crop']]
    crop = np.asarray(im.crop((x0, y0, x1, y1)).convert('L'), dtype=np.float32)
    bg = float(np.median(crop))
    tol = float(arg(opts, 'tol', '40'))
    mask = np.abs(crop - bg) > tol
    if not mask.any():
        print('no ink')
        return
    ys, xs = np.where(mask)
    print(f'crop=({x0},{y0},{x1},{y1}) bg_gray={bg:.0f} ink_px={len(xs)}')
    print(f'ink_bbox_in_crop=({xs.min()},{ys.min()},{xs.max()},{ys.max()}) '
          f'size=({xs.max() - xs.min() + 1}x{ys.max() - ys.min() + 1})')
    print(f'ink_bbox_absxy=({x0 + xs.min()},{y0 + ys.min()},{x0 + xs.max()},{y0 + ys.max()})')


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    cmd = argv[1]
    opts = {}
    rest = []
    i = 2
    while i < len(argv):
        if argv[i].startswith('--'):
            name = argv[i][2:]
            if name == 'crop':
                opts[name] = [argv[i + 1], argv[i + 2], argv[i + 3], argv[i + 4]]
                i += 5
                continue
            opts[name] = argv[i + 1]
            i += 2
        else:
            rest.append(argv[i])
            i += 1
    if cmd == 'points':
        cmd_points(rest[0], rest[1:])
    elif cmd == 'stack':
        cmd_stack(rest[0], rest[1], rest[2], opts)
    elif cmd == 'rowscan':
        cmd_rowscan(rest[0], opts)
    elif cmd == 'colscan':
        cmd_colscan(rest[0], opts)
    elif cmd == 'inkbbox':
        cmd_inkbbox(rest[0], opts)
    else:
        print(__doc__)
        return 2
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
