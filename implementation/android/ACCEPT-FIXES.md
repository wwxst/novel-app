# ACCEPT-FIXES — task-24（P7 按验收报告修复 P0/P1）

- **任务**：task-24「按验收报告修复 P0/P1（ACC-001..006）」
- **负责人**：impl-acc
- **时间**：2026-11-23 17:54–18:05（Asia/Shanghai）
- **输入依据**：`tests/acceptance-report.md`、`issues/ACC-001..012`、`implementation/android/WAVE2-STATUS.md`（均已 read 通读）
- **改动边界**：只改 `implementation/android/**`；未改 `research/`、`design-spec/`、`architecture/`、`comparison/`、`issues/`、`tests/`
- **前置核对**：WAVE2（task-23）已把「加入书架」接线到 `ShelfRepository`、分类页做成真实页、
  阅读器菜单补齐下载/评论/⋮、点击翻页已在 `ReaderPagerView` 实现。本轮**先逐项核实这些链路真的可用**，
  再补测试证据与仍缺的部分（顶栏返回未 finish、6 频道仍整页占位、我的 5 入口仍占位、
  夜间模式只改文案、`reading_history` 一直 0 行）。验收报告里的旧结论来自 task-23 之前的 APK
  （BASELINE 7,211,273 B），不适用于本轮候选包。

---

## 0. 结论总表

| ACC | 严重度 | 结论 | 本轮证据 |
|---|---|---|---|
| ACC-001 加入书架假按钮 | P0 | **已修复** | 菜单点击 → `AddToShelfAction` → 真实 Room 写入 → `getShelf()` 读到 → 关库重开仍在（Robolectric 4 用例） |
| ACC-002 阅读器顶栏三按钮无响应 | P1 | **已修复** | 顶栏「←」改为真实返回（先收菜单再 finish）；三按钮回调 Robolectric 3 用例；⋮ 弹真实菜单 |
| ACC-003 6 频道 + 分类 Tab 占位 | P1 | **已修复** | 6 频道改为「频道书单最小页」（推断实现标注 + 本地 mock）；分类页 WAVE2 已真实化；底部 Tab 口径已记录 |
| ACC-004 我的 5 入口全占位 | P1 | **已修复** | 历史（读 `reading_history` + 跳回阅读）、消息（本地 mock 列表）真实页；其余 3 入口明确 toast；占位 Activity 已删除 |
| ACC-005 夜间模式无全局效果 | P1 | **已修复** | `AppSkin` 全局色板接入外壳/首页/我的/设置/分类/书架/搜索/详情（154 处基色）；切换后主框架重建；10 个测试（含 Robolectric UI 断言） |
| ACC-006 不支持点击翻页 | P1 | **已实现（产品化增强，取舍已记录）** | 左/右 28% 点击翻页、中间 44% 保持原版单击菜单；`ReaderTapZones` 4 用例（含验收复现坐标） |

---

## 1. ACC-001（P0）加入书架：真实写库 + 书架读取 + 重启仍在

### 修改

| 文件 | 改动 |
|---|---|
| `feature/reader/.../data/AddToShelfAction.kt`（新增） | 可注入、可单测的加入书架用例：`isOnShelf` 幂等判断 → `addToShelf(bookId, book=...)` 写 `bookshelf` + `books` 表；结果 `ADDED / ALREADY_ON_SHELF / SERVICE_UNAVAILABLE / FAILED` 均有明确文案，异常不崩溃 |
| `feature/reader/.../ui/ReaderActivity.kt` | `addCurrentBookToShelf()` 改为委托 `AddToShelfAction`；成功/已在架后把按钮态切到「已在书架」；打开菜单时 `refreshShelfState()` 同步按钮态 |
| `feature/reader/.../ui/ReaderMenuView.kt` | 新增 `setOnShelf(Boolean)`（文案「加入书架/已在书架」）与 `addToShelfLabel` 断言出口 |
| `feature/reader/.../ui/ReaderActivity.kt` | 打开一本书即 `recordReadingHistory()` 写 `reading_history`（同时服务 ACC-004） |

### 验证（新增 `ReaderAddToShelfTest`，Robolectric + **真实 Room 文件库**，非 Fake）

