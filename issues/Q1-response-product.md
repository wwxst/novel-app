# Q1 产品质疑 · B 组（product-static）逐条回应与修正

- 任务：task-3 / Q1 回应（对抗性审查后修订）
- 负责人：product-static（B 组）
- 时间：2026-11-23 16:0x–16:3x（+08:00）
- 审查输入：`issues/Q1-product-challenge.md`（22 条）、`issues/Q1-regression-checklist.md`、`issues/_q1-recheck.mjs`（本组已复跑，输出存档 `research/page-inventory/_decoded/q1-recheck-out4.txt`）
- 本组回复范围：只改 `research/page-inventory/`、`research/product-map/` 与本文件；**未驱动设备**（设备归阅读器/交互组），设备类补证列 R-xx 交主控派单
- 结论摘要：**接受 19 条 / 部分接受 2 条（CH-11、CH-13）/ 不接受 1 条（CH-16，本组数字正确）**；已直接修正 21 条；需设备补证 **12 项（R-01…R-12）**

## 0. 复核证据（先跑脚本，再动文档）

| 脚本段 | v1（被审时） | v2（本次修正后） | 说明 |
|---|---|---|---|
| A 页面行 | 244 | 286（244 Activity 行 + 42 非 Activity 行） | 「非自有 Activity 行」由 0 → 42 是**设计变化**：新增 §2 一级页(4)+§3 已观测页(3)+§4 community(12)+§5 组件(18)+§6 入口(8)+§7 弹窗(3)，脚本按 `com.dragon.read.*` 判定自然计入；自有 Activity 未收录仍为 **0** |
| A 研究状态 | 静态已确认 84 / 待动态 160 | L3 8、L2 123、L1 154（+1 「L3（跨组）」） | 二元口径已废弃（CH-09） |
| B 证据列只有「Activity 命名」 | 155 | 153 | 基本不变——**这是真相**：绝大多数 Activity 确实只有类名 |
| B 结构摘要不同句子数 | 22 句 / 最大复用 35 | 12 句 / 最大复用 275 | 275 = 符号 `—`（不是结论句）；见 CH-13 的「部分接受」说明 |
| C feature-map ID 对齐 | 引用 160、名称不符 77、不存在 6 | **引用 277、名称不符 0、不存在 0** | CH-02 已闭环（脚本可复跑验证） |
| D 隐藏入口关键词 | 清单中 3 host/text/plain/epub/AppWidget 全 0 | 清单：zlink=3、reading.snssdk=3、ugurl=2、text/plain=2、epub=2、AppWidget=38、app_widget=14 | CH-06/07 已闭环 |
| H 未成年模式 | feature-map 称「未命中」 | 回填 24 条 `teen_mode*` + 规则 | CH-10 已闭环 |

复跑命令：`node issues/_q1-recheck.mjs`（只读；输出编码为 UTF-16LE，本组转 UTF-8 存档 `_decoded/q1-recheck-out4.txt`）。

## 1. 逐条回应表

> 判定：接受 / 部分接受 / 不接受。证据均给出**文件+位置**或**命令输出段**，不写「我认为」。

