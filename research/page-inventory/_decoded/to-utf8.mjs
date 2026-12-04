// Convert a possibly UTF-16LE file to UTF-8 in place (or to stdout).
import { readFileSync, writeFileSync } from 'node:fs';
const [, , f] = process.argv;
const b = readFileSync(f);
let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
if (t.charCodeAt(0) === 0xfeff) t = t.slice(1);
writeFileSync(f, t, 'utf8');
console.log('converted ' + f + ' chars=' + t.length);
