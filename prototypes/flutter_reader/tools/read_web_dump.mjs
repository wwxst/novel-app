// 读取 Web 端分页明细（?dump=1 把 JSON 写进 document.title，Playwright 读 title）。
// 用法：node tools/read_web_dump.mjs [url]
import { chromium } from '../../web-reader/node_modules/playwright-core/index.mjs';
import { writeFileSync, mkdirSync } from 'node:fs';

const url = process.argv[2] ?? 'http://127.0.0.1:8799/?dump=1&page=0';

const browser = await chromium.launch({
  channel: 'msedge',
  headless: true,
  args: ['--disable-gpu', '--hide-scrollbars'],
});
const context = await browser.newContext({
  viewport: { width: 411, height: 914 },
  deviceScaleFactor: 2.625,
});
const page = await context.newPage();
await page.goto(url, { waitUntil: 'networkidle' });
await page.waitForTimeout(8000);
const title = await page.title();
try {
  const parsed = JSON.parse(title);
  mkdirSync('build', { recursive: true });
  writeFileSync('build/web_dump.json', JSON.stringify(parsed, null, 2) + '\n');
  console.log(JSON.stringify(parsed, null, 2));
} catch {
  console.log('RAW_TITLE:', title);
}
await browser.close();