| ID | 级别 | 判定 | 证据（可复核） | 已做的修正 | 需设备补证 |
|---|---|---|---|---|---|
| CH-01 详情页身份/载体写错 | P0 | **接受** | ① `research/runtime/book_detail.xml`（mtime 15:10:39，早于 v1 的 15:20:35）id 链 `reader_view→frame_pager_container→reader_lib_pageview→book_cover_view_pager→book_top_area_container`，文案含「左滑开始阅读/听书/上一章/下一章/目录/夜间/加入书架」，`tab_layout` 命中 **0**（本组用 node 复核，见 §2 复现脚本）；② `design-spec/original/pages/07-book-detail.md` L4；③ C 组 021/028 | `page-inventory.md`：P-DETAIL-01 改名「独立 Activity，现行版本未观测到入口」、等级降为 L2、证据写反证；新增 **P-DETAIL-F1 阅读器扉页**（L3）与 P-DETAIL-F2 目录层详情 Tab；`feature-map.md` §5 重写；`navigation-skeleton.md` §3 撤销「卡片→详情→阅读器」主链 | **R-01** |
| CH-02 feature-map ID 整体错位 + 6 幻影 ID | P0 | **接受** | `_q1-recheck.mjs` 段 C：v1 77 名称不符 / 6 不存在；v2 = **0 / 0**（277 个引用全部「ID+清单名」成对核对） | `feature-map.md` 全文重写「页面：」行；删除 P-SET-07/08、P-PAY-05、P-TEEN-08、P-AI-03/04；会员中心/钱包/皮肤定时/权限设置改为「未定位（R-10）」文字 | 部分并入 R-10 |
| CH-03 完整榜单页缺失 | P0 | **接受** | C 组 `research/screenshots/index.md` L38（031-rank-full，sha `aa3ba39f…`，`ev_12909650108b0e61e89a4922a7669c7cb8ca357efe76487e00a03daeb2d24db0`）；`design-spec/original/pages/09-rank-full.md` L4（入口 → `BulletActivity`）；v1 清单「榜单」12 命中无一条是书籍榜单页（已复核） | 新增 **P-MALL-09 完整榜单页**（载体 `BulletActivity`，跨组 L3）；P-READER-04 改名「动态容器页（已观测承载完整榜单）」；MALL 域标题修正 | **R-02 / R-03** |
| CH-04 一级页无条目 | P1 | **接受** | C 组 010/013/014/015/016/034 截图存在（`research/screenshots/index.md` L17/L20–L23/L41）；v1 SHELF 16 行、MINE 33 行内无「书架 Tab/我的页」 | 新增 §2：**P-MALL-F1 / P-SERIES-F1 / P-SHELF-F1 / P-MINE-F1**（均 L3，带五态状态列）；feature-map §2/§14 改用新 ID | R-12（入表规则待主控拍板） |
| CH-05 community 12 个评论模块被归第三方 | P1 | **接受** | `manifest-tree.json` 12 条 `com.dragon.community.*`（含 `CSSParaCommentDetailsActivity` 段评、`CSSBookCommentListActivity`/`CSSBookCommentDetailsActivity` 书评、`CSSFamousSceneDetailsActivity` 名场面、`CSSPlayletComment*` 短剧评论）；串池「段评」值 15 行、「书评」36 行、「名场面」2 行 | 新增 §4 **P-COMM-01…12**；附录 A 第三方 412→**400**；feature-map §11 增评论线 | **R-05** |
| CH-06 桌面组件零条目 | P1 | **接受** | `manifest.structured.json`：`com.dragon.read.appwidget.*` **19** 组件（18 provider + 1 系统广播），14 个含 `appwidget.provider` meta-data（段 F）；`app_widget_*`/`widget_*` 字符串 **87** 条；`logcat-snapshot1.txt` L5811（15:07:15）`CONFIRM_PIN_APPWIDGET` | 新增 §5（按 12 列 schema）**P-WIDGET-01…18** + 名称/文案；feature-map §22.3 更正「androidx.glance 组件」错误表述；navigation-skeleton §1.3 | **R-06** |
| CH-07 深链/通知/文件入口未进清单、实测落点被留作未知 | P1 | **接受** | `logcat-snapshot1.txt` L3484（15:05:35，早于 v1 清单）`START u0 {dat=dragon1967://main/... cmp=.../pages.main.MainFragmentActivity}`；v1 清单 3 host/text-plain/epub 全 0 命中（段 D） | 新增 §6 **P-ENTRY-01…08**；navigation-skeleton §1.2 把 `dragon1967` 落点改为**观察**；文件打开关联 P-SHELF-04 | **R-07** |
| CH-08 无状态维度 | P1 | **接受**（结构层） | 段 B：v1 `加载/空/错误/重试/离线` 命中 **0**；表头 10 列无状态列 | 全表新增「页面状态（五态）」列；`feature-map.md` 新增 §24 状态矩阵（8 优先页；空白即缺口） | **R-08** |
| CH-09 口径过宽/自相矛盾 | P1 | **接受** | 段 B v1：84 行「静态已确认」中仅 5 行有运行时证据；4 行 Manifest 直证却标「待动态验证」 | 三级口径 `L1 Manifest 已声明 / L2 文案已佐证 / L3 运行时已观测` 写进 `page-inventory.md` §0.3 与 `feature-map.md` §0；4 行按 L2 修正；脚本 B 的 `manifestButPending` 已归 0 | — |
| CH-10 未成年模式结论错误 | P1 | **接受** | 本组复跑段 H：`string/teen_mode*` **24** 条（recheck 脚本按 `string/teen_mode` 前缀计 21）；串池「未成年模式」17 次；`teen_mode_content` 规则原文（禁领金币/提现/开会员、22:00–06:00 锁、监护人密码） | `feature-map.md` §19 重写：逐条列 24 条资源名+文案；删除「未命中/资源名未知」；**更正 reviewer 的一处细节**：reviewer 称「时间锁默认 1 小时」，本组在 `teen_mode*` 文案中未找到该数值 → 标「未知」 | 模式开关实测（并入 R-10 相邻项） |
| CH-11 4 Tab 载体三说冲突 | P1 | **部分接受** | 冲突客观存在：`design-spec/original/pages/10-navigation-and-state.md` L57 vs L60 自相矛盾；`research/runtime/` 无 dumpsys 落盘（段 G）；本组无设备 | `feature-map.md` §2 改为「载体冲突，未定论（R-04）」并删除「静态已确认」；`page-inventory.md` §2 P-SERIES-F1 载体写「Fragment 或 Activity（冲突）」；navigation-skeleton §2.1 同 | **R-04** |
| CH-12 主跳转链被实测否定 | P1 | **接受** | 同 CH-01 证据；另 C 组 021/028 均为「点书→阅读器扉页」 | navigation-skeleton §3 主链改「卡片 → ReaderActivity 扉页（观察）」；原「行业常识链」表述删除，`BookDetailActivity` 改为虚线「存在但入口未观测」 | **R-01** |
| CH-13 结构列域级模板 | P1 | **部分接受** | 段 B v1：22 句×244 行，最大复用 35 行；本组确认该列当时**没有结构证据**，属填充 | 撤除域级模板：改为「已观察结构（仅 L3）」列，**仅 8 行有值，其余 `—`**，并在 §0.4 声明「`—` = 无证据，本表不提供结构结论」。**不完全接受的原因**：reviewer 要求「相同句子复用 ≤2 行」，但 `—` 本质上不是结论句，脚本仍会把它计为一句复用 275 行；若强行逐行改写会制造虚假差异。若主控坚持，可把该列整体移出主表、只保留独立 `observed-structure.md`（需 R-12 规则裁决） | 无（结构证据 = R-01/R-02/R-08 产物） |
| CH-14 P-MSG-23 编造第二实现 | P2 | **接受** | 全量 243 个自有 Activity 中 `MyMessage` 仅 1 条：`…mine.mymessage.MyMessageActivity`（本组 `_decoded/check-fake.mjs` 同时报出 v1 的幻影行） | 改名「我的消息页」；证据只留该唯一类，删除「并存」表述 | — |
| CH-15 「第三方 412」口径混入自有 | P2 | **接受** | 同 CH-05；附录 A 现 400，并注明 12 条已移入 §4 | 附录 A 计数与说明已改；`feature-map.md` §11 同步 | — |
| CH-16 components-routing 10 vs 9 | P2 | **不接受（本组数字正确）** | ① 本组 decoded manifest 解析：655 activity 中带 intent-filter = **9**（MainFragmentActivity、AppSdkActivity、tencent.tauth.AuthActivity、polaris.shortcut.ShortcutActivity、GameCenterSplashActivity、KmpAudioPlayerDebugActivity、DataUnionActivity、bytedance.push.notification.PushActivity、PushActionButtonActivity）；② `_q1-recheck.mjs` 段 F 独立统计 = **9**，且 reviewer 自己的报告也写「B 组的 9 是对的」；③ 本组写的是 9，不是 10 | 无需修改（本文件即证据）。A 组 `components-routing.md` L41 需 A 组自改，**不在本组写作用域** | — |
| CH-17 年龄门/隐私弹窗「资源名未知」 | P2 | **接受** | 本组复核：`aapt2-strings.txt` String #21621「本服务仅面向年满18岁的用户，请确认您已满18岁」；串池「以下是个人信息保护指引：」×6、「同意并继续」；A 组 smali 目录存在 `PopDefiner$Pop$age_door_dialog.smali`、`PopDefiner$Pop$privacy_dialog.smali` | `page-inventory.md` 新增 §7 P-POPUP-01…03（资源+串池+宿主未定）；`screenshot-index.md` 003/004 行改为「资源已定位，宿主未知」 | 宿主定位（R-09） |
| CH-18 「只有 4 份 UI dump」失真 | P2 | **接受** | 本组清点 `research/runtime/`：**67** 个 `ui-*`/`book_detail` 文件（33 组）；`ui-home.xml` 与 `ui-interest.xml` 内容完全相同（`true`）；v1 时已存在但漏记 5 份（含 `book_detail.xml`） | `page-inventory.md` 统计与文末清单改写；`screenshot-index.md` 证据范围/清单改写 | — |
| CH-19 首启链标静态已确认 | P2 | **接受** | 段 G：C 组 `captures.jsonl` 010 起即 onboarded 首页，411dp 未复现首启链；本批 002–006 为 720×1280 | 002–006 统一标「720×1280 旧批次、411dp 未复现（R-09）」；screenshot-index 文首修订表+批次警告 | **R-09** |
| CH-20 006 归属措辞 | P3 | **接受** | `screenshot-index.md` L41 v1 措辞「P-MINE-18 使用的类型选择组件」易被读成同页 | 改为「关联页面：P-POPUP-03（兴趣选择弹窗）／组件与 P-MINE-18 同款（页面未验证）」 | — |
| CH-21 MALL 域标题与内容不符 | P3 | **接受** | v1 标题「书城 · 推荐 · 榜单 · 分类」但 8 行无推荐流/书籍榜单 | 标题改「书城 · 榜单 · 分类（书城首页为 Fragment 页）」，并新增 P-MALL-F1/P-MALL-09 | — |
| CH-22 数据来源全同质 | P3 | **部分接受** | v1 244/244 含「（推断）」（段 B），确实无区分 | 改为两级：`接口未取证·纯命名推断` / `有线索（见证据列）`。**不完全接受的原因**：本组从未抓包，无法给出「命中率」；要给接口级证据必须做网络抓包（超出本任务且需设备），因此只能分级、不能量化 | 抓包（未排入 R 清单，建议主控另行派单） |

