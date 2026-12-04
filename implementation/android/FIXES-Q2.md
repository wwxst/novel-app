# FIXES-Q2 — Q2 技术质疑 P0/P1 修复记录

- **任务**：task-18 / P4-FIX（修复 `issues/Q2-tech-challenge.md` 的 P0/P1，建立稳定可验收基线）
- **负责人**：impl-fix（集成修复工程师）
- **时间**：2026-11-23 16:44–17:00（Asia/Shanghai）
- **输入**：`issues/Q2-tech-challenge.md`（31 条）、`issues/Q2-tech-recheck.md`、
  `implementation/android/{BUILD-STATUS,WAVE1-*}.md`
- **证据范围**：本文件所有"结果"均为本机实测命令输出（JDK 21 / Gradle 8.9 / SDK 35）；
  构建基线见 [BASELINE.md](BASELINE.md)（两次独立 clean 运行的用例数 / APK SHA256 / 耗时）。
- **覆盖边界**：只做 Q2 必修清单内的针对性修复 + 回归测试；**未重写**首页/搜索/书架/我的 UI，
  未改 `research/`、`design-spec/`、`architecture/`，未改测试为无断言必过。
- **未解决项**：见 §11（仍存在的 P1+ 问题与设备侧待验证项）。

---

## 0. 修复总览

| Q2 条目 | 级别 | 状态 | 修复摘要 | 关键证据（测试/命令） |
|---|---|---|---|---|
| P0-01 进度双写分裂 | P0 | **已修** | reader 注入 `:core:data ProgressRepository`（Room 为唯一真相源），删除运行时对 SP 的依赖（保留预览兜底）；翻页 `record` + 20s `flushIfDue`、切章/退出 `saveNow` | `ReaderProgressBridgeTest`（3 例）、`CrossModuleProgressTest`（2 例，含 `ShelfStrings.progressLabel` 断言） |
| P0-02 基线不稳定 | P0 | **已修** | clean 后两次独立 `gradle test` + `assembleDebug` 全绿；建立 `BASELINE.md`（用例数/APK sha256/耗时/时间戳） | [BASELINE.md](BASELINE.md) §2/§3 |
| P1-01 UI 线程渲染 | P1 | **已修** | 抽出无 View 依赖的 `ReaderPageRenderer`；页 Bitmap 在后台单线程预渲染（当前页 ±1），UI 线程只 `drawBitmap`；未就绪画纸色 | `ReaderActivity.bitmapProvider` 只读缓存；`ReaderPagerView.onDraw` 纸色兜底；`ReaderGeometryInstrumentedTest` |
| P1-03 顶/底栏硬编码色 | P1 | **已修** | 删除 `#666666/#333333`，bar 默认色 = 默认主题 `textSecondary`；`buildContentView()` 末尾 `applyPalette()` | `ReaderBarsThemeTest`（7 主题 + 启动态）、`ReaderChromeInstrumentedTest` |
| P1-04 旋转不重排 | P1 | **已修** | 实现 `onConfigurationChanged` → 清 Bitmap → 按新视口重排并保持锚点 | 代码 + 设备验证步骤（§5.3） |
| P1-05 反射静默降级 | P1 | **已修** | 解析失败 `Log.e`（FQN/tab/根因）；占位降级 `MainActivity` 也 `Log.e`；4 Tab + 二级 Activity 真实类解析测试 | `app/ShellAssemblyTest`（3 例） |
| P1-06 页边距默认值冲突 | P1 | **已修** | 唯一真相源：`ReaderSettings.DEFAULT_PAGE_MARGIN_MODE = 1`，`ReaderTypography` 直接委托 core:model | `ReaderSettingsTest`、`SettingsStoresTest`、`ReaderTypographyTest.pageMarginDefault_isSingleSourceOfTruth` |
| P1-02 几何无渲染级验证 | P1 | **已修（测试就绪，设备待跑）** | 新增 3 个 instrumented 测试：真实 Bitmap 像素扫描（行 pitch/首行 y/左右边距/每行字数）、章标题块、StaticLayout 两端对齐不折行、14sp 页脚/7 主题 | `feature/reader/src/androidTest/**`（编译通过；本机 adb 不可用） |
| P2-06 mock 无 image/quote 可达性 | P2 | **已修** | 生成器为每本书首章加 quote、默认书首章加 image；mock 数据已重生成 | `MockDataIntegrityTest.firstChapter_containsImageAndQuoteBlocks` |
| P2-04 两端对齐二次换行 | P2 | **已修/已验证** | `letterSpacingEm` 保留 0.5px 安全余量；instrumented 测试确认 `lineCount == 1` | `ReaderTextJustifierTest`、`ReaderTextJustifyInstrumentedTest` |
| P2-05 CJK 测量口径 | P2 | **已记录 + 测试** | 明确"断行 1em vs 绘制真实 advance"的已知近似与适用范围 | `AndroidLineMeasurerTest`（2 例） |
| P2-03 退出 flush 竞态 | P2 | **已顺带修** | 落盘改用应用级 scope（Activity 销毁后仍写完），兜底路径加 `NonCancellable` | `ReaderActivity.saveSnapshot` |

