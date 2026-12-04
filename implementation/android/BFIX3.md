# BFIX3 — task-40 / P21「关闭 B 类剩余项与未复测项」修复记录

- **任务**：task-40（P21 关闭 B 类剩余可修项，补齐未复测项）
- **负责人**：impl-bfix3（B 类修复工程师）
- **时间**：2026-11-23 21:31–21:52（Asia/Shanghai）；构建 21:38–21:47，设备抽验 21:47–21:50
- **依据（已 read）**：`issues/OPEN-ISSUES-FINAL.md`（B 类余 20 条、§9–§11）、
  `tests/final-verdict-v3.md §8`（P20 未复测局限）、`issues/ACC-012-minor-details.md`、
  `issues/VS-visual.md §3/§4`、`research/runtime/ui-014/015/031-*.tree.txt`（原版 UI 树）、
  `design-spec/original/pages/04-tab-bookshelf.md §2`。
- **写作用域（遵守）**：仅 `implementation/android/**`、`research/screenshots/replica/**`、`issues/**`；
  未改 `comparison/`、`tests/`、`design-spec/`、`architecture/`；**未复制原版素材/字体/位图**
  （图标全部 Canvas 自绘，色板/mock 内容与既有轮次一致）。
- **设备**：MuMu Android 15，1080×2400 @420dpi、系统 font_scale 1.0；adb 主机侧转发仍不可用，
  全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁
  `acquire --owner impl-bfix3 --ttl 3600` → 结束 **release（`runtime/device.lock` 已释放）**。
- **最终产物**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，
  **8,260,129 B**，SHA-256 **`AB197BD3B72E5F5A6C08421FD40A0DD171194535C9B1ADA8D34DB344E9DEBF12`**
  （设备内 `sha256sum /data/local/tmp/novel-bfix3.apk` 与 host `Get-FileHash` 实测同值）。

---

## 0. 结论总表

| # | 项 | 修复前（证据） | 本轮结果 | 设备证据 |
|---|---|---|---|---|
| 1 | **B-08 子 Tab 选中态 + header 图标** | 子 Tab 选中态 P19 已实现，但每项文本左右各 12dp 内边距（首项文本被推到 x75），右侧仍是「搜索 / 筛选∨」**文字**（VS-P3-10 未收敛项） | 子 Tab 去内边距、改 **16dp 间隔**（起点/间距对齐原版 42/178/304/430）；右侧换 **Canvas 自绘搜索图标 24dp + ⋮ 24dp**（⋮ 弹真实「编辑（多选）/筛选」菜单）；图标 ink 下沉对齐原版 | `A02`；`A03/A04/A05`（选中态+真实内容切换）；`bfix3-measurements.txt` |
| 2 | **阅读器错误态** | 只认启动 Intent 的 `mock_scenario` extra（`key_mock_scenario=error` 注入**无法**触达，P20 §8-1 未能复测）；文案左右 48dp / 重试 14sp 与首页口径不一致；错误页同时露出顶栏返回箭头+底栏，与首页整页错误态不一致 | ①场景回落 `app_settings.key_mock_scenario`（与首页/书架/搜索同一开关）；②文案 32dp 安全边距、重试 16sp/品牌橙胶囊（与首页 `HomeStateViews` 同口径）；③loading/error 隐藏阅读器顶/底栏（单枚返回箭头）；④重试 →「加载中」≥400ms → 回落错误态 | `A11`（错误态）、`A12/t0`（重试 loading）、`A12/t1–t3`（回落错误）、`A13`（首页错误态对照） |
| 3 | **B-01 搜索热榜逐条计数** | P17 只给结论「13/8」，未逐条计数（P20 §8-2 遗留） | 设备逐条像素行计数：左列 **13 条**（pitch 144px，原版 143px）、右列 **8 条**；点左列「查看更多」→ **14 条**，左 footer 消失/右 footer 保留 | `A14`（13/8）、`A15`（展开 13→14）；measurements 计数行带 |
| 4 | **ACC-012 ⑥ 1.30x 溢出 / ⑦ 多选底栏** | ⑥ 1.30x 下「短篇」不可见、榜单卡 tab「新书」被裁（`269-acceptance-home-night`）；⑦ 书架多选态仍显示外壳 4 Tab（`284`，实测误触到「我的」） | ⑥ 频道行横向滚动复测「短篇」可达（非裁切丢失）、榜单卡 tab 行改**横向可滚动 + 行高随字号**，1.30x 下 5 个 tab 全部可见；⑦ 多选态**隐藏外壳底栏/悬浮球**，底部只剩「加入书架/删除」，退出/切 Tab 自动恢复 | `A16`（1.30x 首页）、`A17`（滑动后短篇可见）；`A08`（多选态底部 2 格、无 4 Tab） |
| 5a | **书架空态（B-09 / VS-P3-11）** | 空态整块垂直居中（文字 y1158，原版 639，下移 519px）、仅 1 个 40dp 按钮 | 空态锚定内容区顶 + 两枚 102×36dp 胶囊（「从本机导入」浅灰 /「去书城找书」品牌橙）：文字 ink **y639–672**、按钮 **y733–827**（原版 639–673 / 733–828） | `A02`；measurements |
| 5b | **书架 header 几何（B-08 余项）** | 头部 Tab 行 P15 后已对齐；图标仍为文字 | 搜索/⋮ 图标 ink：搜索 (890,85)-(934,129)（原版 888,84–934,131）、⋮ 点列 (1010,82)-(1020,130)（原版 1011,86–1019,133）；子 Tab ink y77–122（原版 78–122） | `A02`；measurements |
| 5c | **我的顶部图标（B-10/VS-P3-13 遗留）** | 月亮/汉堡仍为字符「☾/≡」（墨迹 20×31 / 37×25，横向偏移 ±20px，BFIX2 §8-6 登记） | 24dp **Canvas 自绘**月亮/汉堡：月亮 bbox (868,90)-(921,143)（原版 867,97–911,143）、汉堡 (986,103)-(1026,139)（原版 988,103–1027,138，3 线 y103-108/119-123/134-139 原版 103-107/119-123/134-138） | `A06`；measurements |

