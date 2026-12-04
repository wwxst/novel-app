// 对比 flutter_test 指标、Web 端指标、金标与截图像素测量。
// 用法：node tools/compare_metrics.mjs
import { readFileSync, writeFileSync } from 'node:fs';

const test = JSON.parse(readFileSync('build/pagination_metrics.json', 'utf8'));
const web = JSON.parse(readFileSync('build/web_dump.json', 'utf8'));
const android = JSON.parse(readFileSync('build/android_reference.json', 'utf8'));

const GOLD = {
  pages: 8,
  totalLines: 94,
  linesPerPage: [10, 0, 14, 14, 14, 14, 14, 14],
  linePitchPx: 138,
  pageFirstLineChars: [13, 0, 13, 4, 8, 5, 15, 13], // 由 Android 复刻版 13/15 断行规则推得，和 test/web 实测一致
};

const testPages = test.pagination.pages;
const testLinesPerPage = testPages.map((p) => p.lineCount);
const testFirstLineChars = testPages.map((p) => p.firstLineCharCount);
const testBlockLines = test.pagination.blocks.map((b) => b.lineCount);
const testBlockChars = test.pagination.blocks.map((b) => b.lineCharCounts);

const screenshots = [];
for (let i = 0; i < 8; i++) {
  try {
    screenshots.push(JSON.parse(readFileSync(`build/measure-page-${i}.json`, 'utf8')));
  } catch {
    screenshots.push(null);
  }
}

const webBlockChars = web.blockCharCounts;
const blockDiffs = [];
for (let i = 0; i < Math.max(testBlockChars.length, webBlockChars.length); i++) {
  const a = testBlockChars[i] ?? [];
  const b = webBlockChars[i] ?? [];
  if (JSON.stringify(a) !== JSON.stringify(b)) {
    blockDiffs.push({
      blockIndex: i,
      testFontLines: a,
      webNotoLines: b,
      sameLineCount: a.length === b.length,
    });
  }
}

const pitch = screenshots
  .map((s, i) => ({ page: i, median: s?.pitchMedianPx ?? null, mean: s?.pitchMeanPx ?? null, samples: s?.pitchSamplesPx ?? [] }))
  .filter((s) => s.median !== null);

const report = {
  generatedAt: new Date().toISOString(),
  gold: GOLD,
  test: {
    environment: test.environment,
    pages: test.pagination.pageCount,
    totalLines: test.pagination.totalLines,
    linesPerPage: testLinesPerPage,
    firstLineChars: testFirstLineChars,
    blockLines: testBlockLines,
    timingMedianMs: test.timing.medianMs,
    lineMetrics: test.lineMetrics,
  },
  androidReference: {
    pages: android.pages,
    totalLines: android.totalLines,
    linesPerPage: android.linesPerPage,
    firstLineChars: android.firstLineChars,
    blockCharCounts: android.blockCharCounts,
    anchors: android.anchors,
  },
  web: {
    pages: web.pages,
    totalLines: web.totalLines,
    linesPerPage: web.linesPerPage,
    firstLineChars: web.firstLineChars,
    blockLines: web.blockLines,
    fontReadyMs: web.fontReadyMs,
    assetLoadMs: web.assetLoadMs,
    firstFrameMs: web.firstFrameMs,
    timingMedianMs: web.paginateMedianMs,
    timingSamplesMs: web.paginateSamplesMs,
  },
  deltas: {
    testVsGoldPages: test.pagination.pageCount - GOLD.pages,
    testVsGoldLines: test.pagination.totalLines - GOLD.totalLines,
    testVsGoldLinesPerPage: testLinesPerPage.map((n, i) => n - GOLD.linesPerPage[i]),
    webVsGoldPages: web.pages - GOLD.pages,
    webVsGoldLines: web.totalLines - GOLD.totalLines,
    webVsGoldLinesPerPage: web.linesPerPage.map((n, i) => n - GOLD.linesPerPage[i]),
    webVsGoldFirstLineChars: web.firstLineChars.map((n, i) => n - GOLD.pageFirstLineChars[i]),
    testVsWebBlockCharSequenceDiffs: blockDiffs,
    androidVsTestBlockCharSequenceEqual: JSON.stringify(android.blockCharCounts) === JSON.stringify(testBlockChars),
    androidVsWebBlockCharSequenceEqual: JSON.stringify(android.blockCharCounts) === JSON.stringify(webBlockChars),
    androidVsTestPageAnchorsEqual:
      JSON.stringify(android.anchors.map((a) => [a.blockIndex, a.charOffset])) ===
      JSON.stringify(testPages.map((p) => [p.anchor.blockIndex, p.anchor.charOffset])),
    androidVsWebPageAnchorsEqual:
      JSON.stringify(android.anchors.map((a) => [a.blockIndex, a.charOffset])) ===
      JSON.stringify(web.pageAnchors.map((a) => [a.blockIndex, a.charOffset])),
  },
  screenshotPitch: pitch,
};