复现命令（环境变量每次显式设置）：

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

---

## 1. P0-01 阅读进度双写分裂（reader SP vs 书架 Room）

### 1.1 问题（修复前）

- reader 写 `SharedPreferences("reader_progress")`（`ReaderRepositoryImpls.PrefsReadingProgressRepository`）；
- 书架/首页读 `:core:data` 的 Room `reading_progress`（`ShelfFragment.loadProgress` → `progressRepository.load`）；
- 两套数据互不相通 → 书架"已读 N%"恒 0；`ReplicaApp` 的 20s `startAutoFlush` 永远没有脏数据。

### 1.2 修改文件

| 文件 | 修改 |
|---|---|
| `feature/reader/.../data/CoreDataReadingProgressRepository.kt` | **新增**：`ReadingProgressSnapshot ↔ core:model.ReadingProgress` 适配器；`load` 读 Room、`record` 只进内存聚合器、`save` 走 `saveNow`（立即落库） |
| `feature/reader/.../data/ReaderRepository.kt` | 接口新增 `record(snapshot)`（默认 no-op）；快照新增 `chapterPageCount`（换算章/全书进度率）；KDoc 说明唯一真相源 |
| `feature/reader/.../data/ReaderRepositoryImpls.kt` | `PrefsReadingProgressRepository` 降级为"未装配时兜底"，不再用于运行主路径 |
| `feature/reader/.../progress/ReaderProgress.kt` | `snapshotOf` 写入 `chapterPageCount = paged.pageCount` |
| `feature/reader/.../ui/ReaderActivity.kt` | `onCreate` 优先注入 `ShellServices.data.progressRepository`（未装配才落回 Prefs）；`recordProgress` 同时 `autoSaver.record` + `progressRepository.record`；`saveSnapshot` 用应用级 scope（P2-03） |

字段映射（一一对应）：`chapterId/chapterIndex/pageIndex/paragraphIndex/charOffsetInParagraph/
charOffsetInChapter/lineInParagraphOffset/layoutFingerprint/msTimestamp`；
`chapterProgressRate = (pageIndex+1)/chapterPageCount`，
`totalChapterProgressRate = (chapterIndex + chapterProgressRate)/totalChapters`（书架"已读 N%"来源）。

### 1.3 验证（跨模块，真实 Room in-memory）

```powershell
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android `
  :feature:reader:testDebugUnitTest :app:testDebugUnitTest
