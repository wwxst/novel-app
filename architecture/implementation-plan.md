# 实现计划（implementation-plan）：可派发任务拆分

> **历史计划（2026-11-23）**：本文是开发前的任务拆分方案，T01–T23 是当时的计划编号，不是当前待办清单，也不能据此判断任务仍未开始。当前进度与下一步以 [PROJECT-STATUS](../docs/PROJECT-STATUS.md) 和 [OPEN-ISSUES-FINAL](../issues/OPEN-ISSUES-FINAL.md) 为准。当前技术路线为 Android 原生 Kotlin。

- **任务**：task-6 / P3-I（子项 7：按模块拆分可并行任务 + 依赖 + 复杂度）
- **负责人**：architect（I 组）
- **时间**：2026-11-23
- **证据范围**：`architecture/ARCHITECTURE.md`（模块与依赖规则）、`architecture/data-schema.md`（表/KV/mock）、`architecture/reader-engine-design.md`（算法与验收断言）、`design-spec/original/pages/01..10-*.md`（逐页验收基准）、`reports/environment-baseline.md §4.1`（工具链实测）
- **覆盖边界**：只覆盖"复刻工程"的实现任务（写作用域在 `implementation/android/`、`tests/`、`comparison/`）。不包含研究任务、不包含验收组（J/Q）的任务本身，但给出它们需要的输入。
- **未解决项**：D/F/H 三组未返回 → T18/T21/T22 为"回填型任务"，参数占位已集中，不阻塞主链。

> **复杂度定义**（供排期参考，不是研究事实）：`S` ≤1 人日、`M` 1–2 人日、`L` 3–5 人日、`XL` 6–10 人日。
> **写作用域**都是相对 `implementation/android/` 的路径（除特别标注）。**同一时刻同一路径只允许一个任务写**；本计划已保证各任务作用域不相交（见 §5 冲突表）。

---

## 0. 总览：19 个任务 / 4 个 Wave

| 复杂度 | 任务数 | 任务 |
|---|---|---|
| **XL** | 1 | T13 |
| **L** | 7 | T05, T06, T07, T08, T14, T15, T18 |
| **M** | 8 | T01, T04, T09, T10, T11, T12, T16, T17 |
| **S** | 3 | T02, T03, T19 |
| 合计 | **19** | （另有 2 个可选 XL/回填任务未排入 P0，见 §4） |

依赖主线：`T01 → T02/T03 → T04/T05/T06 → T07 → T08..T12 → T13/T14 → T15/T16 → T17/T18/T19`

---

## 1. Wave 0：基础层（6 个任务，T02/T03 可并行，T01 必须先完成）

### T01 工程骨架与多模块 Gradle
- **模块**：`:app`（构建侧）
- **写作用域**：`settings.gradle.kts`、`build.gradle.kts`、`gradle.properties`、`gradle/libs.versions.toml`、`app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`、`app/src/main/java/`、`app-shell/build.gradle.kts`、`feature/*/build.gradle.kts`、`core/*/build.gradle.kts`（仅空壳 build 文件 + AndroidManifest，不含业务代码）
- **依赖**：无（当前 `implementation/android` 是单模块冒烟工程）
- **复杂度**：**M**
- **验收标准**：
  1. `gradle :app:assembleDebug` BUILD SUCCESSFUL（工具链见 `[Env:§4.1]`）；
  2. 13 个模块全部可 `assembleDebug`；
  3. 依赖关系与 `ARCHITECTURE.md §3.1` 一致：用 `gradle :feature:reader:dependencies` 手动核对，**不存在** `feature → feature`（`reader → detail` 例外）与 `core → feature`；
  4. `:core:model` 的 `build.gradle.kts` **不含** `com.android.library` 之外的 Android 依赖（或使用 `kotlin("jvm")`）；
  5. minSdk=26 / target=35 / compile=35；`viewBinding=true`；KSP 已启用（Room 用）。

