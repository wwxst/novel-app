import { readFileSync } from 'node:fs';
const b = readFileSync(process.argv[2]);
const txt = b.toString('latin1');
const i = txt.indexOf('{"a":');
if (i >= 0) {
  // find balanced JSON object
  let depth = 0, end = -1;
  for (let k = i; k < txt.length; k++) {
    if (txt[k] === '{') depth++;
    else if (txt[k] === '}') { depth--; if (depth === 0) { end = k; break; } }
  }
  console.log(txt.slice(i, end + 1));
} else console.log('not found');