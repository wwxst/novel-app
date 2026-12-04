# Q1 产品质疑 · 补证回归清单（交给主控派单）

- **任务**：task-7 P6-Q1 配套交付物（与 `issues/Q1-product-challenge.md` 的 CH-01～CH-22 一一对应）
- **负责人**：challenger-product（独立审查，不驱动设备）
- **时间**：2026-11-23
- **前置**：本清单所有设备动作**由主控派给持有设备锁的 agent 执行**；本审查者不占设备（设备归阅读器组）。
- **执行约定（必须遵守 `docs/RESEARCH-CONVENTIONS.md` §2/§3/§4）**：
  1. 先 `node tools\device-lock.mjs acquire --owner <agent名> --ttl 1800`，完成立即 `release`。
  2. 所有 adb 命令显式 `-s emulator-5554`；基线 `1080x2400 @420dpi`，`font_scale=1.0`。
  3. 截图必须新目录 `research/screenshots/original/<3位序号>-<英文名>/screen.png`，记录 `evidence_id`/`sha256`。
  4. **原始输出必须落盘**（本清单新增硬性要求）：dumpsys/logcat 一律重定向到 `research/runtime/`，文件名见各条；只写结论不留原始输出的补证视为无效（CH-11 的教训）。
  5. 包名：`com.dragon.read.oversea.gp`；adb 路径 `D:\Program Files\Netease\MuMu\nx_main\adb.exe`（可用环境变量 `$env:ADB` 代替）。

---

## A. 设备补证（R-01～R-12）

排序即建议执行顺序：**R-01、R-02、R-04 先做**（影响 task-6 架构），其余并行。

### R-01 书籍详情页载体与入口矩阵（对应 CH-01、CH-12；P0）
**目的**：判定 `BookDetailActivity` 在现行版本是否存在真实入口，还是"点书直达 ReaderActivity 扉页"。
**步骤**：
1. 锁设备；`adb -s emulator-5554 shell am force-stop com.dragon.read.oversea.gp`；`adb ... shell monkey -p com.dragon.read.oversea.gp 1` 回到首页。
2. `adb ... logcat -c`；`adb ... logcat -v time > research/runtime/r01-detail-entry.logcat.txt`（后台）。
3. 逐条触发并截图：
   a. 首页推荐榜 No.1 卡片点击；b. 首页"爆款"双列卡点击；c. 搜索"1988"→结果点击；d. 书架任一书目点击（未登录可先随便加一本）；e. 完整榜单列表行点击；f. 短剧/听书入口点一本有声书（若可达）。
4. 每次点击后 2s 内执行并落盘：
   `adb ... shell dumpsys activity activities > research/runtime/r01-stack-<a..f>.txt`
   `adb ... shell dumpsys activity top | Select-String -Pattern 'ACTIVITY|mResumedActivity' > research/runtime/r01-top-<a..f>.txt`
5. 每类入口各存一张截图（`research/screenshots/original/0xx-detail-entry-<a..f>`）。
6. 在 logcat 中检索 `START u0 .*Activity` 与 `cmp=com\.dragon\.read\.oversea\.gp/.*(Activity)`，列出实际被启动的 Activity 序列。
**验收**：给出一张表「入口 → 实际 Activity 链（含是否出现 BookDetailActivity）」；若 6 条入口均无 `BookDetailActivity`，则判 CH-01 成立，page-inventory P-DETAIL-01 需改名为"阅读器扉页（ReaderActivity cover page）"并新增"是否存在独立详情页"的结论；若某入口触发，记录触发条件并保留为特殊情况。
**落盘**：`research/runtime/r01-*.{logcat.txt,txt}` + 截图索引追加。

