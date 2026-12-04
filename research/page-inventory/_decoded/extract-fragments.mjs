// Extract com.dragon.read.*Fragment top-level class names from the REA search-android-classes JSON (UTF-16 safe).
import { readFileSync, writeFileSync } from 'node:fs';
const f = 'research/page-inventory/_decoded/classes-fragment.json';
const b = readFileSync(f);
let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
if (t.charCodeAt(0) === 0xfeff) t = t.slice(1);
const j = JSON.parse(t);
const n = j.data.normalized_result;
const key = Object.keys(n).find((k) => Array.isArray(n[k]) || (n[k] && Array.isArray(n[k].class_names)));
let list = [];
if (Array.isArray(n.class_names)) list = n.class_names;
else if (n.classes && Array.isArray(n.classes)) list = n.classes.map((c) => c.name || c.class_name || c);
else {
  const arrKey = Object.keys(n).find((k) => Array.isArray(n[k]));
  list = arrKey ? n[arrKey] : [];
}
console.log('keys=' + Object.keys(n).join(',') + ' total=' + list.length);
const clean = list.filter((x) => typeof x === 'string' && x.startsWith('com.dragon.read.') && !x.includes('$'));
// group by package (drop class)
const g = {};
for (const c of clean) {
  const i = c.lastIndexOf('.');
  const pkg = c.slice(0, i);
  const cls = c.slice(i + 1);
  (g[pkg] ||= []).push(cls);
}
const lines = [];
for (const pkg of Object.keys(g).sort()) {
  lines.push('## ' + pkg);
  for (const cls of g[pkg].sort()) lines.push('  ' + cls);
  lines.push('');
}
writeFileSync('research/page-inventory/_decoded/dragon-fragments.txt', lines.join('\n'), 'utf8');
console.log('top-level fragments=' + clean.length + ' packages=' + Object.keys(g).length);
