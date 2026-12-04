#!/usr/bin/env node
// P21 / BFIX3：从设备已保存的 PNG 拉取一帧（配合同一 MuMu root-shell 内的
// `input tap …; screencap -p /sdcard/xxx.png` 连拍，避免 host 往返错过 loading 窗口）。
//
// Usage: node implementation/android/tools/capture_guest.mjs <guestPngPath> <outDir> [label]
// Writes screen.png + evidence.json（sha256 / 尺寸 / 采集时间 / 命令溯源）。
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const MM = 'D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe';
const [, , guestPath, outDir, label = ''] = process.argv;
if (!guestPath || !outDir) {
  console.error('usage: node implementation/android/tools/capture_guest.mjs <guestPngPath> <outDir> [label]');
  process.exit(2);
}

function sh(cmd) {
  return execFileSync(MM, ['sh', '-v', '0', '-c', cmd], { maxBuffer: 64 * 1024 * 1024, encoding: 'buffer' });
}

const raw = sh(`base64 -w0 ${guestPath}; echo __END__`).toString('utf8');
const b64 = raw.replace(/[\r\n]/g, '').replace(/__END__$/, '');
const png = Buffer.from(b64, 'base64');
if (png.length < 24 || png.readUInt32BE(0) !== 0x89504e47) {
  console.error(`capture failed: got ${png.length} bytes`);
  process.exit(4);
}
const width = png.readUInt32BE(16);
const height = png.readUInt32BE(20);
const sha256 = createHash('sha256').update(png).digest('hex');

mkdirSync(outDir, { recursive: true });
writeFileSync(join(outDir, 'screen.png'), png);
writeFileSync(join(outDir, 'evidence.json'), JSON.stringify({
  channel: 'MuMuManager sh (root) — adb forwarding unavailable',
  label,
  capturedAt: new Date().toISOString(),
  guestPath,
  command: `base64 -w0 ${guestPath}`,
  path: join(outDir, 'screen.png'),
  bytes: png.length,
  sha256,
  width,
  height,
}, null, 1), 'utf8');
console.log(JSON.stringify({ label, sha256, bytes: png.length, width, height, guestPath }));
