// Web 截图 + 数据采集（单进程内起静态服务器，避免后台服务被回收）。
// 用法：node tools/capture_web.mjs
//
// 说明：Edge CLI `--window-size=411,914 --force-device-scale-factor=2.625` 在本机
// 实测得到的是 483.0×916.2 的 Flutter 逻辑视口（截图仍为 1079×2399），且
// `--virtual-time-budget` 会在中文字体回退完成前截图；因此按任务允许的兜底方案，
// 改用 playwright-core + channel=msedge，视口精确设为 411×914 @ DPR 2.625。
import { spawn } from 'node:child_process';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { chromium } from '../../web-reader/node_modules/playwright-core/index.mjs';

const PORT = 8799;
const BASE = `http://127.0.0.1:${PORT}`;
const SCREENSHOT_DIR = 'screenshots';

const server = spawn(process.execPath, ['tools/serve.mjs', String(PORT)], {
  stdio: ['ignore', 'pipe', 'pipe'],
});
server.stdout.on('data', (data) => process.stdout.write(`[server] ${data}`));
server.stderr.on('data', (data) => process.stderr.write(`[server] ${data}`));
await new Promise((resolve) => setTimeout(resolve, 800));

function pngSize(path) {
  const buffer = readFileSync(path);
  return { width: buffer.readUInt32BE(16), height: buffer.readUInt32BE(20) };
}

async function waitForDump(page, timeout = 45000) {
  await page.waitForFunction(
    () => {
      try {
        const value = JSON.parse(document.title);
        return typeof value.pages === 'number';
      } catch {
        return false;
      }
    },
    { timeout },
  );
  return JSON.parse(await page.title());
}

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
page.on('pageerror', (error) => console.error('pageerror:', String(error)));
page.on('console', (message) => {
  if (message.type() === 'error') console.error('console.error:', message.text());
});

mkdirSync(SCREENSHOT_DIR, { recursive: true });
const report = { base: BASE, viewport: { width: 411, height: 914, dpr: 2.625 }, pages: [] };
let dump = null;

for (let index = 0; index < 8; index++) {
  const startedAt = Date.now();
  await page.goto(`${BASE}/?dump=1&page=${index}`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  dump = await waitForDump(page);
  const dataReadyMs = Date.now() - startedAt;
  await page.waitForTimeout(400);
  const file = `${SCREENSHOT_DIR}/web-page-${index}.png`;
  await page.screenshot({ path: file });
  const size = pngSize(file);
  report.pages.push({ index, file, dataReadyMs, screenshotSize: size });
  console.log(`page ${index}: dataReady=${dataReadyMs}ms screenshot=${size.width}x${size.height}`);
}

// debug 叠加层（含 paginate 中位数、字体回退耗时、首帧、linesPerPage）。
await page.goto(`${BASE}/?debug=1&dump=1&page=0`, { waitUntil: 'domcontentloaded', timeout: 60000 });
const debugDump = await waitForDump(page);
await page.waitForTimeout(400);
const debugFile = `${SCREENSHOT_DIR}/debug-web-page-0.png`;
await page.screenshot({ path: debugFile });
report.debug = { file: debugFile, screenshotSize: pngSize(debugFile), dump: debugDump };

await browser.close();
server.kill();

writeFileSync('build/web_dump.json', `${JSON.stringify(dump, null, 2)}\n`);
writeFileSync('build/web_capture_report.json', `${JSON.stringify(report, null, 2)}\n`);
console.log(JSON.stringify({ linesPerPage: dump.linesPerPage, totalLines: dump.totalLines, pages: dump.pages, ...report.pages[0] }, null, 2));
