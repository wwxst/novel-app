# 复刻架构（ARCHITECTURE）

> **当前有效范围（2026-12-05）**：本文件是 Android 原生 Kotlin 工程的架构依据。Flutter 已退出产品路线；iOS / Web 暂不属于当前实施范围。多端方案分析仅作历史研究，不得覆盖本决策。当前项目状态见 [PROJECT-STATUS](../docs/PROJECT-STATUS.md)。

- **任务**：task-6 / P3-I（子项 3、4、5 的架构侧）
- **负责人**：architect（I 组）
- **时间**：2026-11-23
- **证据范围**：同 `options-comparison.md` §证据范围（A/B/C/E/G 组报告 + 环境基线）。本文件**不新增逆向**。
- **覆盖边界**：只定义"复刻工程"的架构与模块边界；不定义实现细节（见 `implementation-plan.md`）、不定义表结构（见 `data-schema.md`）、不定义分页算法（见 `reader-engine-design.md`）。
- **历史备注**：文档创建时 D/F/H 组尚未返回；这些标记不是当前任务状态。当前未完成项以 `issues/OPEN-ISSUES-FINAL.md` 的最新汇总为准。

> 标记：`[A:]`=apk-analysis，`[B:]`=product-map/page-inventory，`[C:]`=design-spec，`[E:]`=reader-mechanics，`[G:]`=reverse-engineering，`[Env:]`=reports/environment-baseline.md。
> 「设计选择」= 本文件新增决策，后附它依据的观察事实编号。

---

## 1. 最终技术栈（引用 `architecture/options-comparison.md` §5）

| 层 | 决策 | 依据 |
|---|---|---|
| 语言/构建 | Kotlin 2.0.21 + AGP 8.7.3 + Gradle 8.9 + KSP；minSdk **26**（原版 21）/ target 35 / compile 35 | `[Env:§4.1]` 实测可构建；原版 SDK 见 `[A:static-overview.md §1]` |
| UI | **View 体系**：XML + ViewBinding + ConstraintLayout + RecyclerView + ViewPager2 + Fragment；**不引入 Compose** | `options-comparison.md` §4.2/§4.4 |
| 阅读器 | 自绘 `ReaderPageView`（Canvas）+ 自建分页引擎；**不用 WebView** | 同上；`[E]` 全篇 |
| 数据 | Room（结构化）+ SharedPreferences 封装（MMKV 等价 KV）+ 文件级 JSON 缓存（带 TTL 信封） | `[G:data-models.md §3]` 原版即"SQLite + MMKV + 文件缓存"三件套 |
| 网络 | **无真实网络**：`MockApi` 读 assets JSON；HTTP 只在 JVM 单测里用 MockWebServer 验证缓存/失败路径 | 项目禁接原版服务（`docs/RESEARCH-CONVENTIONS.md §6`） |
| 图片 | Coil（冒烟工程已引入 `io.coil-kt:coil:2.7.0`）+ 本地占位图 | `implementation/android/app/build.gradle.kts` 现状 |
| 导航 | 手写 `ReplicaNavigator` 接口 + 显式 Activity 跳转；不引 Navigation Component | `[A:static-overview.md §3.8]` 原版为 SPI 契约（139 方法）+ 独立 Activity |
| 依赖注入 | 手写 `ServiceLocator`（构造注入），不引 Hilt | 设计选择：模块数 <15、无多进程，Hilt 的 KSP 成本 > 收益（不引第三方框架是本项目"减少不可验证变量"的要求） |
| 动画 | `ValueAnimator`/`ViewPropertyAnimator` 手写；不引 Lottie 运行时 | `[C:visual-spec.md §5]` 底部 tab 实测为纯文字（Lottie 资源存在但未使用） |

---

## 2. 复刻范围（做什么 / 不做什么）

### 2.1 做（P0 范围，8 个页面族）

