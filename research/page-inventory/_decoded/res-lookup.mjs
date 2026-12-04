// Look up string resources by name substring or by Chinese value substring from an `aapt2 dump resources` text dump.
// Usage: node res-lookup.mjs <aapt2-resources.txt> name|value <pattern> [limit]
import { readFileSync } from 'node:fs';
const [, , file, mode, pattern, limitArg] = process.argv;
const b = readFileSync(file);
let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
if (t.charCodeAt(0) === 0xfeff) t = t.slice(1);
const limit = Number(limitArg || 200);
const lines = t.split(/\r?\n/);
// entries look like: "    resource 0x7f0x string/name: ..." then "      (default) \"value\"" etc.
const out = [];
let cur = null;
for (const line of lines) {
  const m = line.match(/^\s+resource\s+0x[0-9a-f]+\s+(\S+)(?:\s+(.*))?$/);
  if (m) {
    cur = { type: m[1].split('/')[0], name: m[1].split('/')[1], rest: m[2], values: [] };
    out.push(cur);
    continue;
  }
  if (cur && /^\s+\(([^)]*)\)\s+"(.*)"\s*$/.test(line)) {
    const mm = line.match(/^\s+\(([^)]*)\)\s+"(.*)"\s*$/);
    cur.values.push({ config: mm[1], value: mm[2] });
  } else if (cur && /^\s+\(default\)\s+"(.*)"\s*$/.test(line)) {
    const mm = line.match(/^\s+\(default\)\s+"(.*)"\s*$/);
    cur.values.push({ config: 'default', value: mm[1] });
  }
}
const matched = out.filter((e) => {
  if (mode === 'value') return e.values.some((v) => v.value.includes(pattern));
  return e.name.includes(pattern);
});
console.log(`matched=${matched.length}`);
for (const e of matched.slice(0, limit)) {
  const vals = e.values.filter((v) => v.config === 'default' || v.config === '').slice(0, 2);
  const show = (vals.length ? vals : e.values.slice(0, 2)).map((v) => `[${v.config}] ${v.value}`).join('  ||  ');
  console.log(`${e.type}/${e.name} => ${show}`);
}
