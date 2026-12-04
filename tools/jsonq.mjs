#!/usr/bin/env node
// Read a JSON file (UTF-8 or UTF-16 with BOM) and print a selected dotted path as compact JSON.
// Usage: node tools/jsonq.mjs <file> [path] [--out <file>] [--len N]
import { readFileSync, writeFileSync } from 'node:fs';

const argv = process.argv.slice(2);
const file = argv[0];
const outIdx = argv.indexOf('--out');
const lenIdx = argv.indexOf('--len');
const out = outIdx >= 0 ? argv[outIdx + 1] : null;
const maxLen = lenIdx >= 0 ? Number(argv[lenIdx + 1]) : 4000;
const path = argv.slice(1).filter((a, i, arr) => {
  if (a.startsWith('--')) return false;
  const prev = arr[i - 1];
  if (prev === '--out' || prev === '--len') return false;
  return true;
})[0];

const buf = readFileSync(file);
let txt = buf[0] === 0xff && buf[1] === 0xfe ? buf.toString('utf16le') : buf.toString('utf8');
if (txt.charCodeAt(0) === 0xfeff) txt = txt.slice(1);
const root = JSON.parse(txt);

let value = root;
if (path) {
  for (const seg of path.split('.')) {
    if (value == null) break;
    const m = seg.match(/^(.*)\[(\d+)\]$/);
    if (m) {
      value = value[m[1]]?.[Number(m[2])];
    } else {
      value = value[seg];
    }
  }
}
const text = typeof value === 'string' ? value : JSON.stringify(value, null, 1);
const clipped = text.length > maxLen ? text.slice(0, maxLen) + `\n… [truncated ${text.length - maxLen} chars]` : text;
if (out) { writeFileSync(out, text, 'utf8'); console.log(`wrote ${text.length} chars to ${out}`); }
else console.log(clipped);
