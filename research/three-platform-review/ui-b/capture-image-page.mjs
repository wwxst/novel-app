import { chromium } from '../../../prototypes/web-reader/node_modules/playwright-core/index.mjs';
const b = await chromium.launch({ channel: 'msedge', headless: true });
const c = await b.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2.625 });
const p = await c.newPage();
const url = 'http://127.0.0.1:8123/?book=9000000000000000001&chapter=1&page=1&perf=0';
await p.goto(url, { waitUntil: 'load' });
await p.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
const info = await p.evaluate(() => ({
  pageIndex: window.__READER__.chapterPage.pageIndex,
  pages: window.__READER__.chapterPage.pageCount,
  linesOnPage: window.__READER__.chapterPage.linesOnPage,
  linesPerPage: window.__READER__.chapterPage.linesPerPageAll,
  startsWithTitle: window.__READER__.chapterPage.startsWithTitle,
}));
await p.screenshot({ path: 'research/three-platform-review/ui-b/shot-image-page-blank.png' });
console.log(JSON.stringify(info));
await b.close();
