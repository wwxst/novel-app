// 输出页面清单 ID→名称 对照（供 feature-map 重写引用，避免 ID 错位）
import { readFileSync, writeFileSync } from 'node:fs';
const md = readFileSync('research/page-inventory/page-inventory.md', 'utf8');
const out = [];
for (const l of md.split(/\r?\n/)) {
  const m = l.match(/^\| (P-[A-Z]+-[A-Z0-9]+) \| ([^|]+) \| `?([^|`]*)`? \|/);
  if (!m) continue;
  out.push(`${m[1]} = ${m[2].trim()}`);
}
writeFileSync('research/page-inventory/_decoded/id-map.txt', out.join('\n'), 'utf8');
console.log('rows=' + out.length);