### T02 `:core:util`（纯 Kotlin 文本断行 + 分页装箱）
- **模块**：`:core:util`
- **写作用域**：`core/util/src/main/java/com/example/novelreplica/core/util/**`、`core/util/src/test/java/**`
- **依赖**：T01
- **复杂度**：**S**
- **验收标准**：
  1. `CjkTextBreaker`：假测度（CJK=1em、latin=0.5em）下，24dp/954px 宽 → 普通行 15 字、段首行 13 字；
  2. 禁则：行首不出现 `，。、；：？！）》」』`，行尾不出现 `（《「『`（单测 ≥8 例）；
  3. `PageComposer`：15 行/页、段间距**由参数传入**（不写死；24dp "适中"档 = 50px，四档表 41/49/50/63）、页首不加段间距（可由常量切换）、图片 break-before/after 独占页；
  4. 装箱循环支持 `ensureActive()` 取消；
  5. 单测覆盖率 ≥ 80%（`PageComposer`/`CjkTextBreaker` 核心分支全覆盖）。

### T03 `:core:model`
- **模块**：`:core:model`
- **写作用域**：`core/model/src/main/java/com/example/novelreplica/core/model/**`、`core/model/src/test/java/**`
- **依赖**：T01
- **复杂度**：**S**
- **验收标准**：
  1. 数据类齐备：`BookSummary/BookDetail/Catalog/ChapterMeta/ChapterContent(Block=Title|Paragraph|Quote|Image)/RankTab/RankItem/SearchResult/ReadingProgress/ReaderSettings/PageSlice/BreakedLine`；
  2. `PageSlice`/`BreakedLine` 含 `(blockIndex, charStart, charEnd, lineIndexInBlock, width)`，满足 `reader-engine-design.md §2.1` 的锚点需求；
  3. 无 `android.*` import（编译期保证：该模块不许引 Android 依赖）；
  4. 每个字段用 KDoc 标注原名（如 `paragraph_index → paragraph_id`），便于与研究文档对照。

### T04 `:core:net`（MockApi + assets 数据 + 正文素材）
- **模块**：`:core:net`
- **写作用域**：`core/net/src/main/java/**`、`core/net/src/main/assets/mock/**`、`core/net/src/test/java/**`
- **依赖**：T03
- **复杂度**：**M**
- **验收标准**：
  1. `MockApi` 8 个方法全部实现（`data-schema.md §6.4`），JSON 结构严格按 `data-schema.md §6.3`；
  2. assets 内含 3 本书 × 8–12 章 + 1 本 0 章空书 + 5 个榜单 tab + 搜索索引 + 热词；
  3. **正文为自写测试文本或公版文本**，不含任何原版/第三方版权正文（评审检查 1 次）；
  4. `MockScenario` 支持 `normal/empty/error/slow`，由 `KvStore` 的 `key_mock_scenario` 切换（T06 提供接口，若未就绪用本地默认）；
  5. JVM 单测：每个接口解析成功；`empty` 返回空列表；`error` 抛 `ApiError`；
  6. 单测用 MockWebServer 跑一个"HTTP 失败 → 缓存兜底"用例（仅测试内起服务）。

### T05 `:core:ui`（设计令牌 + 通用组件 + 双皮肤）
- **模块**：`:core:ui`
- **写作用域**：`core/ui/src/main/res/**`、`core/ui/src/main/java/**`、`core/ui/src/test/**`
- **依赖**：T01、T03
- **复杂度**：**L**
- **验收标准**：
  1. `Tokens` 覆盖 C 组实测值并逐条断言（单测读资源）：`bg.page=#F6F6F6`、`bg.card=#FFFFFF`、`text.primary=#000000`、`text.secondary=#999999`、`brand.orange=#FA6725`、`brand.gold=#D7A461`、`badge.hot=#F64623`、`radius.card=8dp`、`radius.cover=6dp`、`radius.pill=22dp`、`page.h=12dp`、`page.h2=16dp`、tab 栏高 44dp、工具栏 44dp、阅读器底栏 44dp（`[C:visual-spec.md §1/§3/§4/§5]`、`[A:design-tokens.md §4/§6/§7]`）；
  2. 字号 5 档 12/14/16/18/20 + 32sp（完整榜单大标题）+ 全局缩放系数（0.85/1.0/1.15/1.3/1.5，见 `data-schema.md §4.3`）；
  3. 组件：`BottomTextTabBar`（纯文字、选中 Bold 近黑/未选 `#999`、高 44dp、**tab 数量可配 3/4**）、`TopBar`、`BookCoverView`（6dp 圆角、2:3）、`EmptyStateView`（灰字 14sp + 橙色胶囊按钮）、`LoadingView`、`BottomSheetHost`（顶角 16dp）；
  4. `ReaderTheme.palette(1..7)` 与 `[C:reader-spec.md §4.1]` 7 组色值逐条断言；
  5. 皮肤切换 `AppSkin.apply()` 对 `Activity/View` 生效（LIGHT/DARK 各 1 次截图）；
  6. **禁止** feature 模块硬编码色值/dp（CI grep 白名单机制落地）。

