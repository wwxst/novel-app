// Dump text/content-desc inventory from uiautomator XML dumps (UTF-8 safe).
// Usage: node ui-inventory.mjs <out.txt> <xml...>
import { readFileSync, writeFileSync } from 'node:fs';

const [, , outPath, ...xmls] = process.argv;
const lines = [];
for (const f of xmls) {
  const s = readFileSync(f, 'utf8');
  const texts = [...s.matchAll(/text="([^"]*)"/g)].map((m) => m[1]).filter(Boolean);
  const descs = [...s.matchAll(/content-desc="([^"]*)"/g)].map((m) => m[1]).filter(Boolean);
  const ids = [...s.matchAll(/resource-id="com\.dragon\.read\.oversea\.gp:id\/([^"]+)"/g)].map((m) => m[1]);
  lines.push(`=== ${f}  nodes=${(s.match(/<node /g) || []).length} texts=${texts.length} descs=${descs.length}`);
  lines.push('  UNIQUE_TEXTS: ' + [...new Set(texts)].join(' | '));
  lines.push('  UNIQUE_DESCS: ' + [...new Set(descs)].join(' | '));
  lines.push('  UNIQUE_IDS: ' + [...new Set(ids)].join(' | '));
  lines.push('');
}
writeFileSync(outPath, lines.join('\n'), 'utf8');
console.log('written ' + outPath);