### R-02 完整榜单页身份与载体（对应 CH-03；P0）
**步骤**：
1. 首页 → 推荐榜卡头部"完整榜单 ›"→ 截图 + `uiautomator dump`（新目录 `0xx-rank-full-confirm`）。
2. `dumpsys activity activities` + `dumpsys activity top` 落盘 `research/runtime/r02-rank-stack.txt`。
3. logcat 中确认 `START ... cmp=.../pages.bullet.BulletActivity` 及其 `Intent` 参数（`dat=`/`extras`）。
4. 从榜单左栏切换 2 个榜单类型 + 顶部分类 Tab 切换 1 次，确认是否换 Activity 还是页内 ViewPager（各存 1 图）。
5. 记录返回栈：BACK 后是否回到首页顶部（C 组已测，需一致性复核）。
**验收**：给出「完整榜单页 = 哪个 Activity + 进入参数 + 是否页内切换」的结论，并在 `page-inventory.md` 新增独立页面条目（建议 `P-MALL-09 完整榜单页`），同时修正 `P-READER-04` 的描述。
**落盘**：`research/runtime/r02-*.txt`、`ui-0xx-rank-full-confirm.*`。

### R-03 `BulletActivity` 用途矩阵（对应 CH-03、U-3）
**步骤**（每项都记录实际 Activity 与 Intent 参数）：
1. 榜单页（R-02 已触发）→ logcat 记 `dat=`/`extras`。
2. `adb ... shell am start -W -a android.intent.action.VIEW -d "dragon1967://main" -p com.dragon.read.oversea.gp`（深链一次）。
3. 首页书荒广场区块点击一次（运营/话题入口，观察是否进 BulletActivity）。
4. 阅读器内是否出现"弹幕/动态内容"（阅读菜单翻一遍，记录菜单项文案）。
5. 每次 `dumpsys activity top` 落盘。
**验收**：判定 `BulletActivity` 是"通用 Lynx/Bullet 容器（多业务复用）"还是"榜单专用"；若是通用容器，page-inventory 应把它登记为"容器类页面"而非具体业务页，业务页身份由参数决定。
**落盘**：`research/runtime/r03-bullet-*.txt`。

### R-04 四个底部 Tab 的载体（对应 CH-11；P1，影响架构）
**步骤**：
1. 首页 → 交替点击 4 个 Tab，每次点击后：`adb ... shell dumpsys activity activities > research/runtime/r04-tab-<书城|短剧|书架|我的>.txt`。
2. 判定标准：`mResumedActivity` 是否恒为 `MainFragmentActivity`；若切短剧时 `mResumedActivity` 变为 `component.shortvideo.impl.ShortSeriesActivity`，记录它是覆盖在其上还是替换。
3. BACK 行为：在短剧 Tab 按 BACK 一次，记录回到哪个 Tab/页面（截图）。
4. `adb ... shell dumpsys window | Select-String mCurrentFocus` 同时落盘。
**验收**：给出「4 Tab 载体结论 + 原始 dumpsys 文件路径」；此结论同时修正 `feature-map.md` L37、`navigation-skeleton.md` L85、`components-routing.md` L136、`design-spec/original/pages/10-navigation-and-state.md` L57/L60 的冲突表述。
**落盘**：`research/runtime/r04-tab-*.txt`。

### R-05 段评 / 书评 / 名场面入口实测（对应 CH-05；P1）
**步骤**：
1. 阅读器正文长按选段 → 找"段评/想法/评论"入口（记录菜单项文案与截图）。
2. 阅读器菜单 → "评论/书评"Tab（023 已观测有"评论"入口）→ 进入后记录 Activity。
3. 详情页（=扉页）"更多书评" → 书评列表（记录 Activity）。
4. 每步 logcat 检索 `cmp=com\.dragon\.community\.` 落盘 `research/runtime/r05-comment-*.txt`。
**验收**：确认是否命中 `CSSParaCommentDetailsActivity`（段评）/`CSSBookCommentListActivity`/`CSSBookCommentDetailsActivity`/`CSSFamousSceneDetailsActivity`；命中即在 page-inventory 补 12 条 `com.dragon.community.*` 页面并从附录 A 移出。
**落盘**：`research/runtime/r05-*.txt`。

