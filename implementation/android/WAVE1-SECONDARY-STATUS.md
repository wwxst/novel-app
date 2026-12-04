# WAVE1-SECONDARY-STATUS — 搜索 + 书架 + 我的（T09 / T10 / T11）

- **任务**：task-16 / P4-IMPL-W1D（T09 搜索、T10 书架、T11 我的）
- **负责人**：impl-secondary（实现工程师 · Wave 1D）
- **时间**：2026-11-23 16:3x–17:0x（Asia/Shanghai）
- **证据范围**：`design-spec/original/pages/04-tab-bookshelf.md`、`05-tab-mine.md`、`06-search.md`、`11-states.md`、`visual-spec.md`、`research/interaction-records/interaction-matrix.md`（§2.2/§2.3/§2.4/§8.2/§9.3/§7.1）、`research/page-inventory/page-inventory.md`、`architecture/implementation-plan.md`（T09/T10/T11）、`implementation/android/WAVE1-STATUS.md`（§5 冻结接口）。本文件的构建/测试数字全部来自本机实测命令输出。
- **覆盖边界**：只写 `implementation/android/feature/search/**`、`feature/shelf/**`、`feature/mine/**` + 本文件；**未改动** `:app`、`:app-shell`、`:core/*` 与其它 feature；未改 `libs.versions.toml`（测试依赖只在三个 feature 的 `build.gradle.kts` 内加 `libs.junit`）。
- **未解决项**：见 §7（聊/追漫/推荐 feed、历史/收藏/圈子子 Tab、软键盘视觉、登录流程、后端联想接口；`assembleDebug` 全量受其它组阻塞的复跑结论见 §1.2）。

---

## 1. 构建与测试

### 1.1 两条验收命令（实测）

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# 本组三模块编译 + 两变体单测（不依赖其它 feature 的编译产物）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android `
  :feature:search:test :feature:shelf:test :feature:mine:test

# 全量（13 模块）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 | 说明 |
|---|---|---|
| `:feature:search:test :feature:shelf:test :feature:mine:test` | **BUILD SUCCESSFUL**（3 s） | debug + release 两变体共 56 次用例执行全绿（28 个用例 × 2 变体） |
| `assembleDebug`（全量 13 模块） | **BUILD SUCCESSFUL**（增量 4 s） | 产出 `app/build/outputs/apk/debug/app-debug.apk`，实测 **7,775,493 B ≈ 7.42 MiB**（SHA256 随重建变化，以文件为准） |
| `test`（全量） | **BUILD SUCCESSFUL**（9 s） | 本组 28 用例全绿；汇总当前 debug 变体 XML 共 221 用例（含并行组）。**备注**：`:feature:detail` 的 `SwipeToReadControllerTest` 遗留 XML 有 2 个失败（并行组中间态产物，本次成功运行中该测试任务为 UP-TO-DATE/NO-SOURCE），非本组范围 |

### 1.2 全量构建复跑记录（与并行组的关系）

- 16:38–16:40 前几次 `assembleDebug` 曾在 `:feature:home:compileDebugKotlin` 失败（`Unresolved reference LayoutParams/Gravity/isVisible`），
  属 **W1C `:feature:home` 并行开发中间态**；期间本组三模块的 compile 任务始终已通过。
- 16:40 之后并行组完成修复，**全量 `assembleDebug` 与 `test` 均已 BUILD SUCCESSFUL**（结果见 §1.1）。
- 本组可见性验证：`:app:processDebugManifest` BUILD SUCCESSFUL，合并后清单已包含
  `com.example.novelreplica.feature.search.SearchActivity`、`com.example.novelreplica.feature.mine.SettingsActivity`、
  `com.example.novelreplica.feature.mine.MinePlaceholderActivity`（见 §8）。

---

## 2. 交付文件