**构建/测试**：`gradle -p implementation\android test assembleDebug` → **BUILD SUCCESSFUL**
（747 actionable tasks；日志 `implementation/android/_bfix3_build.log`）。
**用例**：全仓 **174 个 `TEST-*.xml` 全部可解析，919 条 testcase 记录 / 0 failed / 0 errors**
（P19 记录 903、其中 2 个 shelf XML 不可解析；本轮统计以可解析记录 919 为准。新增 20 例：
`ShelfP21GeometryTest` 3、`ReaderMockScenarioTest` 4、`ReaderStatusOverlayTest` +1、
`MineIconSpecTest` +1、`ShellBottomBarControllerTest` 1，均 debug+release 双跑）。
**回归**：`logcat -b crash -d` **0 行**、`FATAL EXCEPTION`=**0**、`ANR in`=**0**；
安装后冷启动 276–309ms；结束后 `key_mock_scenario` 已移除（normal）、`key_font_scale_level=2`、
系统 `font_scale=1.0`、前台 `shell.MainActivity`。

---

## 1. B-08：书架 header 子 Tab 选中态与图标（不关闭的最后一层）

### 1.1 原版证据

- 原版 014 UI 树 `research/runtime/ui-014-tab-bookshelf.tree.txt`：
  - 子 Tab 文本 bbox：书架 `[42,63][136,131]`、历史 `[178,70][262,131]`、
    收藏 `[304,70][388,131]`、圈子 `[430,70][514,131]` → 起点 42px(16dp)，每段文本后
    **固定 42px(16dp) 间隔**（书架文本 94px → 42→178 差 136px；其余 84px → 相邻起点差 126px）；
  - 搜索 `iv_bookshelf_search [880,79][943,142]`（63×63px），⋮ `iv_bookshelf_more [964,79][1027,142]`；
    014 帧墨迹：搜索 (888,84)-(934,131)、⋮ 点列 (1011,86)-(1019,133)、子 Tab ink y78–122。