## 2. 本组自行复核的命令与输出（可复跑）

```powershell
# 1) reviewer 的只读复核脚本（段 A–I）
node issues/_q1-recheck.mjs > research/page-inventory/_decoded/q1-recheck-out4.txt 2>&1
node research/page-inventory/_decoded/to-utf8.mjs research/page-inventory/_decoded/q1-recheck-out4.txt

# 2) book_detail.xml 反证（CH-01）：id 链 / tab_layout 命中 / 文案
node -e "const fs=require('fs');const t=fs.readFileSync('research/runtime/book_detail.xml','utf8');console.log((t.match(/resource-id=\x22([^\x22]+)\x22/g)||[]).length);console.log((t.match(/tab_layout|book_detail_tab/g)||[]).length)"

# 3) 覆盖/幻影/重复自检（本组 v2 仍通过）
node research/page-inventory/_decoded/check-coverage.mjs
node research/page-inventory/_decoded/check-fake.mjs
node research/page-inventory/_decoded/check-dups.mjs
```

v2 实测输出（关键行）：
- `check-coverage.mjs`：`dragon activities=243 covered=243 missing=0`
- `check-fake.mjs`：`non-inventory rows=1`（唯一一行是 Launcher alias `pages.splash.SplashActivity`，已在 §0.1 说明）
- `check-dups.mjs`：`duplicates=0`
- `_q1-recheck.mjs` 段 C：`引用总数 277；名称不符 0；清单中不存在 0`

