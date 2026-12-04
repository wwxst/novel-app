# WAVE1-STATUS — 数据层 + 主框架 + App 集成（T06 / T07）

- **任务**：task-13 / P4-IMPL-W1A（T06 `:core:data`、T07 `:app-shell`、`:app` 集成）
- **负责人**：impl-data-shell（实现工程师 · Wave 1A）
- **时间**：2026-11-23（Asia/Shanghai）
- **证据范围**：本文件全部构建/测试数据来自本机实测命令输出；数值依据见各文件 KDoc 引用的 `architecture/*`、`design-spec/*`、`research/*`。
- **覆盖边界**：只写 `core/data/**`、`app-shell/**`、`app/**`、本文件；**未改动** `feature/*`（并行组占用）、`research/`、`design-spec/`、`architecture/`、`gradle/libs.versions.toml`。
- **未解决项**：见 §8（feature Fragment/Activity 装配、reader 设置存储去重、分类页证据缺口、独立 Activity 字号缩放）。

---

## 1. 环境（沿用环境基线）

| 项 | 值 |
|---|---|
| JDK | `D:\Develop\tools\jdk-21`（`JAVA_HOME`） |
| Android SDK | `D:\Develop\tools\android-sdk`（`ANDROID_HOME` / `ANDROID_SDK_ROOT`） |
| Gradle | `D:\Develop\tools\gradle-8.9\bin\gradle.bat` |
| AGP / Kotlin / KSP | 8.7.3 / 2.0.21 / 2.0.21-1.0.25 |
| SDK 级别 | compileSdk=35、minSdk=26、targetSdk=35 |
| 依赖新增 | 只在 `core/data/build.gradle.kts` 加测试依赖（`kotlinx-coroutines-test:1.9.0`、`robolectric:4.14.1`、`androidx.test:core:1.6.1`），**未改** `libs.versions.toml` |

---

## 2. 两条验收命令与结果（实测）

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 | 实测耗时 | 说明 |
|---|---|---|---|
| `gradle assembleDebug` | **BUILD SUCCESSFUL** | 增量 7 s（全量含编译约 20–40 s） | 输出 13 模块 APK |
| `gradle test` | **BUILD SUCCESSFUL** | 增量 9 s；首次（Robolectric + coroutines-test 依赖下载）约 2.5 min | `testDebugUnitTest` + `testReleaseUnitTest` 全绿 |

> Robolectric DAO 测试只放 `core/data/src/testDebug/`（仅 debug 变体）：release 变体的 JVM 单测里 Room 生成类加载失败（`NoClassDefFoundError: BookDao_Impl`），属工具链行为，非业务代码问题；debug 变体完整跑 6 个真实 Room 内存库测试。

### 2.1 APK

| 项 | 值 |
|---|---|
| 路径 | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| 大小 | **7,775,063 B ≈ 7.42 MiB** |
| SHA256 | `03F0254059833227717DAF74DDCF98404C7423982AEE99F967A0FCA074D1F72D`（APK 内嵌签名/时间戳，重建会变；以文件实测为准） |
| 合并后 Manifest | 已包含 launcher `com.example.novelreplica.shell.MainActivity` 与 `:feature:reader` 自行注册的 `com.example.novelreplica.feature.reader.ui.ReaderActivity` |

> **ReaderActivity 注册结论**：`:feature:reader` 已在**自己模块的 AndroidManifest** 声明 `.ui.ReaderActivity`，manifest 合并后已进入 APK，因此 `:app` **不重复注册**（任务书要求的类名是 `com.example.novelreplica.feature.reader.ReaderActivity`，实际实现为 `...feature.reader.ui.ReaderActivity`；导航常量已同时保留两个候选）。

---

## 3. T06 `:core:data` 交付内容

### 3.1 文件结构