| 页面 | 页面清单 ID | 视觉证据 | 说明 |
|---|---|---|---|
| 启动链（首启 18+ 年龄门 → 隐私协议） | P-START-01（简化为纯本地） | `research/screenshots/original/002–004` | 原版是"系统通知权限 → 18+ 门 → 隐私协议"三段；复刻**只保留 18+ 门与隐私协议**（无推送 SDK） |
| 主框架 + 底部导航 | P-START-02 | `[C:pages/10-navigation-and-state.md]`、`[C:visual-spec.md §5]` | 单主 Activity + 底部文字 tab |
| 书城首页（推荐频道） | P-MALL（宿主在主框架） | `[C:pages/01-home-recommend.md]` | 搜索条 + 频道 tab 行 + 榜单卡（横向分页 4+4）+ 爆款 2 列瀑布流 |
| 频道页（小说频道） | P-MALL 频道 | `[C:pages/02-channel-novel.md]` | 只做"小说"一个频道的列表形态 |
| 完整榜单页 | 原版 Activity **未定位**（`[B:navigation-skeleton.md §7.4]`） | `[C:pages/09-rank-full.md]` | 复刻自建 `RankFullActivity`；Activity 归属待补 |
| 搜索页（历史/热词/结果/空态） | P-SEARCH-01 | `[C:pages/06-search.md]` | 不做 AI 搜索、图片搜索 |
| 书架页 | P-SHELF（Tab 内 Fragment） | `[C:pages/04-tab-bookshelf.md]` | 网格/列表切换 + 最近阅读 + 空态 |
| 我的页 + 设置页 | P-MINE、P-SET-01 | `[C:pages/05-tab-mine.md]` | 功能入口收敛为：阅读偏好、字体大小、清理缓存、关于 |
| 书籍详情页 | P-DETAIL-01（`BookDetailActivity`） | `[C:pages/07-book-detail.md]`、`[C:pages/08-reader.md]`（021 为书封页） | 独立 Activity：封面大图、书名、作者+关注、评分/在读/字数、简介、热门书评、"开始阅读"；入口实测 `[E:reader-interactions.md §1]` |
| 阅读器（含书封页态 → 正文） | P-READER-01 | `[C:reader-spec.md]`、`[E:reader-interactions.md]` | `ReaderActivity` 内两种初态：`MODE_COVER`（书封页，"← 左滑开始阅读"）与 `MODE_READ`（正文）；见 §6.3 |

### 2.2 不做（明确不在复刻范围）