```
feature/search/src/main/
├─ AndroidManifest.xml                    # 注册 SearchActivity（exported=false, adjustResize）
└─ java/.../feature/search/
   ├─ SearchActivity.kt                   # 入口/联想/结果/空/错误 + BACK 页栈
   ├─ SearchContracts.kt                  # 状态机 + 历史策略 + 联想策略 + 高亮/字数工具（纯 Kotlin）
   ├─ SearchUi.kt                         # dp/圆角/渐变 CTA/高亮 Span/FlowLayout 自绘流式布局
   └─ SearchResultAdapter.kt              # 结果卡（68dp 封面 + 书名高亮 + 作者/分类/字数）
feature/search/src/test/.../SearchContractsTest.kt          # 11 用例

feature/shelf/src/main/java/.../feature/shelf/
├─ ShelfFragment.kt                      # 书架 Tab（冻结 FQN com.example.novelreplica.feature.shelf.ShelfFragment）
├─ ShelfContracts.kt                     # 尺寸常量 + 多选状态机 + 批量删除计划 + 三态 + 文案
├─ ShelfGridAdapter.kt                   # 3 列 2:3 网格 + 橙色对勾
├─ ShelfDeleteDialog.kt                  # 二次确认框（50% 黑蒙层 + 原版实测文案）
└─ ShelfUi.kt                            # dp/圆角/AspectRatioFrameLayout/Toast
feature/shelf/src/test/.../ShelfContractsTest.kt           # 11 用例

feature/mine/src/main/
├─ AndroidManifest.xml                   # 注册 SettingsActivity / MinePlaceholderActivity
└─ java/.../feature/mine/
   ├─ MineFragment.kt                     # 我的 Tab（冻结 FQN com.example.novelreplica.feature.mine.MineFragment）
   ├─ MineContracts.kt                    # 入口映射/路由/三态/文案/extra key
   ├─ SettingsActivity.kt                 # 字号 5 档 + 皮肤 + 清理缓存 + 关于
   ├─ MinePlaceholderActivity.kt          # 未实现入口占位页
   └─ MineUi.kt                           # dp/渐变/圆形/胶囊/格式化
feature/mine/src/test/.../MineContractsTest.kt             # 6 用例
```

> 三个模块的 `build.gradle.kts` 只追加了 `testImplementation(libs.junit)`；未新增 XML 布局（沿用 reader 的纯代码搭 UI 约定）。

---

## 3. T09 `:feature:search`（`pages/06-search.md`）

### 3.1 页面形态（单 Activity 五态）

| 形态 | 内容 | 证据/说明 |
|---|---|---|
| 入口页 | 搜索框自动带入并**全选热词**；搜索发现（热词 chip 流式换行）；搜索历史（双列 14sp）+「清空」；无历史时显示「暂无搜索历史」 | 入口页两种形态 017/033；进入搜索页自动带入热词见 `interaction-matrix.md §7.1` |
| 输入联想 | 编辑即出建议列表（行高 50dp，匹配片段品牌橙高亮）；历史来源带「历史」标签；无匹配时给出「直接搜索」行 | 018（软键盘不可视，行高/高亮按 §2） |
| 结果列表 | 白卡 8dp 圆角 + 68dp 封面（主色块占位）+ 书名 14sp 高亮 + 作者/分类·连载状态·字数 12sp `#999` + 简介 | 019、T09 验收 1/5 |
| 空结果 | 居中「没有找到相关书籍」14sp `#999` + 品牌渐变胶囊「去书城逛逛」（`#FE8546→#FA6B29`）+ 关键词提示 | 020、`visual-spec.md §8.9` |
| 错误 | 「网络出错，请点击重试」+ 重试胶囊（`MockScenario.ERROR` 可复现） | 原版未采到错误页，文案对齐 `ApiError.Network` 默认值 |

- 搜索框：38dp 胶囊、白底、14sp 提示「搜索书名/作者」；右侧「搜索」16sp `#FA6725`（`pages/06-search.md §1`）。
- 顶部 header 46dp（实测 45.7dp）；BACK 行为：结果/空/错误/联想态先回入口页，入口页再退出（`pages/10-navigation-and-state.md §4`「BACK 两次退出」）。
- 点击结果 → `ShellServices.navigator.openDetail(bookId, from="search")`（T09 验收 5）；空态 CTA → `openHome()`。
- 搜索发现热词来自 `SearchRepository.getHotWords()`（mock `search/hot_words.json`）。

### 3.2 搜索历史（验收 2）

- 持久化：`:core:data` `SearchRepository` 写 Room `search_history`（去重 + `hit_count` + 上限 20）；
- UI 侧 `SearchHistoryPolicy`（纯函数）按同一规则做乐观合并：trim、去重、命中 +1 置顶、裁剪到 **20**（直接引用 `SearchRepository.MAX_HISTORY` 单点常量）；
- 交互：**单击 = 回填输入框；长按 = 立即搜索**（`interaction-matrix.md §2.4` 实测长按直接搜）；
- 「清空」→ `clearHistory()` 后刷新入口页。

### 3.3 未做（范围外登记）

