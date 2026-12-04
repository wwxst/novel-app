// 把 §2–§7 分节表统一成 12 列表格，确保 issues/_q1-recheck.mjs 的解析器能索引到新 ID
import { readFileSync, writeFileSync } from 'node:fs';
const f = 'research/page-inventory/_decoded/gen-page-inventory.mjs';
let t = readFileSync(f, 'utf8');
const BT = String.fromCharCode(96);
const un = (s) => s.split('@@').join(BT);

const start = t.indexOf("push('## §2 一级页（Fragment 承载，回应 CH-04）');");
const end = t.indexOf("push('## 附录 A：");
if (start < 0 || end < 0) throw new Error('markers not found');

const lines = [
"// 统一 12 列渲染（与主表同 schema，便于 _q1-recheck.mjs 解析索引）",
"const SECT = (rowsIn, opts) => {",
"  for (const r of rowsIn) push('| ' + r.join(' | ') + ' |');",
"};",
"const row12 = (o) => [o.id, o.name, o.cls, o.entry, o.struct || '@@—@@'.split('@@').join(''), o.src || '接口未取证·纯命名推断', o.ev, o.grade, '未实现', '未验收', o.carry, o.state];",
"",
"push('## §2 一级页（Fragment 承载，回应 CH-04）');",
"push('');",
"push('> 用户停留时间最长的页面，v1 因「只收 Activity」整页缺失。载体类名为类名级证据，**未反编译确认 attach 关系**。');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(LEVEL1.map((r) => row12({ id: r[0], name: r[1], cls: r[3] + '（' + r[2] + '）', entry: r[4], struct: r[5], src: '有线索（截图/UI dump）', ev: r[6], grade: r[7], carry: r[2], state: r[8] })));",
"push('');",
"push('## §3 已观测二级页回填（回应 CH-01 / CH-03）');",
"push('');",
"push('> 跨组证据（C 组截图/design-spec）明确标注「跨组」；Activity 归属若为推断会写明。');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(OBSERVED_PAGES.map((r) => row12({ id: r[0], name: r[1], cls: r[3], entry: r[4], struct: r[5], src: r[6], ev: r[7], grade: r[8], carry: r[2], state: r[9] })));",
"push('');",
"push('## §4 评论/社区自有模块 @@com.dragon.community.*@@（12 条，回应 CH-05/CH-15）');",
"push('');",
"push('> v1 把这 12 个 Activity 归入「第三方 SDK」，导致**段评/书评/名场面整条评论产品线缺失**。它们是 @@com.dragon.*@@ 同开发者域的自有 UGC 模块。');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(COMM.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: r[3], ev: r[4], grade: 'L2 文案已佐证', carry: 'Activity', state: '未观察' })));",
"push('');",
"push('## §5 桌面小组件（AppWidget，18 provider，回应 CH-06）');",
"push('');",
"push('> 载体是 @@AppWidgetProvider@@（BroadcastReceiver），不是 Activity。19 个 @@com.dragon.read.appwidget.*@@ 组件中 18 个 provider，另 1 个系统广播 Receiver。运行时佐证：@@logcat-snapshot1.txt@@ L5811（15:07:15）@@CONFIRM_PIN_APPWIDGET@@。');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(WIDGETS.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: '桌面添加组件（R-06）', ev: r[3], grade: 'L2 文案已佐证', carry: 'AppWidgetProvider(Receiver)', state: '未观察' })));",
"push('');",
"push('## §6 隐藏入口（深链 / 文件 / 推送，回应 CH-07）');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(ENTRIES.map((r) => row12({ id: r[0], name: r[1], cls: r[3], entry: r[4], ev: r[6] + '｜落点：' + r[5], grade: /已观察|logcat/.test(r[5] + r[6]) ? 'L3 运行时已观测' : 'L2 文案已佐证', carry: r[2], state: '入口层（无页内状态）' })));",
"push('');",
"push('## §7 首启弹窗（回应 CH-17/CH-19）');",
"push('');",
"push(HDR);",
"push(SEP);",
"SECT(POPUPS.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: '应用启动 / 首启流程', struct: r[3], ev: r[4], grade: 'L2 文案已佐证', carry: 'Dialog/弹窗（宿主未定）', state: '已观察（截图 003/004/006）' })));",
"push('');",
].map(un).join('\n');

t = t.slice(0, start) + lines + '\n' + t.slice(end);
writeFileSync(f, t, 'utf8');
console.log('unified sections, bytes=' + t.length);
