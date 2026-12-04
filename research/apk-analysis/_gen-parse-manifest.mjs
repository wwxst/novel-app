// Parse JADX/apktool-decoded AndroidManifest.xml into structured JSON.
// Handles multi-line element attribute lists. Usage: node _gen-parse-manifest.mjs <in.xml> <out.json>
import { readFileSync, writeFileSync } from 'node:fs';

const [, , inFile, outFile] = process.argv;
const raw = readFileSync(inFile, 'utf8');

// Join continuation lines: an element ends when it closes with '>' outside of quotes.
const elements = [];
let buf = '';
let inQuote = false;
for (const ch of raw) {
  if (ch === '"') inQuote = !inQuote;
  if (!inQuote && ch === '>' && buf.trim().startsWith('<')) {
    elements.push(buf.trim() + '>');
    buf = '';
    continue;
  }
  if (!buf.trim() && /\s/.test(ch)) continue; // skip leading whitespace of new element
  buf += ch;
}
if (buf.trim()) elements.push(buf.trim());

const attrRe = /([A-Za-z0-9_:.\-]+)="([^"]*)"/g;
function parseAttrs(s) {
  const o = {};
  let m;
  attrRe.lastIndex = 0;
  while ((m = attrRe.exec(s))) o[m[1]] = m[2];
  return o;
}

const out = {
  package: null,
  usesSdk: {},
  permissions: [],
  features: [],
  application: null,
  components: [],
  queries: [],
  queriesPackages: [],
  queriesIntents: [],
};
const stack = [];
let appObj = null;
const pushComponent = (c) => out.components.push(c);

for (const el of elements) {
  if (el.startsWith('<?') || el.startsWith('<!--') || el.startsWith('<!')) continue;
  if (el.startsWith('</')) {
    const name = el.slice(2, -1).trim();
    const top = stack[stack.length - 1];
    if (name === 'intent-filter') {
      if (top && top.kind === 'intent-filter') {
        stack.pop();
        const owner = stack[stack.length - 1];
        if (owner && owner.intentFilters) owner.intentFilters.push(top);
      }
    } else if (['activity', 'activity-alias', 'service', 'receiver', 'provider'].includes(name)) {
      if (top && top.kind === name) {
        stack.pop();
        pushComponent(top);
      }
    } else if (name === 'application') {
      if (top && top.kind === 'application') {
        stack.pop();
        out.application = top;
        appObj = null;
      }
    } else if (top && top.kind === name) {
      if (top.kind === 'queries') {
        out.queriesPackages = top.packages || [];
        out.queriesIntents = top.intents || [];
      }
      stack.pop();
    }
    continue;
  }
  const mm = el.match(/^<([A-Za-z0-9_.\-]+)((?:\s+[A-Za-z0-9_:.\-]+="[^"]*")*)\s*(\/?)>$/);
  if (!mm) { continue; }
  const [, tag, attrStr, selfClose] = mm;
  const a = parseAttrs(attrStr);
  const top = stack[stack.length - 1];

  if (tag === 'manifest') {
    out.package = a['package'] || null;
    out.versionCode = a['android:versionCode'];
    out.versionName = a['android:versionName'];
    out.compileSdkVersion = a['android:compileSdkVersion'];
  } else if (tag === 'uses-sdk') {
    out.usesSdk = { minSdkVersion: a['android:minSdkVersion'], targetSdkVersion: a['android:targetSdkVersion'] };
  } else if (tag === 'uses-permission' || tag === 'uses-permission-sdk-23') {
    out.permissions.push({ name: a['android:name'], maxSdkVersion: a['android:maxSdkVersion'] || null });
  } else if (tag === 'uses-feature') {
    out.features.push(a);
  } else if (tag === 'application') {
    appObj = { kind: 'application', attributes: a, metaData: [], intentFilters: [] };
    if (selfClose) { out.application = appObj; appObj = null; } else stack.push(appObj);
  } else if (['activity', 'activity-alias', 'service', 'receiver', 'provider'].includes(tag)) {
    const c = { kind: tag, name: a['android:name'], attributes: a, intentFilters: [] };
    if (tag === 'activity-alias') c.targetActivity = a['android:targetActivity'];
    if (tag === 'provider') c.authorities = a['android:authorities'];
    if (selfClose) pushComponent(c); else stack.push(c);
  } else if (tag === 'intent-filter') {
    const f = { kind: 'intent-filter', actions: [], categories: [], data: [], priority: a['android:priority'] || null, autoVerify: a['android:autoVerify'] || null };
    if (selfClose) { if (top && top.intentFilters) top.intentFilters.push(f); } else stack.push(f);
  } else if (tag === 'action' && top && top.kind === 'intent-filter') {
    top.actions.push(a['android:name']);
  } else if (tag === 'category' && top && top.kind === 'intent-filter') {
    top.categories.push(a['android:name']);
  } else if (tag === 'data' && top && top.kind === 'intent-filter') {
    top.data.push(a);
  } else if (tag === 'meta-data' && top && (top.kind === 'application' || ['activity', 'activity-alias', 'service', 'receiver', 'provider'].includes(top.kind))) {
    const rec = { name: a['android:name'], value: a['android:value'] ?? a['android:resource'] ?? null };
    if (top.kind === 'application') top.metaData.push(rec);
    else (top.metaData ||= []).push(rec);
  } else if (tag === 'queries') {
    if (!selfClose) stack.push({ kind: 'queries', packages: [], intents: [] });
  } else if (tag === 'package' && top && top.kind === 'queries') {
    top.packages.push(a['android:name']);
  } else if (tag === 'intent' && top && top.kind === 'queries') {
    if (selfClose) top.intents.push({ actions: [], categories: [], data: [] });
    else stack.push({ kind: 'intent', parent: top, actions: [], categories: [], data: [] });
  } else if ((tag === 'action' || tag === 'category' || tag === 'data') && top && top.kind === 'intent') {
    if (tag === 'action') top.actions.push(a['android:name']);
    else if (tag === 'category') top.categories.push(a['android:name']);
    else top.data.push(a);
  } else if (tag === 'intent' && !selfClose) {
    stack.push({ kind: 'intent', actions: [], categories: [], data: [] });
  } else if (!selfClose) {
    stack.push({ kind: tag, attributes: a });
  }
}

// intent elements under queries: ensure parent linkage
for (const el of []) void el;

writeFileSync(outFile, JSON.stringify(out, null, 1), 'utf8');
const counts = {};
for (const c of out.components) counts[c.kind] = (counts[c.kind] || 0) + 1;
console.log('package:', out.package, '| components:', JSON.stringify(counts), '| perms:', out.permissions.length, '| els:', elements.length);