- 053 帧（历史选中）确认选中态为 18sp Bold 黑字、其余 16sp `#999`，chips 行仍显示。

### 1.2 改动

| 层 | 文件 | 改动 |
|---|---|---|
| 规格 | `feature/shelf/ShelfContracts.kt` | 新增 `ShelfHeaderSpec`（子 Tab 起点 16dp/间隔 16dp、图标 24dp、图标间距 8dp、右缘 20dp、图标下沉 1.5dp、原版 px 证据表）；新增 `ShelfEmptySpec`（见 §2） |
| 绘制 | `feature/shelf/ShelfUi.kt` | 新增 `ShelfSearchIconView`（圆环+手柄，墨迹 47/63 比例）与 `ShelfMoreIconView`（3 实心圆点，点列中心按原版 1015.5 在槽内比例 0.817 右偏） |
| 视图 | `feature/shelf/ShelfFragment.kt` | 子 Tab 文本去 12dp 内边距、改 16dp 间隔 + `topMargin` 图标下沉；右侧「搜索/筛选∨」文字替换为搜索/⋮ 图标（24dp）；⋮ 弹 `AlertDialog` 菜单「编辑（多选）」（进入既有真实多选态）/「筛选」（与 chips 行同一未采集说明，明确提示） |
| 单测 | `ShelfContractsTest`（新增 `ShelfP21GeometryTest` 3 例） | 锁定子 Tab 起点/间隔 px、图标反推左缘 880/964、⋮ 点列比例、图标下沉量、点击菜单文案 |

### 1.3 设备复测（`A02`，最终包 AB197BD3）

| 量 | 原版 014 | 复刻 A02 | 判定 |
|---|---|---|---|
| 子 Tab ink y | 78–122 | **77–122** | ≤1px |
| 子 Tab 起点 x（书架/历史/收藏/圈子） | 42 / 178 / 304 / 430 | **45 / 169 / 307 / 434** | ≤9px（字宽差为系统字体 C-02 类约束） |
| 搜索图标 ink bbox | (888,84)-(934,131) | **(890,85)-(934,129)** | ≤2px |
| ⋮ 点列 ink bbox | (1011,86)-(1019,133) | **(1010,82)-(1020,130)** | ≤4px（点列偏高，P3 记录） |
| 子 Tab 选中态/切换 | 18sp Bold 黑 + 16sp `#999`，真实内容 | 历史/收藏/圈子分别显示「暂无浏览记录」/本机关注/范围说明（`A03/A04/A05`），有书后历史显示真实阅读记录（`A09`）、收藏显示关注书（`A10`） | 对齐 |

---

## 2. B-09：书架空态位置/按钮（VS-P3-11）

### 2.1 原版证据（`design-spec/original/pages/04-tab-bookshelf.md §2`，014 帧）

- `empty_layout [0,439][1080,985]`；文字「书架暂无书籍」ink **y639–673**；
- 两枚胶囊按钮：`[244,733][512,828]` 与 `[568,733][836,828]` → 各 **268×95px = 102×36.2dp**，
  间距 56px(21.3dp)，合计 592px 居中；左「从本机导入」浅灰底黑字、右「去书城找书」品牌橙底白字。

### 2.2 改动

- `ShelfEmptySpec`：按钮 102×36dp、间距 21dp、文字→按钮间距 20dp、内容区顶偏移 42.5dp；
- `ShelfFragment.buildEmptyView()`：外层铺满 + 内层列，**书架子 Tab 锚定内容区顶**（历史/收藏/圈子仍居中，
  原版未采集不臆造）；按钮两枚：去书城真实跳转；「从本机导入」点击给**明确 D-10 边界说明**
  （文件导入未复刻），不伪装成可用导入。

### 2.3 设备复测（`A02`，量取自 `bfix3-measurements.txt`）

