// 观察 CanvasKit 中文回退字体的下载与绘制时序。
import { spawn } from 'node:child_process';
import { chromium } from '../../web-reader/node_modules/playwright-core/index.mjs';

const PORT = 8799;
const server = spawn(process.execPath, ['tools/serve.mjs', String(PORT)], { stdio: ['ignore', 'ignore', 'inherit'] });
await new Promise((r) => setTimeout(r, 800));

const browser = await chromium.launch({ channel: 'msedge', headless: true, args: ['--disable-gpu', '--hide-scrollbars'] });
const context = await browser.newContext({ viewport: { width: 411, height: 914 }, deviceScaleFactor: 2.625 });
const page = await context.newPage();
const fontResponses = [];
page.on('response', (response) => {
  const url = response.url();
  if (/font|gstatic|woff|ttf|otf/i.test(url)) fontResponses.push({ status: response.status(), url });
});
const started = Date.now();
await page.goto(`http://127.0.0.1:${PORT}/?dump=1&page=0`, { waitUntil: 'domcontentloaded' });
await page.waitForFunction(() => {
  try {
    return typeof JSON.parse(document.title).pages === 'number';
  } catch {
    return false;
  }
}, { timeout: 90000 });
console.log('data ready after', Date.now() - started, 'ms');
for (const target of [0, 2000, 6000, 12000]) {
  const elapsed = Date.now() - started;
  if (target > elapsed) await page.waitForTimeout(target - elapsed);
  const file = `screenshots/glyph-t${Date.now() - started}.png`;
  await page.screenshot({ path: file });
  console.log('screenshot', file, 'at', Date.now() - started, 'ms');
}
console.log('font responses:', JSON.stringify(fontResponses, null, 2));
const resources = await page.evaluate(() =>
  performance
    .getEntriesByType('resource')
    .filter((entry) => /font|gstatic|woff|ttf|otf/i.test(entry.name))
    .map((entry) => ({ name: entry.name, duration: Math.round(entry.duration), transferSize: entry.transferSize })),
);
console.log('font resources:', JSON.stringify(resources, null, 2));
await browser.close();
server.kill();
