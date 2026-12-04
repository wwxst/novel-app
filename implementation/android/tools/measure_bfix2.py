#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""P19 / task-38 (bfix2) 设备像素测量工具（可复现）。

用途：把本轮 5 项修复的「原版帧 vs 复刻帧」按同一口径量出来，输出到
`implementation/android/bfix2-measurements.txt`。只读取 PNG，不依赖 Android。

用法（仓库根目录）：
    python implementation/android/tools/measure_bfix2.py > implementation/android/bfix2-measurements.txt

测量口径：
- 纯色掩码：在给定区域找目标色 ±tol 的像素 bbox（用于胶囊/按钮/滑块）；
- 竖切/横切：在固定行/列上找连续色运行 (run)，用于轨道厚度、圆直径；
- 听书球：`#715E40` 填充 + `#FFF1E0` 字形，两个掩码交叉验证。
"""
from PIL import Image

ROOT = 'research/screenshots'
ORIG = ROOT + '/original'
REPL = ROOT + '/replica'


def load(rel):
    im = Image.open(rel).convert('RGB')
    return im, im.load(), im.size


def mask_bbox(px, target, tol, region):
    x0, y0, x1, y1 = region
    mn = [10 ** 9, 10 ** 9]
    mx = [-1, -1]
    cnt = 0
    for y in range(y0, y1):
        for x in range(x0, x1):
            p = px[x, y]
            if all(abs(p[i] - target[i]) <= tol for i in range(3)):
                cnt += 1
                mn[0] = min(mn[0], x)
                mn[1] = min(mn[1], y)
                mx[0] = max(mx[0], x)
                mx[1] = max(mx[1], y)
    if cnt == 0:
        return None
    return {'left': mn[0], 'top': mn[1], 'right': mx[0], 'bottom': mx[1],
            'w': mx[0] - mn[0] + 1, 'h': mx[1] - mn[1] + 1, 'count': cnt}


def track_height(px, target, tol, x, y0, y1):
    """在竖直线 x 上找目标色连续运行（用于滑杆轨道厚度）。"""
    ys = [y for y in range(y0, y1)
          if all(abs(px[x, y][i] - target[i]) <= tol for i in range(3))]
    return (min(ys), max(ys), max(ys) - min(ys) + 1) if ys else None


def widest_column_run(px, target, tol, x0, x1, y0, y1, min_width):
    """找目标色的最宽横向连续段（用于胶囊/滑块圆）。"""
    best = None
    for y in range(y0, y1):
        xs = [x for x in range(x0, x1)
              if all(abs(px[x, y][i] - target[i]) <= tol for i in range(3))]
        if not xs:
            continue
        start = xs[0]
        prev = xs[0]
        for x in xs[1:]:
            if x - prev > 2:
                if prev - start + 1 >= min_width and (best is None or prev - start + 1 > best[2]):
                    best = (start, prev, prev - start + 1, y)
                start = x
            prev = x
        if prev - start + 1 >= min_width and (best is None or prev - start + 1 > best[2]):
            best = (start, prev, prev - start + 1, y)
    return best


def report(name, value):
    print(f'{name}: {value}')


def main():
    print('== P19 / task-38 bfix2 设备像素测量（1080x2400 @420dpi） ==\n')

    # 1) 书架登录条 + 今日已读（原版 014 未登录态 vs 复刻 9903）
    print('[1] 书架未登录：登录条 + 今日已读（原版 014 vs 复刻 9903）')
    _, px, _ = load(ORIG + '/014-tab-bookshelf/screen.png')
    report('  原版 014 今日已读胶囊 #F0F0F0', mask_bbox(px, (240, 240, 240), 4, (0, 300, 600, 430)))
    _, px, _ = load(REPL + '/9903-bfix2-shelf-unlogged/screen.png')
    report('  复刻 9903 登录条 #F3F4EC', mask_bbox(px, (243, 244, 236), 4, (0, 250, 1080, 460)))
    # 登录条竖切厚度（x=540）
    _, px, _ = load(REPL + '/9903-bfix2-shelf-unlogged/screen.png')
    report('  复刻 9903 登录条竖切', track_height(px, (243, 244, 236), 4, 540, 250, 470))
    print('  原版 014 登录条：design-spec §2 y≈160–290（130px≈50dp），复刻 9903 见上（131px=50dp）')
    print()

    # 2) 我的搜索条（原版 015 / 055 vs 复刻 9905）
    print('[2] 我的搜索条白胶囊（原版 015/055 vs 复刻 9905）')
    for tag, path in (('015', ORIG + '/015-tab-mine/screen.png'),
                      ('055', ORIG + '/055-mine-searchbar/screen.png'),
                      ('9905', REPL + '/9905-bfix2-mine-searchbar/screen.png')):
        _, px, _ = load(path)
        report(f'  原版/复刻 {tag} 白胶囊', mask_bbox(px, (255, 255, 255), 2, (30, 40, 830, 200)))
    _, px, _ = load(REPL + '/9905-bfix2-mine-searchbar/screen.png')
    report('  复刻 9905 胶囊内放大镜/文案灰像素 bbox',
           mask_bbox(px, (153, 153, 153), 60, (70, 85, 700, 160)))
    print()

    # 3) 详情「听书」胶囊（原版 028 vs 复刻 9909）
    print('[3] 详情「听书」胶囊 #FAF2DE（原版 028 vs 复刻 9909）')
    for tag, path in (('028', ORIG + '/028-detail-top/screen.png'),
                      ('9909', REPL + '/9909-bfix2-detail-listen-pill/screen.png')):
        _, px, _ = load(path)
        report(f'  {tag} 胶囊 bbox', mask_bbox(px, (250, 242, 222), 4, (700, 0, 1080, 260)))
    print()

    # 4) 阅读器听书球（原版 023 菜单展开 vs 复刻 9911；022/9910 菜单收起应无球）
    print('[4] 阅读器听书球（原版 023 vs 复刻 9911；022/9910 收起态）')
    for tag, path in (('023', ORIG + '/023-reader-menu/screen.png'),
                      ('9911', REPL + '/9911-bfix2-reader-menu-tts-ball/screen.png')):
        _, px, _ = load(path)
        report(f'  {tag} 球填充 #715E40', mask_bbox(px, (113, 94, 64), 10, (820, 1800, 1080, 2100)))
        report(f'  {tag} 字形 #FFF1E0', mask_bbox(px, (255, 241, 224), 8, (820, 1800, 1080, 2100)))
    for tag, path in (('022', ORIG + '/022-reader-page/screen.png'),
                      ('9910', REPL + '/9910-bfix2-reader-page-no-ball/screen.png')):
        _, px, _ = load(path)
        report(f'  {tag} 收起态球填充像素数', mask_bbox(px, (113, 94, 64), 10, (820, 1800, 1080, 2100)))
    print()

    # 5) 阅读设置亮度控件（原版 025 vs 复刻 9912）
    print('[5] 阅读设置亮度控件（原版 025 vs 复刻 9912）：轨道厚度 / 滑块直径')
    _, px, _ = load(ORIG + '/025-reader-settings/screen.png')
    report('  原版 025 轨道竖切 #DAD6C1', track_height(px, (218, 214, 193), 4, 500, 1250, 1420))
    _, px, _ = load(REPL + '/9912-bfix2-reader-brightness/screen.png')
    report('  复刻 9912 轨道竖切 #DAD6C1', track_height(px, (218, 214, 193), 4, 300, 1180, 1320))
    report('  复刻 9912 滑块最宽行 #EEE7D5', widest_column_run(px, (238, 231, 213), 4, 600, 860, 1180, 1320, 20))
    # 滑块竖向直径：在滑块列中心竖切
    run = widest_column_run(px, (238, 231, 213), 4, 600, 860, 1180, 1320, 20)
    if run:
        cx = (run[0] + run[1]) // 2
        ys = [y for y in range(1180, 1320)
              if all(abs(px[cx, y][i] - (238, 231, 213)[i]) <= 4 for i in range(3))]
        report('  复刻 9912 滑块竖切直径', (min(ys), max(ys), max(ys) - min(ys) + 1) if ys else None)
    print()

    # 6) 错误态文案（复刻 9921 书架 / 9923 搜索）
    print('[6] 错误态（复刻 9921 书架 / 9923 搜索）：文字行数/宽度（人工核对文案完整性）')
    for tag, path in (('9921-shelf-error', REPL + '/9921-bfix2-shelf-error/screen.png'),
                      ('9923-search-error', REPL + '/9923-bfix2-search-error/screen.png')):
        im, px, size = load(path)
        # 统计「灰字」行带宽（#999 附近）——仅用于定位文案行，不判定文字内容
        bands = []
        for y in range(700, 1700):
            n = sum(1 for x in range(100, 1000) if all(abs(px[x, y][i] - (153, 153, 153)[i]) <= 40 for i in range(3)))
            if n > 20:
                bands.append(y)
        if bands:
            report(f'  {tag} 灰字行带', (bands[0], bands[-1], len(bands)))
        else:
            report(f'  {tag} 灰字行带', '未检出（见帧人工核对）')
    print('\n注：像素测量只用于几何/色值，不用于文字识别；文案完整性以帧为准。')


if __name__ == '__main__':
    main()
