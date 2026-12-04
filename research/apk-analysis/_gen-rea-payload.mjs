// Decode a REA JSON envelope (UTF-8 or UTF-16LE) and dump the final MCP payload as UTF-8 JSON.
// Usage: node _gen-rea-payload.mjs <in.json> <out.payload.json> [--evidence]
import { readFileSync, writeFileSync } from 'node:fs';

const [, , inFile, outFile, flag] = process.argv;
const buf = readFileSync(inFile);
let txt = buf[0] === 0xff && buf[1] === 0xfe ? buf.toString('utf16le') : buf.toString('utf8');
if (txt.charCodeAt(0) === 0xfeff) txt = txt.slice(1);
const env = JSON.parse(txt);

const out = { ok: env.ok, evidence_id: env.data?.evidence_id };
if (!env.ok) {
  out.error = env.error;
  writeFileSync(outFile, JSON.stringify(out, null, 1), 'utf8');
  console.log('ERROR', env.error?.message);
  process.exit(0);
}
const calls = env.data.raw_result.calls;
const last = calls[calls.length - 1];
const payload = JSON.parse(last.response.content[0].text);
out.operations = calls.map((c) => c.operation);
out.payload = payload;
writeFileSync(outFile, JSON.stringify(out, null, 1), 'utf8');
console.log('evidence_id:', out.evidence_id);
console.log('operations:', out.operations.join(','));
console.log('payload keys:', Object.keys(payload).join(','));
console.log('bytes:', JSON.stringify(out).length);
if (flag === '--evidence') {
  console.log('confidence:', payload.confidence, '| authority:', payload.authority, '| coverage:', payload.coverage);
}
