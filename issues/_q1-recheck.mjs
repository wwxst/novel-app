// issues/_q1-recheck.mjs
// Q1 产品质疑 · 只读复核脚本（不修改被审查文件）
// 运行：node issues/_q1-recheck.mjs
// 依赖：Node 24（本机 v24.20.0），无第三方包
import { readFileSync, statSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const rd = (p) => readFileSync(join(root, p), 'utf8');
const stat = (p) => (existsSync(join(root, p)) ? statSync(join(root, p)) : null);
const out = [];
const log = (...a) => { const s = a.join(' '); out.push(s); };

// ---------- 解析 page-inventory ----------
const invLines = rd('research/page-inventory/page-inventory.md').split(/\r?\n/);
const rows = [];
for (const l of invLines) {
  if (!/^\| (P-[A-Z]+)-\d+ /.test(l)) continue;
  const c = l.replace(/^\||\|$/g, '').split('|').map(s => s.trim());
  if (c.length < 10) continue;
  rows.push({ ID: c[0], Domain: c[0].split('-')[1], Name: c[1], Class: c[2].replace(/`/g, ''), Entry: c[3], Struct: c[4], DataSrc: c[5], Evidence: c[6], Status: c[7] });
}
const own = rd('research/apk-analysis/inventory/activitys.txt').split(/\r?\n/)
  .filter(l => l.startsWith('com.dragon.read.')).map(l => l.split(/\s+/)[0]).sort();

log('========== A. 覆盖核对（criterion 1 的机械部分）==========');
log(`page-inventory 页面行: ${rows.length}；自有 Activity: ${own.length}`);
const missing = own.filter(c => !rows.some(r => r.Class === c));
const ghostRows = rows.filter(r => r.Class !== 'com.dragon.read.pages.splash.SplashActivity' && !own.includes(r.Class));
log(`自有 Activity 未收录: ${missing.length}；表中非自有 Activity 行: ${ghostRows.length}`);
const byStatus = {}; rows.forEach(r => byStatus[r.Status] = (byStatus[r.Status] || 0) + 1);
log(`研究状态: ${Object.entries(byStatus).map(([k, v]) => `${k}=${v}`).join('，')}`);

log('\n========== B. 证据质量（criterion 4/5/6）==========');
const runtimeEvidence = /截图|UI dump|ui-home|ui-interest|ui-rank|ui-0\d|book_detail\.(xml|tree)/;
const confirmed = rows.filter(r => r.Status === '静态已确认');
log(`静态已确认 ${confirmed.length} 行；其中证据列含截图/UI dump 仅 ${confirmed.filter(r => runtimeEvidence.test(r.Evidence)).length} 行`);
const nameOnly = rows.filter(r => /Activity 命名/.test(r.Evidence) && !/strings|截图|UI dump|intent-filter|Manifest/.test(r.Evidence));
log(`证据列只有「Activity 命名」的行: ${nameOnly.length}`);
log(`数据来源列含「推断」: ${rows.filter(r => /推断/.test(r.DataSrc)).length}/${rows.length}`);
log(`结构摘要/证据提到 加载|空|错误|失败|重试|离线: ${rows.filter(r => /加载|空态|空数据|错误|失败|重试|离线/.test(r.Struct + r.Evidence)).length}`);
const byStruct = {}; rows.forEach(r => byStruct[r.Struct] = (byStruct[r.Struct] || 0) + 1);
log(`结构摘要不同句子数: ${Object.keys(byStruct).length}（244 行共用），最大复用 ${Math.max(...Object.values(byStruct))} 行`);
const manifestButPending = rows.filter(r => r.Status === '待动态验证' && /Manifest|intent-filter/.test(r.Evidence));
log(`证据为 Manifest/intent-filter 却标「待动态验证」: ${manifestButPending.length} 行 -> ${manifestButPending.map(r => r.ID).join(', ')}`);

log('\n========== C. feature-map「页面：」行 P-ID 与清单对齐 ===========');
const invMap = new Map(rows.map(r => [r.ID, r.Name]));
const fmLines = rd('research/product-map/feature-map.md').split(/\r?\n/);
let total = 0; const bad = [], ghostRef = [];
fmLines.forEach((line, i) => {
  if (!/^页面：/.test(line)) return;
  const re = /(P-[A-Z]+-\d+)\s+([^\/、；]+)/g; let m;
  while ((m = re.exec(line))) {
    total++;
    const id = m[1], label = m[2].trim().replace(/[（(].*?[）)]$/, '').trim();
    const name = invMap.get(id);
    if (!name) { ghostRef.push(`L${i + 1} ${id}「${label}」`); continue; }
    if (!(name.includes(label) || label.includes(name.replace(/[（(].*?[）)]/, '').trim()))) bad.push(`L${i + 1} ${id}「${label}」 -> 清单「${name}」`);
  }
});
log(`引用总数 ${total}；名称不符 ${bad.length}；清单中不存在 ${ghostRef.length}`);
log('  清单中不存在: ' + ghostRef.join(' | '));
log('  名称不符（前 20）:');
bad.slice(0, 20).forEach(x => log('    ' + x));

log('\n========== D. 隐藏入口关键词覆盖 ===========');
for (const f of ['research/page-inventory/page-inventory.md', 'research/product-map/feature-map.md', 'research/product-map/navigation-skeleton.md']) {
  const t = rd(f);
  const ks = ['zlink.fqnovel.com', 'reading.snssdk.com', 'fqnovel.ugurl.cn', 'dragon1967', 'text/plain', 'epub', 'AppWidget', 'app_widget', '小组件', '快捷方式'];
  log(`  ${f}: ` + ks.map(k => `${k}=${t.split(k).length - 1}`).join(', '));
}

log('\n========== E. seed=42 抽样 25 个自有 Activity ===========');
// 固定 LCG；与 PowerShell Get-Random 结果不必一致，但本名单可复现（同脚本同版本）
let seed = 42; const rnd = () => (seed = (seed * 1103515245 + 12345) % 2147483648) / 2147483648;
const pool = own.slice(), picked = [];
while (picked.length < 25 && pool.length) picked.push(pool.splice(Math.floor(rnd() * pool.length), 1)[0]);
picked.forEach((cls, i) => {
  const r = rows.find(x => x.Class === cls);
  log(`[${String(i + 1).padStart(2, '0')}] ${cls}`);
  log(`      => ${r ? `${r.ID} | ${r.Name} | ${r.Status} | ${r.Evidence}` : '未收录!!'}`);
});

log('\n========== F. Manifest 事实（manifest.structured.json）==========');
const comps = Object.values(JSON.parse(rd('research/apk-analysis/manifest.structured.json')).components);
const acts = comps.filter(c => c.kind === 'activity');
log(`activity=${acts.length}，含 intentFilter=${acts.filter(a => (a.intentFilters || []).length > 0).length}（components-routing.md L41 称 10）`);
log(`显式 exported=true 的 activity=${acts.filter(a => a.attributes && a.attributes['android:exported'] === 'true').length}；alias=1`);
const appw = comps.filter(c => /^com\.dragon\.read\.appwidget/.test(c.name));
log(`com.dragon.read.appwidget.* 组件=${appw.length}；含 appwidget.provider meta-data=${comps.filter(c => JSON.stringify(c).includes('appwidget.provider')).length}`);
const comm = acts.filter(a => a.name.startsWith('com.dragon.community.'));
log(`com.dragon.community.* Activity=${comm.length}（page-inventory 附录 A 归为第三方 SDK）`);

log('\n========== G. 运行时证据时序与一致性 ===========');
const t = (p) => { const s = stat(p); return s ? s.mtime.toISOString() : 'MISSING'; };
for (const p of ['research/page-inventory/page-inventory.md', 'research/runtime/book_detail.xml', 'research/runtime/ui-home.xml', 'research/runtime/ui-interest.xml', 'research/screenshots/index.md', 'design-spec/original/pages/09-rank-full.md', 'design-spec/original/pages/07-book-detail.md', 'research/runtime/captures.jsonl']) {
  log(`  ${t(p)}  ${p}`);
}
const logcat = rd('research/runtime/logcat-snapshot1.txt').split(/\r?\n/);
logcat.forEach((l, i) => {
  if (/START u0 \{dat=dragon1967/.test(l)) log(`  logcat L${i + 1} 深链实测: ${l.slice(0, 190)}`);
  if (/CONFIRM_PIN_APPWIDGET/.test(l)) log(`  logcat L${i + 1} 小组件实测: ${l.slice(0, 160)}`);
});
log(`  ui-home.xml 与 ui-interest.xml 内容相同: ${rd('research/runtime/ui-home.xml') === rd('research/runtime/ui-interest.xml')}`);

log('\n========== H. 青少年模式字符串（证伪 feature-map L280/L324）==========');
// 注意：_decoded/aapt2-*.txt 是 UTF-16LE（BOM FF FE），必须按 UTF-16 解码
const rd16 = (p) => { const b = readFileSync(join(root, p)); return (b[0] === 0xFF && b[1] === 0xFE) ? b.toString('utf16le') : b.toString('utf8'); };
const res = rd16('research/page-inventory/_decoded/aapt2-resources.txt');
log(`  aapt2-resources 出现 string/teen_mode*: ${(res.match(/string\/teen_mode/g) || []).length} 次`);
const strs = rd16('research/page-inventory/_decoded/aapt2-strings.txt');
log(`  aapt2-strings 出现「未成年模式」: ${(strs.match(/未成年模式/g) || []).length} 次；「年满18岁」: ${(strs.match(/年满18岁/g) || []).length} 次`);

log('\n========== I. 弹窗（PopDefiner）规模 ===========');
const { readdirSync } = await import('node:fs');
const popDir = join(root, 'research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop');
const pops = readdirSync(popDir).filter(n => /^PopDefiner\$Pop\$.*\.smali$/.test(n));
log(`  PopDefiner Pop 弹窗键: ${pops.length} 个（page-inventory 中弹窗类页面仅 P-START-03 1 条 Activity 形式）`);
log(`  样例: ${pops.slice(0, 8).map(n => n.replace(/^PopDefiner\$Pop\$/, '').replace(/\.smali$/, '')).join(', ')} ...`);

console.log(out.join('\n'));