| 量 | 原版 014 | 修前（P19 帧 9914） | 复刻 A02 | 判定 |
|---|---|---|---|---|
| 空态文字 ink y | 639–673 | 1158–1191（下移 519px） | **639–672** | 对齐（≤1px） |
| 按钮行 y | 733–828 | 1252–1356（高 105px） | **733–827** | 对齐（≤1px） |
| 按钮宽/高 | 268×95 | 单按钮 40dp 高 | **灰 244–511 / 橙 567–834，各 267×94** | 对齐（≤2px） |
| 按钮数量 | 2 | 1 | **2**（浅灰「从本机导入」+ 橙「去书城找书」） | 对齐 |

> 口径：复刻在书架 Tab 额外保留 chips 行（P15 决策）与登录条/今日已读（P19），空态能对齐到原版**绝对 y**
> 是因为空态锚定在内容区顶后按设备实测回调了偏移；若后续 header/aux 高度变化需同步 `ShelfEmptySpec`。

---

## 3. 阅读器错误态：可达性 + 与首页同口径（B-03 阅读器分支复测）

### 3.1 根因（三点，均有代码证据）

1. **不可达**：`ReaderActivity` 的 `AssetMockApi` 只读 Intent extra `mock_scenario`
   （旧代码 `MockScenario.fromKey(intent.getStringExtra(EXTRA_MOCK_SCENARIO))`），
   而首页/书架/搜索都读 `app_settings.key_mock_scenario` → P20 用既有注入方式无法复测阅读器错误态。
2. **口径不一致**：`ReaderStatusOverlay` 错误文案左右 48dp（首页 32dp）、重试 14sp（首页 16sp）。
3. **非整页**：错误/加载态仍露出阅读器顶栏「‹ 书名」与底栏「时钟/电量」→ 页面上同时出现
   两枚返回箭头，与首页错误态（整页状态）不一致（旧 `A11` 前置帧可见双箭头）。

### 3.2 改动

| 文件 | 改动 |
|---|---|
| `feature/reader/model/ReaderMockScenario.kt`（新增） | `resolve(intentKey, settingsScenario)`：Intent 显式指定优先；否则回落 `app_settings.key_mock_scenario`；皆无 → normal |
| `feature/reader/ui/ReaderActivity.kt` | `scenarioProvider` 改用 `ReaderMockScenario.resolve(...)`；新增 `setChromeBarsVisible()`：`showLoadingFeedback()`/`showLoadError()` 隐藏顶/底栏，正文就绪后恢复 |
| `feature/reader/ui/ReaderStatusOverlay.kt` | `ERROR_SIDE_PADDING_DP` 48→**32**；重试按钮 14sp→**16sp**、内边距 24/8、圆角 17（与 `HomeStateViews` 同口径）；新增 `errorSidePaddingPx`/`retryTextSizeSp` 只读属性供断言 |
| 单测 | `ReaderMockScenarioTest`（4 例：Intent 优先/空白回落/全缺省 normal/extra key 与 Activity 同步）；`ReaderStatusOverlayTest` +1（32dp 边距、16sp、maxLines 3） |

### 3.3 设备复测（最终包 AB197BD3）

| 场景 | 操作 | 观测 | 帧 |
|---|---|---|---|
| 可达性（无 Intent extra） | 写入 `key_mock_scenario=error` → force-stop → `am start ReaderActivity --es book_id …`（**不带** mock_scenario） | 进入整页错误态，说明 **app_settings 回落生效** | `A11-bfix3-reader-error`（`6efb1621…`） |
| 错误态样式 | 同上 | 文案「网络出错，请点击重试」**单行完整**（ink 363,1111–719,1146）；重试按钮橙 bbox (435,1195)-(644,1297)；**顶/底栏均隐藏，仅 1 枚返回箭头** (59,77)-(105,100) | `A11`；measurements |
| 重试 loading | 点「重试」(540,1283) 同 shell 连拍 | t0 显示「加载中」转圈（spinner bbox 554,1134–574,1190，非错误帧 sha）；t1(+0.35s) 起回落错误态（与 `A11` 同 sha） | `A12-bfix3-reader-retry-loading/t0..t3` |
| 与首页一致 | 同一 scenario 下启动主框架 | 首页错误态：同文案 + 品牌橙胶囊（`A13`），两页文案/按钮样式/整页布局一致 | `A13-bfix3-home-error`（`6243196c…`） |

