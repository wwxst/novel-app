/**
 * 反方 B 证据探针：Web 原型（Canvas 2D 正文）在"可选/可搜/读屏/桌面排版/缩放/离线"六项上的可复现检查。
 *
 * 用法（先起服务）：
 *   node prototypes/web-reader/server.mjs 8123
 *   node research/three-platform-review/ui-b/probe-web-canvas.mjs
 *
 * 输出：ui-b/probe-web-canvas.json + ui-b/shot-*.png
 * 依赖：prototypes/web-reader/node_modules/playwright-core（1.65.x）+ 本机 msedge
 */
import { chromium } from '../../../prototypes/web-reader/node_modules/playwright-core/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const BASE = process.env.BASE ?? 'http://127.0.0.1:8123';
const out = { generatedAt: new Date().toISOString(), base: BASE, runs: [] };

const shot = async (page, name) => {
  const p = path.join(__dirname, `shot-${name}.png`);
  await page.screenshot({ path: p });
  return path.basename(p);
};

const readChapterText = async (page) => {
  const idx = await (await page.request.get(`${BASE}/mock/chapters/9000000000000000003/index.json`)).json();
  const ch = idx.chapters.find((c) => c.chapter_index === 2) ?? idx.chapters[0];
  const body = await (await page.request.get(`${BASE}/mock/chapters/9000000000000000003/${ch.chapter_id}.json`)).json();
  const texts = (body.blocks ?? []).map((b) => b.text).filter((t) => typeof t === 'string' && t.length > 10);
  return { chapterId: ch.chapter_id, needle: texts[0].slice(0, 10), fullLen: texts.join('').length };
};

const domProbe = async (page) => page.evaluate(() => {
  const canvas = document.querySelector('canvas');
  const rect = canvas?.getBoundingClientRect();
  const selRange = document.createRange();
  selRange.selectNodeContents(document.body);
  const sel = window.getSelection();
  sel.removeAllRanges();
  sel.addRange(selRange);
  const selected = sel.toString();
  const ax = {
    canvasRole: canvas?.getAttribute('role') ?? null,
    canvasAriaLabel: canvas?.getAttribute('aria-label') ?? null,
    canvasTabIndex: canvas?.tabIndex ?? null,
    imgLikeAlt: canvas?.getAttribute('alt') ?? null,
  };
  return {
    canvasCount: document.querySelectorAll('canvas').length,
    canvasBacking: canvas ? { width: canvas.width, height: canvas.height } : null,
    canvasCss: rect ? { x: +rect.x.toFixed(2), y: +rect.y.toFixed(2), w: +rect.width.toFixed(2), h: +rect.height.toFixed(2) } : null,
    bodyInnerTextLen: document.body.innerText.length,
    bodyTextContentLen: document.body.textContent.length,
    selectedLen: selected.length,
    selectedSample: selected.replace(/\s+/g, ' ').slice(0, 80),
    visibleTextNodes: [...document.body.childNodes].filter((n) => n.nodeType === 3 && n.textContent.trim()).length,
    domTextInPage: (document.body.innerText || '').replace(/\s+/g, ''),
    overflow: getComputedStyle(document.body).overflow,
    scrollHeight: document.scrollingElement?.scrollHeight ?? null,
    clientHeight: document.scrollingElement?.clientHeight ?? null,
    innerWidth: window.innerWidth, innerHeight: window.innerHeight,
    dpr: window.devicePixelRatio,
    visualViewportScale: window.visualViewport?.scale ?? null,
    serviceWorkerRegs: null,
    ax,
  };
});

const browser = await chromium.launch({ channel: 'msedge', headless: true });

async function run(label, viewport, work) {
  const ctx = await browser.newContext({ viewport, deviceScaleFactor: viewport.dpr, isMobile: false, hasTouch: false });
  const page = await ctx.newPage();
  const rec = { label, viewport, httpErrors: [], consoleErrors: [] };
  page.on('response', (r) => { if (r.status() >= 400) rec.httpErrors.push(`${r.status()} ${r.url()}`); });
  page.on('console', (m) => { if (m.type() === 'error') rec.consoleErrors.push(m.text()); });
  await work(page, rec);
  await ctx.close();
  out.runs.push(rec);
  return rec;
}

// ---- 0. 取一句正文，作为"页面上是否存在可搜索文本"的针 ----
const boot = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2.625 });
const bpage = await boot.newPage();
await bpage.goto(BASE + '/', { waitUntil: 'domcontentloaded' });
const { needle, fullLen, chapterId } = await readChapterText(bpage);
await boot.close();
out.needle = { chapterId, needle, chapterTextLen: fullLen };

