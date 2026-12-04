/**
 * 渲染器 + 像素测量（Canvas 2D，正文逐行 fillText，不使用 CSS 排版正文）。
 *
 * 坐标系 = **设备像素**：canvas backing store 1080×2400，CSS 尺寸 411.4286×914.2857px，
 * 页面 DPR 2.625 ⇒ 1 canvas px = 1 屏幕 px，截图 1080×2400 与前缀 Android 截图同尺度。
 */

import { REF_DENSITY } from './typography.js';

export const THEMES = Object.freeze({
  /** theme 1「白」：token_reader_global_bg_white #F6F6F6（Android 参考截图实测底色 #F6F6F6） */
  white: { id: 1, bg: '#F6F6F6', text: '#000000', secondary: '#949494' },
  /** theme 2「米黄」（reader-spec 默认）：#E8E3CE / #141000 / #938E7C（40% 叠加合成值） */
  yellow: { id: 2, bg: '#E8E3CE', text: '#141000', secondary: '#938E7C' },
});

/** 兼容旧引用（默认主题 = 白，与 Android 参考截图同主题）。 */
export const THEME = THEMES.white;

export const FONT_STACK_BODY = '"Noto Sans SC", "Microsoft YaHei", "Noto Sans CJK SC", sans-serif';
export const FONT_STACK_TITLE_SANS = '"Noto Sans SC", "Microsoft YaHei", "Noto Sans CJK SC", sans-serif';
export const FONT_STACK_TITLE_SERIF = 'SimSun, "Noto Serif SC", "Songti SC", serif';

/**
 * Canvas 2D 版的 `CharWidthMeasurer`：接口等价于 Kotlin 的
 * `fun interface CharWidthMeasurer { fun widthOf(char: Char): Float }`，
 * 逐字符缓存（与原版 `AndroidLineMeasurer` 一样按字形 advance 取值，不做 kerning 组合）。
 */
export function createCanvasMeasurer(ctx, fontSpec) {
  const cache = new Map();
  const prevFont = ctx.font;
  ctx.font = fontSpec;
  const measurer = {
    fontSpec,
    /** @param {string} char 单个 UTF-16 code unit（与 Kotlin Char 对齐） */
    widthOf(char) {
      let w = cache.get(char);
      if (w === undefined) {
        w = ctx.measureText(char).width;
        cache.set(char, w);
      }
      return w;
    },
    get cacheSize() { return cache.size; },
    stats() {
      const widths = [...cache.values()];
      if (widths.length === 0) return null;
      const min = Math.min(...widths);
      const max = Math.max(...widths);
      return { distinctChars: cache.size, minWidthPx: min, maxWidthPx: max };
    },
    restore() { ctx.font = prevFont; },
  };
  return measurer;
}

/** 相对内容盒顶的内容起始基线偏移（半行距分布，等价 CSS half-leading）。 */
function baselineOffset(ctx, fontSpec, pitchPx, fontSizePx) {
  const prev = ctx.font;
  ctx.font = fontSpec;
  const m = ctx.measureText('字Ag');
  const ascent = m.fontBoundingBoxAscent ?? fontSizePx * 0.88;
  const descent = m.fontBoundingBoxDescent ?? fontSizePx * 0.12;
  ctx.font = prev;
  const leading = (pitchPx - (ascent + descent)) / 2;
  return { ascent, descent, leading, offset: leading + ascent };
}

export function bodyFontSpec(spec) {
  return `${spec.fontSizePx}px ${FONT_STACK_BODY}`;
}
export function titleFontSpec(spec, font = 'sans', weight = 700) {
  const stack = font === 'serif' ? FONT_STACK_TITLE_SERIF : FONT_STACK_TITLE_SANS;
  return `${weight} ${spec.titleFontSizePx}px ${stack}`;
}
export function chromeFontSpec(spec) {
  return `${Math.round(14 * spec.density * 100) / 100}px ${FONT_STACK_BODY}`;
}

/**
 * 绘制一页。
 * @param {CanvasRenderingContext2D} ctx
 * @param {{chapter:any, blocks:any[], pages:any[]}} paginated
 * @param {object} spec
 * @param {{pageIndex:number, bookTitle?:string, chrome?:boolean, totalPages?:number}} opts
 */
