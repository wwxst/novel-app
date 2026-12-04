/**
 * 本地静态服务器（node 内置 http，无依赖）。
 *
 * 路由：
 *   /mock/**  →  implementation/android/core/net/src/main/assets/mock/**（只读，不修改）
 *   /**       →  prototypes/web-reader/**（本原型）
 *
 * 用途：Canvas 2D 的 measureText / getImageData 在 file:// 下有字体与安全限制，
 * 必须走 http 才能稳定测量与截图。
 *
 * 用法：node server.mjs [port]   （默认 8123）
 */
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PROTOTYPE_DIR = __dirname;
const MOCK_DIR = path.resolve(__dirname, '../../implementation/android/core/net/src/main/assets/mock');

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.woff2': 'font/woff2',
};

function send(res, code, body, type = 'text/plain; charset=utf-8') {
  res.writeHead(code, {
    'Content-Type': type,
    'Cache-Control': 'no-store',
    'Access-Control-Allow-Origin': '*',
  });
  res.end(body);
}

function safeJoin(root, urlPath) {
  const decoded = decodeURIComponent(urlPath.split('?')[0]);
  const joined = path.resolve(root, '.' + decoded);
  const rel = path.relative(root, joined);
  if (rel.startsWith('..') || path.isAbsolute(rel)) return null;
  return joined;
}

export function createServer() {
  return http.createServer((req, res) => {
    let url = new URL(req.url || '/', 'http://127.0.0.1').pathname;
    if (url === '/' || url === '') url = '/index.html';
    const isMock = url.startsWith('/mock/');
    const root = isMock ? MOCK_DIR : PROTOTYPE_DIR;
    const relUrl = isMock ? url.slice('/mock'.length) : url;
    const file = safeJoin(root, relUrl);
    if (!file) return send(res, 400, 'bad path');
    fs.readFile(file, (err, data) => {
      if (err) return send(res, 404, `not found: ${url}`);
      const type = MIME[path.extname(file).toLowerCase()] || 'application/octet-stream';
      send(res, 200, data, type);
    });
  });
}

const isMain = process.argv[1] && path.resolve(process.argv[1]) === path.resolve(fileURLToPath(import.meta.url));
if (isMain) {
  const port = Number(process.argv[2] ?? process.env.PORT ?? 8123);
  createServer().listen(port, '127.0.0.1', () => {
    console.log(`[web-reader] http://127.0.0.1:${port}/  (mock: ${MOCK_DIR})`);
  });
}
