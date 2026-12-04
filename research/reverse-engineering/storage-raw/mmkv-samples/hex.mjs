import { readFileSync } from 'node:fs';
const b = readFileSync(process.argv[2]);
console.log('size', b.length);
for (let i = 0; i < Math.min(160, b.length); i += 32) {
  const seg = b.subarray(i, i + 32);
  console.log(String(i).padStart(4), seg.toString('hex').replace(/(..)/g, '$1 '), '|', [...seg].map(x => (x >= 32 && x < 127) ? String.fromCharCode(x) : '.').join(''));
}