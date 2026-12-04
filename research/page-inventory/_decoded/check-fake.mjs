// List inventory activities in the generated md that are NOT in activitys.txt.
import { readFileSync } from 'node:fs';
const all = new Set(
  readFileSync('research/apk-analysis/inventory/activitys.txt', 'utf8')
    .split(/\r?\n/).filter(Boolean).map((l) => l.split(/\s{2,}/)[0]),
);
const md = readFileSync('research/page-inventory/page-inventory.md', 'utf8');
const notReal = new Set();
for (const m of md.matchAll(/\| P-[A-Z]+-\d+ \| [^|]+ \| `([^`]+)` \|/g)) {
  if (!all.has(m[1])) notReal.add(m[1]);
}
console.log('non-inventory rows=' + notReal.size);
for (const n of notReal) console.log(n);