const json = JSON.stringify(report, null, 2);
writeFileSync('build/gold_compare.json', `${json}\n`);

const pad = (v, n) => String(v).padEnd(n);
console.log('metric'.padEnd(28), 'gold'.padEnd(26), 'flutter_test'.padEnd(26), 'web(Noto)');
console.log('-'.repeat(110));
console.log(pad('pages', 28), pad(GOLD.pages, 26), pad(test.pagination.pageCount, 26), web.pages);
console.log(pad('total lines', 28), pad(GOLD.totalLines, 26), pad(test.pagination.totalLines, 26), web.totalLines);
console.log(pad('lines per page', 28), pad(JSON.stringify(GOLD.linesPerPage), 26), pad(JSON.stringify(testLinesPerPage), 26), JSON.stringify(web.linesPerPage));
console.log(pad('first line chars/page', 28), pad(JSON.stringify(GOLD.pageFirstLineChars), 26), pad(JSON.stringify(testFirstLineChars), 26), JSON.stringify(web.firstLineChars));
console.log(pad('layout line pitch', 28), pad(`${GOLD.linePitchPx}px (52.571dp)`, 26), pad('138px (52.571dp)', 26), '138px (52.571dp)');
console.log(pad('TextPainter line box height', 28), pad('-', 26), pad(`${test.lineMetrics.lineHeightsDp.join(',')}dp`, 26), 'skipped for drawing');
console.log(pad('screenshot pitch median (px)', 28), pad(GOLD.linePitchPx, 26), pad('-', 26), JSON.stringify(pitch.map((p) => p.median)));
console.log(pad('paginate median (ms)', 28), pad('-', 26), pad(test.timing.medianMs, 26), web.paginateMedianMs);
console.log(pad('Android ref pages/lines', 28), pad(`${android.pages}/${android.totalLines}`, 26), `${android.pages === test.pagination.pageCount && android.totalLines === test.pagination.totalLines ? 'MATCH' : 'DIFF'}`, `${android.pages === web.pages && android.totalLines === web.totalLines ? 'MATCH' : 'DIFF'}`);
console.log(
  '\nAndroid reference vs test: block char sequences =',
  JSON.stringify(android.blockCharCounts) === JSON.stringify(testBlockChars) ? 'IDENTICAL' : 'DIFFERENT',
  '; page anchors =',
  JSON.stringify(android.anchors.map((a) => [a.blockIndex, a.charOffset])) ===
    JSON.stringify(testPages.map((p) => [p.anchor.blockIndex, p.anchor.charOffset]))
    ? 'IDENTICAL'
    : 'DIFFERENT',
);
const page2 = screenshots[2];
if (page2) {
  console.log(
    `screenshot page 2: first ink top=${page2.bands[0].top}px, left=${page2.bands[0].left}/${page2.bands[1].left}px, ` +
      `right=${Math.max(...page2.bands.map((b) => b.right))}px, paragraph gaps=${JSON.stringify(page2.paragraphGapSamplesPx)}, ` +
      `footer=${JSON.stringify(page2.footer)}`,
  );
}
console.log('\nper-block char-count sequence differences (test vs web):');
for (const diff of blockDiffs) {
  console.log(`  block ${diff.blockIndex}: test-font ${JSON.stringify(diff.testFontLines)} vs Noto ${JSON.stringify(diff.webNotoLines)} (sameLineCount=${diff.sameLineCount})`);
}
console.log('\nwritten build/gold_compare.json');
