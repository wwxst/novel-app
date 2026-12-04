// 独立参照：直接复用 Android 复刻版的 CjkTextBreaker JS 移植（prototypes/web-reader/src）
// + 按 PageComposer.kt 规则装页，得到「Android 复刻版」的分页/每行字数/锚点，
// 作为 Flutter 结果的第三方对照（不是题面给定金标，金标只有页数/行数）。
import { readFileSync, writeFileSync } from 'node:fs';
import { CjkTextBreaker } from '../../web-reader/src/breaker.js';
import { isFullWidth } from '../../web-reader/src/cjk.js';

const chapter = JSON.parse(readFileSync('assets/fixtures/chapter_9101000000000000001.json', 'utf8'));

const measurements = {
  contentWidthPx: 954,
  contentHeightPx: 2187,
  linePitchPx: 138,
  paragraphGapPx: 50,
  firstLineIndentPx: 126,
  titleBlockHeightPx: 186, // 27 + 69 + 90（ReaderTypography.kt 重标定值）
};

const measurer = { widthOf: (char) => (isFullWidth(char) ? 63 : 31.5) };
const breaker = new CjkTextBreaker(measurer);

const blocks = [];
let paginationIndex = 0;
blocks.push({ paginationIndex: paginationIndex++, contentIndex: null, kind: 'title', lines: [] });
for (const [index, block] of chapter.blocks.entries()) {
  if (block.type === 'image') {
    blocks.push({ paginationIndex: paginationIndex++, contentIndex: index, kind: 'image', lines: [] });
  } else {
    const indent = block.type === 'paragraph' ? measurements.firstLineIndentPx : 0;
    blocks.push({
      paginationIndex: paginationIndex++,
      contentIndex: index,
      kind: block.type,
      lines: breaker.breakBlock(block.text, index, measurements.contentWidthPx, indent),
    });
  }
}

const pages = [];
let pageLines = [];
let y = 0;
let pageOpen = false;
let pageHasTitle = false;
let topBlockIndex = null;
let topCharOffset = 0;
let previous = null;
let lastWasTitle = false;

const flush = () => {
  if (!pageOpen) return;
  pages.push({
    pageIndex: pages.length,
    kind: pageHasTitle ? 'title' : 'text',
    topBlockIndex,
    topCharOffset,
    lines: pageLines.map((line) => ({
      blockIndex: line.blockIndex,
      charStart: line.charStart,
      charEnd: line.charEnd,
      charCount: line.charCount,
      lineIndexInBlock: line.lineIndexInBlock,
      topPx: line.topPx,
    })),
    usedHeightPx: y,
  });
  pageLines = [];
  y = 0;
  pageOpen = false;
  pageHasTitle = false;
};

for (const block of blocks) {
  if (block.kind === 'image') {
    flush();
    pages.push({
      pageIndex: pages.length,
      kind: 'image',
      topBlockIndex: block.contentIndex,
      topCharOffset: 0,
      lines: [],
      usedHeightPx: 0,
    });
    previous = block.paginationIndex;
    lastWasTitle = false;
    continue;
  }
  if (block.kind === 'title') {
    flush();
    pageOpen = true;
    pageHasTitle = true;
    topBlockIndex = null;
    topCharOffset = 0;
    y = measurements.titleBlockHeightPx;
    previous = block.paginationIndex;
    lastWasTitle = true;
  }
  for (const line of block.lines) {
    for (;;) {
      const isPageStart = !pageOpen;
      if (isPageStart) {
        pageOpen = true;
        topBlockIndex = line.blockIndex;
        topCharOffset = line.charStart;
      }
      const gap =
        !isPageStart && block.kind !== 'title' && !lastWasTitle && previous !== null && previous !== block.paginationIndex
          ? measurements.paragraphGapPx
          : 0;
      if (!isPageStart && y + gap + measurements.linePitchPx > measurements.contentHeightPx) {
        flush();
        continue;
      }
      line.topPx = y + gap;
      pageLines.push(line);
      y = y + gap + measurements.linePitchPx;
      previous = block.paginationIndex;
      lastWasTitle = false;
      break;
    }
  }
}
flush();

const blocksWithLines = new Map();
for (const page of pages) {
  for (const line of page.lines) {
    if (!blocksWithLines.has(line.blockIndex)) blocksWithLines.set(line.blockIndex, []);
    blocksWithLines.get(line.blockIndex).push(line.charCount);
  }
}

const result = {
  reference: 'Android replica CjkTextBreaker + PageComposer (JS port, reader-spec constants)',
  constants: measurements,
  pages: pages.length,
  totalLines: pages.reduce((sum, page) => sum + page.lines.length, 0),
  linesPerPage: pages.map((page) => page.lines.length),
  firstLineChars: pages.map((page) => (page.lines.length ? page.lines[0].charCount : 0)),
  anchors: pages.map((page) => ({ page: page.pageIndex, blockIndex: page.topBlockIndex, charOffset: page.topCharOffset })),
  pageUsedHeightPx: pages.map((page) => page.usedHeightPx),
  blockCharCounts: chapter.blocks.map((block, index) => blocksWithLines.get(index) ?? []),
  pageLineCharCounts: pages.map((page) => page.lines.map((line) => line.charCount)),
};

writeFileSync('build/android_reference.json', `${JSON.stringify(result, null, 2)}\n`);
console.log(
  JSON.stringify(
    {
      pages: result.pages,
      totalLines: result.totalLines,
      linesPerPage: result.linesPerPage,
      firstLineChars: result.firstLineChars,
      anchors: result.anchors,
      blockCharCounts: result.blockCharCounts,
    },
    null,
    2,
  ),
);
