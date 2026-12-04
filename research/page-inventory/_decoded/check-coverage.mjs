// Verify every com.dragon.read.* activity from inventory appears in the generated page inventory.
import { readFileSync } from 'node:fs';
const all = readFileSync('research/apk-analysis/inventory/activitys.txt', 'utf8')
  .split(/\r?\n/).filter(Boolean).map((l) => l.split(/\s{2,}/)[0])
  .filter((n) => n.startsWith('com.dragon.read.'));
const md = readFileSync('research/page-inventory/page-inventory.md', 'utf8');
const missing = all.filter((a) => !md.includes(a));
const extra = [];
console.log('dragon activities=' + all.length + ' covered=' + (all.length - missing.length) + ' missing=' + missing.length);
console.log(missing.join('\n'));