- 测试直接构建真实 `ReaderMenuView`，`performClick()` 点「加入书架」：
  点击数 = 1 → `AddToShelfResult.ADDED`；
  `DefaultShelfRepository.getShelf()` 立即读到 1 行，且书名从 `books` 表 join 出来；
- **重启语义**：`db.close()` 后 `ReplicaDatabase.build()` 重开同一文件库，`getShelf()` 仍有该行；
- 幂等：再点一次返回 `ALREADY_ON_SHELF`，书架仍 1 行；按钮文案变「已在书架」；
- 降级：无 ShelfRepository / 空 bookId / book 为空 → 明确失败结果与文案；
- 历史：`recordHistory(resource="reader")` 后 `getHistory()` 可读回（ACC-004 DB 侧证据）。

### 结果

✅ 4 用例全通过。书架页 `ShelfFragment` 用 `repo.shelf.collect`（Flow）渲染，写入后即时刷新；
`bookshelf` 不再是 0 行。**设备复测注意**：菜单顶栏布局 WAVE2 已改为
`← / 加入书架 / 下载 / 评论 / ⋮`，1080×420dpi 下「加入书架」约 x≈494–683px、y≈45–161px（中心 ≈(588,103)），
旧报告坐标 (740,110) 现在落在「下载」上，复测请按截图文字重新取点。

---

## 2. ACC-002（P1）阅读器顶栏「返回 / 加入书架 / 更多」

### 修改

- **返回**：`ReaderMenuView.onBackClick` 旧链路走 `onBackPressedDispatcher`，菜单打开时只 `menu.close()`，
  表现为「点了没反应」。新增 `ReaderActivity.backFromReader()`：先收菜单 → `flushProgressNow()` → `finish()`，
  一次点击即回扉页/列表；系统返回仍保留「先收菜单、二次返回退出」。
- **加入书架**：同 ACC-001（真实写库）。
- **更多**：WAVE2 已实现 `openMoreMenu()`（AlertDialog：阅读设置 / 更多设置 / 书评 / 书籍详情，均为真实行为）。

### 验证（新增 `ReaderMenuActionsTest`，Robolectric，3 用例）

- 顶栏「←」「加入书架」「⋮」`performClick()` 分别触发 `onBackClick / onAddToShelfClick / onMoreClick`（各 1 次）；
- `setOnShelf` 文案切换（加入书架 ↔ 已在书架）；
- 底栏三格「目录/夜间/设置」同样可点（回归）。

### 结果

✅ 3 用例通过。三个入口不再是静默假按钮；触摸分发链路（菜单层子 View 优先命中）由 Robolectric 点击证实。

---

## 3. ACC-003（P1）6 个频道 + 分类 Tab

### 修改

| 文件 | 改动 |
|---|---|
| `feature/home/.../model/ChannelCatalog.kt`（新增） | 6 频道（经典/知识/听书/看剧/视频/短篇）→ 书单关键词 + 统一「推断实现」说明；`filterBooks` 按 category/tags/书名软匹配，无命中兜底全部 mock 书 |
| `feature/home/.../ui/ChannelFeedView.kt`（新增） | 频道书单最小页：频道名 + 书数 + **「该频道页为推断实现：原版频道页无 C 组实测，内容为本地 mock 书单」** + 双列 `BookFeedCardView`；点卡进详情 |
| `feature/home/.../HomeFragment.kt` | 6 频道切换到 `ChannelFeedView` 并绑定当前 feed；删除整页占位空态 |
| `feature/home/.../ui/HomeStateViews.kt` | 删除 `channelPlaceholder()` 占位实现 |
| `feature/home/.../model/HomeModels.kt` | 频道枚举注释改为「全 8 频道均有页面；6 个为推断实现书单」 |

- **分类 Tab**：WAVE2 已由占位改为真实页面（`CategoryFragment` + `CategoryPageView` + `CategoryCatalog`：
  3 组 22 分类、一级→二级书单、点书进详情），本轮核实为真实实现并保留原有 `CategoryCatalogTest`（6 用例）；
  首页「分类」胶囊与底部 Tab 都进入该真实页。
