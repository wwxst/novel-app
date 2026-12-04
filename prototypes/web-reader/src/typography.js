/**
 * ReaderTypography / ReaderLayoutSpec / ReaderPaginator —— 移植
 * `implementation/android/feature/reader/.../engine/ReaderTypography.kt`（L24-L224）
 * 与 `ReaderPaginator.kt`（L87-L198）。
 *
 * 坐标单位：**设备像素（device px）**，视口 1080×2400 @density 2.625 px/dp。
 * 这样 reader-spec 里的 "138px / 63px / 954px" 可以直接对上，不需要换 CSS px。
 */
import { CjkTextBreaker } from './breaker.js';
import { BlockKind, ComposedBlock, PageComposer, PaginationParams } from './composer.js';

/** 参考设备密度：1080×2400 @420dpi ⇒ 2.625 px/dp（ReaderTypography.REF_DENSITY）。 */
export const REF_DENSITY = 2.625;

/** 24dp 下四档行 pitch（px，实测）—— ReaderTypography.LINE_PITCH_PX_AT_24DP。 */
export const LINE_PITCH_PX_AT_24DP = { '-1': 113, 0: 129, 1: 138, 2: 153 };
/** 24dp 下四档段间额外间距（px，实测）—— ReaderTypography.PARAGRAPH_GAP_PX_AT_24DP。 */
export const PARAGRAPH_GAP_PX_AT_24DP = { '-1': 41, 0: 49, 1: 50, 2: 63 };
/** 页面边距档 → 实测墨迹边距（dp）：0=小20 / 1=适中24 / 2=较大28 / 3=大32 / 4=智能匹配→24。 */
export const PAGE_MARGIN_INK_DP = { 0: 20, 1: 24, 2: 28, 3: 32, 4: 24 };

export const TOP_BAR_HEIGHT_DP = 44.2;   // 实测 116px
export const BOTTOM_BAR_HEIGHT_DP = 37.0; // 实测 97px
export const CHROME_TEXT_SIZE_SP = 14;    // 顶栏/页脚 14sp

/**
 * 章标题三件套的两套取值：
 * - `spec`：reader-spec §2 / design-tokens §8.3 的 CSS 字面值（1.47em、46px、64px）；
 * - `replica`：ReaderTypography.kt L43-L49 用「ink 高比例」重标定后的值（1.10em、27px、90px）。
 * 两套都给出来，是本次评审要回答的关键分歧之一。
 */
export const TITLE_PROFILES = Object.freeze({
  spec: { titleFontEm: 1.47, titleMarginTopRefPx: 46, titleBodyGapRefPx: 64 },
  replica: { titleFontEm: 1.10, titleMarginTopRefPx: 27, titleBodyGapRefPx: 90 },
});

const roundToInt = (v) => Math.round(v); // Kotlin roundToInt：四舍五入（half up，正值）

/**
 * 生成 ReaderLayoutSpec 等价物。
 * @param {{fontSizeDp:number, lineSpacingMode:number, pageMarginMode:number,
 *          viewportWidthPx:number, viewportHeightPx:number, density:number,
 *          titleProfile:'spec'|'replica', paragraphGapOverridePx?:number}} o
 */
export function layoutSpec(o) {
  const {
    fontSizeDp = 24,
    lineSpacingMode = 1,
    pageMarginMode = 1,
    viewportWidthPx = 1080,
    viewportHeightPx = 2400,
    density = REF_DENSITY,
    titleProfile = 'spec',
    paragraphGapOverridePx = null,
  } = o ?? {};

  const tp = TITLE_PROFILES[titleProfile];
  if (!tp) throw new Error(`未知 titleProfile: ${titleProfile}`);

  const fontSizePx = roundToInt(fontSizeDp * density);
  const marginPx = roundToInt((PAGE_MARGIN_INK_DP[pageMarginMode] ?? PAGE_MARGIN_INK_DP[1]) * density);
  const scaleFrom24 = (referencePx) =>
    roundToInt(referencePx * (fontSizeDp / 24.0) * (density / REF_DENSITY));

  const linePitchPx = scaleFrom24(LINE_PITCH_PX_AT_24DP[lineSpacingMode] ?? LINE_PITCH_PX_AT_24DP[1]);
  const paragraphGapPx = paragraphGapOverridePx ??
    scaleFrom24(PARAGRAPH_GAP_PX_AT_24DP[lineSpacingMode] ?? PARAGRAPH_GAP_PX_AT_24DP[1]);
  const topInsetPx = roundToInt(TOP_BAR_HEIGHT_DP * density);
  const bottomInsetPx = roundToInt(BOTTOM_BAR_HEIGHT_DP * density);
  const titleMarginTopPx = roundToInt((tp.titleMarginTopRefPx / REF_DENSITY) * density);
  const titleBodyGapPx = roundToInt((tp.titleBodyGapRefPx / REF_DENSITY) * density);

  return {
    fontSizeDp,
    fontSizePx,
    density,
    lineSpacingMode,
    pageMarginMode,
    titleProfile,
    viewportWidthPx,
    viewportHeightPx,
    topInsetPx,
    bottomInsetPx,
    marginPx,
    contentWidthPx: viewportWidthPx - 2 * marginPx,
    contentHeightPx: viewportHeightPx - topInsetPx - bottomInsetPx,
    linePitchPx,
    paragraphGapPx,
    firstLineIndentPx: 2 * fontSizePx,
    titleFontSizePx: roundToInt(tp.titleFontEm * fontSizePx),
    titleMarginTopPx,
    titleBodyGapPx,
    titleBlockHeightPx: titleMarginTopPx + roundToInt(tp.titleFontEm * fontSizePx) + titleBodyGapPx,
  };
}

