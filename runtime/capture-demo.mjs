import { createRequire } from 'node:module';
import { mkdirSync } from 'node:fs';
import { join } from 'node:path';

const require = createRequire('D:/Develop/Projects/novel-app/prototypes/web-reader/package.json');
const { chromium } = require('playwright-core');

const out = process.argv[2] || 'runtime/demo';
mkdirSync(out, { recursive: true });

const browser = await chromium.launch({ channel: 'msedge', headless: true });
const ctx = await browser.newContext({
  viewport: { width: 411, height: 914 },
  deviceScaleFactor: 2.625,
});

async function shot(url, file, { waitTitle = false, wait = 6000 } = {}) {
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(String(e)));
  await page.goto(url, { waitUntil: 'load', timeout: 90000 });
  if (waitTitle) {
    await page.waitForFunction(() => document.title && document.title.length > 4, null, { timeout: 60000 }).catch(() => {});
  }
  await page.waitForTimeout(wait);
  await page.screenshot({ path: join(out, file) });
  const size = await page.evaluate(() => ({ w: innerWidth, h: innerHeight, dpr: devicePixelRatio, title: document.title }));
  await page.close();
  return { file, size, errors };
}

const results = [];
results.push(await shot('http://127.0.0.1:8790/', 'flutter-page1.png', { waitTitle: true, wait: 5000 }));

// 翻到第 3 页（点右半屏两次）
{
  const page = await ctx.newPage();
  await page.goto('http://127.0.0.1:8790/', { waitUntil: 'load', timeout: 90000 });
  await page.waitForTimeout(7000);
  for (let i = 0; i < 2; i++) {
    await page.mouse.click(340, 460);
    await page.waitForTimeout(900);
  }
  await page.screenshot({ path: join(out, 'flutter-page3.png') });
  const title = await page.evaluate(() => document.title);
  results.push({ file: 'flutter-page3.png', title });
  await page.close();
}

results.push(
  await shot('http://127.0.0.1:8123/?titleProfile=replica&baselineShift=-6&titleShift=3&justify=1', 'web-calibrated.png', { wait: 4000 })
);

console.log(JSON.stringify(results, null, 1));
await browser.close();