> 口径：错误态由 `key_mock_scenario=error` **故障注入**（本地 mock 数据源正常不失败），同 P19 口径 N-04；
> 恢复后 `app_settings.xml` 只保留 `key_boot_gate_done`（normal），最终状态已复位。

---

## 4. B-01：搜索热榜/漫剧榜逐条计数（P20 §8-2 补证）

### 4.1 方法

`implementation/android/tools/measure_bfix3.py search <frame>`：在左列 x150–560 / 右列 x850–1075
取**深色标题行 ink 带**（阈值 min-channel<120，热度行是灰字不会混入；左列从 y430 起跳过卡片标题
「热搜榜」，扫描到 2399 以覆盖展开后第 14 行），相邻带合并后计数。

### 4.2 结果（`A14` / `A15`，最终包）

| 列 | 首屏条目数 | 行带（首条→末条） | pitch | 展开后 |
|---|---|---|---|---|
| 左列热搜榜 | **13**（470→2198 共 13 带） | 首条 470–503，末条 2198–2231 | 144px（原版 143px） | **14**（新增带 2342–2375「长夜灯火」），左列「查看更多」消失 |
| 右列漫剧榜 | **8**（477→2108 共 8 带） | 首条 477–614，末条 2108–2245 | 234px（原版 234px） | 保持 8 条，右列 footer 仍在 |

- 两列底部「查看更多 ›」灰字 footer y2319–2356（12sp，`A14`）；左列展开后左 footer 消失、右 footer 仍可见（`A15`）。
- 结论：**与 P17 的 13/8 + 真实展开结论一致**，本轮补上逐条计数证据；B-01 维持已关闭（非本轮新修，
  热度/角标仍为 mock 属 C-01 内容约束）。

---

## 5. ACC-012 ⑥（1.30x 字号溢出）与 ⑦（书架多选底栏）

### 5.1 ⑥ 1.30x：复测 + 代码加固

- 复测方法：`app_settings.xml` 写 `key_font_scale_level=4`（=1.30x，与设置页「字体大小」同键）→
  force-stop → 冷启动首页（`A16`）；随后横向滑动频道行（`A17`）。
- 结果（`A16`/`A17`）：
  - 频道行：1.30x 下首屏可见 **7 项**（推荐→视频，x 带 33…1029），第 8 项「短篇」在视口外；
    横向滑动后可见 **小说…短篇 7 项（推荐滑出左侧）**，「短篇」完整可见 → **可滚动可达，不是裁切丢失**；
  - 榜单卡 tab 行：5 项（推荐榜/完本榜/巅峰榜/**新书榜**/完整榜单›）在 1.30x 下**全部可见、无裁切**
    （x 带 75–224 / 267–413 / 456–603 / 647–999，末带含「新书榜+完整榜单」连续文本）；
  - 旧缺陷「新书被裁」由旧版固定宽度/固定行高导致；本轮把 `RankCardView` tab 行改为
    **HorizontalScrollView（1.0x 视觉不变）+ 行高随字号增长**，并给 tab 行 `minimumHeight=25dp`，
    1.0x/1.30x 均无裁切；文字过大时退化为横向滚动（同频道行口径）。
- 结论：**⑥ 关闭（fixed/复测通过）**——不再出现「内容被裁掉且不可达」；溢出以横向滚动兜底。
- 代码：`feature/home/.../ui/RankCardView.kt`（tab 行 + 搜索/完整榜单 header 行高 wrap + min 25dp）。

### 5.2 ⑦ 书架多选态底部 Tab

- 旧行为：长按进入多选后，外壳底栏 4 Tab 仍显示（ACC-012 实测曾误触「我的」离开多选）。
- 改动：
  - `ShellServices` 新增 `attachBottomBarController` / `setBottomBarVisible`（未注册时 no-op）；
  - `MainActivity` 注册回调 → 隐藏/恢复 `shellBottomTab` 与悬浮球；切 Tab 时强制恢复；
  - `ShelfFragment` 在 `editMode && 书架子Tab` 时隐藏外壳底栏，`onHiddenChanged`/`onDestroyView` 恢复。