// ---- 1. 移动基线：DOM 文本 / 选择 / a11y / 查找 ----
await run('mobile-412x915@2.625', { width: 412, height: 915, dpr: 2.625 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  const d = await page.evaluate((nd) => {
    const text = document.body.innerText.replace(/\s+/g, '');
    return {
      domHasNeedle: text.includes(nd.replace(/\s+/g, '')),
      domHasCanvasChars: text.length,
    };
  }, needle);
  rec.dom = { ...(await domProbe(page)), ...d };
  rec.shot = await shot(page, 'mobile');

  // a11y：CDP 全树里是否存在与正文同名的 StaticText
  const cdp = await page.context().newCDPSession(page);
  await cdp.send('Accessibility.enable');
  const tree = await cdp.send('Accessibility.getFullAXTree');
  const names = tree.nodes.map((n) => n.name?.value).filter((v) => typeof v === 'string');
  rec.axTree = {
    nodeCount: tree.nodes.length,
    staticTextNodes: tree.nodes.filter((n) => n.role?.value === 'StaticText').length,
    namedNodes: names.length,
    containsNeedle: names.some((v) => v.includes(needle)),
    sampleNames: names.slice(0, 8),
  };
  rec.serviceWorker = await page.evaluate(async () => (await navigator.serviceWorker.getRegistrations()).length);
  rec.findInPage = { needleInDomText: (await page.evaluate(() => document.body.innerText)).includes(needle) };
});

// ---- 2. 桌面端：1440×900（DPR 1），固定 1080×2400 画布是否溢出/裁切/重排 ----
await run('desktop-1440x900@1', { width: 1440, height: 900, dpr: 1 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  rec.dom = await domProbe(page);
  rec.desktop = await page.evaluate(() => {
    const c = document.querySelector('canvas').getBoundingClientRect();
    return {
      canvasBottomCss: +(c.y + c.height).toFixed(2),
      viewportBottomCss: window.innerHeight,
      unreachablePx: Math.max(0, +(c.y + c.height - window.innerHeight).toFixed(2)),
      canScroll: document.scrollingElement.scrollHeight > window.innerHeight,
      bodyOverflow: getComputedStyle(document.body).overflow,
      columnWidthRatio: +(c.width / window.innerWidth).toFixed(3),
    };
  });
  rec.shot = await shot(page, 'desktop-1440x900');
});

// ---- 3. 浏览器缩放等价：同一 CSS 视口下 DPR 1.0/1.5/2.0 → 画布 CSS 尺寸与正文物理高度 ----
await run('zoom-dpr-1.5', { width: 1440, height: 900, dpr: 1.5 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  rec.dom = await domProbe(page);
  rec.zoom = await page.evaluate(() => {
    const c = document.querySelector('canvas');
    return { cssWidth: c.getBoundingClientRect().width, backingWidth: c.width, dpr: window.devicePixelRatio };
  });
  rec.shot = await shot(page, 'zoom-dpr1.5');
});
await run('zoom-dpr-2', { width: 1440, height: 900, dpr: 2 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  rec.dom = await domProbe(page);
  rec.zoom = await page.evaluate(() => {
    const c = document.querySelector('canvas');
    return { cssWidth: c.getBoundingClientRect().width, backingWidth: c.width, dpr: window.devicePixelRatio };
  });
  rec.shot = await shot(page, 'zoom-dpr2');
});

// ---- 4. 载入后放大（等价浏览器 Ctrl+ / 视觉缩放）：1080 位图被拉伸 → 是否模糊 ----
await run('zoom-after-load', { width: 1440, height: 900, dpr: 1 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  const before = await page.evaluate(() => ({ dpr: window.devicePixelRatio, cssW: document.querySelector('canvas').getBoundingClientRect().width }));
  const cdp = await page.context().newCDPSession(page);
  await cdp.send('Emulation.setPageScaleFactor', { pageScaleFactor: 2 });
  const after = await page.evaluate(() => ({ scale: window.visualViewport.scale, cssW: document.querySelector('canvas').getBoundingClientRect().width, dpr: window.devicePixelRatio }));
  rec.zoomAfterLoad = { before, after };
  rec.shot = await shot(page, 'zoom-after-load-2x');
});

// ---- 5. 断网 + 强制刷新：无 Service Worker 时 Web 端离线能力 ----
await run('offline-reload', { width: 412, height: 915, dpr: 2.625 }, async (page, rec) => {
  await page.goto(BASE + '/', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__READY__ === true, null, { timeout: 60000 });
  await page.context().setOffline(true);
  let err = null;
  try {
    await page.reload({ waitUntil: 'domcontentloaded', timeout: 15000 });
  } catch (e) { err = String(e).slice(0, 200); }
  rec.offline = {
    reloadError: err,
    readyAfterOffline: await page.evaluate(() => window.__READY__ === true).catch(() => null),
    canvasPresent: await page.evaluate(() => !!document.querySelector('canvas')).catch(() => null),
  };
});

await browser.close();
fs.writeFileSync(path.join(__dirname, 'probe-web-canvas.json'), JSON.stringify(out, null, 2), 'utf8');
console.log(JSON.stringify({ runs: out.runs.map((r) => ({ label: r.label, desktop: r.desktop, offline: r.offline, zoom: r.zoom, axTree: r.axTree, dom: r.dom && { canvasCss: r.dom.canvasCss, innerTextLen: r.dom.bodyInnerTextLen, selectedLen: r.dom.selectedLen, domHasNeedle: r.dom.domHasNeedle, count: r.dom.canvasCount } })), needle: out.needle }, null, 2));
