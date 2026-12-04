// List application-level <meta-data> entries and receiver actions from the decoded manifest text.
import { readFileSync } from 'node:fs';
const xml = readFileSync('research/page-inventory/_decoded/AndroidManifest.xml', 'utf8');
const appIdx = xml.indexOf('<application');
const firstComp = xml.indexOf('<activity', appIdx);
const head = xml.slice(appIdx, firstComp);
const names = [...head.matchAll(/android:name="([^"]+)"/g)].map((m) => m[1]);
console.log('=== application-section android:name values (' + names.length + ')');
console.log(names.join('\n'));