```
core/data/src/main/java/com/example/novelreplica/core/data/
├─ DataModule.kt                  # 模块常量（db 名/版本/缓存目录/TTL）
├─ ReplicaData.kt                 # 装配容器：KV / MockApi / Room / 缓存 / 6 个 Repository
├─ api/                           # ★ 对外接口（feature 只依赖这里）
│  ├─ KvStore.kt                  # KvStore 接口 + DataKeys + AppSettingsDefaults
│  ├─ ReaderSettingsStore.kt      # ReaderSettingsStore + AppSettingsStore + SkinMode
│  ├─ Repositories.kt             # Book/Chapter/Shelf/Progress/Search 接口
│  └─ CacheEnvelope.kt            # 形态 A/B 信封 + 缓存状态类型
├─ kv/                            # SharedPrefsKvStore（生产）、InMemoryKvStore（测试/预览）
├─ cache/                         # ChapterFileCache（TTL 信封/按书清理/LRU）、ChapterContentCodec、CacheConfig
├─ progress/                      # ProgressAggregator（20s 聚合，纯 Kotlin）
├─ repo/                          # Default* 实现（MockApi + Room + 文件缓存）
└─ db/                            # 8 张表的 Entity / DAO / ReplicaDatabase / Mappers
```

### 3.2 Room（`replica.db` v1，8 张表，`exportSchema=true`）

- schema JSON：`core/data/schemas/com.example.novelreplica.core.data.db.ReplicaDatabase/1.json`（22 KB，已生成并入库）。
- 表：`books`、`chapters`、`chapter_content_cache`、`bookshelf`、`reading_history`、`reading_progress`、`chapter_progress`、`search_history`。
  - `data-schema.md §2` 列出的表全部建齐（T06 验收条目文字写"6 张"但随后列举了 8 个表名，以表名为准）；可选表 `reading_time`（§2.9）未建（`implementation-plan T16` 允许跳过，不阻塞）。
- 关键约束：`book_id`/`chapter_id` TEXT；`chapters` 唯一索引 `(book_id, chapter_index)`；所有表带 `updated_at`；进度锚点列（paragraph/char/offset）齐全，迁移不得丢列。

### 3.3 KV（键名照搬原版，`data-schema.md §4`）

- 3 个 SP 文件：`reader_settings.xml`、`reader_last_chapter.xml`、`app_settings.xml`（`SharedPrefsKvStore`，`commit()` 同步写）。
- 阅读设置键：`reader_font_dp_size`（默认 24，19 档校验）、`reader_lib_font_name`、`reader_lib_key_line_spacing_mode`（默认 1，[-1,2]）、`key_page_space_setting`（默认 0，0..4）、`key_local_line_space_setting`、`key_local_para_space_setting`、`reader_lib_theme`（默认 2，1..7）、`reader_lib_reader_day_theme`、`reader_lib_reader_dark_theme`（默认 5）、`key_intelligent_theme`、`reader_lib_page_turn_mode`（默认 2，1..5）、`key_volume_key_page_turn`、`key_one_hand_turn_page`、`key_lock_screen_time`、`key_reader_progress_type`。
- 快速恢复键：`key_last_chapter_id_list`。
- App 设置键：`key_skin_mode`（`LIGHT`/`DARK`）、`key_font_scale_level`（**1 基 1..5，默认 2 = 标准 1.0x**）、`key_boot_gate_done`、`key_mock_scenario`（normal/empty/error/slow）。
- 非法存量值读时回退默认、写时拒绝（返回 false），不崩溃。

### 3.4 章节缓存（TTL 信封，`data-schema.md §5`）

- 路径：`files/chapters/<bookId>/<chapterId>.json`；信封：`{expire_at_ms, ttl_ms, version, payload}`（形态 B，JSON 代替原版 Java 序列化）。
- TTL 24h（`86_400_000`）；过期文件**保留**但读路径不作为有效缓存；`readFresh()` 只返回未过期内容。
- 缓存索引落 `chapter_content_cache`（`size_bytes`/`last_access_ms`），LRU 上限 100 MB（`CacheConfig.MAX_BYTES`）；按书清理同时删文件 + 索引 + 目录。
- 目录缓存 24h（以 `chapters.updated_at` 判定）。

### 3.5 Repository 行为要点

| 仓库 | 关键行为 |
|---|---|
| `BookRepository` | 列表/榜单/详情均 upsert `books`（原版仅进入书籍才写 `t_book`，复刻为离线可渲染而放宽，见 §7-9） |
| `ChapterRepository` | 正文：文件缓存命中 → api；过期不自动刷新（对齐原版手动重试）；强制刷新参数 `forceRefresh` |
| `ShelfRepository` | 书架 Flow（置顶 > 最近阅读 > 加入时间）+ 历史；加入/移出/置顶/最近阅读；历史上限由调用方传 |
| `ProgressRepository` | 翻页只写内存（`StateFlow`）→ 20 s `flushIfDue()` / 切章或 onStop `saveNow()` 事务写两张表；同时写 SP 快速键；内存态 `update_state=0`，落库 `update_state=1` |
| `SearchRepository` | 搜索即记历史；去重累加 `hit_count`；上限 **20**（`MAX_HISTORY`） |

