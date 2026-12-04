#!/usr/bin/env node
// File-based mutual-exclusion lock for the single shared emulator.
// Usage:
//   node tools/device-lock.mjs acquire --owner <name> [--ttl 900]
//   node tools/device-lock.mjs release --owner <name>
//   node tools/device-lock.mjs status
import { readFileSync, writeFileSync, existsSync, unlinkSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';

const ROOT = new URL('..', import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1');
const LOCK = join(ROOT, 'runtime', 'device.lock');
mkdirSync(join(ROOT, 'runtime'), { recursive: true });

const args = process.argv.slice(2);
const cmd = args[0];
const opt = (name, def = null) => {
  const i = args.indexOf(`--${name}`);
  return i >= 0 ? args[i + 1] : def;
};
const now = Date.now();

if (cmd === 'status') {
  if (!existsSync(LOCK)) { console.log(JSON.stringify({ locked: false })); process.exit(0); }
  const cur = JSON.parse(readFileSync(LOCK, 'utf8'));
  console.log(JSON.stringify({ locked: true, ...cur, expired: now > cur.expiresAt }));
  process.exit(0);
}

if (cmd === 'acquire') {
  const owner = opt('owner');
  const ttl = Number(opt('ttl', '900'));
  if (!owner) { console.error('missing --owner'); process.exit(2); }
  if (existsSync(LOCK)) {
    const cur = JSON.parse(readFileSync(LOCK, 'utf8'));
    if (now <= cur.expiresAt && cur.owner !== owner) {
      console.log(JSON.stringify({ acquired: false, busy: true, ...cur }));
      process.exit(3);
    }
  }
  const rec = { owner, acquiredAt: now, expiresAt: now + ttl * 1000, ttlSeconds: ttl };
  writeFileSync(LOCK, JSON.stringify(rec), 'utf8');
  console.log(JSON.stringify({ acquired: true, ...rec }));
  process.exit(0);
}

if (cmd === 'release') {
  const owner = opt('owner');
  if (existsSync(LOCK)) {
    const cur = JSON.parse(readFileSync(LOCK, 'utf8'));
    if (owner && cur.owner !== owner) { console.log(JSON.stringify({ released: false, owner: cur.owner })); process.exit(3); }
    unlinkSync(LOCK);
  }
  console.log(JSON.stringify({ released: true }));
  process.exit(0);
}

console.error('usage: node tools/device-lock.mjs acquire|release|status');
process.exit(2);
