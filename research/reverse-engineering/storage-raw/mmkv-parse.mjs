// MMKV file reader (best-effort): decode key/value pairs from a pulled MMKV file.
// Layout observed: [uint32 actualSize][varint marker 0xFFFFFF][entries...]
// entry = varint(keyLen) key varint(valueLen) value
// string value = varint(strLen) utf8  |  numeric value = raw little-endian bytes (int32/64) or varint
import { readFileSync } from 'node:fs';

const path = process.argv[2];
const buf = readFileSync(path);
let pos = 4;
function varint() {
  let v = 0, shift = 0, b;
  do {
    b = buf[pos++];
    v += (b & 0x7f) * 2 ** shift;
    shift += 7;
    if (pos > buf.length) return null;
  } while (b & 0x80 && shift < 35);
  return v;
}
if (buf.length > 8 && buf[4] === 0xff && buf[5] === 0xff && buf[6] === 0xff && buf[7] === 0x07) pos = 8;
const rows = [];
while (pos < buf.length) {
  const keyLen = varint();
  if (!keyLen || keyLen > 256 || pos + keyLen > buf.length) break;
  const key = buf.subarray(pos, pos + keyLen).toString('utf8');
  if (!/^[\x20-\x7e\uff00-\uffff\u4e00-\u9fff]+$/.test(key)) break;
  pos += keyLen;
  const valLen = varint();
  if (!valLen || pos + valLen > buf.length) break;
  const raw = buf.subarray(pos, pos + valLen);
  pos += valLen;
  let val;
  const innerLen = raw[0];
  const asText = raw.subarray(1).toString('utf8');
  if (innerLen === raw.length - 1 && /^[\x09\x0a\x0d\x20-\x7e]*$/.test(asText)) {
    val = { kind: 'string', text: asText };
  } else if (raw.length === 1) {
    val = { kind: 'int', n: raw[0] };
  } else if (raw.length === 4) {
    val = { kind: 'int32le', n: raw.readInt32LE(0) };
  } else if (raw.length === 8) {
    val = { kind: 'int64le', n: Number(raw.readBigInt64LE(0)) };
  } else {
    val = { kind: 'binary', len: raw.length, hex: raw.subarray(0, 24).toString('hex') };
  }
  rows.push({ key, val });
}
console.log(`file=${path} entries=${rows.length}`);
for (const r of rows) {
  const v = r.val;
  const s = v.kind === 'string' ? `string ${JSON.stringify(v.text.length > 160 ? v.text.slice(0, 160) + '...' : v.text)}` : v.kind === 'binary' ? `${v.kind} len=${v.len} hex=${v.hex}` : `${v.kind} ${v.n}`;
  console.log(`  ${r.key}\t=> ${s}`);
}
