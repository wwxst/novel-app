// Extract printable ASCII/UTF-8 runs from a binary MMKV file (structure only).
// Prints runs of length >= minLen, with the offset. Values > 200 chars are truncated.
import { readFileSync } from 'node:fs';

const path = process.argv[2];
const minLen = Number(process.argv[3] || 5);
const maxPrint = Number(process.argv[4] || 80);
const buf = readFileSync(path);
const runs = [];
let start = -1;
const isPrint = (x) => x >= 0x20 && x < 0x7f;
for (let i = 0; i <= buf.length; i++) {
  if (i < buf.length && isPrint(buf[i])) {
    if (start < 0) start = i;
  } else {
    if (start >= 0) {
      const len = i - start;
      if (len >= minLen) {
        let s = buf.subarray(start, i).toString('utf8');
        if (s.length > maxPrint) s = s.slice(0, maxPrint) + '...';
        runs.push(`${start}\t${len}\t${JSON.stringify(s)}`);
      }
      start = -1;
    }
  }
}
console.log(`file=${path} size=${buf.length} runs=${runs.length}`);
for (const r of runs) console.log(r);
