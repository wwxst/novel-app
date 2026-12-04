#!/usr/bin/env python
"""P5 visual-comparison measurements (original vs replica, 1080x2400).

Offline helper for task-21. Prints structured measurements used by
comparison/visual-comparison.md and issues/VS-visual.md.

Usage:
  python comparison/tools/p5_measure.py all  > comparison/measurements/p5-pairs.txt
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SRC_O = ROOT / 'research' / 'screenshots' / 'original'
SRC_R = ROOT / 'research' / 'screenshots' / 'replica'

P = {
    'home_o': SRC_O / '010-home-recommend' / 'screen.png',
    'home_r': SRC_R / '012-home-final' / 'screen.png',
    'detail_o': SRC_O / '028-detail-top' / 'screen.png',
    'detail_r': SRC_R / '013-detail' / 'screen.png',
    'reader_o': SRC_O / '022-reader-page' / 'screen.png',
    'reader_r': SRC_R / '014-reader' / 'screen.png',
    'menu_o': SRC_O / '023-reader-menu' / 'screen.png',
    'menu_r': SRC_R / '015-reader-menu' / 'screen.png',
    'shelf_o': SRC_O / '053-bookshelf-feed' / 'screen.png',
    'shelf_r': SRC_R / '101-shelf' / 'screen.png',
    'shelf_empty_o': SRC_O / '014-tab-bookshelf' / 'screen.png',
    'mine_o': SRC_O / '015-tab-mine' / 'screen.png',
    'mine_r': SRC_R / '102-mine' / 'screen.png',
    'search_o': SRC_O / '017-search-entry' / 'screen.png',
    'search_r': SRC_R / '103-search' / 'screen.png',
    'search_hist_o': SRC_O / '033-search-history' / 'screen.png',
    'rank_o': SRC_O / '031-rank-full' / 'screen.png',
}


def load(key):
    return np.asarray(Image.open(P[key]).convert('RGB'), dtype=np.int32)


def hx(px):
    return '#%02X%02X%02X' % (int(px[0]), int(px[1]), int(px[2]))


def sample(img, x, y):
    return hx(img[y, x])


def luma(a):
    return (a[:, :, 0] * 299 + a[:, :, 1] * 587 + a[:, :, 2] * 114) / 1000.0


def row_profile(img, x0, x1, y0, y1, thresh):
    g = luma(img[y0:y1, x0:x1])
    bg = np.median(g)
    ink = (g < bg - thresh)
    counts = ink.sum(axis=1)
    return bg, counts


def bands(img, x0, x1, y0, y1, thresh, min_ink):
    """Contiguous vertical text bands -> [(y_start,y_end,ink_px)] absolute."""
    bg, counts = row_profile(img, x0, x1, y0, y1, thresh)
    out = []
    start = None
    for i, c in enumerate(counts):
        if c >= min_ink and start is None:
            start = i
        elif c < min_ink and start is not None:
            out.append((y0 + start, y0 + i - 1, int(counts[start:i].sum())))
            start = None
    if start is not None:
        out.append((y0 + start, y0 + y1 - y0 - 1, int(counts[start:].sum())))
    return bg, out


def ink_bbox(img, x0, y0, x1, y1, thresh=40, dark=True):
    g = luma(img[y0:y1, x0:x1])
    bg = np.median(g)
    mask = (g < bg - thresh) if dark else (np.abs(g - bg) > thresh)
    if not mask.any():
        return None
    ys, xs = np.where(mask)
    return (x0 + int(xs.min()), y0 + int(ys.min()), x0 + int(xs.max()), y0 + int(ys.max()),
            int(xs.max() - xs.min() + 1), int(ys.max() - ys.min() + 1))


def ink_color(img, x0, y0, x1, y1, thresh=60):
    """darkest (most inked) pixel colour inside a ROI"""
    g = luma(img[y0:y1, x0:x1])
    bg = np.median(g)
    mask = g < bg - thresh
    if not mask.any():
        return None
    reg = img[y0:y1, x0:x1]
    idx = np.argmin(np.where(mask, g, 1e9))
    yy, xx = np.unravel_index(idx, g.shape)
    return hx(reg[yy, xx])


def row_jumps(img, x0, x1, y0, y1, th):
    """rows where the row-mean colour jumps vs the previous row"""
    prof = img[y0:y1, x0:x1].mean(axis=1)
    out = []
    for i in range(1, len(prof)):
        d = float(np.abs(prof[i] - prof[i - 1]).max())
        if d >= th:
            out.append((y0 + i, round(d, 1), hx(prof[i])))
    return out


def col_jumps(img, x0, x1, y0, y1, th):
    prof = img[y0:y1, x0:x1].mean(axis=0)
    out = []
    for i in range(1, len(prof)):
        d = float(np.abs(prof[i] - prof[i - 1]).max())
        if d >= th:
            out.append((x0 + i, round(d, 1), hx(prof[i])))
    return out


def text_line_centers(img, x0, x1, y0, y1, thresh, min_ink):
    _, bs = bands(img, x0, x1, y0, y1, thresh, min_ink)
    return bs


def section(t):
    print('\n' + '=' * 78)
    print(t)
    print('=' * 78)


def measure_home():
    for tag, key in (('ORIGINAL 010', 'home_o'), ('REPLICA 012', 'home_r')):
        img = load(key)
        section(f'HOME {tag}')
        print('page_bg(6,1400)=', sample(img, 6, 1400), ' card(540,1000)=', sample(img, 540, 1000))
        print('top area row jumps th12 y0-420:')
        for j in row_jumps(img, 0, 1080, 0, 420, 12):
            print('  ', j)
        print('search-box col jumps th10 y70-150:')
        for j in col_jumps(img, 0, 1080, 70, 150, 10):
            print('  ', j)
        print('channel tab ink bbox y170-260:', ink_bbox(img, 0, 170, 1080, 260, 40))
        print('rank card tabs ink bbox y320-400:', ink_bbox(img, 0, 320, 1080, 400, 40))
        print('rank card top edge row jumps th8 y260-320:')
        for j in row_jumps(img, 0, 1080, 260, 320, 8):
            print('  ', j)
        print('FEED/rank row1 ink bbox x60-560 y420-620:', ink_bbox(img, 60, 420, 560, 620, 30))
        print('top of bottom tab bar row jumps th8 y2200-2400:')
        for j in row_jumps(img, 0, 1080, 2200, 2400, 8):
            print('  ', j)
        # tab labels
        for name, (x0, x1) in (('tab1', (60, 260)), ('tab2', (300, 480)), ('tab3', (520, 720)), ('tab4', (760, 960))):
            bb = ink_bbox(img, x0, 2280, x1, 2400, 40)
            print(f'  {name} ink_bbox={bb} color={ink_color(img, x0, 2280, x1, 2400)}')
        print('floating ball sample (990,2180)=', sample(img, 990, 2180), '(980,2200)=', sample(img, 980, 2200))
        print('category entry x880-1050 y63-170 ink bbox:', ink_bbox(img, 880, 63, 1050, 170, 30))


def measure_detail():
    for tag, key in (('ORIGINAL 028', 'detail_o'), ('REPLICA 013', 'detail_r')):
        img = load(key)
        section(f'DETAIL {tag}')
        print('page_bg(540,2100)=', sample(img, 540, 2100), '(540,150)=', sample(img, 540, 150),
              '(20,900)=', sample(img, 20, 900))
        print('cover ink bbox x150-930 y100-800:', ink_bbox(img, 150, 100, 930, 800, 45))
        print('page row jumps th10 y0-1200:')
        for j in row_jumps(img, 0, 1080, 0, 1200, 10):
            print('  ', j)
        print('page row jumps th8 y1200-2400 (first 40):')
        for j in row_jumps(img, 0, 1080, 1200, 2400, 8)[:40]:
            print('  ', j)
        print('title ink bbox x100-980 y640-800:', ink_bbox(img, 100, 640, 980, 800, 40))
        print('listen button px (975,80)=', sample(img, 975, 80), '(1000,120)=', sample(img, 1000, 120))
        print('bottom button ink bbox x300-780 y2100-2350:', ink_bbox(img, 300, 2100, 780, 2350, 25))


def measure_reader():
    for tag, key in (('ORIGINAL 022', 'reader_o'), ('REPLICA 014', 'reader_r')):
        img = load(key)
        section(f'READER {tag}')
        print('bg(540,1200)=', sample(img, 540, 1200), '(540,100)=', sample(img, 540, 100),
              '(540,2330)=', sample(img, 540, 2330))
        print('text ink colour(200,700-900)=', ink_color(img, 100, 500, 1000, 1000))
        print('top-bar title ink bbox x60-1050 y0-120:', ink_bbox(img, 60, 0, 1050, 120, 25))
        print('top-bar row jumps th6 y0-140:')
        for j in row_jumps(img, 0, 1080, 0, 140, 6):
            print('  ', j)
        bg, bs = bands(img, 80, 1040, 120, 2260, 55, 6)
        print(f'body bg_median_luma={bg:.0f} line_bands={len(bs)}')
        for b in bs[:16]:
            print('   band y=%d..%d ink=%d h=%d' % (b[0], b[1], b[2], b[1] - b[0] + 1))
        if len(bs) >= 3:
            pitch = [bs[i + 1][0] - bs[i][0] for i in range(min(12, len(bs) - 1))]
            print('   pitches(first 12)=', pitch)
        print('body left/right ink bbox y300-2100:', ink_bbox(img, 0, 300, 1080, 2100, 55))
        print('footer ink bbox y2300-2400 x0-400:', ink_bbox(img, 0, 2300, 400, 2400, 25))
        print('footer right ink bbox x700-1080 y2300-2400:', ink_bbox(img, 700, 2300, 1080, 2400, 25))
        print('footer row jumps th5 y2280-2400:')
        for j in row_jumps(img, 0, 1080, 2280, 2400, 5)[:14]:
            print('  ', j)


def measure_menu():
    for tag, key in (('ORIGINAL 023', 'menu_o'), ('REPLICA 015', 'menu_r')):
        img = load(key)
        section(f'READER-MENU {tag}')
        print('bg(540,1200)=', sample(img, 540, 1200), '(540,100)=', sample(img, 540, 100),
              '(540,2150)=', sample(img, 540, 2150))
        print('menu top-bar bottom row jumps th8 y100-260:')
        for j in row_jumps(img, 0, 1080, 100, 260, 8)[:12]:
            print('  ', j)
        print('top-right controls ink bbox x380-1060 y0-190:', ink_bbox(img, 380, 0, 1060, 190, 25))
        print('row jumps th8 y2040-2400:')
        for j in row_jumps(img, 0, 1080, 2040, 2400, 8)[:24]:
            print('  ', j)
        print('progress row ink bbox y2060-2240:', ink_bbox(img, 0, 2060, 1080, 2240, 25))
        print('seekbar track sample (540,2145)=', sample(img, 540, 2145), '(300,2145)=', sample(img, 300, 2145))
        print('tts ball sample (965,1948)=', sample(img, 965, 1948), '(900,1850)=', sample(img, 900, 1850))
        print('bottom 3 icons ink bbox y2220-2400:', ink_bbox(img, 0, 2220, 1080, 2400, 25))
        print('bottom third labels: 目录 x100-260 color=', ink_color(img, 100, 2230, 260, 2400),
              ' 夜间 x440-620=', ink_color(img, 440, 2230, 620, 2400),
              ' 设置 x790-960=', ink_color(img, 790, 2230, 960, 2400))


def measure_shelf():
    for tag, key in (('ORIGINAL 053', 'shelf_o'), ('REPLICA 101', 'shelf_r'), ('ORIGINAL 014(empty)', 'shelf_empty_o')):
        img = load(key)
        section(f'SHELF {tag}')
        print('bg(540,600)=', sample(img, 540, 600), '(540,1400)=', sample(img, 540, 1400),
              '(540,2350)=', sample(img, 540, 2350))
        print('header row jumps th10 y0-300:')
        for j in row_jumps(img, 0, 1080, 0, 300, 10)[:20]:
            print('  ', j)
        print('header ink bbox x0-1080 y40-140:', ink_bbox(img, 0, 40, 1080, 140, 30))
        print('chips/filter row ink bbox y150-260:', ink_bbox(img, 0, 150, 1080, 260, 30))
        print('grid/empty ink bbox y260-2200:', ink_bbox(img, 0, 260, 1080, 2200, 30))
        print('bottom tab bar row jumps th8 y2200-2400:')
        for j in row_jumps(img, 0, 1080, 2200, 2400, 8)[:12]:
            print('  ', j)
        for name, (x0, x1) in (('tab1', (60, 260)), ('tab2', (300, 480)), ('tab3', (520, 720)), ('tab4', (760, 960))):
            bb = ink_bbox(img, x0, 2280, x1, 2400, 40)
            print(f'  {name} ink_bbox={bb} color={ink_color(img, x0, 2280, x1, 2400)}')


def measure_mine():
    for tag, key in (('ORIGINAL 015', 'mine_o'), ('REPLICA 102', 'mine_r')):
        img = load(key)
        section(f'MINE {tag}')
        print('bg(540,600)=', sample(img, 540, 600), '(540,1800)=', sample(img, 540, 1800),
              '(540,2350)=', sample(img, 540, 2350), '(20,300)=', sample(img, 20, 300))
        print('header row jumps th10 y0-460:')
        for j in row_jumps(img, 0, 1080, 0, 460, 10)[:24]:
            print('  ', j)
        print('searchbar ink bbox x0-900 y80-200:', ink_bbox(img, 0, 80, 900, 200, 25))
        print('avatar ink bbox x0-200 y200-380:', ink_bbox(img, 0, 200, 200, 380, 25))
        print('login title ink bbox x220-900 y220-320:', ink_bbox(img, 220, 220, 900, 320, 25))
        print('grid row ink bbox y380-700:', ink_bbox(img, 0, 380, 1080, 700, 25))
        print('full page row jumps th8 y700-2200 (first 30):')
        for j in row_jumps(img, 0, 1080, 700, 2200, 8)[:30]:
            print('  ', j)
        print('bottom tab bar row jumps th8 y2200-2400:')
        for j in row_jumps(img, 0, 1080, 2200, 2400, 8)[:12]:
            print('  ', j)
        print('floating ball (990,2180)=', sample(img, 990, 2180))


def measure_search():
    for tag, key in (('ORIGINAL 017', 'search_o'), ('REPLICA 103', 'search_r'), ('ORIGINAL 033', 'search_hist_o')):
        img = load(key)
        section(f'SEARCH {tag}')
        print('bg(540,300)=', sample(img, 540, 300), '(20,700)=', sample(img, 20, 700),
              '(540,2350)=', sample(img, 540, 2350))
        print('searchbar row jumps th10 y0-220:')
        for j in row_jumps(img, 0, 1080, 0, 220, 10)[:14]:
            print('  ', j)
        print('searchbar col jumps th10 y70-150:')
        for j in col_jumps(img, 0, 1080, 70, 150, 10)[:12]:
            print('  ', j)
        print('back arrow ink bbox x0-110 y40-180:', ink_bbox(img, 0, 40, 110, 180, 30))
        print('search btn ink bbox x900-1080 y40-180:', ink_bbox(img, 900, 40, 1080, 180, 30),
              'color=', ink_color(img, 900, 40, 1080, 180))
        print('body ink bbox y200-1200:', ink_bbox(img, 0, 200, 1080, 1200, 25))
        print('body row jumps th10 y200-1000:')
        for j in row_jumps(img, 0, 1080, 200, 1000, 10)[:20]:
            print('  ', j)


def measure_rank():
    img = load('rank_o')
    section('RANK ORIGINAL 031 (no replica)')
    print('bg(540,200)=', sample(img, 540, 200), '(100,900)=', sample(img, 100, 900))
    print('title ink bbox y100-260:', ink_bbox(img, 0, 100, 1080, 260, 30))
    print('sidebar col jumps th6 x0-260:', col_jumps(img, 0, 260, 540, 2400, 6)[:10])


def main(argv):
    which = argv[1] if len(argv) > 1 else 'all'
    if which in ('all', 'home'):
        measure_home()
    if which in ('all', 'detail'):
        measure_detail()
    if which in ('all', 'reader'):
        measure_reader()
    if which in ('all', 'menu'):
        measure_menu()
    if which in ('all', 'shelf'):
        measure_shelf()
    if which in ('all', 'mine'):
        measure_mine()
    if which in ('all', 'search'):
        measure_search()
    if which in ('all', 'rank'):
        measure_rank()
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