| 不做项 | 页面清单证据 | 理由 | 风险 / 对冲 |
|---|---|---|---|
| 登录/账号/第三方授权（手机号、抖音、头条、微信、QQ、扫码） | P-MINE-01~14（`page-inventory.md` MINE 域） | 无服务端、无账号体系；模拟器无 GMS 账号 `[Env:§5.1]` | 书架无法云同步（原版有 `reading_bookshelf_db_0` 同步态 `[G:data-flow.md §3]`）→ 书架改为**纯本地**；"我的"页头像区显示"本地用户"占位。风险：原版书架/我的页有登录引导条（`banner.login #F3F4EC`，`[C:visual-spec.md §1]`）→ 移除该条，记录为视觉差异 |
| 支付/会员/金币/红包/激励视频 | P-PAY-01~04、P-UGC-27/28；`feature-map §16` | 触碰支付合规与账号边界；需支付 SDK | 详情页/阅读器中的"会员/免广告/打赏"入口移除；风险：阅读器菜单顶栏"加入书架"旁可能原版有会员入口（未采样）→ 验收时按截图逐项比对 |
| 短剧 / 短视频 / 直播 / 漫画 | P-SERIES-01~17、P-COMIC-01~03、P-EC-03/04 | 需播放器、DRM（`libkrypton*.so` 6 个，`[A:native-and-assets.md §2.3]`）、视频内容；且与阅读器无共用能力 | **底部 tab 策略**：原版 tab 由服务端配置驱动，环境基线实测到过两种集合（书城/短剧/书架/我的 与 书城/**分类**/书架/我的）`[Env:§4]` → 复刻采用**书城/分类/书架/我的**（合法原版配置），避免出现"短剧"空壳页。风险：分类页无 C 组实测，见下条 |
| 分类页深度筛选/组合筛选（P-MALL-02~05） | `page-inventory.md` MALL 域 | 需服务端筛选接口与大量筛选项数据 | 只做分类页的**大类列表**（P-MALL-01）；**证据缺口**：C 组未采集分类页（`[C:visual-spec.md §9]`）→ 用 `design-tokens` 的通用列表样式实现，验收降级为"不破坏全局一致性 + 与 design-tokens 一致"，并登记为待补截图项 |
| 听书 / TTS / 音频播放器 | P-AUDIO-01~05 | 需语音引擎（`libspeechengine.so` 11.3MB `[A:native-and-assets.md §2.6]`）、音色下发、听书权益 | 阅读器菜单的"听书"悬浮球移除 `[C:reader-spec.md §3]` → 视觉差异记为 1 项；不做"边听边读" |
| 社区 / UGC / 书荒广场 / 书圈 / 章评 / 书评 / IM / 消息 | P-UGC、P-MSG（23+35 条） | 需账号、内容审核、IM 长连接；且属完全独立的产品域 | 首页"书荒广场卡"移除（`[C:pages/01-home-recommend.md §1]` 中该卡位于爆款 feed 中）→ 首页高度结构差异记为 1 项；阅读器菜单去掉"书评/章评"tab |
| 广告（开屏/激励/落地页） | P-AD-01~11 | 第三方广告 SDK + 合规 | **保留** 18+ 与隐私弹窗（纯本地、可还原首启链），**不做**开屏广告 → 冷启动直接进首页，记录差异 |
| 游戏中心 / 商城 / 电商 / 创作 / 青少年模式 / AI 平行世界 / AI 搜索 | P-GAME、P-EC、P-CREATE、P-TEEN、P-AI | 独立商业域；其中青少年模式需密码校验与独立栈 | 全部不做，功能入口不出现 |
| 运营动态页（Lynx/FQDC/Polaris/WebView 容器/小程序/小游戏） | P-CONTAINER-01~12、`page-inventory` 附录 A 412 个 SDK Activity | 需 Lynx/V8 运行时（`libv8_libfull.cr.so` 19.5MB `[A:native-and-assets.md §2.5]`）与运营后台 | 不做；所有"活动/福利/更多"入口不出现 |
| 本机导入 / WiFi 传书 / 云同步 / 下载管理 / EPUB/MOBI/TXT 解析 | P-SHELF-04~06/16 | 需文件解析与 P2P；原版解析器为 native（`libttepubparser/libmobiparser/libTxtParser` `[A:native-and-assets.md §2.4]`） | 不做；书架数据全部来自 mock |
| 笔记 / 划线 / 段评 / 书签 | P-READER-06~08 | 依赖 UGC 与 reader_db 书签表 `[G:data-models.md §1]` | 阅读器不做划线与笔记；**保留"目录"与"进度"**；记录为菜单能力削减 |
| 自动阅读 / 听读同步 / 自定义背景图 / 皮肤定时切换 | P-MINE-32、`[C:reader-spec.md §4.5]` | 自动阅读绑定免广告逻辑；背景图需下载与裁剪 | 不做；保留音量键翻页、屏幕常亮、单手模式（纯本地能力） |
| 全局 6 套皮肤集合 | `[A:design-tokens.md §3]` | `global` 与 `standard` 底色完全相同；其余 4 套的 UI 命名/呈现**未知**（`design-tokens.md §10`） | 只做 `global` 一套 + 7 档阅读主题（实测 7 色板 `[C:reader-spec.md §4.1]`）；`SkinSet` 预留数据驱动扩展 |
| 原版 deep link / push / appwidget / 桌面快捷方式 | `[B:navigation-skeleton.md §1.2]` | 需服务端短链与推送 SDK | 不做；`ReplicaNavigator` 只保留应用内路由 |

---

## 3. 分层与模块图