---

## 4. T07 `:app-shell` 交付内容

| 文件 | 内容 |
|---|---|
| `MainActivity.kt` | 单 Activity + FrameLayout 容器 + add/show/hide 切 Tab（保留状态）；edge-to-edge inset 处理；返回键非首 Tab 先回书城 |
| `ui/BottomTextTabBar.kt` | 底部**纯文字** 4 tab：44dp、16sp、选中 Bold 近黑 / 未选 `#999`、tab 数可配 |
| `ui/HomeChromeLayout.kt` | 首页容器三段式：状态栏 24dp（可关）+ 搜索行 48dp（胶囊 313×38dp、圆角 19dp、右侧「分类」64×38dp）+ 频道行 38dp（8 文案横滑、选中 18sp Bold）；header 固定即吸顶；`contentContainer` 供 feature 填充 |
| `nav/ReplicaNavigator.kt` | 路由接口 + `HomeChannel` + `ReaderLaunchParams` + `ShellTab`/`ShellTabs` + `ReplicaExtras` + `ActivityNames` |
| `nav/RootNavigator.kt` | 实现：Tab 切换走 MainActivity；二级页显式 Intent + 反射候选类名；缺失类打日志静默降级 |
| `theme/AppThemeController.kt` | LIGHT/DARK 即时应用（背景/状态栏/图标明暗），持久化到 `key_skin_mode` |
| `font/FontScaleController.kt` | 5 档 0.85/1.0/1.15/1.3/1.5；`wrap(base)` 覆盖 `Configuration.fontScale`；MainActivity 在 `attachBaseContext` 应用，改档后 `onResume` 自动 recreate |
| `boot/BootGate.kt` | 18+ 年龄门 → 隐私协议两段弹窗，确认后写 `key_boot_gate_done`；不请求通知权限 |
| `ShellServices.kt` | 服务定位器：`:app` 安装后提供 data/navigator/readerSettings/fontScale/theme |
| `ShellFragmentResolver.kt` | 按冻结 FQN 反射装配 feature Fragment；缺失 → `PlaceholderFragment` |
| `PlaceholderFragment.kt` | 首页占位（显示三段式容器）与普通占位，保证 APK 现在可启动可用 |

首页容器与 MainActivity inset 约定：MainActivity 用 `systemBars.top` 给内容区加顶部 padding；`HomeChromeLayout` 的 24dp spacer 默认在引用处关闭（`includeStatusBarSpacer=false`），避免双计；独立复用该容器时可打开。

---

## 5. 对外接口清单（**feature 组依赖这些，勿改签名**）

### 5.1 `:core:data`（包 `com.example.novelreplica.core.data.*`）

