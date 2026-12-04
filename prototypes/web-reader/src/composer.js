/**
 * PageComposer —— 逐行移植 `PageComposer.kt`（L18-L126）+ `PaginationTypes.kt`。
 *
 * 规则（保持原实现，不做"优化"）：
 * 1. TITLE 块先 flush，再 openPage 并把 y 置为 titleBlockHeightPx；
 * 2. 页内 y 从 0 开始，每放一行 `y += linePitchPx`；跨段先 `y += paragraphGapPx`
 *    （页首第一条段默认不加，`addParagraphGapAtPageTop=false`）；
 * 3. `y + gap + linePitch > contentHeight` → 换页，严格按行断页，段落可跨页；
 * 4. IMAGE 块 break-before/after: always → 独占一页（lines 为空的 PageSlice）；
 * 5. `isActive()` 每行检查一次，取消时抛 CancellationException 等价物。
 */

export class CancellationError extends Error {
  constructor(message = '分页已取消') {
    super(message);
    this.name = 'CancellationError';
  }
}

export const BlockKind = Object.freeze({
  TITLE: 'TITLE',
  PARAGRAPH: 'PARAGRAPH',
  QUOTE: 'QUOTE',
  IMAGE: 'IMAGE',
});

export class PageSlice {
  constructor(pageIndex, topBlockIndex, topCharOffsetInBlock, lines, usedHeightPx = 0,
    lineTops = [], startsWithTitle = false) {
    this.pageIndex = pageIndex;
    this.topBlockIndex = topBlockIndex;
    this.topCharOffsetInBlock = topCharOffsetInBlock;
    this.lines = lines;
    this.usedHeightPx = usedHeightPx;
    /**
     * 移植附加字段（不参与分页决策，纯记录）：每行的行盒顶（相对内容盒顶，px）。
     * Android 侧 PageSlice 没有这个字段，行 y 由绘制层重算；这里记录是为了让渲染器与
     * 分页器共用同一份 y 累积结果，避免两处算术漂移。
     */
    this.lineTops = lineTops;
    /** 本页是否以章标题块开头（用于绘制标题）。 */
    this.startsWithTitle = startsWithTitle;
  }

  get isEmpty() {
    return this.lines.length === 0;
  }
}

export class ComposedBlock {
  constructor(blockIndex, kind, lines) {
    this.blockIndex = blockIndex;
    this.kind = kind;
    this.lines = lines;
  }
}

export class PaginationParams {
  constructor({
    contentWidthPx,
    contentHeightPx,
    linePitchPx,
    paragraphGapPx,
    firstLineIndentPx = 0,
    titleBlockHeightPx = 0,
    addParagraphGapAtPageTop = false,
    imageBreakAlways = true,
  }) {
    if (!(contentWidthPx > 0)) throw new Error('contentWidthPx 必须 > 0');
    if (!(contentHeightPx > 0)) throw new Error('contentHeightPx 必须 > 0');
    if (!(linePitchPx > 0)) throw new Error('linePitchPx 必须 > 0');
    if (!(paragraphGapPx >= 0)) throw new Error('paragraphGapPx 不能为负');
    if (!(firstLineIndentPx >= 0)) throw new Error('firstLineIndentPx 不能为负');
    if (!(titleBlockHeightPx >= 0)) throw new Error('titleBlockHeightPx 不能为负');
    Object.assign(this, {
      contentWidthPx,
      contentHeightPx,
      linePitchPx,
      paragraphGapPx,
      firstLineIndentPx,
      titleBlockHeightPx,
      addParagraphGapAtPageTop,
      imageBreakAlways,
    });
  }
}

export class PageComposer {
  constructor(params) {
    this.params = params;
  }

  compose(blocks, isActive = () => true) {
    const params = this.params;
    const pages = [];
    let pageLines = [];
    let pageLineTops = [];
    let pageStartsWithTitle = false;
    let topBlockIndex = 0;
    let topCharOffsetInBlock = 0;
    let y = 0;
    let previousBlockIndex = null;
    let lastBlockWasTitle = false;
    let pageOpen = false;

    const flush = () => {
      if (!pageOpen) return;
      pages.push(new PageSlice(pages.length, topBlockIndex, topCharOffsetInBlock, pageLines.slice(), y,
        pageLineTops.slice(), pageStartsWithTitle));
      pageLines = [];
      pageLineTops = [];
      pageStartsWithTitle = false;
      y = 0;
      pageOpen = false;
    };

    const openPage = (blockIndex, charOffset) => {
      pageOpen = true;
      topBlockIndex = blockIndex;
      topCharOffsetInBlock = charOffset;
    };

    for (const block of blocks) {
      if (!isActive()) throw new CancellationError();

      if (block.kind === BlockKind.IMAGE && params.imageBreakAlways) {
        flush();
        // 图片独占一页：用空的 lines + 块锚点表示
        pages.push(new PageSlice(pages.length, block.blockIndex, 0, [], y));
        previousBlockIndex = block.blockIndex;
        lastBlockWasTitle = false;
        continue;
      }

      if (block.kind === BlockKind.TITLE) {
        // 章标题独占当前页顶部：先结束上一页
        flush();
        openPage(block.blockIndex, 0);
        y = params.titleBlockHeightPx;
        pageStartsWithTitle = true;
        previousBlockIndex = block.blockIndex;
        lastBlockWasTitle = true;
      }

      for (const line of block.lines) {
        for (;;) {
          if (!isActive()) throw new CancellationError();
          const isPageStart = !pageOpen;
          if (isPageStart) {
            openPage(line.blockIndex, line.charStart);
            if (params.addParagraphGapAtPageTop &&
              previousBlockIndex !== null &&
              previousBlockIndex !== line.blockIndex) {
              y = params.paragraphGapPx;
            }
          }

          // 标题块高度已包含"标题 → 正文首段"的间距，紧随标题的段落不再额外加 paragraphGap。
          const gap = (!isPageStart && block.kind !== BlockKind.TITLE && !lastBlockWasTitle &&
            previousBlockIndex !== null && previousBlockIndex !== line.blockIndex)
            ? params.paragraphGapPx
            : 0;

          if (!isPageStart && y + gap + params.linePitchPx > params.contentHeightPx) {
            // 放不下：结束当前页，重试同一行
            flush();
            continue;
          }

          y += gap;
          pageLines.push(line);
          pageLineTops.push(y);
          y += params.linePitchPx;
          previousBlockIndex = line.blockIndex;
          lastBlockWasTitle = block.kind === BlockKind.TITLE;
          break;
        }
      }
    }
    flush();
    return pages;
  }
}
