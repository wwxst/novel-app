// Read a text file that may be UTF-16LE(BOM) or UTF-8; print head lines.
import { readFileSync } from 'node:fs';
const f = process.argv[2];
const b = readFileSync(f);
let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
if (t.charCodeAt(0) === 0xfeff) t = t.slice(1);
const lines = t.split(/\r?\n/);
const n = Number(process.argv[3] || 20);
console.log('lines=' + lines.length);
console.log(lines.slice(0, n).join('\n'));
