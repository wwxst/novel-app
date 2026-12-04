import { readFileSync } from 'node:fs';
import { join } from 'node:path';
const dir = process.argv[2];
for (const f of ['chapter_hash.bin','text_para_hash.bin','text_para_version_list.bin','book_extra_info.bin','draw_op.bin']) {
  const b = readFileSync(join(dir,f));
  const head = b.subarray(0, 96);
  const ascii = [...head].map(x => (x>=32&&x<127)?String.fromCharCode(x):'.').join('');
  console.log(`### ${f} size=${b.length}`);
  console.log('  ascii96: '+ascii);
  console.log('  hex32:   '+b.subarray(0,32).toString('hex'));
}
const j = JSON.parse(readFileSync(join(dir,'book_extra_info.bin'),'utf8'));
const inner = JSON.parse(j.json_string);
console.log('### book_extra_info envelope: '+JSON.stringify({survival_second:j.survival_second, version:j.version, innerKeys:Object.keys(inner)}));