- 设备（`A08`）：底部 2284–2400 文本 x 带仅 **2 段（199–339「加入书架」/ 775–844「删除」）**，
  无 4 Tab（书城≈110 / 分类≈380 / 书架≈675 / 我的≈945 均不存在）；底部为白底 + 分隔线；
  点「完成」退出后底栏恢复（`A02` 等后续帧正常显示 4 Tab）。
- 结论：**⑦ 关闭（fixed）**。

---

## 6. 第 3 条视觉细节：我的页顶部图标（月亮/汉堡）

- 原版 015 UI 树：`iv_skin_btn [859,90][922,153]`、`iv_side_bar [975,90][1038,153]`（均 63×63px=24dp）；
  014/015 帧墨迹：月亮 (867,97)-(911,143)（45×47）、汉堡 (988,103)-(1027,138)（40×36，3 线厚 5px、
  线中心间距 15.5px）。
- 旧实现：文本「☾」墨迹 20×31 且整体右移 19px；文本「≡」墨迹 37×25、整体左移 21px（BFIX2 §8-6）。
- 改动：`MineIcons.kt` 新增 `MineMoonGlyphView`（EVEN_ODD 外圆−偏移圆的实心月牙）与
  `MineMenuGlyphView`（3 条圆角横线）；`MineContracts.MineIconSpec` 增槽位 24dp/间距 20dp/
  右内边距 16dp/墨迹比例常量；`MineFragment` 顶栏右内边距改 16dp、图标按 24dp 槽 + 20dp 间距排布。
- 设备（`A06`）：月亮 bbox **(868,90)-(921,143)**（原版 867,97–911,143；本轮月牙比原版厚 2px 级，
  记录为 P3 细节）；汉堡 **(986,103)-(1026,139)**，3 线 y103-108/119-123/134-139（原版 103-107/119-123/134-138，≤1px）；
  点击行为不变（月亮=真实全局夜间切换、汉堡=设置）。
- 结论：字符图标→自绘图标完成，几何与墨迹量级对齐；剩余 2px 级月牙厚度记入本文件 §8-2，不称「逐像素」。

---

## 7. 构建 / 测试 / 产物

```
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug
→ BUILD SUCCESSFUL（747 actionable tasks，日志 implementation/android/_bfix3_build.log）
```

- **APK**：8,260,129 B，SHA-256 `AB197BD3B72E5F5A6C08421FD40A0DD171194535C9B1ADA8D34DB344E9DEBF12`。
- **用例**：174 个 `TEST-*.xml` 全可解析 → **919 testcase / 0 failed / 0 errors**；
  新增 20 例见 §0；重点新增断言覆盖 B-08/B-09 几何、阅读器场景回落与错误态口径、外壳底栏回调。
- 设备安装：host `python -m http.server 8013 --directory …/apk/debug` → guest
  `busybox wget http://10.0.2.2:8013/app-debug.apk` → `pm install -r -t`（Success）→ `pm clear`
  → 冷启动 273–309ms → 年龄门/隐私门 → 抽验（见 §8）。
- `logcat -b crash -d` **0 行**；`FATAL EXCEPTION`=**0**；`ANR in`=**0**。

## 8. 证据索引（`research/screenshots/replica/A*-bfix3-*`，均最终包 AB197BD3）

