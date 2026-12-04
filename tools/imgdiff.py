#!/usr/bin/env python3
"""Image comparison helpers for original-vs-replica visual verification.

Commands:
  diff    <a.png> <b.png> <outdir>        pixel diff metrics + diff.png + overlay.png
  sheet   <out.png> <cols> <img...>       contact sheet of equally-sized images
  crop    <in.png> <x> <y> <w> <h> <out>  crop a region
  size    <img...>                        print dimensions and sha256

All comparisons assume the same reference profile (1080x2400 @420dpi) unless sizes differ,
in which case the smaller common top-left region is compared and the mismatch is reported.
"""
import sys
import hashlib
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont


def sha256(p):
    h = hashlib.sha256()
    with open(p, 'rb') as f:
        for chunk in iter(lambda: f.read(1 << 20), b''):
            h.update(chunk)
    return h.hexdigest()


def load(p):
    return Image.open(p).convert('RGB')


def cmd_size(paths):
    for p in paths:
        im = load(p)
        print(f'{p}\t{im.width}x{im.height}\tsha256={sha256(p)}')


def cmd_diff(a_path, b_path, outdir):
    a, b = load(a_path), load(b_path)
    outdir = Path(outdir)
    outdir.mkdir(parents=True, exist_ok=True)
    size_match = a.size == b.size
    w = min(a.width, b.width)
    h = min(a.height, b.height)
    a2, b2 = a.crop((0, 0, w, h)), b.crop((0, 0, w, h))

    diff = ImageChops.difference(a2, b2)
    diff.save(outdir / 'diff.png')

    # amplify diff for visibility
    amp = diff.point(lambda v: min(255, v * 4))
    amp.save(outdir / 'diff-x4.png')

    overlay = Image.blend(a2, b2, 0.5)
    overlay.save(outdir / 'overlay-50.png')

    # metrics
    import numpy as np
    arr = np.asarray(diff, dtype=np.uint8)
    gray = arr.max(axis=2)
    total = w * h
    changed = int((gray > 0).sum())
    changed_thresh = int((gray > 8).sum())
    mean_abs = float(arr.mean())
    bbox = diff.getbbox()

    # per-16px-row band summary for locating vertical drift
    band = 32
    rows = []
    for y0 in range(0, h, band):
        seg = gray[y0:y0 + band]
        rows.append((y0, int((seg > 8).sum())))
    hot = sorted(rows, key=lambda r: r[1], reverse=True)[:8]

    print(f'size_match={size_match} a={a.size} b={b.size} compared={w}x{h}')
    print(f'changed_px={changed} ({changed / total * 100:.2f}%) changed_gt8={changed_thresh} ({changed_thresh / total * 100:.2f}%)')
    print(f'mean_abs_diff={mean_abs:.3f} max_diff={int(gray.max())}')
    print(f'diff_bbox={bbox}')
    print('hottest_32px_rows(y, changed_px):', hot)
    print(f'artifacts: {outdir / "diff.png"} {outdir / "diff-x4.png"} {outdir / "overlay-50.png"}')
    return 0 if (size_match and changed_thresh == 0) else 1


def cmd_sheet(out, cols, paths):
    imgs = [load(p) for p in paths]
    w = max(i.width for i in imgs)
    h = max(i.height for i in imgs)
    cols = int(cols)
    rows = (len(imgs) + cols - 1) // cols
    scale = min(1.0, 540.0 / h)
    tw, th = int(w * scale), int(h * scale)
    sheet = Image.new('RGB', (cols * tw, rows * th), (30, 30, 30))
    for idx, im in enumerate(imgs):
        im2 = im.resize((tw, th))
        x = (idx % cols) * tw
        y = (idx // cols) * th
        sheet.paste(im2, (x, y))
        d = ImageDraw.Draw(sheet)
        label = Path(paths[idx]).parent.name
        d.rectangle([x, y, x + tw - 1, y + th - 1], outline=(255, 0, 0), width=2)
        d.text((x + 8, y + 8), label, fill=(255, 255, 0))
    sheet.save(out)
    print(f'wrote {out} ({sheet.width}x{sheet.height})')


def cmd_crop(p, x, y, w, h, out):
    im = load(p).crop((int(x), int(y), int(x) + int(w), int(y) + int(h)))
    im.save(out)
    print(f'wrote {out} {im.size}')


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    cmd = argv[1]
    if cmd == 'diff':
        return cmd_diff(*argv[2:5])
    if cmd == 'sheet':
        return cmd_sheet(argv[2], argv[3], argv[4:])
    if cmd == 'crop':
        return cmd_crop(*argv[2:7])
    if cmd == 'size':
        return cmd_size(argv[2:])
    print(__doc__)
    return 2


if __name__ == '__main__':
    sys.exit(main(sys.argv))