```
┌─────────────────────────────────────────────────────────────────────┐
│ :app                      进程入口 / Application / ServiceLocator 装配 │
└───────────────┬─────────────────────────────────────────────────────┘
                │ 依赖全部
┌───────────────▼─────────────────────────────────────────────────────┐
│ :app-shell    主框架(MainActivity+Fragment 导航) / 底部导航 / 主题与皮肤   │
│               全局字号缩放 / 启动链(18+ 门 → 隐私协议)                   │
└──────┬───────────────────────────────────────────┬──────────────────┘
       │ 依赖                                       │ 依赖
┌──────▼──────────────┐   ┌──────────────┐   ┌──────▼───────────────┐
│ :feature:home       │   │ :feature:    │   │ :feature:mine        │
│ :feature:search     │   │  shelf       │   │ (我的 + 设置)         │
│ :feature:detail     │   └──────────────┘   └──────────────────────┘
│ :feature:reader     │  ← 唯一允许的 feature→feature：reader → detail
└──────┬──────────────┘
       │ 依赖（各自可依赖全部 core）
┌──────▼─────────────────────────────────────────────────────────────┐
│ :core:ui    tokens/组件(底部文字 tab、书封、卡片、空态、Loading、弹层)  │
│ :core:data  Room DAO/Entity/Repository/缓存信封/TTL/KvStore          │
│ :core:net   MockApi + assets JSON + 数据结构转换                       │
│ :core:model 纯数据类（无 Android 依赖）                                │
│ :core:util  日志/时间/文本断行(纯 Kotlin)/协程工具                      │
└─────────────────────────────────────────────────────────────────────┘
```

### 3.1 依赖规则（硬约束，Code Review 检查项）

1. **feature 只能依赖 core + app-shell**。禁止 `feature → feature`，**唯一例外**：`:feature:reader → :feature:detail`（只允许使用 `DetailCoverView`、`BookIntroTabView` 两个公开组件）。依据：原版阅读器菜单内确实复用了 `TabBookDetailFragment`/`TabBookCommentFragment`/`TabSimilarBookListFragment` `[B:page-inventory.md 附录 B]`，说明"书详情 UI 被阅读器复用"是原版既有结构。
2. **core 之间单向**：`core:data → core:net, core:model, core:util`；`core:net → core:model, core:util`；`core:ui → core:model, core:util`；`core:model/util` 不依赖任何本项目模块。**禁止环**。
3. **core 不依赖 app-shell / feature**（否则 `app-shell` 的主题注入会反向污染 core-ui）。
4. **`:core:model` 不许 import `android.*`**（保证分页/进度模型可在 JVM 单测里跑）。
5. 每个模块 `internal` 默认；对外只暴露 `api/` 子包中的接口与 View 类（模块内 `build.gradle.kts` 用 `explicitApi()` 可选）。

### 3.2 为什么不用 Navigation Component（记录理由）
原版路由契约是 `NsAppNavigator`（139 抽象方法/84 唯一名）+ `ReaderBundleBuilder` 的 **40+ 个链式可选参数** `[A:callchains.md §1.0]`；这种"大参数对象"语义在 Navigation 的 `safeArgs` 里会退化成 40 个 `navArgument`。手写 `ReplicaNavigator` 接口 + 参数对象（`ReaderLaunchParams` 等 data class）更贴近证据结构，且便于"按原版参数表逐项对齐"。

---

## 4. 模块清单（职责 / 依赖 / 公开接口 / 写作用域）

> 写作用域是相对工程根 `implementation/android/` 的路径。所有模块都在 `implementation/android/<模块名>/`。

