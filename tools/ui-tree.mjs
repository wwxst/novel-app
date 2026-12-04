#!/usr/bin/env node
// Parse a uiautomator dump XML into an indented, readable tree.
// Usage: node tools/ui-tree.mjs <ui.xml> [out.txt]
import { readFileSync, writeFileSync } from 'node:fs';

const [, , xmlPath, outPath] = process.argv;
if (!xmlPath) {
  console.error('usage: node tools/ui-tree.mjs <ui.xml> [out.txt]');
  process.exit(2);
}

const xml = readFileSync(xmlPath, 'utf8');
const PKG = 'com.dragon.read.oversea.gp:id/';
const out = [];

// Minimal XML tokenizer sufficient for uiautomator dumps (no CDATA, no entities beyond &quot; etc).
const tagRe = /<(\/?)([A-Za-z0-9_.:-]+)((?:\s+[A-Za-z0-9_.:-]+="(?:[^"]*)")*)\s*(\/?)>/g;
const attrRe = /([A-Za-z0-9_.:-]+)="([^"]*)"/g;
const decode = (s) => s.replace(/&quot;/g, '"').replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(Number(d)));

let depth = 0;
let m;
while ((m = tagRe.exec(xml)) !== null) {
  const closing = m[1] === '/';
  const tag = m[2];
  const attrText = m[3] || '';
  const selfClosing = m[4] === '/';
  if (closing) { depth = Math.max(0, depth - 1); continue; }
  if (tag === 'hierarchy') continue;

  const attrs = {};
  let a;
  while ((a = attrRe.exec(attrText)) !== null) attrs[a[1]] = decode(a[2]);
  // reset lastIndex for the next tag's attribute scan
  attrRe.lastIndex = 0;

  const id = (attrs['resource-id'] || '').replace(PKG, '');
  const cls = (attrs.class || '').replace('android.widget.', '').replace('android.view.', '').replace('androidx.', '');
  const text = attrs.text || '';
  const desc = attrs['content-desc'] || '';
  const flags = [];
  if (attrs.clickable === 'true') flags.push('click');
  if (attrs.scrollable === 'true') flags.push('scroll');
  if (attrs['long-clickable'] === 'true') flags.push('longclick');
  if (attrs.checkable === 'true') flags.push(`checked=${attrs.checked}`);
  if (attrs.enabled === 'false') flags.push('disabled');

  let line = `${'  '.repeat(depth)}${cls} id=${id} b=${attrs.bounds || ''}`;
  if (text) line += ` text="${text.length > 60 ? text.slice(0, 60) + '…' : text}"`;
  if (desc) line += ` desc="${desc.length > 40 ? desc.slice(0, 40) + '…' : desc}"`;
  if (flags.length) line += ` {${flags.join(',')}}`;
  out.push(line);

  if (!selfClosing) depth++;
}

const result = out.join('\n');
if (outPath) {
  writeFileSync(outPath, result, 'utf8');
  console.log(`written ${out.length} nodes to ${outPath}`);
} else {
  console.log(result);
}