export function drawPage(ctx, paginated, spec, opts) {
  const {
    pageIndex = 0, bookTitle = '', chrome = true, totalPages,
    theme = THEMES.white, titleFont = 'sans', baselineShiftPx = 0, justify = true, titleWeight = 700,
    titleShiftPx = 0,
  } = opts ?? {};
  const page = paginated.pages[pageIndex];
  if (!page) throw new Error(`页不存在: ${pageIndex}`);

  const W = spec.viewportWidthPx;
  const H = spec.viewportHeightPx;
  const contentTop = spec.topInsetPx;
  const contentLeft = spec.marginPx;

  ctx.save();
  ctx.textAlign = 'left';
  ctx.textBaseline = 'alphabetic';

  // 背景
  ctx.fillStyle = theme.bg;
  ctx.fillRect(0, 0, W, H);

  // 正文（逐行 fillText；每行文本 = 原段文本的 [charStart, charEnd) 切片）
  const bodyFont = bodyFontSpec(spec);
  const { offset } = baselineOffset(ctx, bodyFont, spec.linePitchPx, spec.fontSizePx);
  ctx.font = bodyFont;
  ctx.fillStyle = theme.text;

  const content = paginated.chapter.blocks ?? [];
  const offsetIdx = paginated.syntheticTitleBlock ? 1 : 0;
  // 排版块下标 → 块文本（标题块没有行，填空串；越界也填空串，绘制时自然不画）
  const blockTexts = paginated.blocks.map((_, i) => {
    const cb = content[i - offsetIdx];
    return cb && typeof cb.text === 'string' ? cb.text : '';
  });

  const charWidthCache = new Map();
  const charWidth = (ch) => {
    let w = charWidthCache.get(ch);
    if (w === undefined) { w = ctx.measureText(ch).width; charWidthCache.set(ch, w); }
    return w;
  };

  for (let i = 0; i < page.lines.length; i++) {
    const line = page.lines[i];
    const top = contentTop + page.lineTops[i];
    const text = blockTexts[line.blockIndex].slice(line.charStart, line.charEnd);
    const block = paginated.blocks[line.blockIndex];
    const isParagraph = block?.kind === 'PARAGRAPH';
    // 段首行的缩进已经在断行时从可用宽度里扣除，绘制时按 lineIndexInBlock 补上 x 偏移。
    // 引言（QUOTE）断行时传 firstLineIndentPx=0，故不补偏移 —— 与原版一致。
    const indentPx = isParagraph && line.lineIndexInBlock === 0 ? spec.firstLineIndentPx : 0;
    const baselineY = top + offset + baselineShiftPx;

    // 两端对齐（CSS `text-align:justify`）：段落的非末行把剩余宽度均摊到字间。
    // Android 参考截图实测：满行（15 字）行尾墨迹比自然排版宽 +7~8px ⇒ 原版确实做了 justify。
    const isLastLineInBlock = line.lineIndexInBlock === (block?.lines.length ?? 1) - 1;
    const justifyThisLine = justify && !isLastLineInBlock && text.length > 1;
    if (justifyThisLine) {
      const available = spec.contentWidthPx - indentPx;
      const extra = available - line.widthPx;
      const gap = extra > 0 ? extra / text.length : 0;
      let x = contentLeft + indentPx;
      for (let k = 0; k < text.length; k++) {
        ctx.fillText(text[k], x, baselineY);
        x += charWidth(text[k]) + gap;
      }
    } else {
      ctx.fillText(text, contentLeft + indentPx, baselineY);
    }
  }

  // 章标题（只在本章第一页且该页以标题块开头时绘制）
  if (page.startsWithTitle && paginated.titleText) {
    const titleFontStr = titleFontSpec(spec, titleFont, titleWeight);
    const tm = baselineOffset(ctx, titleFontStr, spec.titleFontSizePx, spec.titleFontSizePx);
    ctx.font = titleFontStr;
    ctx.fillStyle = theme.text;
    const titleTop = contentTop + spec.titleMarginTopPx;
    ctx.fillText(paginated.titleText, contentLeft, titleTop + tm.offset + baselineShiftPx + titleShiftPx);
  }

  // 顶栏 / 页脚（14sp，次要色；与 Android 一样是覆盖在正文上的 chrome）
  if (chrome) {
    const chromeFont = chromeFontSpec(spec);
    ctx.font = chromeFont;
    ctx.fillStyle = theme.secondary;
    const chromeMetrics = ctx.measureText('书Ag');
    const chromeAscent = chromeMetrics.fontBoundingBoxAscent ?? 14 * spec.density * 0.88;
    // 顶栏标题 bounds [97,34][954,87]（14sp）→ 基线 ≈ 34 + ascent
    ctx.fillText(bookTitle, 97, 34 + chromeAscent);
    // 返回箭头（‹）：63,48 起，字号放大到 24dp 视觉尺寸
    ctx.font = `${Math.round(20 * spec.density)}px ${FONT_STACK_BODY}`;
    ctx.fillText('‹', 63, 34 + chromeAscent + 2);
    // 页脚：页码 14sp，左 63、基线 2366（对齐 tv_page_index bounds [63,2327][178,2376]）
    ctx.font = chromeFont;
    ctx.fillText(`${pageIndex + 1}/${totalPages ?? paginated.pages.length}`, 63, 2366);
  }

  ctx.restore();
}

