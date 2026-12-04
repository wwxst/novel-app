// Aggregate design-relevant literal values from decoded res/layout* and res/drawable* XML.
// Outputs: textSize sp histogram, padding/margin dp histogram, corner radius histogram.
// Usage: node _gen-token-stats.mjs <decodedResDir> <outFile>
import { readdirSync, readFileSync, writeFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const [, , resDir, outFile] = process.argv;

const textSizes = new Map();
const textSizesFiles = new Map();
const paddings = new Map();
const margins = new Map();
const corners = new Map();
const strokeWidths = new Map();

function bump(map, key, file) {
  const e = map.get(key) || { count: 0, files: new Set() };
  e.count++;
  if (e.files.size < 4) e.files.add(file);
  map.set(key, e);
}

const reTextSize = /android:textSize="([^"]+)"/g;
const rePadding = /android:(?:layout_)?padding(?:Left|Right|Top|Bottom|Start|End|Horizontal|Vertical)?="([^"]+)"/g;
const reMargin = /android:layout_margin(?:Left|Right|Top|Bottom|Start|End|Horizontal|Vertical)?="([^"]+)"/g;
const reCorner = /android:radius="([^"]+)"/g;
const reStroke = /android:width="([^"]+)"/g;

function walk(dir) {
  for (const name of readdirSync(dir)) {
    const p = join(dir, name);
    const st = statSync(p);
    if (st.isDirectory()) walk(p);
    else if (name.endsWith('.xml')) {
      const txt = readFileSync(p, 'utf8');
      for (const m of txt.matchAll(reTextSize)) bump(textSizes, m[1], name);
      for (const m of txt.matchAll(rePadding)) bump(paddings, m[1], name);
      for (const m of txt.matchAll(reMargin)) bump(margins, m[1], name);
      for (const m of txt.matchAll(reCorner)) bump(corners, m[1], name);
      for (const m of txt.matchAll(reStroke)) bump(strokeWidths, m[1], name);
    }
  }
}
walk(resDir);

function top(map, n = 30) {
  return [...map.entries()]
    .sort((a, b) => b[1].count - a[1].count)
    .slice(0, n)
    .map(([k, v]) => ({ value: k, count: v.count, sampleFiles: [...v.files] }));
}

const out = {
  textSize: top(textSizes, 40),
  padding: top(paddings, 30),
  margin: top(margins, 30),
  cornerRadius: top(corners, 25),
  strokeWidth: top(strokeWidths, 15),
  distinct: {
    textSize: textSizes.size,
    padding: paddings.size,
    margin: margins.size,
    cornerRadius: corners.size,
  },
};
writeFileSync(outFile, JSON.stringify(out, null, 1), 'utf8');
console.log('textSize distinct', textSizes.size, '| padding', paddings.size, '| margin', margins.size, '| corner', corners.size);
for (const r of out.textSize.slice(0, 15)) console.log('  sp', r.value, r.count);