/** ReaderLayoutSpec.toPaginationParams() */
export function toPaginationParams(spec) {
  return new PaginationParams({
    contentWidthPx: spec.contentWidthPx,
    contentHeightPx: spec.contentHeightPx,
    linePitchPx: spec.linePitchPx,
    paragraphGapPx: spec.paragraphGapPx,
    firstLineIndentPx: spec.firstLineIndentPx,
    titleBlockHeightPx: spec.titleBlockHeightPx,
  });
}

/**
 * ReaderPaginator —— `ChapterContent` → 断行 → 装页。
 * `chapter` 形如 mock 章节 JSON：{ chapter_id, chapter_index, title, blocks:[{type,text|src}] }
 */
export function paginateChapter(chapter, spec, measurer, isActive = () => true) {
  const composed = buildComposedBlocks(chapter, spec, measurer, isActive);
  const composer = new PageComposer(toPaginationParams(spec));
  const pages = composer.compose(composed.blocks, isActive);
  return {
    chapter,
    spec,
    blocks: composed.blocks,
    pages,
    blockStartOffsets: composed.blockStartOffsets,
    titleText: composed.titleText,
    titleBlockIndex: composed.titleBlockIndex,
    syntheticTitleBlock: composed.syntheticTitleBlock,
    pageCount: pages.length,
  };
}

function buildComposedBlocks(chapter, spec, measurer, isActive) {
  if (!isActive()) throw new Error('分页已取消');

  const content = chapter.blocks ?? [];
  const hasTitleBlock = content[0]?.type === 'title' || content[0]?.type === 'TITLE';
  const breaker = new CjkTextBreaker(measurer);
  const blocks = [];
  const textLengths = [];

  let titleText = null;
  let titleBlockIndex = null;
  const syntheticTitle = !hasTitleBlock && (chapter.title ?? '').trim().length > 0;

  if (syntheticTitle) {
    // 合成章标题块：标题由渲染器单独绘制，块本身不带行，只占 titleBlockHeightPx。
    titleText = chapter.title;
    titleBlockIndex = 0;
    blocks.push(new ComposedBlock(0, BlockKind.TITLE, []));
    textLengths.push(chapter.title.length);
  }

  const offset = syntheticTitle ? 1 : 0;
  content.forEach((block, contentIndex) => {
    if (!isActive()) throw new Error('分页已取消');
    const blockIndex = contentIndex + offset;
    const type = (block.type ?? '').toLowerCase();
    switch (type) {
      case 'title':
        titleText = block.text;
        titleBlockIndex = blockIndex;
        blocks.push(new ComposedBlock(blockIndex, BlockKind.TITLE, []));
        textLengths.push((block.text ?? '').length);
        break;
      case 'quote':
        blocks.push(new ComposedBlock(blockIndex, BlockKind.QUOTE, breaker.breakBlock(
          block.text, blockIndex, spec.contentWidthPx, 0,
        )));
        textLengths.push((block.text ?? '').length);
        break;
      case 'image':
        blocks.push(new ComposedBlock(blockIndex, BlockKind.IMAGE, []));
        textLengths.push(0);
        break;
      case 'paragraph':
      default:
        blocks.push(new ComposedBlock(blockIndex, BlockKind.PARAGRAPH, breaker.breakBlock(
          block.text, blockIndex, spec.contentWidthPx, spec.firstLineIndentPx,
        )));
        textLengths.push((block.text ?? '').length);
        break;
    }
  });

  const blockStartOffsets = [];
  let running = 0;
  blocks.forEach((_, i) => {
    blockStartOffsets.push(running);
    running += textLengths[i];
  });
  blockStartOffsets.push(running);

  return { blocks, blockStartOffsets, titleText, titleBlockIndex, syntheticTitleBlock: syntheticTitle };
}