- 番茄 AI 搜索 banner、拍照搜、番茄热搜榜/漫剧榜（`implementation-plan.md T09` 验收 4 的明确范围外）；
- 结果 Tab 栏（综合/社区/短剧/…）与「筛选」面板（原版展开态未采集）；
- 服务端联想接口（mock 无 suggest 接口 → 本地匹配历史/热词，**不臆造**排序规则）；
- 软键盘视觉（模拟器 IME 不可渲染，`visual-spec.md §9`；代码按标准 IME/`IME_ACTION_SEARCH` 实现，无法截图验收）。

---

## 4. T10 `:feature:shelf`（`pages/04-tab-bookshelf.md` + 交互矩阵）

### 4.1 结构

| 区块 | 实现 |
|---|---|
| header 常规 | **60dp**（实测 157px ÷ 2.625 ≈ 59.8dp）：`书架`18sp Bold + `历史/收藏/圈子`16sp `#999` + 搜索 + `筛选 ∨` |
| header 多选 | **78dp**（实测 205px ÷ 2.625 ≈ 78.1dp）：`全选/取消全选` + `已选择 N 个` + `完成`（`interaction-matrix.md §2.2`） |
| 网格 | `GridLayoutManager` **3 列**、封面 **2:3**（`AspectRatioFrameLayout` 高=宽×1.5）、书名 12sp 两行 + 阅读进度 11sp `#999`（来自 `ProgressRepository.load().totalChapterProgressRate`：未读/已读 N%/已读完） |
| 空态 | 「书架暂无书籍」14sp `#999` + 品牌橙**纯色**胶囊「去书城找书」（014 实测纯色 `#FA6725`，与搜索空态渐变不同）→ `openHome()` |
| 错误态 | 「书架加载失败」+ 重试（Flow 异常 / repository 未装配时）；首帧加载态 |
| 编辑底部栏 | 44dp 白底 + 顶部 0.5dp 分割线：`加入书架`（黑 14sp）+ `删除`（红 14sp `#F64623`） |

### 4.2 多选与删除

- 长按书卡 → 进入多选并选中该本；编辑态点击 = 切换；封面右下角 **24dp 橙色圆 + 白勾 `#FA6725`**；
- 全选文案 `全选` ↔ `取消全选`（`§8.2` 实测两态），计数 `已选择 N 个` 实时更新；
- `删除` → 二次确认框：标题 **「确定删除浏览历史吗？」**（原版实测原文；语义应为删除书籍，属**原版文案缺陷**，按任务要求**保留并注释**，见 `ShelfStrings.DELETE_CONFIRM_TITLE` KDoc），按钮 `取消` / `确认`（橙），**50% 黑蒙层**（`interaction-matrix.md §9.3` 实测 255→127，`setDimAmount(0.5f)`）；
- 确认后按 `ShelfBatchOps.deletionPlan` 逐本 `removeFromShelf`，列表由 `shelf: Flow` 自动刷新；删除后选中项剪枝，选空自动退出多选；
- 取消只关弹框，回多选态（选择不丢）；
- 书架点书 = 继续阅读（`openReader(showCover=false, from="shelf")`，**推断**：原版书架点击路径未实测，已在代码注释标注）；
- 多选「加入书架」：书架内书全部已在架 → 提示「所选书籍已在书架」（`ShelfBatchOps.addPlan` 返回空）；保留原版按钮，不臆造语义。

### 4.3 已知差异

- 原版书架页底为 `#FFFFFF`（`visual-spec.md §1` X-05）；按 W1D 任务约束统一 `#F6F6F6`，已登记；
- 登录条「登录即可永久保存书架和浏览历史」按 `implementation-plan.md T10` 移除；`今日已读` 胶囊、`为你推荐` feed、筛选面板、网格/列表切换、历史/收藏/圈子子 Tab 未做（子 Tab 点击只提示范围外）；
- 原版 header 增高时网格「上移 36px」的重叠布局未复刻（复刻 header 增高后内容下移），差异登记。

---

## 5. T11 `:feature:mine`（`pages/05-tab-mine.md`）

### 5.1 结构（未登录态）

