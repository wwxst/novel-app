"""Q3 复核用的小工具：复现 C 组 measure_text.py 的墨迹/背景算法（本地副本，不改动原脚本）。"""
from statistics import median


def bg_of(im, x, y, w, h):
    pix = im.load()
    pts = []
    for xx in range(x, x + w, 4):
        pts.append(pix[xx, y][:3])
        pts.append(pix[xx, y + h - 1][:3])
    for yy in range(y, y + h, 4):
        pts.append(pix[x, yy][:3])
        pts.append(pix[x + w - 1, yy][:3])
    return (median(p[0] for p in pts), median(p[1] for p in pts), median(p[2] for p in pts))


def ink_bbox(im, x, y, w, h, thr=35):
    """返回 (minx,miny,maxx,maxy)；背景取框边界中位数，阈值 luma < bg - thr（同 measure_text.py）。"""
    pix = im.load()
    br, bg, bb = bg_of(im, x, y, w, h)
    bl = 0.2126 * br + 0.7152 * bg + 0.0722 * bb
    minx, miny, maxx, maxy = 10 ** 9, 10 ** 9, -1, -1
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            r, g, b = pix[xx, yy][:3]
            if 0.2126 * r + 0.7152 * g + 0.0722 * b < bl - thr:
                minx = min(minx, xx)
                maxx = max(maxx, xx)
                miny = min(miny, yy)
                maxy = max(maxy, yy)
    if maxx < 0:
        return None
    return minx, miny, maxx, maxy


def ink_color(im, x, y, w, h):
    """框内 luma 最低的像素（同 sample_colors.py 的 dark 口径）。"""
    pix = im.load()
    best, bc = 10 ** 9, None
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            c = pix[xx, yy][:3]
            l = 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
            if l < best:
                best, bc = l, c
    return bc
