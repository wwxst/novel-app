#!/usr/bin/env node
// Extract component inventory from REA inspect-android-package JSON.
// Usage: node tools/apk-extract.mjs <android-package.json> <outDir>
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { join } from 'node:path';

const [, , jsonPath, outDir] = process.argv;
mkdirSync(outDir, { recursive: true });
const j = JSON.parse(readFileSync(jsonPath, 'utf8'));
const n = j.data.normalized_result;
const xml = n.manifest.text;

// very small pull-parser over the decoded manifest
const tagRe = /<(\/?)([A-Za-z0-9_.:-]+)((?:\s+[A-Za-z0-9_.:-]+="(?:[^"]*)")*)\s*(\/?)>/g;
const attrRe = /([A-Za-z0-9_.:-]+)="([^"]*)"/g;
const rows = { activity: [], 'activity-alias': [], service: [], receiver: [], provider: [], 'uses-permission': [] };
let m;
while ((m = tagRe.exec(xml)) !== null) {
  if (m[1] === '/') continue;
  const tag = m[2];
  if (!rows[tag]) continue;
  const attrs = {};
  let a;
  while ((a = attrRe.exec(m[3])) !== null) attrs[a[1]] = a[2];
  attrRe.lastIndex = 0;
  rows[tag].push(attrs);
}

const sanitize = (s) => (s || '').replace(/^.*\./, (x) => x).trim();
for (const [kind, list] of Object.entries(rows)) {
  if (kind === 'uses-permission') {
    const names = list.map((p) => p['android:name'] || p.name).filter(Boolean);
    writeFileSync(join(outDir, 'permissions.txt'), names.sort().join('\n') + '\n', 'utf8');
    continue;
  }
  const lines = list.map((c) => {
    const name = c['android:name'] || c.name || '';
    const exported = c['android:exported'] ?? '(default)';
    const proc = c['android:process'] || '';
    const taskAff = c['android:taskAffinity'] || '';
    const launch = c['android:launchMode'] || '';
    return [name, `exported=${exported}`, proc && `process=${proc}`, launch && `launchMode=${launch}`, taskAff && `taskAffinity=${taskAff}`].filter(Boolean).join('  ');
  });
  writeFileSync(join(outDir, `${kind}s.txt`), lines.join('\n') + '\n', 'utf8');
}

const basics = {
  package_name: n.package_name,
  version_name: n.version_name,
  version_code: n.version_code,
  min_sdk: n.min_sdk,
  target_sdk: n.target_sdk,
  engine: n.engine,
  class_count: n.class_count,
  resource_count: n.resource_count,
  permission_count: (n.permissions || []).length,
  component_counts: Object.fromEntries(Object.entries(rows).map(([k, v]) => [k, v.length])),
  evidence_id: j.data.evidence_id,
  artifact: j.data.subject,
  limitations: j.data.limitations,
};
writeFileSync(join(outDir, 'package-basics.json'), JSON.stringify(basics, null, 1), 'utf8');
console.log(JSON.stringify({ ...basics, engine: undefined }, null, 1));
