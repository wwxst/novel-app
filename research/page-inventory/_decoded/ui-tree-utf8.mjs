// Print a readable tree from a uiautomator XML, UTF-8 safe (avoids PowerShell redirect mojibake).
// Usage: node ui-tree-utf8.mjs <ui.xml> [out.txt]
import { readFileSync, writeFileSync } from 'node:fs';

const [, , xmlPath, outPath] = process.argv;
const xml = readFileSync(xmlPath, 'utf8');
const PKG = 'com.dragon.read.oversea.gp:id/';
const decode = (s) =>
  s.replace(/&quot;/g, '"').replace(/&#10;/g, '\\n').replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>');
const tagRe = /<(\/?)([A-Za-z0-9_.:-]+)((?:\s+[A-Za-z0-9_.:-]+="(?:[^"]*)")*)\s*(\/?)>/g;
const attrRe = /([A-Za-z0-9_.:-]+)="([^"]*)"/g;
const out = [];
let depth = 0;
let m;
while ((m = tagRe.exec(xml)) !== null) {
  const closing = m[1] === '/';
  const tag = m[2];
  const selfClosing = m[4] === '/';
  if (closing) { depth = Math.max(0, depth - 1); continue; }
  if (tag === 'hierarchy') continue;
  const attrs = {};
  let a;
  while ((a = attrRe.exec(m[3] || '')) !== null) attrs[a[1]] = decode(a[2]);
  attrRe.lastIndex = 0;
  const id = (attrs['resource-id'] || '').replace(PKG, '');
  const cls = (attrs.class || '').replace('android.widget.', '').replace('android.view.', '').replace('androidx.', '');
  const text = attrs.text || '';
  const desc = attrs['content-desc'] || '';
  let line = `${'  '.repeat(depth)}${cls} ${id ? '#' + id : ''} ${attrs.bounds || ''}`;
  if (text) line += ` "${text.length > 50 ? text.slice(0, 50) + '…' : text}"`;
  if (desc) line += ` desc="${desc}"`;
  const f = [];
  if (attrs.clickable === 'true') f.push('click');
  if (attrs.scrollable === 'true') f.push('scroll');
  if (f.length) line += ` {${f.join(',')}}`;
  out.push(line);
  if (!selfClosing) depth++;
}
const res = out.join('\n');
if (outPath) { writeFileSync(outPath, res, 'utf8'); console.log('written ' + outPath + ' nodes=' + out.length); }
else console.log(res);