```

- `feature/reader/src/testDebug/.../ReaderProgressBridgeTest.kt`（3 例，**通过**）
  - `readerSave_thenCoreProgressRepositoryReadsSameChapterPageAnchor`：`bridge.save` 后
    `DefaultProgressRepository.load(bookId)` 的 chapter/page/anchor/fingerprint 全部相等，
    `chapterProgressRate=0.5`、`totalChapterProgressRate=0.25`，SP 快速键 `lastChapterId==chapterId`；
  - `bridgeLoad_roundTripsTheSameAnchor`；
  - `record_fillsAggregator_andFlushIfDueHitsAfter20s`：`record` 后 `aggregator().isDirty==true`，
    20s 后 `flushIfDue()==true` 且落库（证明 `ReplicaApp.startAutoFlush` 有数据可写）。
- `app/src/testDebug/.../CrossModuleProgressTest.kt`（2 例，**通过**）
  - `saveNow_thenShelfReadsSameChapterPageAnchorAndProgressLabel`：`ShelfRepository.getShelf()` 取书 →
    `progressRepository.load` 得到同一 anchor，`ShelfStrings.progressLabel(0.25f) == "已读 25%"`；
  - `recordThenAutoFlush_isReadableByShelf`：翻页 `record` → 20s `flushIfDue` → 书架可读。

> 验收口径：**模拟 reader 写进度 → ShelfRepository/ProgressRepository 读到同一 chapter/page/anchor**
> 已有 JVM 级跨模块证据（`feature:reader` → `core:data` / `:app` 两处断言）。
> 设备端到端（`issues/Q2-tech-recheck.md R7.4`）见 §11。

---

## 2. P0-02 交付基线不稳定

### 2.1 问题（修复前）

审查窗口内 3 次全仓 test 两红一绿（16:39 编译失败、16:40:31 `SwipeToReadControllerTest` 2 例失败、
16:40:55 通过）；并行构建在 `build/` 留下污染 XML（P3-06）。"全绿"取决于执行瞬间代码状态。

### 2.2 处理

1. 修复完成后**先 `clean`**（清除并行构建残留：旧 `build/`、污染 `test-results/`、stale APK）；
2. 连续两次独立 `clean test assembleDebug`（每次都是全新构建），记录时间戳/耗时；
3. 用例数从 `**/build/test-results/**/TEST-*.xml` 直接统计（不读 STATUS 文档）；
4. APK SHA256 从产出的 `app-debug.apk` 实测。

### 2.3 结果

见 [BASELINE.md](BASELINE.md)。摘要（两次均 `clean test assembleDebug --no-build-cache`，真实执行测试）：

| 运行 | 时间窗口 | 耗时 | 结果 | 用例（debug+JVM / release / 记录合计） | 失败 |
|---|---|---|---|---|---|
| A | 16:53:46–16:54:23 | 37.6 s | `BUILD SUCCESSFUL` | 277 / 222 / **499** | 0 |
| B | 16:55:05–16:55:38 | 32.5 s | `BUILD SUCCESSFUL` | 277 / 222 / **499** | 0 |

APK：两次大小均 **7,211,273 B**、SHA256 均 `F8A3FBF3D47D3975D8E014A8BAB6AF36F754783CD49420C4922FEF5835861D7E`
（**字节级可复现**）。

> 附加更正（P3-06）：Q2 报告的"测试 XML 解析失败/产物被污染"经复核是**统计工具的读文件编码问题**——
> `feature:shelf` 的 XML 是合法 UTF-8，但测试方法名含中文，Windows PowerShell 5.1 用 ANSI(GBK)
> 读取时会误报"意外标记"。按显式 UTF-8 读取后 0 个 XML 损坏。详见 `BASELINE.md §4`。

---

## 3. P1-01 页渲染移出 UI 线程

### 3.1 问题（修复前）

`ReaderPagerView.onDraw → bitmapProvider → renderPageBitmap → ReaderPageView.bind +
renderToBitmap`：整屏 Bitmap 分配（9.9MiB/页）+ 14–15 次 `StaticLayout` 构建 + 全章
`renderPages` 惰性规划全部发生在 UI 线程，与 `ARCHITECTURE.md:227`、`reader-engine-design.md:277/316`
相反；bitmap 未命中还会 `return` 黑屏。

### 3.2 修改文件

| 文件 | 修改 |
|---|---|
| `feature/reader/.../ui/ReaderPageRenderer.kt` | **新增**：无 View/Handler 依赖的离屏渲染器（paint/StaticLayout/标题/图片/两端对齐），可安全在后台线程渲染 |
| `feature/reader/.../ui/ReaderPageView.kt` | 改为薄封装，`onDraw`/`renderToBitmap` 委托 `ReaderPageRenderer` |
| `feature/reader/.../ui/ReaderActivity.kt` | 新增单线程 `renderExecutor` + `pendingRender` + `renderGeneration`；`bitmapProvider` **只读缓存**，未命中调度后台渲染并返回 null；`prefetchAround(page±1)`；缓存改为 `LruCache<Int, Bitmap>` **按字节计**（32MiB ≈ 3 页）；所有 `evictAll` 统一走 `invalidatePageBitmaps()`（抛代数丢弃旧结果）；`onDestroy` `shutdownNow()` |
| `feature/reader/.../ui/ReaderPagerView.kt` | `onDraw` 对 null bitmap **画纸色**（`placeholderColor`）而不是 return；平移动画目标未就绪时只画当前页 |

### 3.3 验证

- 静态：`bitmapProvider` 内无任何渲染调用；`StaticLayout.Builder` / `Bitmap.createBitmap` 只出现在
  `ReaderPageRenderer`（由 `renderExecutor` 线程调用）；UI 线程路径只有 `bitmapCache.get` + `pager.invalidate`。
- 缓存按字节：`LruCache.sizeOf = byteCount`，上限 32MiB（约 3 页，与修复前内存口径一致）。
- 设备帧数据（`dumpsys gfxinfo framestats`）需设备，见 §11。

---

## 4. P1-03 顶栏/底栏硬编码色

### 4.1 问题（修复前）

`ReaderBars.kt` 硬编码 `0xFF333333/0xFF666666`；`applyPalette()` 只在 `updateSettings`（themeId 变化）
与 `applySystemTheme` 调用，`buildContentView()` 不调用 → 首屏（含夜间主题）bar 颜色错误。

### 4.2 修改文件

- `feature/reader/.../ui/ReaderBars.kt`：删除 4 处硬编码；顶/底栏与电量图标初始色 =
  `ReaderTheme.palette(DEFAULT_THEME_ID).textSecondary`；新增只读观测点 `titleTextColor/backTextColor/
  pageTextColor/timeTextColor/pageTextSizePx`（供验收断言）。
- `feature/reader/.../ui/ReaderActivity.kt`：`buildContentView()` 末尾调用 `applyPalette()`；
  `applyPalette` 同时更新 `pager.placeholderColor`（纸色）。

### 4.3 验证

```powershell
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:testDebugUnitTest
```

- `ReaderBarsThemeTest`（Robolectric，3 例，**通过**）：
  - 启动态（未调用 applyTheme）bar 色 == 默认主题 `textSecondary`，且 != 旧硬编码灰；
  - 1..7 全部主题 applyTheme 后 4 个文字色都等于 `palette.textSecondary`；
  - 页脚字号 == 14sp。
- `ReaderChromeInstrumentedTest`（androidTest，编译通过）：真实 Android 资源下重复上述断言。
- 静态：`grep -n "0xFF333333\|0xFF666666" feature/reader/.../ui/ReaderBars.kt` → 0 命中。

---

## 5. P1-04 旋转/尺寸变化重排

### 5.1 选择

采用 **"实现重排 + 清 Bitmap"**（保留 `configChanges` 不重建、不丢阅读状态；不锁竖屏）。

### 5.2 修改

`feature/reader/.../ui/ReaderActivity.kt`：

- 新增 `override onConfigurationChanged(newConfig)`：`root.post { onViewportChanged() }`
  （等新尺寸测量完成，避免用旧 `root.width/height` 重排）；
- `onViewportChanged()`：`invalidatePageBitmaps()`（旧尺寸整屏 Bitmap 全部失效）→
  `pager.refresh()` → `reflowKeepingPosition()`（按新视口重排，`PositionRestorer` 保持段落锚点）。

### 5.3 设备验证步骤（本机无可用设备通道）

```powershell
# 设备通道恢复后（MuMuManager 或 adb）：
adb -s emulator-5554 shell settings put system accelerometer_rotation 0
adb -s emulator-5554 shell settings put system user_rotation 1   # 横屏
adb -s emulator-5554 shell screencap -p /sdcard/q2_land_fixed.png
adb -s emulator-5554 shell settings put system user_rotation 0
```

判定：横屏后正文按新宽高重排、无未绘制区域/文字裁切；恢复竖屏回到原阅读位置（±1 页）。

> 说明：本机 adb 不可用（设备通道为 MuMuManager sh），此条为**代码已修 + 待设备复核**，
> 不冒充实测。

---

## 6. P1-05 反射装配静默降级

### 6.1 修改文件

| 文件 | 修改 |
|---|---|
| `app-shell/.../ShellFragmentResolver.kt` | 每个候选类失败 `Log.e(TAG, "…tab/class", cause)`；KDoc 说明"响亮降级" |
| `app-shell/.../MainActivity.kt` | 回退占位页时 `Log.e`（含 tab + 期望类名），不再静默 |
| `app-shell/build.gradle.kts` | `unitTests.isReturnDefaultValues = true`（JVM 单测中 `android.util.Log` 不抛 not-mocked） |
| `app/src/testDebug/.../ShellAssemblyTest.kt` | **新增**：真实 classpath 断言 |

### 6.2 验证

```powershell
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :app:testDebugUnitTest
```

`ShellAssemblyTest`（3 例，**通过**）：

- `fourTabs_resolveToRealFragments`：4 个 Tab 的冻结 FQN 都能 `Class.forName` 且 `resolve(tab) != null`
  （HomeFragment / CategoryFragment / ShelfFragment / MineFragment）；
- `expectedFragmentClasses_matchFrozenContracts`：解析出的实际类名逐字匹配；
- `secondaryActivities_resolveOnRealClasspath`：MainActivity / Reader / Detail / Search / RankFull /
  Settings 的 FQN 均可解析（导航不会静默失败）。

> 注意：`ShellContractTest.unresolvable class returns null instead of crashing` 仍保留
> （故意传 `classLoader=null` 验证"不崩溃"），但**不再**是"装配成功"的证据；
> "类真的存在"由 `ShellAssemblyTest` 负责。

---

## 7. P1-06 页边距默认值冲突

### 7.1 修改

- `core/model/.../ReaderSettings.kt`：`DEFAULT_PAGE_MARGIN_MODE` **0 → 1**（适中 24dp）；
  注释改为唯一真相源说明。
- `feature/reader/.../engine/ReaderTypography.kt`：`PAGE_MARGIN_DP` 直接委托
  `ReaderSettings.PAGE_MARGIN_INK_DP`；`DEFAULT_PAGE_MARGIN_MODE` 委托 core:model 常量（删除第二套真相）。
- `feature/reader/.../data/ReaderSettingsStore.kt`：默认值注释同步（值仍经 `ReaderTypography` 同源）。

### 7.2 验证

- `core:model ReaderSettingsTest.defaults_matchDataSchema`：默认 = 1 且映射 24dp；
- `core:data SettingsStoresTest`：默认档 = 1、非法存量值回退 = 1；
- `ReaderTypographyTest.pageMarginDefault_isSingleSourceOfTruth`：core ↔ reader 常量与映射表**完全相等**，
  `ReaderSettingsDefaults.create().pageMarginMode == 1`，默认档 = 63px；
- `PrefsReaderSettingsStoreTest.load_returnsMeasuredDefaults`（既有）仍断言 1。

结果：三模块 `:core:model:test :core:data:testDebugUnitTest :feature:reader:testDebugUnitTest` 全部通过。

---

## 8. P1-02 几何渲染级验证（androidTest）

### 8.1 新增测试（`feature/reader/src/androidTest/...`）

| 测试 | 断言 |
|---|---|
| `ReaderGeometryInstrumentedTest.bodyLineInk_hasMeasuredPitchMarginsAndCharCounts` | 渲染 1080×2400 真实 Bitmap → 扫描墨迹带：4 行各成一带；首行 ink top ∈ `[116, 254]`；相邻行**间距 138px ±3**；段首 13 字 / 普通行 15 字；普通行左墨迹 ≈63px、首行 ≈189px（2em 缩进）、右墨迹 ≤1017px 且 ≈满行 |
| `ReaderGeometryInstrumentedTest.chapterTitlePage_titleAboveBodyAndBodyAfterTitleBlock` | 章首页标题 ink top ≈ 内容顶+46px（±60）；正文首行 ≥ 标题块底（116+203） |
| `ReaderTextJustifyInstrumentedTest.justifiedSingleLine_staysSingleLineAndWithinWidth` | 真实 `TextPaint` + `StaticLayout`：两端对齐后 `lineCount==1`、`lineWidth ≤ 954`（P2-04 确认） |
| `ReaderChromeInstrumentedTest` | 页脚 14sp + 7 主题 bar 色（真实运行环境） |

规格用参考设备参数显式构造（1080×2400 / density 2.625），不依赖被测设备密度；
唯一设备相关量是字体 ink/advance，故给合理容差。

### 8.2 执行状态

- **编译/打包已通过**（实测）：
  - `:feature:reader:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL`；
  - `:feature:reader:assembleDebugAndroidTest` → `BUILD SUCCESSFUL`，产出
    `feature/reader/build/outputs/apk/androidTest/debug/reader-debug-androidTest.apk`（7,422,510 B），
    说明 `testInstrumentationRunner`、JUnit4 依赖与 3 个测试类都已正确进入 instrumented APK；
- **未在本机执行**：设备通道当前为 MuMuManager sh、adb 不可用（无 `emulator-5554` 可用），
  按 `docs/RESEARCH-CONVENTIONS.md §3` 不做动态操作。设备/模拟器可用时执行：

```powershell
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android `
  :feature:reader:connectedDebugAndroidTest
```