## 3. 修正清单（文件 → 改动）

| 文件 | 改动 |
|---|---|
| `research/page-inventory/page-inventory.md` | 头部加「修订记录（回应 Q1）」；口径改三级 + 五态状态列 + 载体类型列；§2 一级页、§3 已观测二级页、§4 community、§5 AppWidget、§6 隐藏入口、§7 首启弹窗；附录 A 412→400；文末清单重写（12 条） |
| `research/page-inventory/screenshot-index.md` | 头部修订表；002/003/004/006 行修正（PopDefiner 资源名、旧批次警示、006 归属措辞）；逐图说明补资源定位与批次警告；文末清单重写（5 条） |
| `research/product-map/feature-map.md` | 全文重写：修订表、三级口径、所有「页面」行 ID+名称对齐（0 错位）、评论线（P-COMM）、桌面组件（P-WIDGET）、隐藏入口（P-ENTRY）、首启弹窗（P-POPUP）、未成年模式 24 条文案、状态矩阵 §24 |
| `research/product-map/navigation-skeleton.md` | 全文重写：修订表、`dragon1967` 落点改观察、完整榜单载体 `BulletActivity`、主跳转链改扉页、Tab 载体冲突标注、桌面组件入口小节 |

## 4. 需设备补证（R-xx）与最小命令序列（供主控派发）