### T06 `:core:data`（Room + KV + 文件缓存）
- **模块**：`:core:data`
- **写作用域**：`core/data/src/main/java/**`、`core/data/schemas/**`、`core/data/src/test/**`、`core/data/src/androidTest/**`
- **依赖**：T03、T04（接口契约）、T02（可选）
- **复杂度**：**L**
- **验收标准**：
  1. Room `replica.db v1`，6 张表（books/chapters/chapter_content_cache/bookshelf/reading_history/reading_progress/chapter_progress/search_history，按 `data-schema.md §2`）；`exportSchema=true` 且 `1.json` 入库；
  2. DAO 覆盖页面所需查询：首页榜单/书架列表/历史/搜索历史/目录/进度读写；
  3. `KvStore` + `ReaderSettingsStore` 实现 `data-schema.md §4` 的全部 key 与默认值（默认值断言：字号 24、行距 1、主题 2、翻页 2、边距 0）；
  4. 章节缓存信封（形态 B）读写 + TTL 过期判定 + 按书清理 + LRU 100MB 上限；
  5. `ProgressRepository`：内存即时 + 20s 聚合 + `flush()`；事务写 `reading_progress` 与 `chapter_progress`；
  6. 测试：DAO 单测（in-memory）、TTL 过期、`layoutFingerprint` 计算稳定性、迁移测试骨架（`MigrationTestHelper`）。

---

## 2. Wave 1：主框架 + 5 个 feature（6 个任务，T08–T12 全并行）

### T07 `:app-shell`（主框架 / 底部导航 / 主题 / 全局字号 / 启动链）
- **模块**：`:app-shell`
- **写作用域**：`app-shell/src/main/**`
- **依赖**：T05、T06
- **复杂度**：**L**
- **验收标准**：
  1. `MainActivity`（单 Activity + `FrameLayout` 容器 + Fragment 切换，参考原版主容器结构 `[Env:§4]`）；
  2. 底部导航 4 项：**书城 / 分类 / 书架 / 我的**（采用原版设备上实测到的合法 tab 配置 `[Env:§4]`），纯文字、44dp、选中加粗；**tab 数量可配**（若主控决定去掉"分类"，改一处枚举即变 3 tab）；
  3. `RootNavigator` 实现 `ReplicaNavigator`（`ARCHITECTURE.md §6.1`），编译期由各 feature 依赖接口；
  4. `AppThemeController`：LIGHT/DARK 切换即时生效（用 `_light/_dark` 成对 token，机制依据 `[A:design-tokens.md §1.2]`）；
  5. `FontScaleController`：5 档全局字号生效于书城/分类/书架/我的（`[A:design-tokens.md §5.3]` 证明原版有此能力）；
  6. 启动链：`BootGate` 两个弹窗（18+ 年龄门 → 隐私协议），文案与按钮布局对照 `research/screenshots/original/003/004`；**不请求通知权限**；
  7. 返回行为按 `[C:pages/10-navigation-and-state.md]`；Tab 切换保存滚动位置（若该文档要求"回顶刷新"，按文档实现并把差异记入 §6）。

