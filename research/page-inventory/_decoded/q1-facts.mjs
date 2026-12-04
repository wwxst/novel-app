// Q1 补充取证（轻量版，避免大字符串正则）：输出 q1-facts.txt
import { readFileSync, writeFileSync, existsSync, readdirSync } from 'node:fs';

const txt = (p) => {
  const b = readFileSync(p);
  let t = b[0] === 0xff && b[1] === 0xfe ? b.toString('utf16le') : b.toString('utf8');
  return t.charCodeAt(0) === 0xfeff ? t.slice(1) : t;
};
const out = [];
const log = (s = '') => out.push(s);

// 1) com.dragon.community.*
const mt = JSON.parse(txt('research/page-inventory/_decoded/manifest-tree.json'));
const comm = mt.activities.filter((a) => a.name.startsWith('com.dragon.community.'));
log(`== 1) com.dragon.community.* Activity = ${comm.length}`);
comm.forEach((a) => log(`  ${a.name}  exported=${a.exported}`));

// 2) appwidget 组件
const all = [...mt.activities, ...mt.services, ...mt.receivers, ...mt.providers];
const w = all.filter((a) => a.name.startsWith('com.dragon.read.appwidget.'));
log(`\n== 2) com.dragon.read.appwidget.* 组件 = ${w.length}`);
w.forEach((a) => log(`  [${a.kind}] ${a.name}`));

// 3) aapt2-resources：拆成行，按前缀抓 string 名与默认值（无正则回溯）
const resLines = txt('research/page-inventory/_decoded/aapt2-resources.txt').split(/\r?\n/);
const grab = (prefixList) => {
  const outMap = [];
  let cur = null;
  for (const line of resLines) {
    const t = line.trim();
    if (t.startsWith('resource 0x')) {
      const parts = t.split(/\s+/);
      const full = parts[2] || '';
      cur = prefixList.some((p) => full.startsWith(p)) ? { full, vals: [] } : null;
      if (cur) outMap.push(cur);
      continue;
    }
    if (cur && t.startsWith('() "')) {
      const v = t.slice(4);
      cur.vals.push(v.endsWith('"') ? v.slice(0, -1) : v);
    }
  }
  return outMap;
};
const widgets = grab(['string/app_widget', 'string/widget_']);
log(`\n== 3) app_widget/widget_ 字符串 = ${widgets.length}`);
widgets.forEach((e) => log(`  ${e.full} = ${e.vals[0] || ''}`));

const teens = grab(['string/teen_mode', 'string/teen_children', 'string/teen_']);
log(`\n== 4) teen_* 字符串 = ${teens.length}`);
teens.forEach((e) => log(`  ${e.full} = ${e.vals[0] || ''}`));

// 5) 串池关键词（按行 includes，避免大正则）
const strLines = txt('research/page-inventory/_decoded/aapt2-strings.txt').split(/\r?\n/);
for (const kw of ['年满18岁', '未成年模式', '个人信息保护指引', '用户服务协议', '同意并继续']) {
  const hits = strLines.filter((l) => l.includes(kw));
  log(`\n== 5) 串池「${kw}」命中 ${hits.length}`);
  hits.slice(0, 3).forEach((l) => log('  ' + l.trim().slice(0, 150)));
}

// 6) PopDefiner
const popDir = 'research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop';
if (existsSync(popDir)) {
  const pops = readdirSync(popDir).filter((n) => n.startsWith('PopDefiner$Pop$') && n.endsWith('.smali'));
  log(`\n== 6) PopDefiner Pop 键 = ${pops.length}`);
  const names = pops.map((n) => n.replace('PopDefiner$Pop$', '').replace('.smali', ''));
  ['age_door', 'privacy', 'interest', 'widget', 'teen'].forEach((k) => {
    log(`  含「${k}」: ${names.filter((n) => n.includes(k)).slice(0, 6).join(', ')}`);
  });
} else log('\n== 6) PopDefiner 目录不存在（A 组 decoded 未含 smali_classes16）');

// 7) logcat
const lc = txt('research/runtime/logcat-snapshot1.txt').split(/\r?\n/);
log('\n== 7) logcat 深链/小组件命中');
let n7 = 0;
lc.forEach((l, i) => {
  if (l.includes('START u0 {dat=dragon1967') || l.includes('CONFIRM_PIN_APPWIDGET')) {
    n7++;
    if (n7 <= 6) log(`  L${i + 1}: ${l.trim().slice(0, 190)}`);
  }
});
log(`  命中总数=${n7}`);

// 8) runtime dump 清单
const rtdir = readdirSync('research/runtime').filter((n) => n.startsWith('ui-') || n.startsWith('book_detail'));
log(`\n== 8) research/runtime UI dump 相关文件 = ${rtdir.length}`);
log('  ' + rtdir.join(', '));
log(`  ui-home.xml === ui-interest.xml: ${txt('research/runtime/ui-home.xml') === txt('research/runtime/ui-interest.xml')}`);

// 9) 评论关键词（拆行匹配，避免大正则）
const clues = ['段评', '想法', '名场面', '书评'];
log('\n== 9) 资源值里评论关键词命中行数');
for (const kw of clues) {
  let c = 0;
  const sample = [];
  for (const l of resLines) {
    const p = l.indexOf('() "');
    if (p < 0) continue;
    if (l.indexOf(kw) > p) {
      c++;
      if (sample.length < 3) sample.push(l.trim().slice(0, 110));
    }
  }
  log(`  「${kw}」命中行=${c}；样例: ${sample.join(' | ')}`);
}

writeFileSync('research/page-inventory/_decoded/q1-facts.txt', out.join('\n'), 'utf8');
console.log('written lines=' + out.length);
