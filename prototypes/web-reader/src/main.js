/**
 * 原型页入口：加载 mock 章节 → 断行/装页（JS 移植） → Canvas 逐行绘制 → 实测 → 输出 JSON。
 *
 * URL 参数：
 *   book=<bookId>          默认 9000000000000000003（青崖行记）
 *   chapter=<1 基章号>      默认 3（第3章 岸边，与 runtime/run-20261123-192457/screen.png 同章）
 *   page=<0 基页号>         默认 0
 *   titleProfile=spec|replica  章标题三件套取值，默认 spec（1.47em / 46 / 64）
 *   gap=<px>               段间距覆盖（null = 按 ReaderTypography 档位表 = 50）
 *   chrome=0|1             顶栏/页脚，默认 1
 *   perf=0|1               是否跑全书分页性能（默认 1）
 */
import { layoutSpec, paginateChapter, TITLE_PROFILES } from './typography.js';
import {
  createCanvasMeasurer, drawPage, measureInk, bodyFontSpec, titleFontSpec, chromeFontSpec,
  THEMES, fontMetricsOf,
} from './renderer.js';

const W = 1080;
const H = 2400;
const DPR = window.devicePixelRatio;

const qs = new URLSearchParams(location.search);
const num = (v, d) => (v === null || v === '' || Number.isNaN(Number(v)) ? d : Number(v));

const CFG = {
  bookId: qs.get('book') ?? '9000000000000000003',
  chapterNo: num(qs.get('chapter'), 3),
  page: num(qs.get('page'), 0),
  titleProfile: qs.get('titleProfile') ?? 'spec',
  titleFont: qs.get('titleFont') ?? 'sans',
  titleWeight: num(qs.get('titleWeight'), 700),
  theme: qs.get('theme') ?? 'white',
  paragraphGap: qs.get('gap') === null ? null : num(qs.get('gap'), null),
  baselineShift: num(qs.get('baselineShift'), 0),
  titleShift: num(qs.get('titleShift'), 0),
  justify: qs.get('justify') !== '0',
  chrome: qs.get('chrome') !== '0',
  perf: qs.get('perf') !== '0',
};

const theme = THEMES[CFG.theme] ?? THEMES.white;

const median = (arr) => {
  if (!arr.length) return null;
  const s = [...arr].sort((a, b) => a - b);
  const mid = s.length >> 1;
  return s.length % 2 ? s[mid] : (s[mid - 1] + s[mid]) / 2;
};
const mean = (arr) => (arr.length ? arr.reduce((a, b) => a + b, 0) / arr.length : null);
const histogram = (arr) => arr.reduce((h, v) => (h[v] = (h[v] ?? 0) + 1, h), {});
const mode = (arr) => {
  const h = histogram(arr);
  let best = null;
  let bestN = -1;
  for (const [k, n] of Object.entries(h)) {
    const kv = Number(k);
    if (n > bestN || (n === bestN && kv > best)) { best = kv; bestN = n; }
  }
  return best;
};
const round = (v, n = 3) => (v === null || v === undefined ? null : Math.round(v * 10 ** n) / 10 ** n);

async function json(url) {
  const r = await fetch(url);
  if (!r.ok) throw new Error(`${r.status} ${url}`);
  return r.json();
}