| 区块 | 实现 |
|---|---|
| 顶部 | 渐变 `#F4F7F4→#EDF7EB`（实测 §3）；44dp 搜索行（热词「经典老歌400首」，点击 → 搜索页）；`☾` 月亮（提示未复刻）；`≡` 汉堡 → **设置** |
| 登录区 | 60dp 圆形头像占位（蓝底「我」）+「点击登录/注册」18sp Bold + 副文案；点击提示「登录流程未在本次复刻范围」 |
| 功能宫格 | **5 个实测真实入口**：浏览历史 / 我的消息 / 创作中心 / 我的预约 / 我的点赞（第 5 项原版被截断为「我的点…」，按 page-inventory P-MINE-19/20 推断，已在 `MineEntry` KDoc 标注）；图标 24dp 底板 + 12sp 文字 |
| 设置入口 | 宫格下方 `设置` 卡行 + 顶部汉堡，两处都走 `ShellServices.navigator.openSettings()` → `:feature:mine.SettingsActivity` |
| 三态 | 正常（上述）；空（入口配置为空，防御性）；错误（`ShellServices` 未装配 → 「数据未就绪，请点击重试」+ 重试） |

### 5.2 入口映射

- `MineEntry`（5 项）→ `MineRoutes.routeOf()`：**全部未实现页面统一 `PLACEHOLDER`** → `MinePlaceholderActivity`，
  显示「该功能入口未在本次复刻范围内」+ 原版 Activity 线索（如 `RecordActivity`、`MyMessageActivity`、`CreatorCenterActivity`、`MineLikeActivity`；
  `我的预约` 原版 Activity **未取证**，显示「原版入口未取证」不编造类名）；设置入口走 `SETTINGS`。
- 占位页与设置页均在 `:feature:mine` 自己的 manifest 注册（`exported=false`），`:app` 无需改动。

### 5.3 设置页（已真实实现，非占位）

- 字号 5 档（0.85/1.00/1.15/1.30/1.50，`FontScaleController.LEVELS`）：点击写 `key_font_scale_level` 并 `recreate()` 即时生效；
- 夜间模式（浅色/深色）：写 `key_skin_mode`，`AppThemeController.apply` + 重建；
- 清理缓存：显示 `ChapterRepository.cacheSizeBytes()`；因接口只有按书清理（无清全部），逐本清理书架书目后刷新；
- 关于：显示复刻版本（`versionName`）与原版 `v7.4.3.32`；
- 全局字号：Settings/Placeholder Activity 均在 `attachBaseContext` 调用 `ShellServices.fontScale?.wrap()`（补 WAVE1-STATUS §8-5 要求）。

### 5.4 未做

- 原版「追漫卡」与「为你推荐」双列 feed 未复刻（本次 W1D 只做我的页骨架与真实入口）；
- 登录/消息/创作中心/预约/点赞页面本体、月亮图标的夜间切换效果（弹层/交互未采集）；
- 我的页「空态」在原配置下不可达（5 个入口固定），保留防御性分支与单测。

---

## 6. 单元测试（28 个，debug + release 两变体全绿）

| 模块 | 测试类 | 用例数 | 覆盖点 |
|---|---|---|---|
| `:feature:search` | `SearchContractsTest` | **11** | 历史去重（命中+1/置顶）、上限 20、trim/空白忽略、删除/清空、上限常量与 `SearchRepository.MAX_HISTORY` 同源；联想历史优先/去重/上限/空查询；高亮多处匹配与大小写；空结果→Empty 状态分流；字数格式化（万）；视觉常量（封面 68dp/胶囊 38dp/header 46dp/空态文案/错误文案） |
| `:feature:shelf` | `ShelfContractsTest` | **11** | 长按进入多选并选中、toggle 仅编辑态生效、全选/取消全选文案、空列表不算全选、退出清空；删除计划（保序/未知 id/空选择 no-op）；加入计划（过滤已在架/去重）；三态推导优先级；3 列/2:3/header 60·78dp/对勾 24dp；删除确认文案逐字断言「确定删除浏览历史吗？」；进度文案 |
| `:feature:mine` | `MineContractsTest` | **6** | 入口 5 项文案与顺序（实测）；全部未实现入口 → PLACEHOLDER + 原版 Activity 线索 + 未取证项不编造；入口副标题；三态推导；实测尺寸/文案常量；缓存大小格式化（B/KB/MB） |
| **合计** | | **28** | |

> 实测：`:feature:*:test` BUILD SUCCESSFUL；`build/test-results/testDebugUnitTest/*.xml` 中 search 11 / shelf 11 / mine 6，failures=0、errors=0。

---

## 7. 与任务/计划的偏离与未实现（供主控裁决）