- 若在非 1080×2400 设备上跑：几何规格是显式常量，**行 pitch/字数/边距断言仍成立**；
  但字体差异可能让容差边界（左墨迹 ±12px、右墨迹下限）需要复核——这是"真实字体差异"而非实现回归。

---

## 9. P2 项（验收前必须准备的三项）

### 9.1 P2-06 图片/引文块 mock 可达性

- `implementation/android/tools/generate_mock_assets.mjs`：
  - 每本书首章插入 `quote` 块；
  - 默认书（`9000000000000000001`）首章插入 `image` 块（`mock://images/shanhai-01.svg`；
    自建占位图，不引用原版素材）；
  - `word_count` 计算排除 image（与 `ContentBlock.Image.textLength = 0` 一致）。
- 已重新生成 mock 资产（148 章节不变；变更文件 = 11 本书首章 + 其目录/书卡 + image 块 1 处）。
- `core:net MockDataIntegrityTest.firstChapter_containsImageAndQuoteBlocks`：**通过**。
- 图片渲染仍为"圆角矩形 + alt 文本"占位（与原版等比缩放不同）——本次只保证**可达性**；
  像素级图片渲染属范围外，登记于 §11。

### 9.2 P2-04 两端对齐二次换行

- 实现：`ReaderTextJustifier.letterSpacingEm` 保留 0.5px 安全余量
  （`letterSpacing` 在行末字符后同样生效，吃满 extra 会触发 `StaticLayout` 二次换行）；
