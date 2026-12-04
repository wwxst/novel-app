/** 探测：不同 clip 尺寸下 Edge 截图的实际像素尺寸，用于拿到精确 1080×2400。 */
import { chromium } from 'playwright-core';
import { createServer } from '../server.mjs';

const port = 8125;
const server = await new Promise((res) => {
  const s = createServer();
  s.listen(port, '127.0.0.1', () => res(s));
});
const DPR = 2.625;
const browser = await chromium.launch({ channel: 'msedge', headless: true });
const ctx = await browser.newContext({ viewport: { width: 412, height: 916 }, deviceScaleFactor: DPR });
const page = await ctx.newPage();
await page.goto(`http://127.0.0.1:${port}/?perf=0`, { waitUntil: 'load' });
await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 120000 });

const pngSize = (buf) => ({ w: buf.readUInt32BE(16), h: buf.readUInt32BE(20) });
const cases = [
  { name: 'clip=1080/dpr', clip: { x: 0, y: 0, width: 1080 / DPR, height: 2400 / DPR } },
  { name: 'clip=411.4286x914.2857', clip: { x: 0, y: 0, width: 411.4286, height: 914.2857 } },
  { name: 'clip=411.43x914.29', clip: { x: 0, y: 0, width: 411.43, height: 914.29 } },
  { name: 'clip=1080.8/dpr x 2400.8/dpr', clip: { x: 0, y: 0, width: 1080.8 / DPR, height: 2400.8 / DPR } },
  { name: 'fullpage', fullPage: false },
];
for (const c of cases) {
  const buf = await page.screenshot({ type: 'png', scale: 'device', ...(c.clip ? { clip: c.clip } : {}) });
  console.log(c.name, pngSize(buf));
}
// 备选：canvas.toDataURL（精确 1080×2400，无浏览器重采样）
const dataUrl = await page.evaluate(() => document.getElementById('page').toDataURL('image/png'));
const raw = Buffer.from(dataUrl.split(',')[1], 'base64');
console.log('canvas.toDataURL', pngSize(raw), raw.length);
await browser.close();
server.close();
process.exit(0);