| # | 项 | 说明 |
|---|---|---|
| 1 | 页面底色 | W1D 任务约束统一 `#F6F6F6`；原版书架页 014 实测 `#FFFFFF`、搜索页 017/033 页边为白 → 已按任务约束统一，差异登记 |
| 2 | 书架 header 内容位移 | 原版 157→205px 时网格上移 36px（重叠式）；复刻为 header 增高、内容下移，未复刻重叠滚动行为 |
| 3 | 书架点书 | 直接 `openReader(showCover=false)`（继续阅读），推断而非实测；搜索/首页入口仍走 `openDetail` |
| 4 | 搜索发现/历史标题字号 | 仅热搜榜 18sp 有实测；本页 section 标题取 16sp Bold（推断，代码注释） |
| 5 | 搜索历史单击 vs 长按 | 长按=直接搜索为实测（§2.4）；单击行为未实测 → 实现为回填输入框，语义与长按区分 |
| 6 | 我的功能宫格第 5 项 | 原版被截断为「我的点…」，推断「我的点赞」（page-inventory P-MINE-19/20） |
| 7 | 我的页入口页面 | 5 个入口页面全部未实现 → 统一占位页，明确展示原版 Activity 线索 |
| 8 | 设置页「清理缓存」 | `ChapterRepository` 无「清全部」接口 → 逐本清理书架书目（≤50 本）；如后续 `:core:data` 增加清全部接口可替换 |
| 9 | 书架「加入书架」 | 书架内全部已在架 → 该按钮实际只提示；保留原版按钮不臆造 |
| 10 | 空/错误态 | 搜索空态（020）有实测；书架错误态、我的错误态、搜索错误态原版未采集，采用空态视觉语言（灰字 14sp + 品牌橙 CTA） |
| 11 | 无 XML 布局 | 三模块 UI 全部纯代码构建（与 `:feature:reader` 一致），未新增 res/layout；strings 以 Kotlin 常量集中配置 |
| 12 | 未做范围外 | AI 搜索/拍照搜/热搜榜、结果 Tab/筛选、书架子 Tab/登录条/今日已读/推荐 feed/网格列表切换、追漫卡/推荐 feed、登录流程 |

---

## 8. 需要主控在 `:app` / `:app-shell` 侧做的事

**结论：不需要改 `:app` 或 `:app-shell` 代码**，但需要主控在集成时确认以下已冻结契约：

1. **Activity 注册已由 feature 模块 manifest 自行完成**（`:app` 不重复注册；与 reader 约定一致）。`:app:processDebugManifest` 实测合并清单包含：
   - `com.example.novelreplica.feature.search.SearchActivity`（`exported=false`、`adjustResize`）
   - `com.example.novelreplica.feature.mine.SettingsActivity`
   - `com.example.novelreplica.feature.mine.MinePlaceholderActivity`
2. **导航参数（已对齐 `:app-shell` 冻结 key）**：
   - `navigator.openSearch(keyword?, from)` → 读 `ReplicaExtras.KEYWORD` / `FROM`；
   - 搜索结果点书 → `navigator.openDetail(bookId, "search")`（只写 `book_id`/`from`）；
   - 书架点书 → `navigator.openReader(ReaderLaunchParams(..., from="shelf"，showCover=false))`；
   - 我的设置 → `navigator.openSettings()` → 反射 `ActivityNames.SETTINGS`（本组已提供该类）。
3. **Fragment 装配 FQN 已按冻结名实现**：`com.example.novelreplica.feature.shelf.ShelfFragment`、`com.example.novelreplica.feature.mine.MineFragment`（无参构造，`ShellFragmentResolver` 可直接反射）。
4. **`:app` 侧无需改动**：`ShellServices` 在本组三页创建前已由 `ReplicaApp` 安装（搜索/书架/我的均按 `ShellServices.data` / `navigator` / `fontScale` / `theme` 取依赖；未装配时降级错误态不崩溃）。
5. **全量收口**：`:feature:home` 并行组修复后，全量 `assembleDebug` + `test` 已在本组会话内实测 **BUILD SUCCESSFUL**（§1.1）；本组代码不再需要变更。

---

## 9. 复现

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# 本组模块单测（两变体）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android `
  :feature:search:test :feature:shelf:test :feature:mine:test

# 全量构建（需 :feature:home 编译通过）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test

# 单模块编译（不依赖其它 feature）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android `
  :feature:search:compileDebugKotlin :feature:shelf:compileDebugKotlin :feature:mine:compileDebugKotlin
```