| 帧目录 | 内容 | sha256 前 16 |
|---|---|---|
| `A00-bfix3-launch-gate` | pm clear 后冷启动·年龄门 | `926244a5ae9f5f00` |
| `A01-bfix3-home-normal` | 过门后首页基线 | `d503d3f3741843b2` |
| `A02-bfix3-shelf-empty` | 书架空态（B-09）+ header 图标/子 Tab（B-08） | `ef276f22435b09d2` |
| `A03-bfix3-shelf-history-empty` | 历史子 Tab 选中态（空态） | `b0b45161dcc503bb` |
| `A04-bfix3-shelf-favorite-empty` | 收藏子 Tab 选中态（空态） | `4f2311295d1dd73b` |
| `A05-bfix3-shelf-circle` | 圈子子 Tab 选中态 + 范围说明 | `7113ca943f2a67ac` |
| `A06-bfix3-mine-icons` | 我的月亮/汉堡 24dp 自绘 | `ec00f42319e77e83` |
| `A07-bfix3-shelf-with-book` | 书架有书（准备多选） | `d3d8da0a04cba7f4` |
| `A08-bfix3-shelf-multiselect` | 多选态：底部仅「加入书架/删除」，无 4 Tab（⑦） | `a1c1e1bd4494c67f` |
| `A09-bfix3-shelf-history-content` | 历史子 Tab 真实本机阅读记录 | `c9bc7d5834342f69` |
| `A10-bfix3-shelf-favorite-content` | 收藏子 Tab 本机关注书 | `00f5ed73b15d7492` |
| `A11-bfix3-reader-error` | 阅读器整页错误态（app_settings 注入、无 Intent extra） | `6efb1621d46663e1` |
| `A12-bfix3-reader-retry-loading/t0..t3` | 重试连拍：t0「加载中」→ t1–t3 回落错误态 | t0 `19af70cebc0156d3`；t1–t3 `6efb1621…` |
| `A13-bfix3-home-error` | 首页错误态（同 scenario，口径对照） | `6243196c5643ec75` |
| `A14-bfix3-search-entry` | 搜索入口：左 13 / 右 8 条 | `f247138b581ea2a9` |
| `A15-bfix3-search-view-more` | 左列「查看更多」展开 13→14 | `743223467d665413` |
| `A16-bfix3-home-font130` | 1.30x 首页（频道 7 项可见、榜单 tab 5 项不裁切） | `09efefcf941b56a0` |
| `A17-bfix3-home-font130-channel-scrolled` | 1.30x 频道行滑动后「短篇」可见 | `f488cf66e2894501` |
| `A18-bfix3-restored-normal` | 恢复 1.0x/normal 后首页 | `c9dea3ccdd040008` |

- 原始量：`implementation/android/bfix3-measurements.txt`（`measure_bfix3.py` 输出，含每段帧路径）；
  工具：`implementation/android/tools/measure_bfix3.py`、`implementation/android/tools/capture_guest.mjs`
  （同 shell 连拍后拉帧，避免 host 往返错过 400ms loading 窗口）。

## 9. 未做 / 局限（如实登记）

1. **非独立验收**：本轮为**开发组设备抽验 + 单元测试**，不是独立验收组复测；「独立复核」最新记录仍是
   P20（`tests/final-verdict-v3.md`，对被 P19 包）。
2. **我的月牙厚度**：自绘月牙墨迹 bbox 为 45×54px（槽内），原版 45×47px；厚度略大 2px 级，未再逐像素调。
3. **⋮ 点列偏高 4px**（复刻 y82–130 vs 原版 86–133），已记录未追（P3）。
4. **B-08 字宽差**：子 Tab 起点 45/169/307/434 vs 原版 42/178/304/430，差异来自系统字体字宽（不复制原版字体，C-02 类）。
5. **ACC-012 ⑥ 口径**：1.30x 下频道行第 8 项需横向滑动（原版在 1.0x 下 8 项正好放下；原版 1.30x 行为未采集）；
   本轮按「可滚动可达 + 榜单 tab 不裁切」验收，不声称「1.30x 首屏 8 项全见」。
6. **错误态为故障注入**：`key_mock_scenario=error`，非真实网络失败（同 P19 N-04 口径）。
7. **B-05/ACC-012 ①**：页脚章内页口径仍为既定差异（B-13），不在本轮。
8. **未覆盖**：B-02、B-04、B-13…B-20 状态不变（本轮未动）；页面覆盖 D 类 13 域不变。

## 10. 关闭条目映射（供 `issues/OPEN-ISSUES-FINAL.md §12` 引用）

