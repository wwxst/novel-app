#!/usr/bin/env node
// Capture a device screenshot through the MuMu root-shell channel (adb fallback).
// Usage: node tools/capture.mjs <out-dir> [label]
// Writes screen.png + evidence.json (sha256, size, timestamp, command provenance).
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdirSync, writeFileSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const MM = 'D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe';
const [, , outDir, label = ''] = process.argv;
if (!outDir) { console.error('usage: node tools/capture.mjs <out-dir> [label]'); process.exit(2); }
if (existsSync(join(outDir, 'screen.png'))) {
  console.error(`refusing to overwrite ${join(outDir, 'screen.png')}`);
  process.exit(3);
}

function sh(cmd) {
  return execFileSync(MM, ['sh', '-v', '0', '-c', cmd], { maxBuffer: 64 * 1024 * 1024, encoding: 'buffer' });
}

sh('screencap -p /sdcard/__cap.png');
// MuMuManager's sh channel discards stdout without a trailing newline, so append
// an END marker and strip it before decoding.
const raw = sh('base64 -w0 /sdcard/__cap.png; echo __END__').toString('utf8');
const b64 = raw.replace(/[\r\n]/g, '').replace(/__END__$/, '');
const png = Buffer.from(b64, 'base64');
if (png.length < 24 || png.readUInt32BE(0) !== 0x89504e47) {
  console.error(`capture failed: got ${png.length} bytes, b64 length ${b64.length}`);
  process.exit(4);
}

// PNG IHDR: width/height at bytes 16..24
const width = png.readUInt32BE(16);
const height = png.readUInt32BE(20);
const sha256 = createHash('sha256').update(png).digest('hex');

mkdirSync(outDir, { recursive: true });
writeFileSync(join(outDir, 'screen.png'), png);
const evidence = {
  channel: 'MuMuManager sh (root) — adb forwarding unavailable',
  label,
  capturedAt: new Date().toISOString(),
  command: 'screencap -p /sdcard/__cap.png ; base64 -w0 /sdcard/__cap.png',
  path: join(outDir, 'screen.png'),
  bytes: png.length,
  sha256,
  width,
  height,
};
writeFileSync(join(outDir, 'evidence.json'), JSON.stringify(evidence, null, 1), 'utf8');
console.log(JSON.stringify(evidence));