**统一前置**：`node tools\device-lock.mjs acquire --owner <agent> --ttl 1800`；`adb` 用 `D:\Program Files\Netease\MuMu\nx_main\adb.exe`，显式 `-s emulator-5554`；结束 `release`。所有原始输出**必须落盘**到 `research/runtime/`（CH-11 教训）。

| R | 目的 | 最小命令序列（每条均可直接执行） |
|---|---|---|
| **R-01** | `BookDetailActivity` 是否有真实入口（CH-01/CH-12） | ① `adb -s emulator-5554 logcat -c`；② `adb -s emulator-5554 logcat -v time > research/runtime/r01-entry.logcat.txt`（后台）；③ 手动点：首页推荐榜 No.1 → 搜索「1988」结果 → 书架书目 → 完整榜单行 → 爆款卡（每类后执行）；④ `adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r01-stack-<a..e>.txt`；⑤ `Select-String -Path research/runtime/r01-entry.logcat.txt -Pattern 'BookDetailActivity|ReaderActivity'`；⑥ 判据：5 类入口均无 `BookDetailActivity` → CH-01 成立 |
| **R-02** | 完整榜单载体确认（CH-03） | ① `adb -s emulator-5554 shell uiautomator dump /sdcard/ui.xml`；② `adb -s emulator-5554 pull /sdcard/ui.xml research/runtime/ui-rank-full-confirm.xml`；③ 点「完整榜单 ›」；④ `adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r02-rank-stack.txt`；⑤ `adb -s emulator-5554 logcat -d -v time > research/runtime/r02-rank.logcat.txt` 后检索 `BulletActivity` 与 `dat=` |
| **R-03** | `BulletActivity` 用途矩阵（CH-03/U-3） | ① 榜单页内切 2 个榜单类型 + 1 个分类 Tab（各 `dumpsys activity top > research/runtime/r03-bullet-<n>.txt`）；② `adb -s emulator-5554 shell am start -W -a android.intent.action.VIEW -d "dragon1967://main" -p com.dragon.read.oversea.gp`；③ 首页书荒广场区块点击一次；④ 阅读器菜单翻一遍记录菜单文案；⑤ 每次落盘 `dumpsys activity top`；判据：是否同一 `BulletActivity` 承载多业务（通用容器）还是仅榜单 |
| **R-04** | 4 Tab 载体（CH-11，架构前置） | ① 依次点 4 个 Tab，每次 `adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r04-tab-<书城\|短剧\|书架\|我的>.txt`；② 每次 `adb -s emulator-5554 shell dumpsys window | Select-String mCurrentFocus >> research/runtime/r04-focus.txt`；③ 短剧 Tab 按 BACK，记录回到哪个 Tab（截图 `0xx-tab-back`）；判据：`mResumedActivity` 是否恒为 `MainFragmentActivity` |
| **R-05** | 段评/书评/名场面入口（CH-05） | ① 阅读器正文长按选段（截图 + `research/runtime/r05-menu.txt` 记录菜单文案）；② 阅读器菜单「评论」Tab 进入；③ 扉页「更多书评」进入；④ 每步 `adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r05-comment-<n>.txt`；⑤ `adb -s emulator-5554 logcat -d | Select-String 'com.dragon.community.' > research/runtime/r05-community.logcat.txt` |
| **R-06** | 桌面组件落点（CH-06） | ① `adb -s emulator-5554 shell input keyevent KEYCODE_HOME`；② 长按空白 → 小组件 → 番茄小说分组（截图 `0xx-widget-list`）；③ 添加 2 个组件（红包/书架）；④ 逐个点击后 `dumpsys activity activities > research/runtime/r06-widget-<n>.txt` + `logcat -d > r06.logcat.txt` |
| **R-07** | 深链/文件/通知落点（CH-07） | ① `adb -s emulator-5554 shell am start -W -a android.intent.action.VIEW -d "https://zlink.fqnovel.com/test" -p com.dragon.read.oversea.gp`（reading.snssdk.com/z/、fqnovel.ugurl.cn 各一次）；② `adb -s emulator-5554 push <自建test.txt> /sdcard/Download/test.txt`；`adb -s emulator-5554 shell am start -a android.intent.action.VIEW -d "file:///sdcard/Download/test.txt" -t "text/plain" -p com.dragon.read.oversea.gp`（epub 同法，**只用自建文件**）；③ 每条后 `adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r07-<n>.txt` |
| **R-08** | 五态状态矩阵（CH-08） | ① 加载中：`am force-stop` 后冷启立即截图；② 空：搜索 `???!!!`（C 组已验证可触发空态）；③ 无网：`adb -s emulator-5554 shell svc wifi disable` + `svc data disable` 后进入 8 个优先页，各截图 + dump 到 `research/runtime/r08-*`；④ 恢复 `svc wifi enable` + `svc data enable`；⑤ 确认基线 `wm size`/`wm density` 未变 |
| **R-09** | 首启链路 411dp 重建（CH-17/CH-19） | ① 经主控确认无待保留产物后 `adb -s emulator-5554 shell pm clear com.dragon.read.oversea.gp`；② 从桌面冷启，逐帧截图（系统通知权限→年龄门→隐私→兴趣选择→是否开屏）；③ 每步 `adb -s emulator-5554 shell dumpsys window > research/runtime/r09-window-<n>.txt`（定位弹窗宿主）；④ 与 002–006 对比成表 |
| **R-10** | 未定位入口逐个点验（会员中心/钱包/反馈/指南/预约/看过的人/皮肤定时/权限设置/阅读偏好） | ① 我的页完整滚动 + `uiautomator dump` 到 `research/runtime/r10-mine.xml`；② 逐入口点击：`adb -s emulator-5554 shell dumpsys activity activities > research/runtime/r10-mine-<入口>.txt` 并截图；③ H5/动态页则 `adb -s emulator-5554 logcat -d | Select-String 'http' > research/runtime/r10-url.txt` |
| **R-11** | 短剧播放页与 027 对应关系 | ① 短剧 Tab → 选剧 → 播放页截图；② `adb -s emulator-5554 shell uiautomator dump` + pull → `research/runtime/r11-series-player.xml`；③ 对比 027 的节点 id；④ 点「选集/详情」记录是否换 Activity（`dumpsys activity activities`） |
| **R-12** | 页面清单 v2 入表规则（**需主控拍板，非设备动作**） | 建议拍板 4 问：① Fragment 一级页是否单独成页（本组已按「成页 + §2 分节」执行，可回退）；② 弹窗是否单独成 `popup-inventory.md`（本组只在 §7 列 3 个首启弹窗）；③ 容器页是否标「身份由参数决定」（本组已按此标注 P-READER-04/P-MALL-09）；④ 桌面组件是否单列（本组已 §5 单列） |

