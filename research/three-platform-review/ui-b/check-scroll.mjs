import { chromium } from '../../../prototypes/web-reader/node_modules/playwright-core/index.mjs';
const b = await chromium.launch({ channel: 'msedge', headless: true });
const p = await (await b.newContext({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 })).newPage();
await p.goto('http://127.0.0.1:8123/', { waitUntil: 'load' });
await p.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
const before = await p.evaluate(() => ({ y: window.scrollY, sh: document.scrollingElement.scrollHeight, ch: document.scrollingElement.clientHeight, overflow: getComputedStyle(document.body).overflow }));
await p.mouse.move(700, 400); await p.mouse.wheel(0, 600); await p.waitForTimeout(300);
const afterWheel = await p.evaluate(() => ({ y: window.scrollY, visual: window.visualViewport.pageTop }));
await p.keyboard.press('ArrowDown'); await p.keyboard.press('Space'); await p.waitForTimeout(200);
const afterKeys = await p.evaluate(() => ({ y: window.scrollY }));
let clickEffect = null;
try { clickEffect = await p.evaluate(() => ({ handlers: typeof window.onclick, title: document.title })); } catch {}
await p.mouse.click(200, 400); await p.waitForTimeout(300);
const afterClick = await p.evaluate(() => ({ title: document.title, y: window.scrollY, ready: window.__READY__ }));
console.log(JSON.stringify({ before, afterWheel, afterKeys, afterClick }, null, 2));
await b.close();

