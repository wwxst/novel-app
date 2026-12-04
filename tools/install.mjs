#!/usr/bin/env node
// Build → push → install the replica APK onto the MuMu guest over the root-shell channel.
// Usage: node tools/install.mjs [apkPath]
import { execFileSync } from 'node:child_process';
import { existsSync } from 'node:fs';

const MM = 'D:\\Program Files\\Netease\\MuMu\\nx_main\\MuMuManager.exe';
const GRADLE = 'D:\\Develop\\tools\\gradle-8.9\\bin\\gradle.bat';
const ROOT = 'D:\\Develop\\Projects\\novel-app';
const apk = process.argv[2] || `${ROOT}\\implementation\\android\\app\\build\\outputs\\apk\\debug\\app-debug.apk`;

function sh(cmd) {
  const out = execFileSync(MM, ['sh', '-v', '0', '-c', `${cmd}`], { maxBuffer: 128 * 1024 * 1024, encoding: 'utf8' });
  return out;
}

if (!existsSync(apk)) {
  console.log('APK missing, building…');
  execFileSync(GRADLE, ['-p', `${ROOT}\\implementation\\android`, 'assembleDebug'], {
    env: { ...process.env, JAVA_HOME: 'D:\\Develop\\tools\\jdk-21', ANDROID_HOME: 'D:\\Develop\\tools\\android-sdk' },
    stdio: 'inherit',
  });
}

console.log('pushing APK…');
execFileSync(process.execPath, [`${ROOT}\\tools\\push.mjs`, apk, '/data/local/tmp/novel-replica.apk'], { stdio: 'inherit' });

// MuMuManager sh drops stdout without a trailing newline; append an END marker.
const res = sh('pm install -r -t /data/local/tmp/novel-replica.apk; echo __END__');
const clean = res.replace(/\r/g, '').replace(/__END__$/, '').trim();
console.log(clean);

const pkg = sh('pm list packages | grep novelreplica; echo __END__').replace(/\r/g, '').replace(/__END__$/, '').trim();
console.log(pkg || 'package not listed');
