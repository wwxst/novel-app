/**
 * 探测：章标题字重（400/500/600/700）对标题墨迹的影响，用于标定参考截图里的标题字重。
 * 输出：out/title-weight/<w>.png（标题区域裁图）+ out/title-weight/summary.json
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright-core';
import { createServer } from '../server.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..');
const OUT = path.join(ROOT, 'out', 'title-weight');
fs.mkdirSync(OUT, { recursive: true });

const port = 8127;
const server = await new Promise((res) => {
  const s = createServer();
  s.listen(port, '127.0.0.1', () => res(s));
});
const browser = await chromium.launch({ channel: 'msedge', headless: true });
const ctx = await browser.newContext({ viewport: { width: 412, height: 916 }, deviceScaleFactor: 2.625 });
const page = await ctx.newPage();

const rows = [];
for (const w of [400, 500, 600, 700]) {
  await page.goto(`http://127.0.0.1:${port}/?titleProfile=replica&baselineShift=-6&titleWeight=${w}&perf=0`, { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 180000 });
  const dataUrl = await page.evaluate(() => document.getElementById('page').toDataURL('image/png'));
  fs.writeFileSync(path.join(OUT, `w${w}.png`), Buffer.from(dataUrl.split(',')[1], 'base64'));
  const band = await page.evaluate(() => window.__READER__.pixels.bands[0]);
  rows.push({ weight: w, titleBand: band });
  console.log('weight', w, JSON.stringify(band));
}
fs.writeFileSync(path.join(OUT, 'summary.json'), JSON.stringify(rows, null, 2), 'utf8');
await browser.close();
server.close();
process.exit(0);