```kotlin
// api/KvStore.kt
interface KvStore { getInt/putInt/getLong/putLong/getFloat/putFloat/getBoolean/putBoolean/
                    getString/putString/contains/remove/clear }
object DataKeys { /* 全部键名常量：READER_FONT_DP_SIZE, READER_THEME, LAST_CHAPTER_ID,
                     SKIN_MODE, FONT_SCALE_LEVEL, BOOT_GATE_DONE, MOCK_SCENARIO, ... */ }
object AppSettingsDefaults { SKIN_MODE="LIGHT", FONT_SCALE_LEVEL=2, BOOT_GATE_DONE=false,
                             MOCK_SCENARIO="normal", FONT_SCALE_LEVEL_MIN=1, FONT_SCALE_LEVEL_MAX=5 }

// api/ReaderSettingsStore.kt
interface ReaderSettingsStore {
    val settings: StateFlow<ReaderSettings>
    val fontSizeDp: StateFlow<Int>; val lineSpacingMode: StateFlow<Int>
    val pageMarginMode: StateFlow<Int>; val themeId: StateFlow<Int>; val pageTurnMode: StateFlow<Int>
    fun setFontSizeDp(dp: Int): Boolean; fun setFontName(name: String)
    fun setLineSpacingMode(mode: Int): Boolean; fun setPageMarginMode(mode: Int): Boolean
    fun setThemeId(themeId: Int): Boolean; fun setPageTurnMode(mode: Int): Boolean
    fun setIntelligentTheme(enabled: Boolean); fun setVolumeKeyPageTurn(enabled: Boolean)
    fun setOneHandTurnPage(enabled: Boolean); fun setLockScreenTime(enabled: Boolean)
    fun setProgressType(type: Int): Boolean
}
enum class SkinMode { LIGHT, DARK; fun toKey(): String; companion fun fromKey(String?): SkinMode }
interface AppSettingsStore {
    val skinMode: StateFlow<SkinMode>; val fontScaleLevel: StateFlow<Int>
    val bootGateDone: StateFlow<Boolean>; val mockScenario: StateFlow<MockScenario>
    fun setSkinMode(mode: SkinMode); fun setFontScaleLevel(level: Int): Boolean
    fun setBootGateDone(done: Boolean); fun setMockScenario(scenario: MockScenario)
}

// api/Repositories.kt（全部 suspend，除 Flow/StateFlow 成员）
interface BookRepository {
    suspend fun getBookList(kind: ListKind = ListKind.RECOMMEND): List<BookSummary>
    suspend fun getBookDetail(bookId: String): BookDetail
    suspend fun getRankTabs(): List<RankTab>
    suspend fun getRank(tabId: String): RankList
    suspend fun getCachedBook(bookId: String): BookSummary?
    suspend fun getCachedBooks(bookIds: List<String>): List<BookSummary>
}
interface ChapterRepository {
    suspend fun getCatalog(bookId: String, forceRefresh: Boolean = false): Catalog
    suspend fun getChapter(bookId: String, chapterId: String, forceRefresh: Boolean = false): ChapterContent
    suspend fun clearBookCache(bookId: String); suspend fun cacheSizeBytes(): Long
    suspend fun evictLruIfNeeded(): Int
}
interface ShelfRepository {
    val shelf: Flow<List<BookshelfItem>>
    suspend fun getShelf(): List<BookshelfItem>
    suspend fun addToShelf(bookId: String, addType: Int = 0, book: BookSummary? = null): Boolean
    suspend fun removeFromShelf(bookId: String); suspend fun isOnShelf(bookId: String): Boolean
    suspend fun setPinned(bookId: String, pinned: Boolean)
    suspend fun updateLastRead(bookId: String, timeMs: Long)
    suspend fun getHistory(limit: Int = 50): List<ReadingHistory>
    suspend fun recordHistory(book: BookSummary, resource: String = "home",
                              pageInfoJson: String = "", timeMs: Long = 0L)
    suspend fun clearHistory()
}
interface ProgressRepository {
    val current: StateFlow<ReadingProgress?>
    suspend fun load(bookId: String): ReadingProgress?
    fun update(progress: ReadingProgress)              // 翻页：只写内存
    suspend fun flush(): Boolean                       // 强制落库
    suspend fun flushIfDue(): Boolean                  // 20s 窗口到期才落库
    suspend fun saveNow(progress: ReadingProgress)     // 切章 / onStop
    suspend fun getChapterProgress(bookId: String, chapterId: String): ChapterProgress?
    suspend fun getChapterProgresses(bookId: String): List<ChapterProgress>
    fun lastChapterId(): String?; fun setLastChapterId(chapterId: String)
    fun startAutoFlush(scope: CoroutineScope, intervalMs: Long = 20_000L): Job
    companion object { const val AUTO_FLUSH_INTERVAL_MS = 20_000L }
}
interface SearchRepository {
    suspend fun search(keyword: String): SearchResult; suspend fun getHotWords(): List<String>
    suspend fun getHistory(): List<SearchHistory>; suspend fun saveKeyword(keyword: String)
    suspend fun removeKeyword(keyword: String); suspend fun clearHistory()
    companion object { const val MAX_HISTORY = 20 }
}

// 装配/工具（feature 一般只用 Repository；测试/预览可用下面这些）
class ReplicaData(context, clock = SystemWallClock, injectedMockApi: MockApi? = null, scope = ...)
    // .appSettings .readerSettings .chapterRecoveryKv .mockApi .database .chapterCache
    // .bookRepository .chapterRepository .shelfRepository .progressRepository .searchRepository .scope
class InMemoryKvStore(initial: Map<String, Any?> = emptyMap()) : KvStore
class ChapterFileCache(rootDir: File, clock: Clock = SystemWallClock, ttlMs: Long = 86_400_000L)
object CacheConfig { CHAPTER_CONTENT_TTL_MS; CATALOG_TTL_MS; MAX_BYTES = 100MB }
class ProgressAggregator(clock: Clock = SystemWallClock, flushIntervalMs: Long = 20_000L)
object DataModule { MODULE_ID; DATABASE_NAME="replica.db"; DATABASE_VERSION=1; ... }
```