- **底部 Tab 口径（二选一，已记录依据）**：保留 **书城 / 分类 / 书架 / 我的**。
  依据：原版底部第二 Tab 为「短剧（免费）」（验收报告 §3/§6），但短剧域在复刻中**完全未实现且无实测证据**
  （`page-inventory` P-SERIES-F1 等只有页面清单）；而「分类」在 WAVE2 已成为可用的真实页面。
  task-24 允许两者择一并记录依据 ⇒ 选「分类」，并把差异保留在验收报告中（不冒充原版）。

### 验证（新增 `ChannelCatalogTest`，3 用例）

- 原 6 占位频道 100% 有配置与关键词，说明文案统一为「推断实现」且**不含**旧「暂无实测数据」措辞；
- 关键词命中 category/tags/书名；无命中兜底全部书；空数据不造书；未知频道不崩溃。

### 结果

✅ 通过。6 个一级入口点击后均有书单内容 + 透明标注；不再出现整页占位。

---

## 4. ACC-004（P1）我的 5 个入口

### 修改

| 文件 | 改动 |
|---|---|
| `feature/mine/.../HistoryActivity.kt`（新增） | 「浏览历史」真实页：读 `shelfRepository.getHistory(50)`；展示书名/作者/来源/相对时间；点条目 → `openReader(showCover=false)` 回阅读器（按进度恢复）；「清空」二次确认后 `clearHistory()` 真清库；空态引导去书城 |
| `feature/mine/.../MessagesActivity.kt`（新增） | 「我的消息」本地 mock 列表（5 条项目自写消息；底部标注「本地 mock 示例数据」，不伪造服务端消息） |
| `feature/mine/.../MineLocalData.kt`（新增） | `HistoryFormatter`（相对时间/来源标签）+ `MineMockData.MESSAGES`（纯逻辑，可单测） |
| `feature/mine/.../MineContracts.kt` | `MineRoute` 增加 `HISTORY / MESSAGE / UNIMPLEMENTED`；`unimplementedTip()` 含入口名与原版 Activity 线索；删除 `PLACEHOLDER` |
| `feature/mine/.../MineFragment.kt` | 历史/消息 → 真实 Activity；创作中心/我的预约/我的点赞 → 明确 toast（不再整页占位）；夜间图标改为真实全局切换（见 ACC-005） |
| `feature/mine/.../AndroidManifest.xml` | 注册 HistoryActivity / MessagesActivity；**删除 MinePlaceholderActivity**（连同源文件，占位页不再存在） |
| `feature/reader/.../ui/ReaderActivity.kt` | 打开书籍写 `reading_history`（`resource="reader"`），历史页才有真实数据 |

### 验证（更新 `MineContractsTest`，9 用例；`ReaderAddToShelfTest` 历史用例）

- 历史/消息路由到真实页；其余 3 入口路由 `UNIMPLEMENTED` 且提示含入口名 + 「未实现」+ 原版 Activity 线索；
- 相对时间「刚刚 / N 分钟前 / N 小时前 / N 天前 / yyyy-MM-dd / 未知时间」全档覆盖；
- mock 消息非空、id 唯一、无原版域名/账号内容；
- 设置入口保持可用（`SettingsActivity` 未改动路由）。

### 结果

✅ 9 + 1 用例通过。5 个入口现状：浏览历史（真实 DB 页）、我的消息（本地 mock 页）、设置卡（真实）、
创作中心/我的预约/我的点赞（点击有明确「未实现」提示，不再静默、不再开整页占位）。

---

## 5. ACC-005（P1）全局夜间模式

### 修改（方案 A：真实全局皮肤，未采用「仅阅读器」降级）