| # | 模块 | 职责 | 依赖方向 | 公开接口要点 | 写作用域 |
|---|---|---|---|---|---|
| M1 | `:app` | `Application`、ServiceLocator 装配、`MainActivity` 之外的 Activity 注册（Manifest 合并）、启动入口 | → 全部 | `ReplicaApp`（单例容器）、`AppGraph`（repository/kv/navigator 实例） | `app/` |
| M2 | `:app-shell` | 主框架：底部导航（文字 tab，数量可配 3/4）、Fragment 切换、主题与皮肤状态机、全局字号缩放、启动链弹窗 | → core:ui/data/model/util | `MainActivity`、`AppThemeController`（LIGHT/DARK/纸色）、`FontScaleController`（全局字号 5 档，`[A:design-tokens.md §5.3]`）、`RootNavigator`（实现 `ReplicaNavigator`）、`BootGate`（18+/隐私） | `app-shell/` |
| M3 | `:feature:home` | 书城首页：搜索条、频道 tab 行（8 个文案，横向滑动）、榜单卡（5 tab × 横向分页 4+4）、爆款 2 列瀑布流、完整榜单页、小说频道列表 | → core:*, app-shell | `HomeFragment`、`RankCardView`、`BookFeedAdapter`、`RankFullActivity`、`HomeViewModel`（数据来自 `BookRepository`/`RankRepository`） | `feature/home/` |
| M4 | `:feature:detail` | 书籍详情页（独立 `BookDetailActivity`）：封面、书名、作者+关注、评分/在读/字数、简介、热门书评、加入书架、"开始阅读"；详情/目录 Tab | → core:*, app-shell | `BookDetailActivity`、`DetailCoverView`（**供 reader 书封页复用**）、`BookIntroTabView`、`DetailViewModel` | `feature/detail/` |
| M5 | `:feature:reader` | 阅读器：书封页态（`MODE_COVER`，左滑入正文）、分页引擎接线、正文绘制、顶/底栏、翻页 5 模式、菜单层、目录、设置面板、间距面板、进度与恢复、错误/重试 | → core:*, app-shell, feature:detail（仅 `DetailCoverView`） | `ReaderActivity`、`ReaderView`、`ReaderViewModel`、`ReaderSettingsStore`（读 `KvStore`）、`ReaderNavigator.openReader(params)` | `feature/reader/` |
| M6 | `:feature:shelf` | 书架：网格/列表、最近阅读、空态、长按操作菜单（移出书架）、阅读历史入口 | → core:*, app-shell | `ShelfFragment`、`ShelfViewModel`、`ShelfAdapter` | `feature/shelf/` |
| M7 | `:feature:search` | 搜索：输入框、搜索历史、热词、结果列表、空态、结果页跳详情 | → core:*, app-shell | `SearchActivity`、`SearchViewModel`、`SearchHistoryStore`（走 `KvStore` 或 DB，见 data-schema） | `feature/search/` |
| M8 | `:feature:mine` | 我的页 + 设置页：本地用户头、功能入口、阅读偏好、字体大小预览、清理缓存、关于 | → core:*, app-shell | `MineFragment`、`SettingsActivity`、`FontScalePreviewActivity` | `feature/mine/` |
| M9 | `:core:data` | Room 数据库（Entity/DAO/Migration）、Repository 实现、章节内容文件缓存（TTL 信封）、`KvStore`（SharedPreferences 封装）、`ReaderSettingsStore` | → core:net, core:model, core:util | `BookRepository`、`ChapterRepository`、`ShelfRepository`、`ProgressRepository`、`SearchRepository`、`ReaderSettingsRepository`、`KvStore`、`CacheEnvelope` | `core/data/` |
| M10 | `:core:net` | `MockApi`：读 `assets/mock/*.json`；`ApiResult`/`ApiError`；模拟延迟与失败开关（debug） | → core:model, core:util | `MockApi`（suspend）、`MockDataSource`、`MockScenario`（正常/空/失败） | `core/net/`（含 `src/main/assets/mock/`） |
| M11 | `:core:ui` | 设计令牌（colors/dimens/typography/radius/spacing）、主题与皮肤 `AppSkin`/`ReaderTheme`、通用组件（底部文字 tab、顶栏、书封、卡片、空态、Loading、底部弹层） | → core:model, core:util | `Tokens`（object）、`AppSkin.apply(Activity/View)`、`ReaderTheme.palette(themeId)`、`BottomTextTabBar`、`BookCoverView`、`EmptyStateView`、`BottomSheetHost` | `core/ui/` |
| M12 | `:core:util` | 日志、时间格式化、dp/sp 换算、协程调度器封装、**纯 Kotlin 文本断行/分页装箱**（JVM 可测） | → 无本项目依赖（只用 kotlin stdlib + coroutines） | `TextBreaker`（CJK 断行）、`PageComposer`（行装箱）、`Clock`、`AppLogger` | `core/util/` |
| M13 | `:core:model` | 纯数据类：`Book`、`Chapter`、`RankTab`、`SearchResult`、`ReadingProgress`、`LayoutParamsSpec`、`PageSlice` | 无 | 上述 data class | `core/model/` |