> 实现类均在 `com.example.novelreplica.core.data.repo`（`DefaultBookRepository` 等）与 `db`/`kv`/`cache` 包；**feature 请只依赖 `api` 接口**，不要直接 new Room DAO。

### 5.2 `:app-shell`（包 `com.example.novelreplica.shell.*`）

```kotlin
// nav
interface ReplicaNavigator {
    fun openHome(channel: HomeChannel = HomeChannel.RECOMMEND)
    fun openSearch(keyword: String? = null, from: String = "home")
    fun openRankFull(tabId: String)
    fun openDetail(bookId: String, from: String = "home")
    fun openReader(params: ReaderLaunchParams)
    fun openShelf(); fun openMine(); fun openSettings()
}
enum class HomeChannel { RECOMMEND, NOVEL }
data class ReaderLaunchParams(bookId: String, bookName="", bookCover="", chapterId: String? = null,
    chapterIndex=0, pageIndex=0, from="home", source="home", showCover=true,
    enterBookend=false, targetParagraph=-1)
enum class ShellTab(index) { HOME, CATEGORY, SHELF, MINE; companion fun fromIndex(Int) }
object ShellTabs { fun all(includeCategory: Boolean = true): List<ShellTab> }
object ReplicaExtras { TAB, HOME_CHANNEL, BOOK_ID="book_id", BOOK_NAME, BOOK_COVER,
    CHAPTER_ID="chapter_id", CHAPTER_INDEX, PAGE_INDEX, FROM, SOURCE, SHOW_COVER,
    ENTER_BOOKEND, TARGET_PARAGRAPH, KEYWORD, RANK_TAB_ID, MOCK_SCENARIO }
object ActivityNames { MAIN, SEARCH, RANK_FULL, DETAIL, READER, SETTINGS, ...,
    fun resolve(String): Class<out Activity>?; fun resolveFirst(List<String>): Class<out Activity>? }

// 服务定位器（Application.onCreate 已安装；feature 直接取）
object ShellServices {
    val data: ReplicaData?; val appSettings: AppSettingsStore?; val readerSettings: ReaderSettingsStore?
    val navigator: ReplicaNavigator; val fontScale: FontScaleController?; val theme: AppThemeController?
    fun switchTab(tab: ShellTab): Boolean; fun attachTabSwitcher(...)
}

// 主题/字号/启动链/组件
class AppThemeController(appSettings); class FontScaleController(appSettings) { LEVELS; scale; setLevel; wrap }
class BootGate(appSettings) { fun maybeShow(activity: Activity) }
class BottomTextTabBar(context, attrs); class HomeChromeLayout(context, includeStatusBarSpacer = true)

// ★ Fragment 装配契约（放在这些 FQN，app-shell 自动反射加载，无需改代码）
//   书城：com.example.novelreplica.feature.home.HomeFragment
//   分类：com.example.novelreplica.feature.home.CategoryFragment（备选 ChannelFragment）
//   书架：com.example.novelreplica.feature.shelf.ShelfFragment
//   我的：com.example.novelreplica.feature.mine.MineFragment
```

路由候选类名（feature Activity 在自己的 manifest 注册即可被打开）：

| 页面 | 候选 FQN |
|---|---|
| 搜索 | `...feature.search.SearchActivity` / `...feature.search.ui.SearchActivity` |
| 完整榜单 | `...feature.home.RankFullActivity` / `...feature.home.ui.RankFullActivity` |
| 详情 | `...feature.detail.BookDetailActivity` / `...feature.detail.ui.BookDetailActivity` |
| 阅读器 | `...feature.reader.ui.ReaderActivity`（现行） / `...feature.reader.ReaderActivity`（任务书原名） |
| 设置 | `...feature.mine.SettingsActivity` / `...feature.mine.ui.SettingsActivity` |

