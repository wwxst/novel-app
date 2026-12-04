// Inspect structure of cached payload files without dumping content.
// Usage: node inspect-cache.mjs <dir> [maxFiles]
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const dir = process.argv[2];
const max = Number(process.argv[3] || 8);
const files = readdirSync(dir)
  .map((n) => ({ n, s: statSync(join(dir, n)) }))
  .filter((f) => f.s.isFile());
console.log(`dir=${dir} files=${files.length} totalBytes=${files.reduce((a, f) => a + f.s.size, 0)}`);
for (const f of files.slice(0, max)) {
  const buf = readFileSync(join(dir, f.n));
  const head = buf.subarray(0, 120);
  let kind = 'binary';
  const txt = head.toString('utf8');
  if (/^[\x09\x0a\x0d\x20-\x7e]*$/.test(txt)) kind = 'ascii-prefix';
  let detail = '';
  if (txt.trimStart().startsWith('{') || txt.trimStart().startsWith('[')) {
    kind = 'json';
    try {
      const j = JSON.parse(buf.toString('utf8'));
      detail = Array.isArray(j) ? `array(len=${j.length})` : `object(keys=${Object.keys(j).slice(0, 24).join(',')})`;
    } catch {
      detail = 'json-prefix(truncated/invalid full parse)';
    }
  } else {
    detail = `head16=${buf.subarray(0, 16).toString('hex')}`;
  }
  console.log(`${f.n}\tsize=${f.s.size}\tmtime=${new Date(f.s.mtimeMs).toISOString()}\tkind=${kind}\t${detail}`);
}
