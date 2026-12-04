#!/usr/bin/env node
// Push a local file into the MuMu guest through the root-shell channel, in base64 chunks.
// Usage: node tools/push.mjs <host-file> <guest-path> [chunkBytes]
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';

const MM = 'D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe';
const [, , hostFile, guestPath, chunkArg] = process.argv;
if (!hostFile || !guestPath) { console.error('usage: node tools/push.mjs <host-file> <guest-path> [chunkBytes]'); process.exit(2); }
const chunk = Number(chunkArg || 400000);
const fs = await import("node:fs");
const data = readFileSync(hostFile);
const tmp = `${guestPath}.b64`;

function sh(cmd, input) {
  return execFileSync(MM, ['sh', '-v', '0', '-c', cmd], { maxBuffer: 128 * 1024 * 1024, input });
}

sh(`rm -f ${tmp}`);
const parts = Math.ceil(data.length / chunk);
for (let i = 0; i < parts; i++) {
  const slice = data.subarray(i * chunk, (i + 1) * chunk).toString('base64');
  sh(`printf '%s' '${slice}' >> ${tmp}`, null);
  if (i % 10 === 0 || i === parts - 1) console.log(`chunk ${i + 1}/${parts}`);
}
sh(`base64 -d ${tmp} > ${guestPath} && rm -f ${tmp}`);
const out = sh(`sha256sum ${guestPath}; stat -c %s ${guestPath}`).toString('utf8');
console.log(out);
