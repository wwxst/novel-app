// Minimal MMKV file key scanner: prints key names (and optionally value previews
// for explicitly allowed settings files only). Never prints token/cookie/account blobs.
import { readFileSync } from 'node:fs';

const path = process.argv[2];
const showValues = process.argv.includes('--values');
const SKIP_VALUE_KEYS = /(token|cookie|passport|session|secret|key_|uid|user_id|device_id|mobile|phone|email|password|sig|signature|license)/i;

const buf = readFileSync(path);
// MMKV file: [4-byte actualSize][entries...]
let pos = 4;
const out = [];
function readVarint() {
  let v = 0, shift = 0;
  while (pos < buf.length) {
    const b = buf[pos++];
    v |= (b & 0x7f) << shift;
    if ((b & 0x80) === 0) return v >>> 0;
    shift += 7;
    if (shift > 28) return null;
  }
  return null;
}
while (pos < buf.length) {
  const klen = readVarint();
  if (klen === null || klen === 0 || klen > 512) break;
  if (pos + klen > buf.length) break;
  const key = buf.subarray(pos, pos + klen).toString('utf8');
  pos += klen;
  if (!/^[\x09\x0a\x0d\x20-\x7e\u4e00-\u9fff]+$/.test(key)) break;
  const vlen = readVarint();
  if (vlen === null || pos + vlen > buf.length) { out.push({ key, vlen: -1 }); break; }
  const raw = buf.subarray(pos, pos + vlen);
  pos += vlen;
  const printable = /^[\x09\x0a\x0d\x20-\x7e]*$/.test(raw.toString('utf8'));
  let type = 'binary';
  if (vlen === 0) type = 'empty';
  else if (raw[0] === 0x0a && printable) type = 'string';
  else if (printable && vlen <= 64) type = 'ascii-short';
  else type = 'binary';
  out.push({ key, vlen, type, raw });
}
console.log(`file=${path} keys=${out.length}`);
for (const e of out) {
  let line = `  ${e.key}\ttype=${e.type}\tlen=${e.vlen}`;
  if (showValues && e.raw && e.type !== 'binary' && !SKIP_VALUE_KEYS.test(e.key)) {
    let v = e.raw;
    if (e.type === 'string') v = v.subarray(1);
    const s = v.toString('utf8');
    line += `\tvalue=${JSON.stringify(s.length > 120 ? s.slice(0, 120) + '...' : s)}`;
  }
  console.log(line);
}