### R-06 桌面小组件（AppWidget）实测（对应 CH-06；P1）
**步骤**：
1. 回桌面（`adb ... shell input keyevent KEYCODE_HOME`）→ 长按空白 → "小组件/微件" → 找"番茄小说"分组 → 截图记录可添加的组件数量与名称（至少覆盖 红包/书架/搜索/最近短剧/热书/金句 中的 3 类）。
2. 添加 2 个组件到桌面 → 截图。
3. 分别点击桌面组件，记录落点 Activity（logcat + `dumpsys activity activities`），落盘 `research/runtime/r06-widget-*.txt`。
4. 若某组件点击进"登录/活动/下载"页，记录并新增页面条目。
**验收**：给出「组件清单（名称 + 可点落点）」；page-inventory 新增"桌面组件"专节或在附录 A 外单独成节；修正 `feature-map.md` L312（自家组件 ≠ androidx.glance）。
**落盘**：`research/runtime/r06-*.txt`、截图。

### R-07 深链 / 通知 / 文件打开落点（对应 CH-07；P1）
**步骤**：
1. 三条 host 短链各一次（可用 `am start -a android.intent.action.VIEW -d "<url>" -p com.dragon.read.oversea.gp`，只在应用内验证，不接真实服务）：
   `https://zlink.fqnovel.com/...`、`https://reading.snssdk.com/z/...`、`https://fqnovel.ugurl.cn/...`
   → 每次记录 `AppSdkActivity` 是否被拉起、最终落地 Activity（`dumpsys activity activities` + logcat）。
2. `dragon1967://` 一次（R-03 已含）；`dragon1967shortcut://` 一次。
3. 文件打开：`adb ... push` 一个自建 `.txt` 与自建 `.epub`（**只用自建测试文件，不要用受版权内容**）到 `/sdcard/Download/`，然后
   `adb ... shell am start -a android.intent.action.VIEW -d "file:///sdcard/Download/test.txt" -t "text/plain" -p com.dragon.read.oversea.gp`，epub 同法（`-t application/epub+zip`）→ 记录是否进入导入页（预期 `LocalDiskBookActivity` 或 `pages.main.MainFragmentActivity`）。
4. 通知入口：`adb ... shell cmd notification post -S bigtext -t "test" tag "正文"`（仅验证通知展示/点击链路，不伪造 push SDK 报文）→ 点通知记录落点（预期为字节 Push SDK 的 `PushActivity`）。
**验收**：给出「入口 → 落地 Activity」表；`navigation-skeleton.md` 把 `PUSH -->|推断| A` 更新为观察与实测两种落点；page-inventory 增补文件导入入口与通知入口归属。
**落盘**：`research/runtime/r07-deeplink-*.txt`、`r07-fileopen-*.txt`、`r07-notification-*.txt`。

### R-08 状态矩阵采集（对应 CH-08；P1，工作量最大）
**目标**：为清单新增的"状态列"补最小证据集。每页 5 态：默认 / 加载中 / 空 / 错误 / 无网（+ 未登录）。
**优先页面（8 个）**：搜索入口、搜索结果、书架 Tab、书城首页、完整榜单、我的、我的消息、书籍详情（扉页）。
**方法**：
1. 加载中：`am force-stop` 后冷启并立刻截图；或开飞行模式后进入页面截第一帧。
2. 空：用 C 组已确认的空态构造（搜索 `???!!!`）复现；书架空态用新账号/清数据态。
3. 错误：`adb ... shell svc wifi disable` + `svc data disable` 后进入未缓存页面（阅读器另测）。
4. 无网：同上但等待超时后的重试态。
5. 每态：截图 + `uiautomator dump` + 记录文案（"重试/网络异常/加载失败"等）。
**验收**：`page-inventory.md`（或新文档 `page-states.md`）为 8 个优先页提供 5 态矩阵，缺哪态写"未观测+原因"。
**注意**：测试后恢复 `svc wifi enable` / `svc data enable`，并 `wm size 1080x2400`+`wm density 420` 确认基线未变。

