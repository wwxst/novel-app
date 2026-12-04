#!/usr/bin/env python3
"""Measure chapter-title / body-line ink bands from a reader screenshot (P1-07 evidence).

The reader page is paper-coloured (#E8E3CE beige) with near-black ink (#141000);
both the original frame and the replica frame use the same reference geometry
(1080x2400 @420dpi). Ink bands are detected as contiguous rows whose count of
"dark" pixels exceeds ``--min-pixels``.

Usage (from repo root, bundled/system python with Pillow):
  python implementation/android/tools/measure_chapter_title.py <png> [<png> ...]

Output per image (JSON lines):
  bands: [{top, bottom, height, pixels}], first_body, title
where ``first_body`` is the first band below ``--body-gap`` from the title band.
"""
import argparse
import json
import sys

from PIL import Image


def is_ink(pixel, threshold):
    r, g, b = pixel[0], pixel[1], pixel[2]
    return r < threshold and g < threshold and b < threshold


def measure(path, x0, x1, y0, y1, threshold, min_pixels, min_gap):
    image = Image.open(path).convert("RGB")
    width, height = image.size
    x1 = min(x1, width)
    y1 = min(y1, height)
    pixels = image.load()

    rows = []
    for y in range(y0, y1):
        count = 0
        for x in range(x0, x1, 2):
            if is_ink(pixels[x, y], threshold):
                count += 1
        rows.append((y, count))

    bands = []
    current = None
    for y, count in rows:
        if count >= min_pixels:
            if current is None:
                current = {"top": y, "bottom": y, "pixels": count}
            else:
                current["bottom"] = y
                current["pixels"] = max(current["pixels"], count)
        elif current is not None:
            bands.append(current)
            current = None
    if current is not None:
        bands.append(current)

    for band in bands:
        band["height"] = band["bottom"] - band["top"] + 1

    title = bands[0] if bands else None
    first_body = None
    if title is not None:
        for band in bands[1:]:
            if band["top"] - title["bottom"] >= min_gap:
                first_body = band
                break

    return {
        "path": path,
        "size": [width, height],
        "crop": [x0, x1, y0, y1],
        "threshold": threshold,
        "bands": bands,
        "title": title,
        "first_body": first_body,
        "title_to_body_gap_px": (
            first_body["top"] - title["bottom"] if title and first_body else None
        ),
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("images", nargs="+")
    parser.add_argument("--x0", type=int, default=40)
    parser.add_argument("--x1", type=int, default=1040)
    parser.add_argument("--y0", type=int, default=110)
    parser.add_argument("--y1", type=int, default=2350)
    parser.add_argument("--threshold", type=int, default=140)
    parser.add_argument("--min-pixels", type=int, default=4)
    parser.add_argument("--min-gap", type=int, default=20)
    args = parser.parse_args()

    for path in args.images:
        result = measure(
            path,
            args.x0,
            args.x1,
            args.y0,
            args.y1,
            args.threshold,
            args.min_pixels,
            args.min_gap,
        )
        print(json.dumps(result, ensure_ascii=False))


if __name__ == "__main__":
    sys.exit(main())