export function fontMetricsOf(ctx, fontSpec, pitchPx, fontSizePx) {
  const prev = ctx.font;
  ctx.font = fontSpec;
  const m = ctx.measureText('字Ag');
  const ascent = m.fontBoundingBoxAscent ?? fontSizePx * 0.88;
  const descent = m.fontBoundingBoxDescent ?? fontSizePx * 0.12;
  ctx.font = prev;
  const leading = (pitchPx - (ascent + descent)) / 2;
  return { ascent, descent, leading, baselineOffsetPx: leading + ascent, naturalLineHeightPx: ascent + descent };
}

/**
 * 逐像素分析一页的墨迹带（等价 `research/reverse-engineering/reader-pixels.py` 的
 * 「背景色众数 + 行带检测 + 行首/列边界」思路，但用于 canvas 输出）。
 *
 * @returns {{bands:Array<{top:number,bottom:number,height:number,inkLeft:number,inkRight:number,inkPx:number}>}}
 */
export function measureInk(ctx, spec, { bg = THEMES.white.bg, lumaThreshold = 90, minInkPx = 3, yFrom = 0, yTo = null } = {}) {
  const W = spec.viewportWidthPx;
  const H = spec.viewportHeightPx;
  const from = Math.max(0, Math.floor(yFrom));
  const to = Math.min(H, Math.floor(yTo ?? H));
  const img = ctx.getImageData(0, from, W, to - from).data;

  const [br, bgG, bb] = [1, 3, 5].map((i) => parseInt(bg.slice(i, i + 2), 16));
  const bgLuma = 0.299 * br + 0.587 * bgG + 0.114 * bb;

  const rowInk = new Int32Array(to - from);
  const rowLeft = new Int32Array(to - from).fill(Number.MAX_SAFE_INTEGER);
  const rowRight = new Int32Array(to - from).fill(-1);
  for (let y = 0; y < to - from; y++) {
    let count = 0;
    let left = Number.MAX_SAFE_INTEGER;
    let right = -1;
    const rowBase = y * W * 4;
    for (let x = 0; x < W; x++) {
      const o = rowBase + x * 4;
      const luma = 0.299 * img[o] + 0.587 * img[o + 1] + 0.114 * img[o + 2];
      if (Math.abs(luma - bgLuma) > lumaThreshold) {
        count++;
        if (x < left) left = x;
        if (x > right) right = x;
      }
    }
    rowInk[y] = count;
    if (count > 0) { rowLeft[y] = left; rowRight[y] = right; }
  }

  const bands = [];
  let start = -1;
  for (let y = 0; y < rowInk.length; y++) {
    const isInk = rowInk[y] >= minInkPx;
    if (isInk && start < 0) start = y;
    if ((!isInk || y === rowInk.length - 1) && start >= 0) {
      const end = isInk ? y : y - 1;
      let left = Number.MAX_SAFE_INTEGER;
      let right = -1;
      let inkPx = 0;
      for (let k = start; k <= end; k++) {
        if (rowInk[k] > 0) {
          left = Math.min(left, rowLeft[k]);
          right = Math.max(right, rowRight[k]);
          inkPx += rowInk[k];
        }
      }
      bands.push({
        top: start + from,
        bottom: end + from,
        height: end - start + 1,
        inkLeft: left === Number.MAX_SAFE_INTEGER ? null : left,
        inkRight: right < 0 ? null : right,
        inkPx,
      });
      start = -1;
    }
  }
  return { bands, bgLuma };
}

export { REF_DENSITY };