### R-09 首启链路在基线分辨率下重建（对应 CH-19、CH-17；P2）
**步骤**：
1. 记录当前账号无关的本地数据备份提示后执行 `adb ... shell pm clear com.dragon.read.oversea.gp`（**这会清空 App 本地数据，先在主控层面确认没有必须保留的抓取产物**）。
2. 从桌面图标冷启动，逐帧截图：系统通知权限 → 18+ 年龄门 → 隐私协议 → 兴趣选择 → 是否开屏广告。
3. 记录每步文案、按钮文案、是否可关闭/必须同意（与 002–006 对比，标出与旧截图的差异，尤其是 005 底部 Tab"分类/短剧"的差异）。
4. 同时确认"兴趣选择"弹窗的宿主（logcat 检索 `Dialog`/`PopupWindow`/`Fragment` 类名，或 `dumpsys window` 的 window 名）。
**验收**：给出当前 build 的首启链（411dp 基线）与旧 720×1280 批次的差异表；`feature-map.md` L24–L28 状态改为"运行时已观测（411dp，新采集）"或"待验证"；`screenshot-index.md` L55 的"未知资源名"改为 `PopDefiner$Pop$age_door_dialog` + 字符串证据。
**落盘**：`research/screenshots/original/0xx-first-run-*`、`research/runtime/r09-*.txt`。

### R-10 我的页 → 未定位入口逐个点验（对应 CH-02 的幻影 ID、CH-10；P1/P2）
**目标**：把 `navigation-skeleton.md` L136–L150 的 6 个"未定位"入口变成"已定位"或"确认无独立页"：会员中心、我的钱包、反馈与帮助、番茄指南、我的预约、看过的人；外加"皮肤定时/权限设置"（feature-map 用了不存在的 P-SET-07/08）。
**步骤**：
1. 我的页完整滚动，截图 + dump（C 组已有一份 015/016/034，可复用定位）。
2. 逐个点击上述入口，每次：截图 + `dumpsys activity activities` 落盘 `research/runtime/r10-mine-<入口>.txt`。
3. 若是 H5/动态页，记录 URL（`logcat | Select-String "http"`）与容器 Activity（`WebViewActivity`/`FqdcActivity`/`PolarisMultiTabActivity`）。
4. 若入口不存在（需登录/需活动期），记录提示文案与截图。
**验收**：6 个入口全部有结论（已定位 Activity / 动态页 URL / 需登录 / 当前 build 不存在）；同步删除 feature-map 幻影 ID 或改为真实 ID。
**落盘**：`research/runtime/r10-*.txt`。

### R-11 短剧播放页与 027 对应关系（对应 CH-11 相邻问题；P2）
**步骤**：短剧 Tab → 选一个剧 → 播放页截图 + dump → `dumpsys activity activities` → 与 027-series-player 的 UI 树节点 id 对比（是否同一 Activity）；再点"选集/详情"记录是否换页。
**验收**：确认 P-SERIES-01 / P-DETAIL-04 / P-SERIES-03 三者的真实对应关系（当前 P-SERIES-01 名称"短剧频道页"与实际播放页可能同名不同物）。
**落盘**：`research/runtime/r11-*.txt`。

### R-12 页面清单 v2 的回填规则（对应 CH-04、CH-02、CH-08；P1，需主控裁决）
这不是设备动作，而是**主控必须拍板的规则**，否则 CH-04 无法关闭：
1. Fragment 承载的一级页（书城首页/书架/我的/各频道 Tab）**是否单独成页**？建议：成页，ID 体系区分 `P-<域>-Fx` 或在表内新增"载体类型"列。
2. 弹窗/浮层（`PopDefiner` 164 个键 + 阅读菜单/目录/设置浮层）**是否单独成清单**？建议：单独 `research/page-inventory/popup-inventory.md`，页面清单只保留 Activity/Fragment 承载页。
3. 容器类页面（`WebViewActivity`/`FqdcActivity`/`BulletActivity`/`AnnieXActivity`）的登记方式：建议标"容器（页面身份由参数决定）"，不冒充具体业务页。
4. 桌面组件（19 组件/14 provider）单独成节。
拍板后由原 B 组按规则回填，C 组用已有 010–034 证据补充运行时列。

---

## B. 文档/脚本补证（S-01～S-11，不需要设备）