**新增两个模块的说明**（相对任务描述）：`:app`（装配）与 `:core:model`（防环）。理由：若不抽出 model，`core:data` 与 `core:net` 会互相依赖（`[G:data-models.md §2]` 的实体与网络 JSON 字段高度重合），违反 §3.1 规则 2。

---

## 5. 目录结构

```
implementation/android/
├─ settings.gradle.kts            # include 13 个模块
├─ build.gradle.kts              # 版本插件（AGP 8.7.3 / Kotlin 2.0.21 / KSP）
├─ gradle.properties
├─ gradle/libs.versions.toml      # 版本集中管理
├─ app/
├─ app-shell/
├─ core/
│  ├─ model/  data/  net/  ui/  util/
├─ feature/
│  ├─ home/  detail/  reader/  shelf/  search/  mine/
└─ (每个模块内统一结构：src/main/java/com/example/novelreplica/<area>/…、src/main/res/…、src/test/…)
```

包命名沿用冒烟工程 `com.example.novelreplica`（`implementation/android/app/build.gradle.kts` 的 `namespace`）。模块 namespace 例：`com.example.novelreplica.core.ui`。

资源归属规则（避免冲突）：
- `colors.xml`/`dimens.xml`/`themes.xml` **只在 `core:ui` 定义**；feature 不得新增同名资源；
- 每个 feature 的 strings 前缀名 = 模块名（`home_*`、`reader_*`），避免资源合并重复；
- 阅读器专属资源放 `feature/reader/src/main/res/`，但**数值必须来自 `Tokens`**（不允许硬编码 hex/dp）。

---

## 6. 关键跨模块契约

### 6.1 `ReplicaNavigator`（app-shell 实现，feature 只声明调用）

```kotlin
interface ReplicaNavigator {
    fun openHome(channel: HomeChannel = HomeChannel.RECOMMEND)
    fun openSearch(keyword: String? = null, from: String = "home")
    fun openRankFull(tabId: String)
    fun openDetail(bookId: String, from: String = "home")            // BookDetailActivity 书籍详情页
    fun openReader(params: ReaderLaunchParams)                       // 书封页(showCover=true) 或 正文
    fun openShelf(); fun openMine(); fun openSettings()
}
```
- 参数对象 `ReaderLaunchParams` 是原版 `ReaderBundleBuilder` 的**缩减投影**：保留 `bookId/bookName/bookCover/chapterId/chapterIndex/pageIndex/from/source/showCover/enterBookend/targetParagraph`，丢弃 `setPageRecoder`、`setIgnoreSlideStart`、`setDisablePdfCheck` 等与 PDF/商业化/回退实验相关的 20+ 项（`[A:callchains.md §1.0]` 参数全集）。逐项取舍在 T07（定义 `ReplicaNavigator`/`ReaderLaunchParams`）的验收里核对。
- 依赖方向：`app-shell` 实现接口；feature 通过构造函数拿到的接口实例调用（不用静态单例），以便单测替身。

### 6.2 `KvStore` / `ReaderSettingsStore`（由 `:core:data` 的 `api/` 暴露）