async function main() {
  // 画布：backing store = 1080×2400 设备像素；CSS 尺寸按当前 DPR 反算，保证 1:1
  const canvas = document.getElementById('page');
  canvas.width = W;
  canvas.height = H;
  canvas.style.width = `${W / DPR}px`;
  canvas.style.height = `${H / DPR}px`;
  document.body.style.background = theme.bg;

  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  await document.fonts.ready;

  const spec = layoutSpec({
    fontSizeDp: 24,
    lineSpacingMode: 1,   // 适中
    pageMarginMode: 1,    // 适中
    viewportWidthPx: W,
    viewportHeightPx: H,
    density: 2.625,
    titleProfile: CFG.titleProfile,
    paragraphGapOverridePx: CFG.paragraphGap,
  });

  // CharWidthMeasurer（Canvas 2D measureText，等价 AndroidLineMeasurer）
  const measurer = createCanvasMeasurer(ctx, bodyFontSpec(spec));

  // 数据：书目 + 章节索引 + 全部章节正文
  const book = await json(`/mock/books/${CFG.bookId}.json`);
  const index = await json(`/mock/chapters/${CFG.bookId}/index.json`);
  const chapters = [];
  for (const meta of index.chapters) {
    const ch = await json(`/mock/chapters/${CFG.bookId}/${meta.chapter_id}.json`);
    chapters.push(ch);
  }

  // ---- 性能：每章 10 批 × 50 次，批均值再取中位数 ----
  // 注意：Chromium 的 performance.now() 在非 crossOriginIsolated 页面被粗化到 ~50–100µs，
  // 单次分页只有几十 µs，直接测会得到 0/0.05/0.1 这种量化噪声。所以用批测（batch）把
  // 单次耗时放大到 ms 量级后再除回去，分辨率提升 50 倍。
  const BATCH = CFG.perf ? 50 : 1;
  const ITER = CFG.perf ? 10 : 1;
  const perfRows = [];
  let coldFirstMs = null;
  for (const ch of chapters) {
    if (coldFirstMs === null) {
      const t0 = performance.now();
      paginateChapter(ch, spec, measurer);
      coldFirstMs = performance.now() - t0;
    }
    paginateChapter(ch, spec, measurer); // warm-up（测量器字形缓存已热）
    const perIter = [];
    let pages = null;
    for (let i = 0; i < ITER; i++) {
      const t0 = performance.now();
      for (let k = 0; k < BATCH; k++) pages = paginateChapter(ch, spec, measurer);
      perIter.push((performance.now() - t0) / BATCH);
    }
    const chars = ch.blocks.reduce((n, b) => n + (b.text?.length ?? 0), 0);
    perfRows.push({
      chapterIndex: ch.chapter_index,
      title: ch.title,
      chars,
      pages: pages.pageCount,
      medianMs: round(median(perIter), 4),
      minMs: round(Math.min(...perIter), 4),
      maxMs: round(Math.max(...perIter), 4),
      batch: BATCH,
      samples: perIter.map((v) => round(v, 4)),
    });
  }

  // 全书一次性分页耗时（批量平均，避免计时器粗化）
  const bookT0 = performance.now();
  for (let k = 0; k < 10; k++) for (const ch of chapters) paginateChapter(ch, spec, measurer);
  const bookPerPassMs = (performance.now() - bookT0) / 10;

  // 冷字形缓存成本：换一个全新的 measurer（JIT 已热，但 measureText 缓存为空）
  const freshMeasurer = createCanvasMeasurer(ctx, bodyFontSpec(spec));
  const freshT0 = performance.now();
  paginateChapter(chapters[0], spec, freshMeasurer);
  const freshMeasurerMs = performance.now() - freshT0;
  const freshMeasurer2 = createCanvasMeasurer(ctx, bodyFontSpec(spec));
  const freshT1 = performance.now();
  paginateChapter(chapters[0], spec, freshMeasurer2);
  const freshMeasurerMs2 = performance.now() - freshT1;

  // 全书页数（一次分页）
  const bookPages = chapters.map((ch) => paginateChapter(ch, spec, measurer).pages.length);
  const bookTotalPages = bookPages.reduce((a, b) => a + b, 0);

  // ---- 展示章：全文断行结果 + 逐页装页 ----
  const displayChapter = chapters[CFG.chapterNo - 1] ?? chapters[0];
  const paginated = paginateChapter(displayChapter, spec, measurer);

  drawPage(ctx, paginated, spec, {
    pageIndex: CFG.page,
    bookTitle: book.book.name,
    chrome: CFG.chrome,
    totalPages: paginated.pages.length,
    theme,
    titleFont: CFG.titleFont,
    titleWeight: CFG.titleWeight,
    baselineShiftPx: CFG.baselineShift,
    titleShiftPx: CFG.titleShift,
    justify: CFG.justify,
  });

  // ---- 像素实测（墨迹带 / 左右边界 / pitch）----
  const ink = measureInk(ctx, spec, {
    bg: theme.bg,
    yFrom: spec.topInsetPx,
    yTo: spec.viewportHeightPx - spec.bottomInsetPx,
    lumaThreshold: 90,
    minInkPx: 3,
  });
  const page = paginated.pages[CFG.page];
  const bodyBands = ink.bands.filter((b) => b.top >= spec.topInsetPx + (page.startsWithTitle ? spec.titleBlockHeightPx - 8 : 0));
  const bandTops = bodyBands.map((b) => b.top);
  const bandDiffs = bandTops.slice(1).map((t, i) => t - bandTops[i]);
  const pitchDiffs = bandDiffs.filter((d) => d <= spec.linePitchPx + 4);
  const paraGapDiffs = bandDiffs.filter((d) => d > spec.linePitchPx + 4);
  const inkLefts = bodyBands.map((b) => b.inkLeft).filter((v) => v !== null);
  const inkRights = bodyBands.map((b) => b.inkRight).filter((v) => v !== null);
  const titleBand = page.startsWithTitle ? ink.bands.find((b) => b.top < spec.topInsetPx + spec.titleBlockHeightPx - 8) : null;

  // ---- 每行字符数（模型真值，直接从 BreakedLine 统计）----
  const allLines = paginated.blocks.flatMap((b) => b.lines);
  const firstLines = allLines.filter((l) => l.lineIndexInBlock === 0);
  const otherLines = allLines.filter((l) => l.lineIndexInBlock > 0);
  const paraLineWidthsFull = otherLines.map((l) => round(l.widthPx, 1));

  const result = {
    generatedAt: new Date().toISOString(),
    config: {
      ...CFG,
      viewportDevicePx: [W, H],
      viewportCssPx: [round(W / DPR, 5), round(H / DPR, 5)],
      dpr: DPR,
      device: 'Edge headless (channel=msedge) via playwright-core',
      fontBody: bodyFontSpec(spec),
      fontTitle: titleFontSpec(spec, CFG.titleFont, CFG.titleWeight),
      fontChrome: chromeFontSpec(spec),
      theme: { name: CFG.theme, ...theme },
      titleProfileName: CFG.titleProfile,
      baselineShiftPx: CFG.baselineShift,
      sourceChapter: `implementation/android/core/net/src/main/assets/mock/chapters/${CFG.bookId}/${displayChapter.chapter_id}.json`,
      sourceBook: `implementation/android/core/net/src/main/assets/mock/books/${CFG.bookId}.json`,
      bookTitle: book.book.name,
      chapterTitle: displayChapter.title,
      titleProfile: TITLE_PROFILES[CFG.titleProfile],
    },
    spec: {
      fontSizePx: spec.fontSizePx,
      linePitchPx: spec.linePitchPx,
      paragraphGapPx: spec.paragraphGapPx,
      marginPx: spec.marginPx,
      contentWidthPx: spec.contentWidthPx,
      contentHeightPx: spec.contentHeightPx,
      topInsetPx: spec.topInsetPx,
      bottomInsetPx: spec.bottomInsetPx,
      firstLineIndentPx: spec.firstLineIndentPx,
      titleFontSizePx: spec.titleFontSizePx,
      titleMarginTopPx: spec.titleMarginTopPx,
      titleBodyGapPx: spec.titleBodyGapPx,
      titleBlockHeightPx: spec.titleBlockHeightPx,
    },
    fontMetrics: {
      cjkAdvancePx: round(measurer.widthOf('字'), 4),
      latinAdvancePx: round(measurer.widthOf('A'), 4),
      digitAdvancePx: round(measurer.widthOf('1'), 4),
      commaFullwidthPx: round(measurer.widthOf('，'), 4),
      measurerStats: measurer.stats(),
      bodyLineBox: fontMetricsOf(ctx, bodyFontSpec(spec), spec.linePitchPx, spec.fontSizePx),
      titleLineBox: fontMetricsOf(ctx, titleFontSpec(spec, CFG.titleFont, CFG.titleWeight), spec.titleFontSizePx, spec.titleFontSizePx),
    },
    chapterPage: {
      pageIndex: CFG.page,
      pageCount: paginated.pages.length,
      linesOnPage: page.lines.length,
      linesPerPageAll: paginated.pages.map((p) => p.lines.length),
      startsWithTitle: page.startsWithTitle,
      usedHeightPx: page.usedHeightPx,
      lineTops: page.lineTops,
    },
    charCounts: {
      paragraphFirstLine: {
        min: Math.min(...firstLines.map((l) => l.charCount)),
        max: Math.max(...firstLines.map((l) => l.charCount)),
        mode: mode(firstLines.map((l) => l.charCount)),
        histogram: histogram(firstLines.map((l) => l.charCount)),
        count: firstLines.length,
      },
      paragraphOtherLine: {
        min: Math.min(...otherLines.map((l) => l.charCount)),
        max: Math.max(...otherLines.map((l) => l.charCount)),
        mode: mode(otherLines.map((l) => l.charCount)),
        histogram: histogram(otherLines.map((l) => l.charCount)),
        count: otherLines.length,
        maxWidthPx: Math.max(...paraLineWidthsFull),
      },
      linesTotal: allLines.length,
      lineDetail: allLines.map((l) => ({
        block: l.blockIndex, i: l.lineIndexInBlock, n: l.charCount, w: round(l.widthPx, 1),
      })),
    },
    pixels: {
      bands: ink.bands,
      bandCount: ink.bands.length,
      bodyBandCount: bodyBands.length,
      firstBodyBandTop: bodyBands[0]?.top ?? null,
      firstBodyInkTopOffsetFromContentTop: bodyBands[0] ? bodyBands[0].top - spec.topInsetPx : null,
      titleBandTop: titleBand?.top ?? null,
      titleBandHeight: titleBand?.height ?? null,
      pitch: {
        sample: pitchDiffs,
        median: median(pitchDiffs),
        mode: mode(pitchDiffs),
        min: Math.min(...pitchDiffs),
        max: Math.max(...pitchDiffs),
      },
      paragraphGap: {
        sample: paraGapDiffs,
        extra: paraGapDiffs.map((d) => d - spec.linePitchPx),
      },
      inkLeft: {
        values: inkLefts,
        min: Math.min(...inkLefts),
        max: Math.max(...inkLefts),
        mode: mode(inkLefts),
      },
      inkRight: {
        values: inkRights,
        max: Math.max(...inkRights),
      },
      indentPx: inkLefts.length ? Math.max(...inkLefts) - Math.min(...inkLefts) : null,
    },
    book: {
      bookId: CFG.bookId,
      name: book.book.name,
      chapters: chapters.length,
      totalPages: bookTotalPages,
      pagesPerChapter: bookPages,
    },
    perf: {
      coldFirstPaginationMs: round(coldFirstMs, 4),
      batchSize: BATCH,
      iterations: ITER,
      chapters: perfRows,
      medianOfChapterMediansMs: round(median(perfRows.map((r) => r.medianMs)), 4),
      meanOfChapterMediansMs: round(mean(perfRows.map((r) => r.medianMs)), 4),
      minMs: round(Math.min(...perfRows.map((r) => r.medianMs)), 4),
      maxMs: round(Math.max(...perfRows.map((r) => r.medianMs)), 4),
      totalMedianMs: round(perfRows.reduce((a, r) => a + r.medianMs, 0), 4),
      bookPaginationPerPassMs: round(bookPerPassMs, 4),
      coldGlyphCachePerChapterMs: [round(freshMeasurerMs, 4), round(freshMeasurerMs2, 4)],
      charsPerMs: round(
        perfRows.reduce((a, r) => a + r.chars, 0) / perfRows.reduce((a, r) => a + r.medianMs, 0), 1,
      ),
      timerNote: 'Chromium performance.now() 粗化 ~50µs；单次分页 ~20–100µs，用 ×50 批测后除回',
    },
  };

  // 变体：标题 profile 对页数的影响（同章 + 全书）
  const variants = {};
  for (const profile of ['spec', 'replica']) {
    const s2 = layoutSpec({
      fontSizeDp: 24, lineSpacingMode: 1, pageMarginMode: 1,
      viewportWidthPx: W, viewportHeightPx: H, density: 2.625, titleProfile: profile,
    });
    const pg = paginateChapter(displayChapter, s2, measurer);
    const totals = chapters.map((ch) => paginateChapter(ch, s2, measurer).pages.length);
    variants[profile] = {
      titleBlockHeightPx: s2.titleBlockHeightPx,
      chapterPages: pg.pages.length,
      chapterLinesPerPage: pg.pages.map((p) => p.lines.length),
      bookTotalPages: totals.reduce((a, b) => a + b, 0),
    };
  }
  result.variants = variants;

  // 每页行数的分布（展示章）
  result.chapterPage.linesPerPageHistogram = histogram(result.chapterPage.linesPerPageAll);

  window.__READER__ = result;
  document.getElementById('measure-json').textContent = JSON.stringify(result);
  document.title = `ready ${result.chapterPage.pageCount}p`;
  document.body.dataset.ready = '1';
  window.__READY__ = true;
}

main().catch((err) => {
  console.error(err);
  const pre = document.getElementById('measure-json');
  if (pre) pre.textContent = JSON.stringify({ error: String(err && err.stack || err) });
  document.body.dataset.ready = 'error';
});