### T08 `:feature:home`（书城首页 + 频道页 + 完整榜单）
- **模块**：`:feature:home`
- **写作用域**：`feature/home/src/main/**`
- **依赖**：T05、T06
- **复杂度**：**L**
- **验收标准**：
  1. 首屏结构逐项对照 `design-spec/original/pages/01-home-recommend.md §2` 的 bounds 表（误差 ≤1dp）：搜索行 47.2dp、频道行 37.7dp、榜单卡 387.8×400.4dp/圆角 8dp、榜单行 65.9dp、书封 44.2×65.9dp/圆角 6dp、爆款卡宽 189.7dp/列距 8dp、悬浮球 44.2dp；
  2. 榜单卡：5 个 tab + "完整榜单 ›"，主体 **4+4 双列、横向 `ViewPager2` 分页**，右侧窥视下一列（`[Env:§4]` 实测"分页窥视设计"）；
  3. 爆款 feed：2 列 `StaggeredGridLayoutManager`，封面 2:3 裁切 + 白底文字区（`[C:visual-spec.md §8.8]`）；
  4. 频道 tab 行 8 个文案，横向可滑动、吸顶（`[C:pages/01-home-recommend.md §1]`），点击切换"推荐/小说"两个已实现频道（其余频道显示空态页 + 记录差异）；
  5. `RankFullActivity` 对照 `pages/09-rank-full.md`（顶部渐变 `#FAF5F2→白`、大标题 32sp `#592D00`、左侧栏宽 80dp、行高 66dp）；
  6. **移除**书荒广场卡（范围外，见 `ARCHITECTURE.md §2.2`）并在提交说明中登记视觉差异；
  7. 加载/空/错误三态可复现（`MockScenario` 切换）；
  8. 导航：榜单行/爆款卡点击 → `openDetail(bookId)`（**先详情页**，实测入口链 `[E:reader-interactions.md §1]`），不在首页直接跳阅读器。

### T09 `:feature:search`
- **模块**：`:feature:search`
- **写作用域**：`feature/search/src/main/**`
- **依赖**：T05、T06
- **复杂度**：**M**
- **验收标准**：
  1. 对照 `pages/06-search.md`：搜索框、搜索按钮 16sp `#FA6725`、历史胶囊、热词、结果列表（封面 68dp 方形 `[A:design-tokens.md §7]`）；
  2. 搜索历史：本地持久化、去重、上限 20 条（常量单点配置）、可清空；
  3. 空态：`没有找到相关书籍` 灰字 14sp + 橙色胶囊按钮（`[C:visual-spec.md §8.9]`）；
  4. **不做** AI 搜索 banner / 拍照搜（`ARCHITECTURE.md §2.2`），提交说明登记；
  5. 结果点击 → `openDetail(bookId)`（原版实测：搜到书 → 详情页 → 开始阅读 → 书封页 → 正文 `[E:reader-interactions.md §1]`）。

### T10 `:feature:shelf`
- **模块**：`:feature:shelf`
- **写作用域**：`feature/shelf/src/main/**`
- **依赖**：T05、T06
- **复杂度**：**M**
- **验收标准**：
  1. 对照 `pages/04-tab-bookshelf.md`：网格列数/间距/书封比例/角标高 14dp 圆角 2dp（`[A:design-tokens.md §7]`）；
  2. 网格/列表切换（原版有"切换为列表"文案 `[B:feature-map.md §7]`）；
  3. 最近阅读区块 + 历史入口（跳 T08 的历史列表或"最近阅读"复用页）；
  4. 空态：`从本机导入` 不做 → 换成"去书城逛逛"（视觉样式沿用 `EmptyStateView`），登记差异；
  5. 长按书 → 底部弹层（移出书架/置顶），操作写库并即时刷新；
  6. 无登录态相关 UI（移除原版"登录即可永久保存"条 `[C:visual-spec.md §1]`），登记差异。

### T11 `:feature:mine`（我的 + 设置）
- **模块**：`:feature:mine`
- **写作用域**：`feature/mine/src/main/**`
- **依赖**：T05、T06、T07（字号预览需 app-shell 的 `FontScaleController`）
- **复杂度**：**M**
- **验收标准**：
  1. 对照 `pages/05-tab-mine.md`：头像区（本地用户占位）、功能入口列表（**只保留**：阅读偏好、字体大小、清理缓存、关于）；
  2. 设置页：字号 5 档预览（实时改全局缩放并预览）、清理缓存（显示缓存大小、按书清理）、关于（版本号）；
  3. 移除登录/钱包/会员/消息等入口，登记差异清单；
  4. 皮肤切换入口（LIGHT/DARK）在设置页内，切换后全局即时生效。

