// Parse decoded AndroidManifest.xml text (from REA inspect-android-package) into a JSON component tree.
// Usage: node parse-manifest.mjs <AndroidManifest.xml> <out.json>
import { readFileSync, writeFileSync } from 'node:fs';

const [, , inPath, outPath] = process.argv;
const xml = readFileSync(inPath, 'utf8');

const tagRe = /<(\/?)([A-Za-z0-9_.:-]+)((?:\s+[A-Za-z0-9_.:-]+="(?:[^"]*)")*)\s*(\/?)>/g;
const attrRe = /([A-Za-z0-9_.:-]+)="([^"]*)"/g;

const root = { tag: '#root', attrs: {}, children: [] };
const stack = [root];
let m;
while ((m = tagRe.exec(xml)) !== null) {
  const [, closing, tag, attrText, selfClose] = m;
  if (closing === '/') {
    if (stack.length > 1) stack.pop();
    continue;
  }
  const attrs = {};
  let a;
  while ((a = attrRe.exec(attrText)) !== null) attrs[a[1]] = a[2];
  attrRe.lastIndex = 0;
  const node = { tag, attrs, children: [] };
  stack[stack.length - 1].children.push(node);
  if (!selfClose) stack.push(node);
}

const key = (attrs, name) => attrs[`android:${name}`] ?? attrs[name];

const comps = [];
for (const node of root.children) {
  if (node.tag !== 'manifest') continue;
  const app = node.children.find((c) => c.tag === 'application');
  const out = {
    manifestAttrs: node.attrs,
    application: app ? app.attrs : {},
    activities: [],
    aliases: [],
    services: [],
    receivers: [],
    providers: [],
    queries: [],
  };
  if (app) {
    for (const c of app.children) {
      if (!['activity', 'activity-alias', 'service', 'receiver', 'provider'].includes(c.tag)) continue;
      const name = key(c.attrs, 'name') || '';
      const filters = [];
      const meta = [];
      for (const ch of c.children) {
        if (ch.tag === 'intent-filter') {
          const f = { priority: key(ch.attrs, 'priority'), actions: [], categories: [], data: [] };
          for (const g of ch.children) {
            if (g.tag === 'action') f.actions.push(key(g.attrs, 'name'));
            else if (g.tag === 'category') f.categories.push(key(g.attrs, 'name'));
            else if (g.tag === 'data') {
              const d = {};
              for (const k of ['scheme', 'host', 'port', 'path', 'pathPrefix', 'pathPattern', 'pathAdvancedPattern', 'mimeType']) {
                const v = key(g.attrs, k);
                if (v !== undefined) d[k] = v;
              }
              f.data.push(d);
            }
          }
          filters.push(f);
        } else if (ch.tag === 'meta-data') {
          meta.push({ name: key(ch.attrs, 'name'), value: key(ch.attrs, 'value'), resource: key(ch.attrs, 'resource') });
        }
      }
      const rec = {
        kind: c.tag,
        name: name.startsWith('.') ? 'com.dragon.read.oversea.gp' + name : name,
        exported: key(c.attrs, 'exported'),
        launchMode: key(c.attrs, 'launchMode'),
        process: key(c.attrs, 'process'),
        taskAffinity: key(c.attrs, 'taskAffinity'),
        theme: key(c.attrs, 'theme'),
        configChanges: key(c.attrs, 'configChanges'),
        screenOrientation: key(c.attrs, 'screenOrientation'),
        targetActivity: c.tag === 'activity-alias' ? key(c.attrs, 'targetActivity') : undefined,
        meta,
        filters,
      };
      if (c.tag === 'activity') out.activities.push(rec);
      else if (c.tag === 'activity-alias') out.aliases.push(rec);
      else if (c.tag === 'service') out.services.push(rec);
      else if (c.tag === 'receiver') out.receivers.push(rec);
      else out.providers.push(rec);
    }
  }
  for (const q of node.children.filter((c) => c.tag === 'queries')) {
    for (const intent of q.children.filter((c) => c.tag === 'intent')) {
      const r = { actions: [], categories: [], data: [] };
      for (const g of intent.children) {
        if (g.tag === 'action') r.actions.push(key(g.attrs, 'name'));
        else if (g.tag === 'category') r.categories.push(key(g.attrs, 'name'));
        else if (g.tag === 'data') r.data.push({ ...g.attrs });
      }
      out.queries.push(r);
    }
  }
  comps.push(out);
}

writeFileSync(outPath, JSON.stringify(comps[0], null, 1), 'utf8');
const c = comps[0];
console.log(
  JSON.stringify({
    activities: c.activities.length,
    aliases: c.aliases.length,
    services: c.services.length,
    receivers: c.receivers.length,
    providers: c.providers.length,
    withFilters: c.activities.filter((x) => x.filters.length).length,
  }),
);
