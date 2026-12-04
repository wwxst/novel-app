// Batch: search string resources by exact value list (from aapt2 dump resources).
// Usage: node res-values.mjs <aapt2-resources.txt> <values.json>
import { readFileSync } from 'node:fs';
const [, , file, valuesFile] = process.argv;
const b = readFileSync(file);
let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
if (t.charCodeAt(0) === 0xfeff) t = t.slice(1);
const lines = t.split(/\r?\n/);
const entries = [];
let cur = null;
for (const line of lines) {
  const m = line.match(/^\s+resource\s+0x[0-9a-f]+\s+(\S+)(?:\s+(.*))?$/);
  if (m) {
    const [type, name] = m[1].split('/');
    cur = type === 'string' ? { type, name, values: [] } : null;
    if (cur) entries.push(cur);
    continue;
  }
  if (cur) {
    const mm = line.match(/^\s+\(([^)]*)\)\s+"(.*)"\s*$/);
    if (mm) cur.values.push({ config: mm[1], value: mm[2] });
  }
}
const wanted = JSON.parse(readFileSync(valuesFile, 'utf8'));
for (const w of wanted) {
  const hits = entries.filter((e) => e.values.some((v) => v.config === '' && v.value === w));
  const loose = hits.length ? hits : entries.filter((e) => e.values.some((v) => v.config === '' && v.value.includes(w)));
  console.log(`\n== ${w} (hits=${loose.length})`);
  for (const e of loose.slice(0, 12)) {
    const v = e.values.find((x) => x.config === '') || e.values[0];
    console.log(`  string/${e.name} = ${v.value}`);
  }
}