### T12 `:feature:detail`（书籍详情页）
- **模块**：`:feature:detail`
- **写作用域**：`feature/detail/src/main/**`
- **依赖**：T05、T06
- **复杂度**：**M**
- **验收标准**：
  1. **独立 `BookDetailActivity`**（实测原版入口链：点书先到详情页 `[E:reader-interactions.md §1]`）：封面大图、书名、作者+关注按钮、评分/在读/字数、简介（可展开）、热门书评区、"开始阅读"CTA；对照 `pages/07-book-detail.md` 与截图 `028-detail-top`、`029-detail-scroll1`；
  2. 两个操作按钮：加入书架（已加入态切换）、**开始阅读**（橙色主 CTA `#FA6725`，点击 → `openReader(showCover=true)` 进入书封页）；
  3. `BookIntroTabView`：详情/目录 两个 Tab（原版有"笔记"tab，范围外移除并登记）；
  4. 供 `:feature:reader` 复用的公开 API 冻结：`DetailCoverView.render(book, state)`（**书封页**用，见 T14 第 7 条）、`BookIntroTabView.render(catalog)`；
  5. 独立 Activity 可直接以 `bookId` 启动（debug 预览入口），便于无阅读器时截图验收。

---

## 3. Wave 2：阅读器（4 个任务；T13/T14 可并行，T15/T16 在 T14 之后）

### T13 阅读器排版引擎（LineMeasurer + Paginator + 锚点定位 + 重排）
- **模块**：`:feature:reader`（`engine/` 子包）
- **写作用域**：`feature/reader/src/main/java/com/example/novelreplica/reader/engine/**`、`feature/reader/src/test/java/**`、`feature/reader/src/androidTest/java/**`
- **依赖**：T02（断行/装箱）、T03（模型）
- **复杂度**：**XL**
- **验收标准**：
  1. `AndroidLineMeasurer`：CJK 1em、ASCII/BMP/emoji 走 `Paint.measureText`；
  2. `Paginator.paginate(chapter, params): List<PageSlice>`：**行距用实测查表 + 字号线性缩放**（24dp 表 `113/129/138/153`；段距表 `41/49/50/63`；标题块 `46 + 1.47×fontSize + 64`），字形在行盒内居中的基线公式（`reader-engine-design.md §2.3/§2.5`）；
  3. **几何断言（androidTest，420dpi 模拟器）**：24dp → 四档行距 pitch **113/129/138/153 ±2**、段距 **41/49/50/63 ±2**；普通行 15 字、段首行 13 字、满页 15 行、章首页 11–13 行；另抽 2 个字号（如 20dp/32dp）× 2 档行距验证线性缩放误差 ≤3px；
  4. 页边距 5 档：正文左右边距 **20/24/28/32 dp ±1**（智能匹配按适中）；
  5. 位置保持三条不变式全部通过（`reader-engine-design.md §4`）：重排后目标页包含锚点字符、`charOffsetInChapter` 指向不变、改字号再改回幂等；
  6. 分页 2000 字章节 ≤60ms（Debug 构建测量，报告数值）；分页 Job 可取消；`(chapterId, layoutFingerprint)` 缓存命中与失效正确。

### T14 阅读器 UI（书封页 + 正文绘制 + 顶底栏 + 翻页动画 + 手势）
- **模块**：`:feature:reader`
- **写作用域**：`feature/reader/src/main/java/com/example/novelreplica/reader/ui/**`、`feature/reader/src/main/res/**`
- **依赖**：T05、T06、T12（`DetailCoverView`）、T13（契约 `PageSlice`，可在 T13 完成前按冻结签名开发 UI 壳）
- **复杂度**：**L**
- **验收标准**：
  1. `ReaderPageView`：按 `PageSlice` 逐行绘制；**逐字/逐词绘制做两端对齐**（末行左对齐）；基线用"行盒居中"公式；`onDraw` 内**无测量**；
  2. 顶栏高 44.2dp（返回 13×26px 图标 + 书名 14sp 次要色）、底栏 37dp（页码 14sp 左 24dp 边距 + 时间/电量右），**无背景色**（纸色透出）——对照 `reader-spec.md §1`；
  3. 5 种翻页模式全部可选并生效（默认 2=覆盖）；仿真模式首版为"折角近似"，参数集中 `CurlPageAnimator`（**动画时长/卷曲参数待 D 回填**）；
  4. 手势按实测：**单击正文 = 呼出/收起菜单**；**水平滑动 = 上一页/下一页**（原版阈值很短，实测 180ms 内滑 750px 即翻页 → 复刻用速度阈值 + 位移阈值，常量集中可调）；**不实现"左中右三分区点击"**（实测原版左右点击不翻页，只有 1px 边缘提示区 `[E:reader-interactions.md §2]`）；
  5. 首/末页边界提示文案 `已到第一页` / `已到最后一页`（`[E:reader-mechanics.md §5]`）；
  6. 7 档主题切换即时改色、不重排；切换后截图各 1 张（夜间 3 档至少 1 张）；
  7. **书封页态（`MODE_COVER`）**：复用 T12 的 `DetailCoverView`，底部"← 左滑开始阅读"提示条，左滑进入正文并保持页码从第 1 页开始（原版实测 `[E:reader-interactions.md §1.2]`）；
  8. 错误态：章节拉取失败显示"网络出错，请点击重试"+ 手动重试按钮（**不**自动刷新，对齐原版 `enableRefreshWhenNetworkBetter=false` `[E:reader-cache-offline.md §3]`）。