| 条目 | 级别 | 本轮判定 | 关键证据 |
|---|---|---|---|
| **B-08 VS-P3-10**（书架 header） | P3 | **关闭（fixed）**：子 Tab 选中态/间距对齐 + 搜索图标与 ⋮ 图标替换文字（⋮ 真实菜单）；头部 ink/图标 ≤4px | `A02`；`A03/A04/A05`；measurements |
| **B-09 VS-P3-11**（书架空态） | P3 | **关闭（fixed）**：文字 y639–672（原版 639–673）、双按钮 267×94 @733–827（原版 268×95 @733–828） | `A02`；measurements |
| **B-05 ACC-012**（剩余 P3） | P3 | **关闭（fixed）**：⑥ 1.30x 溢出（滚动可达 + 榜单 tab 可滚动）与 ⑦ 多选底栏已闭环；②③④⑤⑧ 此前已闭环；① 页脚口径归 **B-13**（既定差异，非本轮） | `A08`、`A16/A17`；`A09/A10` |
| **B-01 ACC-008**（已关闭，补证） | P2 | 维持关闭：新增**逐条像素计数** 13/8 + 展开 13→14 | `A14/A15`；measurements |
| **B-03 ACC-010**（已关闭，补阅读器分支） | P2 | 维持关闭：阅读器错误态独立设备复测通过（app_settings 可达、整页、重试 loading） | `A11/A12/A13` |

## 11. 计数同步（供 §12 引用）

| 归档 | P20 后（§11.4） | P21 后（本轮） | 变化说明 |
|---|---|---|---|
| A 已修复/已复测通过 | 118 | **121** | +B-05（P3）、+B-08（P3）、+B-09（P3） |
| B 未修复且可修 | 20（P1 0 / P2 10 / P3 10） | **17（P1 0 / P2 10 / P3 7）** | −3（P3：B-05/B-08/B-09） |
| C 不可修 / 证据缺口 | 8 组 | **8 组（不变）** | 本轮无新增 C |
| D 范围外未实现 | 13 域 | **13 域（不变）** | 本轮未扩/缩范围 |

- 未改变项：B-02、B-04、B-13…B-20 状态不变；§6 视觉指标**未重跑**（最新仍为 P15 v6 值，
  P20 已注明书架口径漂移 N-01），**不得声称 P21 带来整页像素收敛**（书架新增/改动均为局部几何）。
- 整体产品验收：**仍不满足**（残余 P2/P3、C 类 mock/素材、D 类 13 域未消除；同 §8 末条）。

## 12. 复现命令

```powershell
# 构建 + 测试
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug

# 设备锁
node tools/device-lock.mjs acquire --owner impl-bfix3 --ttl 3600   # 结束 release

# HTTP 安装（adb 转发故障期 root shell 通道）
Start-Process <python> -ArgumentList '-m','http.server','8013','--bind','0.0.0.0','--directory','<repo>\implementation\android\app\build\outputs\apk\debug'
MuMuManager sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-bfix3.apk http://10.0.2.2:8013/app-debug.apk; sha256sum /data/local/tmp/novel-bfix3.apk; pm install -r -t /data/local/tmp/novel-bfix3.apk; pm clear com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"

# 阅读器错误态可达性（key_mock_scenario=error 注入后，Intent 不带 mock_scenario）
MuMuManager sh -v 0 -c "am start -W -n com.example.novelreplica/com.example.novelreplica.feature.reader.ui.ReaderActivity --es book_id 9000000000000000001"

# 重试 loading 同 shell 连拍
MuMuManager sh -v 0 -c "input tap 540 1283; sleep 0.1; screencap -p /sdcard/r1.png; sleep 0.35; screencap -p /sdcard/r2.png"
node implementation/android/tools/capture_guest.mjs /sdcard/r1.png research/screenshots/replica/A12-bfix3-reader-retry-loading/t0

# 像素/计数复核
python implementation/android/tools/measure_bfix3.py shelf|search|mine|reader|home|multiselect <frame.png>
```
