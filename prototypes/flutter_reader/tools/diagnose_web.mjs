// 诊断 Web 视口/画布尺寸（playwright-core 复用 prototypes/web-reader/node_modules）。
// 用法：node tools/diagnose_web.mjs [url] [outPng]
import { chromium } from '../../web-reader/node_modules/playwright-core/index.mjs';

const url = process.argv[2] ?? 'http://127.0.0.1:8799/?debug=1&page=0';
const out = process.argv[3] ?? 'screenshots/pw-page-0.png';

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
page.on('console', (message) => console.log('console:', message.type(), message.text()));
page.on('pageerror', (error) => console.log('pageerror:', String(error)));
await page.goto(url, { waitUntil: 'networkidle' });
await page.waitForTimeout(6000);
const info = await page.evaluate(() => ({
  innerWidth: window.innerWidth,
  innerHeight: window.innerHeight,
  devicePixelRatio: window.devicePixelRatio,
  visualViewport: window.visualViewport
    ? {
        width: window.visualViewport.width,
        height: window.visualViewport.height,
        scale: window.visualViewport.scale,
        offsetLeft: window.visualViewport.offsetLeft,
        offsetTop: window.visualViewport.offsetTop,
      }
    : null,
  title: document.title,
  canvases: [...document.querySelectorAll('canvas')].map((c) => ({
    attrWidth: c.width,
    attrHeight: c.height,
    clientWidth: c.clientWidth,
    clientHeight: c.clientHeight,
    rect: c.getBoundingClientRect().toJSON(),
  })),
  glassPane: document.querySelector('flt-glass-pane')?.getBoundingClientRect().toJSON() ?? null,
  body: document.body.getBoundingClientRect().toJSON(),
}));
console.log(JSON.stringify(info, null, 2));
await page.screenshot({ path: out });
console.log('screenshot:', out);
await browser.close();