```kotlin
interface KvStore { fun getInt(k:String,d:Int):Int; fun putInt(k:String,v:Int); /* getString/putString/putBoolean/getFloat/remove */ }
interface ReaderSettingsStore {
    val fontSizeDp: StateFlow<Int>          // 默认 24，19 档数组校验 [C:reader-spec.md §4.3]
    val lineSpacingMode: StateFlow<Int>     // 默认 1，[-1,2] [C:reader-spec.md §4.2]
    val pageMarginMode: StateFlow<Int>      // 默认 0，5 档
    val themeId: StateFlow<Int>             // 默认 2，1..7 [C:reader-spec.md §4.1]
    val pageTurnMode: StateFlow<Int>        // 默认 2，1..5 [C:reader-spec.md §4.4]
    fun setFontSizeDp(dp:Int); fun setLineSpacingMode(m:Int); /* … */
}
```
- key 名**照搬原版**（`reader_font_dp_size`、`reader_lib_key_line_spacing_mode`、`reader_lib_theme`、`reader_lib_page_turn_mode`、`key_page_space_setting`）以保持与研究报告可对照 `[C:reader-spec.md §4]`。
- 同时按原版做**日/夜各一套主题键**（`reader_lib_reader_day_theme`=2、`reader_lib_reader_dark_theme`=5，实测会话为 7）`[C:reader-spec.md §4.1]`。

### 6.3 详情页与阅读器的关系（已按 E 组设备实测修订）

**实测入口链**（2026-11-23，设备实测）`[E:reader-interactions.md §1]`：

```
书城/书架/搜索 → 点书 → BookDetailActivity（详情页）
   → 「开始阅读/免费阅读」→ ReaderActivity 书封页（封面/评分/简介/热门书评 + 「← 左滑开始阅读」）
   → 左滑 → 正文
阅读历史 → 点书 → ReaderActivity 正文（直接恢复上次位置，**无**书封页）
```

因此：
- `:feature:detail` 拥有**独立** `BookDetailActivity`（真实页面，不是阅读器的一部分）：封面、书名、作者+关注、评分/在读/字数、简介、热门书评、"开始阅读"CTA。视觉依据 `research/screenshots/original/028-detail-top.png`、`029-detail-scroll1.png` 与 `[C:pages/07-book-detail.md]`。
- `:feature:reader` 内部还有 **书封页态**（`MODE_COVER`）：与原版 `ReaderBundleBuilder.setShowBookCover/setForceShowBookCover/setDisableBookCover` 参数语义一致 `[A:callchains.md §1.0]`。它复用 `:feature:detail` 的 `DetailCoverView`（唯一允许的 feature→feature 依赖，`ARCHITECTURE.md §3.1` 规则 1），但**排版与手势、左滑进入正文**由 reader 负责。
- 导航对应：`openDetail(bookId)` → `BookDetailActivity`；`openReader(params)` → `showCover=true` 先出书封页（从详情页/首页卡进入），`showCover=false` 直入正文（从阅读历史/书架"继续阅读"进入）。

> 修订说明：此前初判（依据 G 组 data-flow §1 步骤 3"点首页榜单第 1 本 → 进入 ReaderActivity 书封面/详情页"）认为"详情页 = 阅读器扉页态"。E 组的设备实测证明**详情页与书封页是两个不同的页面**（`BookDetailActivity` → `ReaderActivity` 书封页）。本文件已按实测更正；`research/reverse-engineering/data-flow.md` 中的旧描述不覆盖此路径（G 组会话是从榜单直接进入，未经过详情页，两者并不矛盾）。

### 6.4 阅读器 ↔ 数据的边界

- 阅读器**不直接**读 Room/文件：通过 `ChapterRepository.getChapter(bookId, chapterId): Chapter`（suspend）与 `ProgressRepository`。
- 阅读器**不直接**读 `KvStore`：通过 `ReaderSettingsStore`（避免设置 key 散落）。
- 进度写盘策略见 `data-schema.md §5`（沿用原版"每页写 WAL → ~21s 聚合写权威进度"`[G:data-flow.md §1]`；复刻用"内存即时 + 定时 20s + 关键点 flush"）。

---

## 7. 线程模型