### T15 阅读器菜单 / 目录 / 设置 / 间距面板
- **模块**：`:feature:reader`
- **写作用域**：`feature/reader/src/main/java/com/example/novelreplica/reader/menu/**`、对应 `res/layout|drawable/**`
- **依赖**：T14
- **复杂度**：**L**
- **验收标准**：
  1. 菜单层：顶部条 **返回 / 加入书架 / 更多**（原版实测 5 项含"下载·听书""UGC 开关"，范围外移除并登记差异 `[E:reader-interactions.md §3]`）+ 底部面板（进度条 seek_bar + 章级拖动 + 上一章/下一章 + 三格：目录/夜间/设置），对照 `reader-spec.md §3` 的 bounds（进度区 57.9dp、三格 46.5dp）；
  2. 目录弹层：头部（书封 43.8×65.9dp + 书名 + 作者）+ 详情/目录 Tab + 统计行 + 列表项 74.7dp + 当前章高亮 `#CC8114`（米黄主题）；点击跳章；
  3. 设置面板：亮度、护眼（不做真实护眼滤镜 → 隐藏或置灰，登记差异）、字号 A−/值/A+（每次 ±1dp，按 19 档数组校验 `[E:reader-interactions.md §4]`）、字体（4 选项：系统/Heiti/Songti/Kaiti）、颜色 7 色板、翻页 5 格；
  4. 间距面板：行段间距 4 档（实测 pitch 113/129/138/153）+ 页面边距 5 档（实测 20/24/28/32dp + 智能匹配按适中），映射表集中在 `ReaderSpacingTable`；
  5. 面板底色 = 当前纸色，控件底 `#DAD6C1`（`Tokens.reader.control.bg`）；
  6. 任一设置改动 → 立即重排（`reader-engine-design.md §3.2`）+ 立即持久化 + 恢复位置；**注意**：原版 MMKV 落盘有 0.7–1.2s 异步滞后 `[E:reader-interactions.md §4]`，复刻同步写即可，但自测不要把"立刻 pull 到新值"当验收条件。

### T16 阅读器进度接线与恢复
- **模块**：`:feature:reader`（`progress/` 子包）
- **写作用域**：`feature/reader/src/main/java/com/example/novelreplica/reader/progress/**`
- **依赖**：T06、T13、T14
- **复杂度**：**M**
- **验收标准**：
  1. 进入阅读器恢复链路（`data-schema.md §3.4`）：DB 进度 → SP 快速章 id → 书架首本；SP 只用于先渲染壳；
  2. 翻页只更新内存；20s 定时 + 切章 + onStop 三处 flush；杀进程后恢复位置误差 ≤1 页；
  3. `chapter_progress` 写入后目录页"读到 X%"正确；
  4. `layoutFingerprint` 相同走快路径跳页、不同走锚点重算（两条路径各有 1 个 androidTest）；
  5. 全书末页 → 提示，不崩（不做书末页 Activity）；
  6. `reading_time` 统计（可选）：退出时累加当日时长（若 T06 未建表则跳过，不阻塞）。

---

## 4. Wave 3：收口（3 个任务，可与 Wave 2 后期重叠）

