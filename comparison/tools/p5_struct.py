#!/usr/bin/env python
"""P5 targeted structure probes (bands + x-extents + panel edges).

Usage: python comparison/tools/p5_struct.py > comparison/measurements/p5-struct.txt
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
O = ROOT / 'research' / 'screenshots' / 'original'
R = ROOT / 'research' / 'screenshots' / 'replica'
P = {
    'home_o': O / '010-home-recommend' / 'screen.png',
    'home_r': R / '012-home-final' / 'screen.png',
    'home_r2': R / '002-smoke-home' / 'screen.png',
    'detail_o': O / '028-detail-top' / 'screen.png',
    'detail_r': R / '013-detail' / 'screen.png',
    'reader_o': O / '022-reader-page' / 'screen.png',
    'reader_r': R / '014-reader' / 'screen.png',
    'menu_o': O / '023-reader-menu' / 'screen.png',
    'menu_r': R / '015-reader-menu' / 'screen.png',
    'shelf_o': O / '053-bookshelf-feed' / 'screen.png',
    'shelf_r': R / '101-shelf' / 'screen.png',
    'shelf014_o': O / '014-tab-bookshelf' / 'screen.png',
    'mine_o': O / '015-tab-mine' / 'screen.png',
    'mine_r': R / '102-mine' / 'screen.png',
    'search_o': O / '017-search-entry' / 'screen.png',
    'search_r': R / '103-search' / 'screen.png',
}


def load(key):
    return np.asarray(Image.open(P[key]).convert('RGB'), dtype=np.int32)


def luma(a):
    return (a[:, :, 0] * 299 + a[:, :, 1] * 587 + a[:, :, 2] * 114) / 1000.0


def hx(px):
    return '#%02X%02X%02X' % tuple(int(v) for v in px)


def bands_x(img, x0, x1, y0, y1, thresh, min_ink):
    g = luma(img[y0:y1, x0:x1])
    bg = np.median(g)
    ink = g < bg - thresh
    counts = ink.sum(axis=1)
    out, start = [], None
    for i, c in enumerate(counts):
        if c >= min_ink and start is None:
            start = i
        elif c < min_ink and start is not None:
            band = ink[start:i]
            xs = np.where(band.any(axis=0))[0]
            out.append((y0 + start, y0 + i - 1, int(x0 + xs.min()), int(x0 + xs.max())))
            start = None
    if start is not None:
        band = ink[start:]
        xs = np.where(band.any(axis=0))[0]
        out.append((y0 + start, y0 + len(counts) - 1, int(x0 + xs.min()), int(x0 + xs.max())))
    return bg, out


def panel_rows(img, x0, x1, y0, y1, ref, th=6):
    """rows whose mean differs from a reference colour by > th (abs max channel)"""
    prof = img[y0:y1, x0:x1].mean(axis=1)
    d = np.abs(prof - np.array(ref, dtype=float)).max(axis=1)
    hits = [(y0 + i, round(float(d[i]), 1), hx(prof[i])) for i in range(len(d)) if d[i] > th]
    return hits


def probe(tag, key, rois, points=()):
    img = load(key)
    print('\n### %s  (%s)' % (tag, P[key].relative_to(ROOT)))
    for name, (x0, y0, x1, y1, th, mi) in rois:
        bg, bs = bands_x(img, x0, x1, y0, y1, th, mi)
        print(' %-22s ROI=(%d,%d,%d,%d) bg_luma=%.0f bands=%d' % (name, x0, y0, x1, y1, bg, len(bs)))
        for b in bs:
            print('    y=%4d..%4d  x=%4d..%4d  h=%3d' % (b[0], b[1], b[2], b[3], b[1] - b[0] + 1))
    for name, (x, y) in points:
        print(' point %-18s (%d,%d) = %s' % (name, x, y, hx(img[y, x])))


def main():
    # HOME
    rois = [
        ('search+channel', (20, 40, 1060, 290, 12, 8)),
        ('rankcard+feed', (20, 290, 1060, 700, 20, 10)),
        ('bottom_tab', (20, 2290, 1060, 2400, 30, 8)),
    ]
    pts = [('page_bg', (6, 700)), ('top_bg', (540, 50)), ('searchbox', (500, 120)),
           ('tabbar_bg', (540, 2390)), ('tab_sel', (100, 2340)), ('tab_unsel', (400, 2340)),
           ('floatball', (990, 2180)), ('floatball2', (990, 2200))]
    probe('HOME ORIGINAL 010', 'home_o', rois, pts)
    probe('HOME REPLICA 012', 'home_r', rois, pts)

    # DETAIL
    rois = [
        ('top', (20, 0, 1060, 250, 12, 8)),
        ('cover', (150, 150, 930, 860, 30, 12)),
        ('title_metrics', (20, 860, 1060, 1300, 12, 8)),
        ('tabs_intro', (20, 1300, 1060, 1800, 12, 8)),
        ('bottom_btn', (20, 1800, 1060, 2400, 15, 8)),
    ]
    pts = [('bg', (540, 2000)), ('listen_pill', (975, 80)), ('tag_bg', (300, 1390)),
           ('more_link', (980, 1520))]
    probe('DETAIL ORIGINAL 028', 'detail_o', rois, pts)
    probe('DETAIL REPLICA 013', 'detail_r', rois, pts)

    # READER
    rois = [
        ('topbar', (40, 0, 800, 140, 12, 6)),
        ('body', (40, 140, 1040, 2260, 55, 6)),
        ('footer', (0, 2290, 1080, 2400, 20, 4)),
    ]
    pts = [('bg', (540, 1200)), ('ink', (200, 700)), ('footer_page', (100, 2350))]
    probe('READER ORIGINAL 022', 'reader_o', rois, pts)
    probe('READER REPLICA 014', 'reader_r', rois, pts)

    # READER MENU
    rois = [
        ('topbar', (20, 0, 1060, 200, 12, 6)),
        ('panel', (20, 2000, 1060, 2400, 10, 6)),
    ]
    pts = [('panel_bg', (540, 2200)), ('track', (540, 2130)), ('track2', (540, 2150)),
           ('tts', (965, 1948)), ('thumb', (245, 2115)), ('badge', (860, 2250))]
    probe('MENU ORIGINAL 023', 'menu_o', rois, pts)
    probe('MENU REPLICA 015', 'menu_r', rois, pts)

    # SHELF
    rois = [
        ('header', (20, 30, 1060, 220, 14, 8)),
        ('secondrow', (20, 220, 1060, 330, 12, 6)),
        ('content', (20, 330, 1060, 2200, 25, 10)),
        ('bottom_tab', (20, 2290, 1060, 2400, 30, 8)),
    ]
    pts = [('page_bg', (540, 1400)), ('header_bg', (540, 60)), ('tab_sel', (680, 2340))]
    probe('SHELF ORIGINAL 053 (history, logged-in)', 'shelf_o', rois, pts)
    probe('SHELF REPLICA 101', 'shelf_r', rois, pts)
    probe('SHELF ORIGINAL 014 (not logged in)', 'shelf014_o', rois,
          [('page_bg', (540, 1400)), ('banner', (540, 260)), ('empty_btn', (540, 1000))])

    # MINE
    rois = [
        ('top', (20, 30, 1060, 260, 14, 8)),
        ('user_head', (20, 200, 1060, 420, 12, 8)),
        ('grid', (20, 400, 1060, 760, 12, 8)),
        ('below', (20, 760, 1060, 2200, 14, 8)),
        ('bottom_tab', (20, 2290, 1060, 2400, 30, 8)),
    ]
    pts = [('page_bg', (540, 1800)), ('head_bg', (20, 300)), ('chip_blue', (300, 430)),
           ('card_white', (540, 900)), ('floatball', (990, 2180))]
    probe('MINE ORIGINAL 015', 'mine_o', rois, pts)
    probe('MINE REPLICA 102', 'mine_r', rois, pts)

    # SEARCH
    rois = [
        ('topbar', (20, 30, 1060, 220, 14, 6)),
        ('secondrow', (20, 220, 1060, 340, 12, 6)),
        ('body', (20, 340, 1060, 1600, 16, 8)),
        ('bottom', (20, 1600, 1060, 2400, 16, 8)),
    ]
    pts = [('page_bg', (540, 700)), ('bar_bg', (540, 100)), ('chip_bg', (110, 620)),
           ('search_txt', (960, 100))]
    probe('SEARCH ORIGINAL 017 (entry)', 'search_o', rois, pts)
    probe('SEARCH REPLICA 103 (input state)', 'search_r', rois, pts)
    return 0


if __name__ == '__main__':
    sys.exit(main())