| 文件 | 改动 |
|---|---|
| `core/ui/.../tokens/AppSkin.kt`（新增） | 进程级日夜色板：页面底/卡片/主次三级文字/分隔线/搜索底/榜单底/首页与我的页顶部渐变的夜间值；日间严格返回 `Tokens` 原值（视觉基线不变） |
| `app-shell/.../theme/AppThemeController.kt` | 构造时把 `key_skin_mode` 同步进 `AppSkin`；`setMode()` 同时写 prefs + 同步色板；`apply()` 用 `AppSkin` 设窗口底色与状态栏图标明暗 |
| `app-shell/.../MainActivity.kt` | 外壳根层/内容容器/底栏用 `AppSkin.pageBackground()`；`onResume` 检测皮肤变化 → `recreate()`（首页/我的/设置同步换肤） |
| `app-shell/.../ui/BottomTextTabBar.kt`、`ui/HomeChromeLayout.kt` | 底栏/首页三段式头部（含渐变、搜索胶囊、分类胶囊、频道文字）读取 `AppSkin` |
| `feature/mine/SettingsActivity.kt` | 夜间行改走 `AppThemeController.setMode` + `recreate()`，并 toast「已切换为深色（全局）」 |
| `feature/mine/MineFragment.kt`、`MineUi.kt` | 月亮图标改为真实全局切换（删除旧「未采集到交互效果…（设置页可切全局皮肤）」误导 toast）；我的页顶部渐变读 `AppSkin` |
| `app-shell / feature:home / shelf / search / detail / mine`（24 个文件） | 页面基色统一从 `Tokens.Colors.*` 改为 `AppSkin.*()`（共 154 处），页面在创建/重建时取当前色板 |

- **范围说明**：阅读器正文/菜单继续使用它自己的 7 套纸色主题（`ReaderTheme`，本来就有夜间纸色），
  全局夜间作用于**非阅读器**的 App 外壳与列表页；这是与「阅读器主题」正交的语义，已在代码 KDoc 登记。

### 验证（新增 3 组测试，共 10 用例）

- `AppSkinTest`（core:ui，5）：日间 == Tokens 基线；夜间页面/卡片变暗、主文字变浅、次级更暗、分隔线变化；
  渐变有深色版；切回浅色完全恢复；状态栏图标明暗正确。
- `AppThemeControllerTest`（app-shell，2）：装配时同步持久化的 DARK；`setMode` 同时更新 store 与进程色板。
- `AppSkinUiTest`（app-shell，Robolectric UI，3）：夜间首页顶部渐变 = 深色板（且日间仍等于原版实测
  `#EDF6EB → #F4F6F1`）；夜间底栏底色 = 深色页底、选中 Tab 文字 = 浅色主文字。

### 结果

✅ 10 用例通过。设备复测预期：设置夜间 → 当前页立即深色；返回我的/首页深色；force-stop 重启仍深色；
切回浅色恢复浅色；「我的」月亮图标与设置页行为一致。

---

## 6. ACC-006（P1）阅读器点击翻页：取舍说明

### 事实核对

- 代码侧 `ReaderPagerView.handleTap()` **已实现**左右边缘点击翻页（WAVE1 起），验收报告 0.00% diff 来自
  task-23 之前的 APK；本轮把分区决策抽为纯函数 `ReaderTapZones` 并补测试，避免以后被误删。
- 原版实测语义：**单击 = 呼出/收起菜单**（`research/interaction-records`；任务书 §2 同时要求「左右滑/点击」翻页）。

### 取舍（保留点击翻页 → 标注为产品化增强）

| 分区 | 行为 | 依据 |
|---|---|---|
| 左 28% | 上一页 | 任务书 §2「点击翻页」要求；**原版无此行为，属产品化增强** |
| 中 44% | 呼出/收起菜单 | 保留原版单击语义（不被增强挤掉） |
| 右 28% | 下一页 | 同左 |

- 已在 `ReaderTapZones` KDoc、本文件与答复中标注「产品化增强」；若验收组坚持"原版优先"，
  只需把 `ReaderTapZones.EDGE_FRACTION` 调小/去掉左右分支即可回退，不影响其它链路。

### 验证（新增 `ReaderTapZonesTest`，4 用例）

- 0/0.1/0.279/0.28 边界、右侧 0.721/0.9/1.0、中间 0.5；
- 验收复现坐标：1080 宽下 (100,1200)=左/(540,1200)=中/(900,1200)=右 → 分区分别为 上一页/菜单/下一页。

### 结果

✅ 4 用例通过。

---

## 7. 构建 / 测试 / APK

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 |
|---|---|
| `gradle assembleDebug` | **BUILD SUCCESSFUL**（727 tasks） |
| `gradle test` | **BUILD SUCCESSFUL**；124 个测试套件（debug+release 双变体）共 **634 次用例执行，failures=0 / errors=0 / skipped=0**（上轮 WAVE2 为 580） |

| 项 | 值 |
|---|---|
| APK 路径 | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| 大小 | **8,259,753 B** |
| SHA-256 | **`E337241E2E72743938D78DA93D6B5804B898D9CA27AAF21BA37C6C389A27B70E`** |
| 构建时间 | 2026-11-23 18:02:47（源码最后修改在此之前） |