### 5.3 `:app`

```kotlin
class ReplicaApp : Application() { lateinit var graph: AppGraph }
class AppGraph(context) {
    val data: ReplicaData; val mockApi: MockApi; val navigator: ReplicaNavigator
    val bookRepository/chapterRepository/shelfRepository/progressRepository/searchRepository
    val fontScale: FontScaleController?; val theme: AppThemeController?
    val moduleIds: List<String>; fun installShellServices()
}
```

启动时 `ReplicaApp.onCreate` 会 `ShellServices.install(data, navigator)` 并启动 20s 进度聚合循环，因此任何 Activity/Fragment 在创建时都可安全读取 `ShellServices.data`。

---

## 6. 单元测试（本 Wave 新增 **72** 个，全绿）

| 模块 | 测试类 | 用例数 |
|---|---|---|
| `:core:data` | `InMemoryKvStoreTest` 5、`ChapterContentCodecTest` 4、`ChapterFileCacheTest` 5、`ProgressAggregatorTest` 5、`ReaderSettingsStoreTest` 8、`AppSettingsStoreTest` 2、`BookRepositoryTest` 4、`ChapterRepositoryTest` 5、`ShelfRepositoryTest` 5、`SearchRepositoryTest` 5、`ProgressRepositoryTest` 5、`ReplicaDatabaseDaoTest`（Robolectric，仅 debug）6 | **59** |
| `:app-shell` | `ShellTabsTest` 3、`ReaderLaunchParamsTest` 4、`NoopNavigatorTest` 2、`FontScaleControllerTest` 2、`ShellFragmentResolverTest` 2 | **13** |
| 合计 | | **72** |

覆盖点：KV 默认值/类型回退；章节信封编码/解码/TTL 边界/过期保留；文件缓存命中/按书清理/容量；进度 20s 聚合窗口/脏标记/`update_state` 迁移；设置默认值（24/1/2/2/0）与档位校验/日夜主题键；目录 TTL 与正文缓存命中（api 调用计数断言）；书架 Flow/去重/历史冗余字段；搜索历史上限 20；Robolectric 下真实 Room 的 DAO SQL（排序/唯一键/事务/裁剪/LRU）。

工程全量 `gradle test` 当前结果（含其他组补充用例）：**192 个用例全部通过**（`core:data` 59、`app-shell` 13、`feature:reader` 54、地基 66）。

---

## 7. 与架构文档的偏离项（供主控裁决）

| # | 偏离 | 原因 / 影响 |
|---|---|---|
| 1 | **新增 `AppSettingsStore` 接口**（`app_settings.xml` 的集中读写） | `data-schema §4.3` 只给键，没给接口；把皮肤/字号档/首启门/mock 场景收敛到一个接口，供 app-shell 与 feature:mine 共用 |
| 2 | **全局字号档位是 1 基 1..5（默认 2 = 1.0x）** | `Tokens.FontScale.LEVELS` 是 `0.85/1.0/1.15/1.3/1.5`，若按 0 基则默认 2 = 1.15x，与 `data-schema §4.3`「默认 2（标准）」冲突；取 1 基后两者一致。feature 组请用 `FontScaleController`，不要直接算下标 |
| 3 | **`ShellServices` 服务定位器** 提供 navigator/data | `ARCHITECTURE §6.1` 倾向构造函数注入；但 feature Fragment 由 MainActivity 反射创建、`app-shell` 又不能依赖 `feature`，无法编译期拿到实例。nav 接口仍是接口，可注入替身 |
| 4 | **Tab 内容与二级页面通过反射 + 冻结 FQN 或候选类名装配** | 同上依赖方向约束；未装配时降级占位、打日志，不崩溃，保证并行集成不被阻塞 |
| 5 | **首页容器由 app-shell 提供 `HomeChromeLayout`** | T07 验收要求三段式 24/48/38dp；`:feature:home`（T08）可复用该容器，或按 T08 bounds 自实现（两者几何一致；见 §8-4） |
| 6 | **24dp 状态栏段由 MainActivity 的 inset padding 消费**，容器 spacer 默认关闭 | Android 15/targetSdk 35 强制 edge-to-edge，统一在宿主消费 inset 避免重复 24dp；独立复用容器时可打开 |
| 7 | **ReaderActivity 实际 FQN 为 `feature.reader.ui.ReaderActivity`**，与任务书给的 `feature.reader.ReaderActivity` 不同 | 以 `:feature:reader` 现行 manifest 为准；`ActivityNames` 同时保留两个候选，`openReader` 写 `book_id`/`chapter_id` 等键与其 `newIntent` 对齐 |
| 8 | **进度落库行 `update_state=1`、内存态 `0`** | 对齐 `data-flow.md §4` 两态语义；未建"原始消费表/上报表"（无服务端） |
| 9 | **`BookRepository` 在列表/详情链路也 upsert `books`** | 原版仅进入书籍才写 `t_book`（`data-flow.md §2.5`）；复刻无服务端，为保证书架/详情离线可渲染而放宽 |
| 10 | **未实现界面 JSON 缓存（首页/榜单 `survival_second`）** | 只提供 `CacheEnvelope` 类型与 `CacheTtl` 常量；首页/榜单是 T08 的 UI 缓存，届时在 `:core:data` 或 `:feature:home` 接入即可（不阻塞 T06/T07 验收） |
| 11 | **新增测试依赖未进 version catalog** | 避免与并行组同时改 `libs.versions.toml` 冲突；版本固定在 `core/data/build.gradle.kts`（coroutines-test 1.9.0 / robolectric 4.14.1 / androidx.test:core 1.6.1） |
| 12 | **`reading_time` 表未建** | `data-schema §2.9` 标注可选；`T16` 允许跳过，不阻塞 |