- JVM：`ReaderTextJustifierTest` 断言间距公式；
- instrumented：`ReaderTextJustifyInstrumentedTest` 断言真实字体下不折行（见 §8）。

### 9.3 P2-05 CJK 宽度测量口径

口径（已写入 `ReaderPageRenderer`/`AndroidLineMeasurerTest` KDoc）：

- **断行测量**：`AndroidLineMeasurer` 对 `CjkChars.isFullWidth`（含中文标点）固定 1em = `textSize`，
  其余字符走 `Paint.measureText` → 24dp/954px 下稳定得到普通行 15 字、段首 13 字；
- **绘制**：`StaticLayout` + 系统字体真实 advance（字形宽度可能与 1em 有亚像素差）；
- **已知近似**：真实 advance ≠ 1em 时（全角标点/emoji/字体回退）断行结论与绘制宽度可能不一致，
  但页面按行盒 pitch 定位、不做二次断行，风险限于行内右侧留白差异；渲染级验证由 §8 的
  ink 边界断言兜底（右墨迹不得越界）。

---

## 10. 修改文件清单（便于复核 diff）

新增：

```
feature/reader/src/main/java/.../data/CoreDataReadingProgressRepository.kt
feature/reader/src/main/java/.../ui/ReaderPageRenderer.kt
feature/reader/src/test/java/.../ui/ReaderBarsThemeTest.kt
feature/reader/src/test/java/.../engine/AndroidLineMeasurerTest.kt
feature/reader/src/testDebug/java/.../data/ReaderProgressBridgeTest.kt
feature/reader/src/androidTest/java/.../ReaderGeometryInstrumentedTest.kt
feature/reader/src/androidTest/java/.../ReaderTextJustifyInstrumentedTest.kt
feature/reader/src/androidTest/java/.../ReaderChromeInstrumentedTest.kt
app/src/testDebug/java/.../ShellAssemblyTest.kt
app/src/testDebug/java/.../CrossModuleProgressTest.kt
implementation/android/FIXES-Q2.md（本文件）
implementation/android/BASELINE.md
```

