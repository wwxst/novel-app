#!/usr/bin/env node
// qa-replica device helper (MuMuManager sh root channel; adb forwarding is broken).
// Usage:
//   node tests/qa/dv.mjs sh "<guest command>"
//   node tests/qa/dv.mjs tap <x> <y>
//   node tests/qa/dv.mjs swipe <x1> <y1> <x2> <y2> [ms]
//   node tests/qa/dv.mjs key <KEYCODE>
//   node tests/qa/dv.mjs shot <relative dir> "<label>" ["<note>"]
//   node tests/qa/dv.mjs start <component>          am start -W, prints TotalTime
// All commands are appended to tests/qa/actions.jsonl (ts, cmd, ms, out).
import { execFileSync } from 'node:child_process';
import { appendFileSync, readFileSync, writeFileSync, existsSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..', '..');
const MM = 'D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe';
const LOG = join(ROOT, 'tests', 'qa', 'actions.jsonl');

const log = (o) => appendFileSync(LOG, JSON.stringify({ ts: new Date().toISOString(), ...o }) + '\n', 'utf8');

function sh(guestCmd) {
  const t0 = Date.now();
  let out = '';
  try {
    out = execFileSync(MM, ['sh', '-v', '0', '-c', `${guestCmd}; echo __QA__`], {
      encoding: 'utf8', maxBuffer: 64 * 1024 * 1024,
    });
  } catch (e) {
    out = `ERROR: ${e.message}`;
  }
  const ms = Date.now() - t0;
  out = out.replace(/\s*__QA__\s*$/, '').trimEnd();
  log({ cmd: guestCmd, ms, out: out.slice(0, 4000) });
  return out;
}

const [cmd, ...rest] = process.argv.slice(2);

switch (cmd) {
  case 'sh':
    console.log(sh(rest.join(' ')));
    break;
  case 'tap':
    console.log(sh(`input tap ${rest[0]} ${rest[1]}`) || `tap ${rest[0]} ${rest[1]}`);
    break;
  case 'swipe': {
    const ms = rest[4] ?? '300';
    console.log(sh(`input swipe ${rest[0]} ${rest[1]} ${rest[2]} ${rest[3]} ${ms}`) || `swipe ${rest.join(' ')}`);
    break;
  }
  case 'key':
    console.log(sh(`input keyevent ${rest[0]}`) || `keyevent ${rest[0]}`);
    break;
  case 'start': {
    const out = sh(`am start -W -n ${rest[0]}`);
    console.log(out);
    break;
  }
  case 'shot': {
    const dir = join(ROOT, rest[0]);
    const label = rest[1] ?? '';
    const note = rest[2] ?? '';
    const res = execFileSync(process.execPath, [join(ROOT, 'tools', 'capture.mjs'), dir, label], {
      encoding: 'utf8', maxBuffer: 64 * 1024 * 1024,
    });
    process.stdout.write(res);
    const evPath = join(dir, 'evidence.json');
    if (existsSync(evPath)) {
      const ev = JSON.parse(readFileSync(evPath, 'utf8'));
      ev.note = note;
      ev.collection = 'qa-replica / task-20 / MuMuManager sh channel (adb forwarding broken)';
      writeFileSync(evPath, JSON.stringify(ev, null, 1), 'utf8');
      log({ action: 'screenshot', dir: rest[0], label, note, sha256: ev.sha256, width: ev.width, height: ev.height });
      console.log(`shot ok: ${rest[0]} sha=${ev.sha256.slice(0, 12)} ${ev.width}x${ev.height}`);
    }
    break;
  }
  default:
    console.error('unknown command', cmd);
    process.exit(2);
}