### T17 视觉对照与差异清单
- **模块**：跨模块（只做测量与记录，不改业务代码）
- **写作用域**：`comparison/**`、`tests/**`（**不写** `implementation/`；如需修复，开具体模块的修复任务）
- **依赖**：T08–T16 至少首页/书架/详情/阅读器可用
- **复杂度**：**M**
- **验收标准**：
  1. 对 8 个页面族逐一产出"原版截图 vs 复刻截图 + 几何对照表（行带/首行 y/边距/字号/颜色 ΔE）"；
  2. 生成 `comparison/diff-report.md`：**必含"与原版的差异清单"**（至少：字体字形差异、底栏页码口径、移除的入口、tab 集合、分类页无实测证据、书荒广场卡缺失、菜单能力削减、详情页→书封页两级关系、非 24dp 字号的 pitch 线性缩放近似）；
  3. 屏幕密度 411dp 必须通过；360dp 结果另附（待 H 组给口径）。

### T18 性能与兼容性收口（回填型，**待 H**）
- **模块**：跨模块
- **写作用域**：`implementation/android/core/util/**/PerfConfig.kt`、`feature/reader/**/PerfConfig 使用点`（只改常量与开关）、`comparison/perf-report.md`
- **依赖**：H 组结论返回
- **复杂度**：**L**
- **验收标准**：
  1. 启动/进入阅读器/翻页帧率/内存四项指标达标（阈值见 `reader-engine-design.md §9`，按 H 实测替换）；
  2. 360dp 布局可用；暗色跟随系统的策略按 H/F 结论落地；
  3. `PerfConfig` 集中所有降级开关（Bitmap 缓存数、预取章数、预渲染开关、重排 loading 阈值）。

### T19 集成验收与端到端冒烟
- **模块**：`:app`
- **写作用域**：`app/src/androidTest/**`、`tests/e2e/**`
- **依赖**：T07–T16
- **复杂度**：**S**（不含修复时间）
- **验收标准**：
  1. 端到端 1 条主链：启动 → 首页 → 点书 → 扉页 → 开始阅读 → 翻 5 页 → 改字号 → 位置保持 → 回目录 → 跳章 → 退出 → 重进恢复 → 加入书架 → 书架可见；
  2. 空/错误/慢网三个 mock 场景下页面不崩、有兜底 UI；
  3. 冷启动无 ANR（`StrictMode` 无主线程磁盘读写告警）。

---

## 5. 并行与冲突控制

### 5.1 Wave 与并行组

| Wave | 可并行组 | 说明 |
|---|---|---|
| W0 | {T01} → 然后 {T02, T03} → 然后 {T04, T05, T06} | T01 是所有任务的前置；T02/T03 互不相干；T04/T05/T06 三者作用域不相交，可三人并行 |
| W1 | {T07} → 然后 {T08, T09, T10, T11, T12} | T07 提供 `ReplicaNavigator` 接口与主题，其余 feature 依赖它的**接口而非实现** → 可在 T07 完成接口冻结后立即并行 |
| W2 | {T13, T14} 并行 → {T15, T16} | T13 与 T14 的契约是 `PageSlice`（T03 已定义，接口在 W0 冻结） |
| W3 | {T17, T18, T19} | 互不相干（T18 需 H 组） |

### 5.2 写作用域冲突表（本计划内无重叠）
| 作用域 | 任务 |
|---|---|
| `settings.gradle.kts`/`build.gradle.kts`/`gradle/`/`app/`（构建部分） | T01 |
| `core/util/` | T02 |
| `core/model/` | T03 |
| `core/net/` | T04 |
| `core/ui/` | T05 |
| `core/data/` | T06 |
| `app-shell/` | T07 |
| `feature/home/` | T08 |
| `feature/search/` | T09 |
| `feature/shelf/` | T10 |
| `feature/mine/` | T11 |
| `feature/detail/` | T12 |
| `feature/reader/engine/` | T13 |
| `feature/reader/ui/` + `res/` | T14 |
| `feature/reader/menu/` | T15 |
| `feature/reader/progress/` | T16 |
| `comparison/`、`tests/`（T17 部分） | T17 |
| `app/src/androidTest/`、`tests/e2e/` | T19 |

> 注意：T14 与 T15 都在 `feature/reader/src/main/res/` 下有资源（layout/drawable）。**约定**：T14 只写 `res/layout/reader_activity.xml`、`reader_top_bar.xml`、`reader_bottom_bar.xml` 与 `res/values/reader_dimens.xml`；T15 只写 `res/layout/reader_menu_*.xml`、`reader_catalog_*.xml`、`reader_setting_*.xml`、`reader_spacing_*.xml` 与 `res/values/reader_menu_dimens.xml`。若需共享数值，走 `core:ui` 的 `Tokens`（T05 已冻结）。