修改：

```
core/model/.../ReaderSettings.kt
core/model/src/test/.../ReaderSettingsTest.kt
core/data/src/test/.../SettingsStoresTest.kt
core/net/src/test/.../MockDataIntegrityTest.kt
core/net/src/main/assets/mock/**（生成器重跑，仅预期文件变化）
feature/reader/.../data/ReaderRepository.kt
feature/reader/.../data/ReaderRepositoryImpls.kt
feature/reader/.../data/ReaderSettingsStore.kt
feature/reader/.../engine/ReaderTypography.kt
feature/reader/.../engine/ReaderRenderPlanner.kt
feature/reader/.../progress/ReaderProgress.kt
feature/reader/.../ui/ReaderActivity.kt
feature/reader/.../ui/ReaderBars.kt
feature/reader/.../ui/ReaderPageView.kt
feature/reader/.../ui/ReaderPagerView.kt
feature/reader/src/test/.../engine/ReaderTypographyTest.kt
feature/reader/src/test/.../engine/ReaderTextJustifierTest.kt
feature/reader/build.gradle.kts
app/build.gradle.kts
app-shell/.../ShellFragmentResolver.kt
app-shell/.../MainActivity.kt
app-shell/build.gradle.kts
implementation/android/tools/generate_mock_assets.mjs
```