新增/更新的测试：`ReaderAddToShelfTest`（4）、`ReaderMenuActionsTest`（3）、`ReaderTapZonesTest`（4）、
`ChannelCatalogTest`（3）、`MineContractsTest`（9，更新）、`AppSkinTest`（5）、`AppThemeControllerTest`（2）、
`AppSkinUiTest`（3）。

---

## 8. 建议验收组复测清单（下一轮）

1. **ACC-001（P0，必须）**：`pm clear` → 首页书 → 扉页 → 左滑进正文 → 中部单击 → 点「加入书架」
   （新位置约 (588,103)，按截图取点）→ toast「已加入书架」+ 按钮变「已在书架」→ 返回书架 Tab **立即出现**该书；
   `sqlite3 replica.db 'select count(*) from bookshelf;'` = 1；`am force-stop` 后冷启动书架仍有；
   再点一次显示「已在书架」且不重复写行。
2. **ACC-002**：阅读器菜单「←」→ 直接回扉页（不再只收菜单）；「⋮」→ 弹「阅读设置/更多设置/书评/书籍详情」菜单。
3. **ACC-003**：8 频道逐个点入——推荐/小说同前，经典/知识/听书/看剧/视频/短篇均为书单 + 顶部「推断实现」标注；
   分类 Tab 一级分组→二级书单→书卡进详情；确认底部 Tab 文案为 书城/分类/书架/我的（差异已记录）。
4. **ACC-004**：先读一本书 →「我的 → 浏览历史」有记录（书名/来源/相对时间）→ 点条目回阅读器；
   「我的消息」5 条本地 mock；创作中心/我的预约/我的点赞点击有「未实现」toast（不再开占位页）；设置可用。
5. **ACC-005**：设置 → 夜间模式 → 值变「深色」且**当页立即深色**；返回我的/首页均深色；
   `pm force-stop` 冷启动仍深色；切回浅色全页恢复；「我的」月亮图标同样全局切换；阅读器内夜间纸色不受影响。
6. **ACC-006**：正文右 1/3 (900,1200) 点击下一页、左 1/3 (100,1200) 上一页（页脚页码变化）；
   中部 (540,1200) 仍为开/关菜单（原版语义保留）。
7. **回归抽查**：书架长按多选/删除确认、阅读器字号/主题重排与位置保持、搜索历史/结果、完整榜单、
   冷启动/翻页性能（应与 WAVE2 持平，本轮未动渲染主链路）。

---

## 9. 新增/修改文件清单（review 用）

**新增（主代码 8）**：`core/ui/.../AppSkin.kt`、`feature/reader/.../data/AddToShelfAction.kt`、
`feature/reader/.../model/ReaderTapZones.kt`、`feature/home/.../model/ChannelCatalog.kt`、
`feature/home/.../ui/ChannelFeedView.kt`、`feature/mine/.../HistoryActivity.kt`、
`feature/mine/.../MessagesActivity.kt`、`feature/mine/.../MineLocalData.kt`

**新增（测试 7）**：`ReaderAddToShelfTest`、`ReaderMenuActionsTest`、`ReaderTapZonesTest`、
`ChannelCatalogTest`、`AppSkinTest`、`AppThemeControllerTest`、`AppSkinUiTest`

**修改（17）**：`ReaderActivity.kt`、`ReaderMenuView.kt`、`ReaderPagerView.kt`、`HomeFragment.kt`、
`HomeStateViews.kt`、`HomeModels.kt`、`MineFragment.kt`、`MineContracts.kt`、`MineUi.kt`、`MineContractsTest.kt`、
`SettingsActivity.kt`、`AppThemeController.kt`、`MainActivity.kt`、`BottomTextTabBar.kt`、`HomeChromeLayout.kt`、
`feature/mine/AndroidManifest.xml`、`app-shell/build.gradle.kts`（Robolectric UI 测试）；另 24 个 UI 文件做
`Tokens.Colors.* → AppSkin.*()` 基色替换（纯机械改动，见 §5）。

**删除（1）**：`feature/mine/.../MinePlaceholderActivity.kt`（整页占位入口，已无路由可达）。