| # | 动作 | 对应 | 验收 |
|---|---|---|---|
| S-01 | 用 `node issues/_q1-recheck.mjs` 段 C 的输出，把 `feature-map.md` 的 160 个 P-ID 引用逐条改为"ID + 清单名"，对齐 77 处名称不符（其中约 8 处仅措辞差异、约 69 处实质错位）、删除 6 个幻影 ID | CH-02 | 重跑脚本段 C：名称不符=0、不存在=0 |
| S-02 | 修正 P-MSG-23：名称「我的消息」、证据只留 `component.biz.impl.mine.mymessage.MyMessageActivity`，删除"并存"表述 | CH-14 | 全仓 grep `biz.impl.mine.MyMessageActivity` 无命中 |
| S-03 | 回填青少年模式：`string/teen_mode*` 21 条、`teen_mode_content` 的规则（禁领币/提现/开会员、22:00–06:00 锁、时间锁 1h），删掉"未命中/资源名未知" | CH-10 | feature-map §19 每条带资源名 |
| S-04 | 把 12 个 `com.dragon.community.*` Activity 从附录 A 移到 UGC/评论域并补页面条目；修正"第三方 412"计数 | CH-05、CH-15 | 附录 A 数量更新；A 组分档表加"自有 256"行并自洽 |
| S-05 | 新增"状态"列（默认/加载中/空/错误/无网+未登录）并填"未观测/已观测(证据路径)" | CH-08 | 244 行无空白状态格 |
| S-06 | 重写"结构摘要"列：禁止域级模板；每页给"已观察节点 id / 已观察文案 / 推断 / 未知"四类之一 | CH-13 | 相同句子复用 ≤2 行 |
| S-07 | 统一状态口径为三级（Manifest 已声明 / +文案佐证 / +运行时已观测），并把 4 行 Manifest 直证却标"待动态验证"的改正 | CH-09 | 三级统计与 feature-map §0 一致 |
| S-08 | `components-routing.md` L41「10 个 Activity 带 intent-filter」改为 9，并列出 9 个名字 | CH-16 | 与 `manifest.structured.json` 统计一致 |
| S-09 | `page-inventory.md` L488 改为"5 份 dump（含 `book_detail.xml`）＋其中 ui-home≡ui-interest 同一份"；并把 `book_detail.xml` 纳入 P-DETAIL-01/扉页条目证据 | CH-18 | 覆盖率声明与 `research/runtime/` 实际文件一致 |
| S-10 | MALL 域标题改为与 8 行内容相符，或补 榜单/推荐 页后保留标题 | CH-21 | 标题与行内容一一对应 |
| S-11 | 用 `aapt2 dump` 全量串池 + `PopDefiner$Pop$*` 键，把首启弹窗（`age_door_dialog`/隐私/兴趣选择）补成弹窗清单，标注"资源名 + 文案 + 猜测宿主" | CH-17 | 首启 3 个弹窗均有资源名 |

---

## C. 复核通过的项（无需补证，供主控避免重复劳动）

| 项 | 复核方式 | 结论 |
|---|---|---|
| 243 个自有 Activity 全覆盖、无重复行、无非自有 Activity | 脚本段 A + B 组 `_decoded/check-fake.mjs` | 通过 |
| 组件计数 655+1 alias、26 exported、9 intent-filter、launcher alias target | 脚本段 F vs `manifest.structured.json` | 通过（B 组数字正确） |
| Evidence ID 真实性 | 抽查 6 个 A/B 组 ev_ + 2 个 C 组 ev_，全部可定位 | 通过 |
| 分辨率基线冲突、软键盘 0 高度、005/007 差异、`ui-home.xml` 命名歧义的自我披露 | 读 `screenshot-index.md` §0/§3 | 通过（质量高，建议保留） |
| 导航骨架对"完整榜单/会员中心/Intent extra/sslocal 路由表"的显式未知声明 | 读 `navigation-skeleton.md` §6/§7 | 通过（无误导性断言） |
| "购物车未发现"的负结论 | `feature-map.md` L261 附检索范围 | 通过（负结论有边界说明） |

---

## D. 与其它组的接口（本清单不重复做）

- **C 组（Q3）**：`design-spec` 的视觉数值复核、`research/screenshots/index.md` 的 sha/尺寸核对 → 不在本清单。
- **阅读器组（task-5）**：阅读器排版/分页/缓存 → 不在本清单；但 R-01 会顺带产出一份扉页证据，建议直接共享给阅读器组。
- **架构组（task-6）**：本清单的 R-01/R-02/R-04 是它的前置输入，**不要在其结论出来前定稿 app-shell 与 detail 模块边界**。