---

## 6. 全局 DoD（每个任务的完成定义）

1. `gradle :app:assembleDebug` 成功，无新增 lint error；
2. 自测记录（截图/测量/日志）附在任务交付里；像素级页面必须有"原版 vs 复刻"对照图（可放 `comparison/`，由 T17 汇总）；
3. 无硬编码令牌：颜色/dp 一律取 `Tokens`（例外需在 PR 说明）；
4. 新增数据表/字段 → 同步 `data-schema.md` 与 schema JSON；
5. 新增设置项 → 同步 `data-schema.md §4` 并给默认值；
6. 阅读器相关任务 → 附"改字号前后位置保持"录像或截图序列。

---

## 7. 风险

| # | 风险 | 影响 | 缓解 | 触发信号 |
|---|---|---|---|---|
| R1 | **分页/锚点算法不达标**（T13，XL 且无参考实现；原版引擎的取整/孤行规则未知 `[E:reader-mechanics.md §6.1]`；行距映射已实测为**非线性**，只能查表近似） | 阅读器是核心页，位置恢复/重排错会让整条链不可用 | 引擎与 UI 分离 + 纯 JVM 不变式测试先绿；T13 先于 T15/T16 完成；几何断言用像素测量脚本量化 | 重排后目标页不含锚点字符；任一行距档 pitch 偏离实测表 ±3px |
| R2 | **视觉还原度受证据缺口限制**（分类页无实测、字体字形不可复制、D/F/H 未返回、Q3 可能推翻 C 组数值） | 验收反复返工 | 差异清单前置（T17 从 W1 就开始记）；参数集中在 `Tokens`/`PerfConfig`/`ReaderAnimConfig`，改一处生效；不追求"零差异"，追求"差异可解释、可量化" | 同一页面反复改 >3 轮 |
| R3 | **范围裁剪造成的信息架构差异**（tab 从"短剧"变"分类"、移除社区/听书/会员入口、底栏页码口径变化） | 评审认定为"不像原版" | 所有裁剪在 `ARCHITECTURE.md §2.2` 与差异清单中逐条写理由与替代方案；tab 数量参数化（3/4 一键切换）；页码口径改用原版自身支持的另一选项 | 评审把"缺失入口"当作缺陷 |

**其它风险（次要）**：T06 的 Room schema 与 T13 的锚点字段若后期调整，会引发迁移 → 已在 `data-schema.md §7.3` 规定"锚点列不得删"；T01 的多模块拆分若与冒烟工程结构冲突，可退回"单模块 + 包分层"（不影响架构规则，只影响编译隔离强度）。

---

## 8. 待补任务（依赖 D/F/H 返回，不在 P0 排期）

| 任务 | 依赖 | 内容 | 复杂度 |
|---|---|---|---|
| T20 交互参数回填 | **D** | 翻页动画时长/插值/卷曲参数、Toast/加载样式、其它页面（首页/书架/详情）的按压态与返回态行为 **（手势阈值与单击行为已由 E 组实测回填，见 T14）** | S |
| T21 状态机回填 | **F** | 加载/错误/未登录/回翻/回顶刷新等状态补全，`*UiState` 增加分支 | M |
| T22 性能调优 | **H** | 按实测重设 `PerfConfig`、360dp/暗色兼容、低端降级 | L |
| （可选）T23 全书页序预分页 | 产品决策 | 后台全书分页 + `book_page_index` 缓存，使底栏可显示 `1/8696` | XL |

---

## 9. 建议主控的派发顺序（首 3 步）

1. **T01**（M，1 人）：多模块骨架，全天阻塞项，必须先派。
2. **T02 + T03**（各 S，2 人并行）：纯逻辑与模型，无 UI 依赖，是最便宜的关键路径。
3. **T13 启动（XL，优先占坑）**：排版引擎是最大风险，越早开始越好；T13 需要的 `PageSlice` 契约在 T03 冻结后即可动工，**不必等 T05/T06**。
   > 若只能先做一件事：**先做 T01 + T13**（骨架 + 阅读器引擎），因为阅读器是唯一"做不出来就没有复刻意义"的模块（`ARCHITECTURE.md` 与 `options-comparison.md §4.2`）。
