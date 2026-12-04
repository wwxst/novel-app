// List activities that appear more than once in the generated page inventory (row count > unique count).
import { readFileSync } from 'node:fs';
const md = readFileSync('research/page-inventory/page-inventory.md', 'utf8');
const counts = new Map();
for (const m of md.matchAll(/\| P-[A-Z]+-\d+ \| [^|]+ \| `([^`]+)` \|/g)) {
  counts.set(m[1], (counts.get(m[1]) || 0) + 1);
}
const dup = [...counts.entries()].filter(([, n]) => n > 1);
console.log('row-activities=' + counts.size + ' duplicates=' + dup.length);
for (const [k, n] of dup) console.log(n + ' x ' + k);
