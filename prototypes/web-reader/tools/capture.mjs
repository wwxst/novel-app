/**
 * 驱动 Edge（playwright-core, channel=msedge）打开原型页：
 *  1) 取回 window.__READER__ 里的实测 JSON → out/measure.json
 *  2) 截图 → screen.png（1080×2400，正文页 0，spec 标题），
 *     以及两张对照：screen-title-1.10em.png（ReaderTypography 重标定标题）、
 *     screen-nochrome.png（不画顶栏/页脚，用于只看正文的 diff）
 *
 * 用法：node tools/capture.mjs
 * 依赖：playwright-core（`cmd /c npm install playwright-core`），Edge 已安装在
 *       C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright-core';
import { createServer } from '../server.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..');
const OUT = path.join(ROOT, 'out');
fs.mkdirSync(OUT, { recursive: true });

const W = 1080;
const H = 2400;
const DPR = 2.625;
// playwright 的 viewport 必须是整数：用 412×916 的 CSS 视口装下 411.43×914.29 的画布。
// 截图不用 page.screenshot 裁切（Chromium 在 dsf=2.625 下会向下取整到 1079×2399），
// 改用 canvas.toDataURL() 导出 canvas 的 1:1 像素（详见 README「限制」）。
const CSS_W = Math.ceil(W / DPR); // 412
const CSS_H = Math.ceil(H / DPR); // 916

/** 解析 PNG 的 IHDR 宽高（避免引额外依赖）。 */
function pngSize(buf) {
  if (buf.readUInt32BE(0) !== 0x89504e47) return null;
  return { width: buf.readUInt32BE(16), height: buf.readUInt32BE(20) };
}

function startServer(port) {
  return new Promise((resolve, reject) => {
    const server = createServer();
    server.once('error', reject);
    server.listen(port, '127.0.0.1', () => resolve(server));
  });
}

const SHOTS = [
  // 规格字面版：章标题 1.47em / 46 / 64（reader-spec §2 的 CSS 字面值）
  { name: 'screen.png', query: '', key: null },
  // 重标定版：章标题 1.10em / 27 / 90（ReaderTypography.kt 的 ink 高反推值）
  { name: 'screen-title-replica.png', query: '?titleProfile=replica', key: 'measureTitleReplica' },
  // 不画顶栏/页脚：用于只看正文的 diff
  { name: 'screen-nochrome.png', query: '?chrome=0&titleProfile=replica', key: 'measureNoChrome' },
  // reader-spec 默认主题（米黄）：只做视觉记录，不参与与白底参考图的 diff
  { name: 'screen-yellow.png', query: '?theme=yellow&titleProfile=replica', key: 'measureYellow' },
  // 重标定 + 基线校准（正文 -6px、标题 +3px）+ 两端对齐
  { name: 'screen-calibrated.png', query: '?titleProfile=replica&baselineShift=-6&titleShift=3', key: 'measureCalibrated' },
];

async function main() {
  const port = Number(process.env.PORT ?? 8123);
  const server = await startServer(port);
  const base = `http://127.0.0.1:${port}/`;
  console.log(`[capture] server ${base}`);

  const browser = await chromium.launch({
    channel: 'msedge',
    headless: true,
    args: ['--force-color-profile=srgb', '--disable-lcd-text', '--font-render-hinting=none', '--hide-scrollbars'],
  });
  console.log('[capture] edge launched');

  const context = await browser.newContext({
    viewport: { width: CSS_W, height: CSS_H },
    deviceScaleFactor: DPR,
    locale: 'zh-CN',
    colorScheme: 'light',
  });
  const page = await context.newPage();
  page.on('console', (m) => { if (m.type() === 'error') console.log('[page]', m.text()); });
  page.on('pageerror', (e) => console.error('[pageerror]', e.message));

  async function open(query) {
    const url = `${base}${query}`;
    console.log('[capture] goto', url);
    await page.goto(url, { waitUntil: 'load', timeout: 120000 });
    await page.waitForFunction(
      () => window.__READY__ === true || document.body.dataset.ready === 'error',
      null,
      { timeout: 180000 },
    );
    const err = await page.evaluate(() => document.body.dataset.ready === 'error'
      ? document.getElementById('measure-json').textContent
      : null);
    if (err) throw new Error(`page error: ${err}`);
  }

  const sizes = {};
  let result = null;

  for (const shot of SHOTS) {
    await open(shot.query);
    const raw = await page.screenshot({ path: path.join(OUT, `page-screenshot-${shot.name}`), type: 'png', scale: 'device' });
    sizes[`page-screenshot-${shot.name}`] = pngSize(raw);

    const dataUrl = await page.evaluate(() => document.getElementById('page').toDataURL('image/png'));
    const buf = Buffer.from(dataUrl.split(',')[1], 'base64');
    fs.writeFileSync(path.join(ROOT, shot.name), buf);
    sizes[shot.name] = pngSize(buf);
    console.log(`[capture] ${shot.name}`, sizes[shot.name], 'browser composite:', sizes[`page-screenshot-${shot.name}`]);
    if (sizes[shot.name].width !== W || sizes[shot.name].height !== H) {
      throw new Error(`截图尺寸不是 ${W}×${H}：${JSON.stringify(sizes[shot.name])}`);
    }

    if (!result) {
      result = await page.evaluate(() => window.__READER__);
    } else if (shot.key) {
      result[shot.key] = await page.evaluate(() => ({
        spec: window.__READER__.spec,
        config: { fontTitle: window.__READER__.config.fontTitle, theme: window.__READER__.config.theme },
        chapterPage: window.__READER__.chapterPage,
        charCounts: window.__READER__.charCounts,
        pixels: window.__READER__.pixels,
      }));
    }
  }

  // 第 2 页（无章标题）单独取一份像素实测：用来量"行盒内 ink 偏移"和满行页行数
  await open('?page=1');
  result.page1 = await page.evaluate(() => ({
    spec: window.__READER__.spec,
    chapterPage: window.__READER__.chapterPage,
    pixels: window.__READER__.pixels,
  }));

  result.capture = {
    channel: 'msedge',
    dpr: DPR,
    cssViewport: [CSS_W, CSS_H],
    layoutSizeCss: [W / DPR, H / DPR],
    screenshotSource: 'canvas.toDataURL("image/png")（1 canvas px = 1 设备 px，未经浏览器重采样）',
    screenshotSizes: sizes,
    generatedAt: new Date().toISOString(),
  };
  fs.writeFileSync(path.join(OUT, 'measure.json'), JSON.stringify(result, null, 2), 'utf8');
  console.log('[capture] wrote out/measure.json');

  await browser.close();
  server.close();
  console.log('[capture] done');
  console.log(JSON.stringify(sizes, null, 2));
}

main().catch(async (e) => {
  console.error('[capture] FAILED:', e && e.stack || e);
  process.exit(1);
});