## 5. 本组仍不认领的部分（避免越权）

- A 组 `research/apk-analysis/components-routing.md` L41 的「10 个 intent-filter」（CH-16）：本组已给反证，但**文件属 A 组写作用域**，本组不修改。
- C 组 `design-spec/original/pages/10-navigation-and-state.md` L57/L60 的冲突表述（CH-11）：本组只在自身文档标注冲突，不改 C 组文件。
- Q3 视觉数值/阅读器排版（reviewer 已声明不审）：不在本组范围。
- 网络抓包与接口清单（CH-22 的量化部分）：需设备与独立任务，本组未开展。

## 6. 未解决项（诚实列举）

1. CH-13 的「结构复用 ≤2 行」在「无证据即 `—`」策略下无法满足脚本判定；需 R-12 裁决是否把该列移出主表。
2. CH-22 只能分级不能量化（无抓包）。
3. §2 §4–§7 的非 Activity 行会让 `_q1-recheck.mjs` 段 A 的「非自有 Activity 行」= 42（v2 预期）；若 reviewer 希望保持 0，需要主控裁决「分节表是否也要 10 列以上」（本组为让脚本能索引新 ID 才统一成 12 列）。
4. 所有 R-xx 均未执行（设备当前归交互/阅读器组），本组结论止于静态证据与跨组引用。