---

## 8. 待办 / 后续接线

1. **Home/Shelf/Mine/Category Fragment 尚未产出**：现由 `PlaceholderFragment` 兜底；feature 组按 §5.2 冻结 FQN 产出 `HomeFragment`/`ShelfFragment`/`MineFragment`/`CategoryFragment` 后，app-shell 自动装配，无需改代码。
2. **Reader 设置存储去重**：`:feature:reader` 自带 `PrefsReaderSettingsStore`（`reader_settings`、同名同键，数据兼容）；建议在其 T16 收口时切换到 `core:data` 的 `ReaderSettingsStore`，避免双实现漂移。
3. **Reader 参数接线**：`openReader` 已写 `book_id`/`chapter_id`/`book_name`/`show_cover` 等 extra；reader 的 `MODE_COVER` 初态目前读 `book_id`（`newIntent` 无 showCover），需在 reader 侧读取 `show_cover`/`from` 以区分「详情/首页进入」与「历史直入」。
4. **首页容器复用**：若 T08 选择复用 `HomeChromeLayout`，需在其 Fragment 中 `includeStatusBarSpacer=false`（MainActivity 已消费顶部 inset）；若自实现，请对齐 24/48/38dp 与 `Tokens` 取值。
5. **独立 feature Activity 全局字号**：当前只有 MainActivity 在 `attachBaseContext` 应用 `FontScaleController.wrap`；Detail/Search/RankFull/Settings/Reader 需各自在 `attachBaseContext` 调 `ShellServices.fontScale?.wrap(newBase)` 才能跟随全局字号。
6. **其它 feature Activity 注册**：由其模块 manifest 自行声明（`:app` 不再集中注册）；若包名与 §5.2 候选不同，需同步 `ActivityNames`。
7. **分类页**：无 C 组实测证据（`visual-spec.md §9`），当前占位；补采后按通用列表样式实现并升级验收口径。
8. **AppSkin DARK**：当前只切背景/状态栏图标（`_dark` 成对 token 缺失，证据缺口）；待 C 组补采或 T05 扩 token。
9. **迁移测试骨架**：v1 无迁移，未建 `androidTest` + `MigrationTestHelper`；首次加版本时必须补（`data-schema §7.2`）。
10. **真机安装冒烟**：本轮只验证构建（APK 可产出），未在模拟器安装/截图；由 T19 端到端冒烟覆盖。
11. **图片缓存/封面 webp**：mock 封面仍是 `color_dominate` 纯色占位（T04 既有决定），未接 Coil 缓存。

---

## 9. 复现

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# 构建 + 测试
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test

# 单模块快速回归（本 Wave）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :core:data:testDebugUnitTest
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :app-shell:testDebugUnitTest
```