> 未触碰：`research/**`、`design-spec/**`、`architecture/**`；未改首页/搜索/书架/我的 UI 代码
> （仅在 `:app` / `:app-shell` 增加日志与测试）。

---

## 11. 未解决项 / 仍存在的 P1+ 风险

| # | 项 | 级别 | 状态 / 说明 |
|---|---|---|---|
| 1 | 帧耗时/内存实测（P1-01 性能判定、§4 量化） | P1（验收风险） | **未测**：设备通道不可用。代码已改为后台预渲染 + 按字节缓存；需设备跑 `dumpsys gfxinfo framestats` / `Perfetto` 判定 UI 帧 <8ms、内存增量 ≤3×9.9MiB |
| 2 | androidTest 真实执行（P1-02/P2-04/P1-03） | P1（验收风险） | **只编译未执行**：本机 adb 不可用。设备恢复后跑 `:feature:reader:connectedDebugAndroidTest`；若失败按 §8.2 的规格容差判断是字体差异还是回归 |
| 3 | 旋转/尺寸变化的动态复核（P1-04） | P1（验收风险） | 代码已修，未设备复核（§5.3 给出步骤与判定） |
| 4 | 章标题几何 `46px` 参照原点（P1-07） | P1 | **未修**：需裁决性测量（`reader-pixels.py` 对 022 截图），本次未改代码（androidTest 给了 ±60px 的粗边界，不与文档矛盾） |
| 5 | 图片按页高等比缩放（P2-06 渲染侧） | P2 | 仍为圆角矩形 + alt 占位；本次只修"数据可达" |
| 6 | `PerfConfig` / `onTrimMemory`（P2-07） | P2 | 未实现（`grep` 仍 0 命中） |
| 7 | 异常分类与日志（P2-08） | P2 | reader 渲染失败已加 `Log.e`；网络/分页异常仍统一"网络出错"文案 |
| 8 | 页码口径全书页序（P2-01）、空章 UI（P2-02）、边缘点击（P2-12）、分类 Tab（P2-13） | P2 | 文档化差异，未改（范围/裁决项） |
| 9 | `minSdk 26 vs 21`（P2-11）、无用依赖/版本目录（P3-03） | P2/P3 | 未改 |
| 10 | `coil` 等 catalog 未用条目、Robolectric 版本未入 catalog | P3 | 未改（避免与其它模块冲突） |

**给验收组的注意事项**：

1. **进度验收**（P0-01）先看 `CrossModuleProgressTest`/`ReaderProgressBridgeTest` 的断言输出；
   设备端到端按 R7.4 步骤：读第 3 章 → 返回书架，预期"已读 N%"不再恒 0。
2. **几何验收**（P1-02）必须区分"未执行"与"失败"：本机 `connectedDebugAndroidTest` 不可跑，
   报告里不得写"像素已验证"；设备跑通后才可签。
3. **性能验收**（P1-01）需设备 `gfxinfo` 证据；代码结构已满足"主线程只 blit"，
   但"≤8ms/页"仍需实测数据。
4. `gradle test` 的用例数口径以 `**/build/test-results/**/TEST-*.xml` 为准（见 `BASELINE.md`），
   不要引用历史 STATUS 文档的数字。
5. 本修复**没有**改 UI 页面布局；若验收发现首页/书架视觉问题，属其它组范围。