| 工作 | 调度器 | 说明 |
|---|---|---|
| 分页/重排 | `Dispatchers.Default`（单线程串行化，`Mutex` 保护） | 重排可被新的设置变更取消（`Job.cancel()`）；分页结果不可变 |
| Room / 文件缓存 IO | `Dispatchers.IO` | 章节内容（JSON）读写在 IO |
| MockApi | `Dispatchers.IO` + `delay(80..200ms)`（debug 可配 0） | 模拟网络延迟以暴露 Loading 态 |
| UI 绘制 | Main | `ReaderPageView.onDraw` 只画已算好的 `PageSlice`，**不做测量** |
| 页位图缓存 | 计算在 Default，缓存 LRU 在主线程访问（`SynchronizedLruCache`） | 缓存大小 8 页（`PerfConfig` 可调，待 H 组） |

规则：**测量绝不发生在 `onDraw`**；`onDraw` 只画 `PageSlice` 里已定位好的行。

---

## 8. 构建与质量门

### 8.1 构建配置
- `compileSdk=35`、`minSdk=26`、`targetSdk=35`；`viewBinding=true`；KSP 已声明（`implementation/android/build.gradle.kts` 现状已含 `com.google.devtools.ksp 2.0.21-1.0.25`）→ Room 编译期校验可用。
- `explicitApi` 不开启（团队规模小，代价高）。
- 单元测试：`:core:util`、`:core:model`、分页装箱逻辑（纯 Kotlin）跑 JVM；`androidTest` 只覆盖阅读器渲染（Robolectric 不做，直接 instrumented，因为 `StaticLayout`/字体度量需要真实 Android 运行时）。

### 8.2 质量门（每个任务完成时必须过）
1. `gradle :app:assembleDebug` 成功；
2. 新增/修改的像素级页面必须附**对照截图**（`comparison/` 由 J 组持有，任务只提交截图与自测结论）；
3. 颜色/字号/间距**不得硬编码**：必须取 `Tokens`（CI 用 grep 做粗检，允许白名单）；
4. 阅读器相关 PR 必须附"改字号前后的位置恢复"自测记录（见 `reader-engine-design.md §4`）。

---

## 9. 待补（D/F/H）

| 影响架构的待补项 | 现状 | 若结论不同需改什么 |
|---|---|---|
| 交互反馈（动画时长/插值/手势热区/Toast 样式） | `ReaderAnimConfig` 占位常量 | 只改常量与 `ReaderAnimConfig`，不动结构 |
| 业务状态机（未登录态/加载态/翻页边界/回顶刷新） | `*UiState` 用密封类，状态集合是推测最小集 | 补状态 → 加 sealed 子类 + 对应 UI 分支 |
| 性能/兼容（360dp、暗色、低端机降级、内存上限） | `PerfConfig` + `Tokens` 的 `dp` 换算已参数化 | 若 360dp 需独立布局，则 `core:ui` 增加 `values-sw360dp` 覆盖；若暗色必须跟随系统，则 `AppThemeController` 加系统监听 |
| 清单页/详情页的 Activity 归属（完整榜单页原版未定位） | 复刻自建 `RankFullActivity` | 若 F 组定位到原版实现，核对入口动画差异 |

---

## 10. 未解决项
1. 分类页无 C 组实测（§2.2）→ 验收口径降级，需主控决定是否补采或接受 3 tab 方案（底部导航已参数化，改动仅配置）。
2. ~~书籍详情页的原版 Activity 归属~~ → **已由 E 组设备实测确认**：详情页是独立的 `BookDetailActivity`，阅读器另有书封页态（§6.3），已按实测落地到 T12/T14。
3. 原版"全书页序（1/8696）"口径是否要求一致 → 见 `reader-engine-design.md §2.4` 的取舍。
4. 阅读器菜单顶部条的"下载/听书/UGC 开关"被移出范围（`[E:reader-interactions.md §3]` 实测原有 5 项）→ 视觉差异已登记；若主控要求补齐占位，只需加 2 个禁用图标（不改结构）。
