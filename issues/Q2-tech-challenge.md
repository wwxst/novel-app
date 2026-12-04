# Q2 独立技术质疑：架构裁决与已交付实现

- **任务**：task-17 / P6-Q2
- **负责人**：challenger-tech（独立技术质疑者，不参与实现、不改代码）
- **时间**：2026-11-23 16:35–16:55（Asia/Shanghai；构建与测试时间戳均为本机实测）
- **证据范围**：
  - 代码：`implementation/android/**`（13 模块，排除 `*/build/**`）
  - 文档：`architecture/{options-comparison,ARCHITECTURE,data-schema,reader-engine-design,implementation-plan}.md`、`design-spec/original/{reader-spec.md v2,visual-spec.md}`、`implementation/android/{BUILD-STATUS,WAVE1-STATUS,WAVE1-READER-STATUS,WAVE1-HOME-STATUS,WAVE1-SECONDARY-STATUS}.md`
  - 实测命令：`gradle -p implementation/android test` / `:feature:reader:testDebugUnitTest` 等（见 §10 与 `issues/Q2-tech-recheck.md`）
  - 测试报告：各模块 `build/test-results/**/TEST-*.xml`（读取时间 16:40–16:55）
- **覆盖边界**：只做静态审查 + JVM/Robolectric 单测复跑；**未驱动模拟器**（设备被业务组占用，遵守 `docs/RESEARCH-CONVENTIONS.md §3`）。像素级/帧率/内存结论一律标注为「推断」，并给出设备验证方法，不冒充实测。
- **审查立场**：默认实现有问题，必须给出可复现证据才写「观察」；凡是本报告无法证明的，写进 §9「无法验证清单」。

---

## 0. 结论摘要

### 0.1 问题统计

| 级别 | 数量 | 含义 |
|---|---|---|
| **P0** | 2 | 阻断验收 / 数据错乱，上线前必须修 |
| **P1** | 7 | 与原版或设计文档实质性不符，验收会被看出 |
| **P2** | 14 | 边界/稳定性/可维护性缺陷，风险可量化 |
| **P3** | 8 | 整洁性与轻微视觉偏差 |
| 合计 | **31** | 全部带 `文件:行` 证据 |

### 0.2 五条最重要的判断

1. **「全仓 test 全绿」不是当前事实。** 审查窗口内 3 次全仓构建有 2 次失败（16:39 编译失败、16:40:31 `feature:detail` 2 例测试失败），16:40:55 复跑才绿。13 模块并行未收敛，任何"已验收"结论必须绑定**具体提交 + 冻结窗口**的重跑记录。
2. **阅读进度是两套互不相通的数据。** 阅读器写 SharedPreferences（`reader_progress`），书架/首页读 Room（`core:data ProgressRepository`），应用启动时还起了一个永远拿不到脏数据的 20s 聚合循环。**书架"已读 N%"永远是 0**，这是本仓库当前最确定的功能性缺陷（P0-01）。
3. **「主线程只 blit Bitmap」是假的。** 页渲染（14–15 次 `StaticLayout` 构建 + 约 9.9MB `Bitmap` 分配 + 全章 `renderPages` 规划）发生在 `ReaderPagerView.onDraw` 的调用栈里，即 UI 线程，且与 `ARCHITECTURE.md:227`、`reader-engine-design.md:277/316` 的明文设计相反（P1-01）。
4. **排版几何没有任何"渲染级"证据。** 全仓 **0 个 `androidTest`**，所有分页/几何单测都跑在 `FakeCharWidthMeasurer`（CJK 恒 1em）上，断言的是"常量 == 常量"或"公式 == 自己"。14 行/页、138px pitch、2em 缩进、两端对齐**没有任何一条被真实字体/真实 Canvas 验证过**（P1-02）。
5. **反射装配 + 占位页是"验收误判完成"的主通道。** `MainActivity` 用 `runCatching{Class.forName}` 找 feature Fragment，失败就静默换成写着「:feature:home 尚未装配…」的占位页；而契约测试只断言"类名常量 == 字面量"，**没有任何测试验证类真的存在**（P1-05）。

---

### 0.3 P0 问题详述

#### P0-01 阅读进度双写分裂：reader 写 SharedPreferences，书架/首页读 Room [P0]

- **证据**
  - reader 侧：`feature/reader/.../ui/ReaderActivity.kt:152` `progressRepository = PrefsReadingProgressRepository(this)`；`:307` 读、`:623-625` 写；实现落盘于 `ReaderRepositoryImpls.kt:44-93`，`PREFS_NAME = "reader_progress"`（`:82`），键前缀 `"$bookId:"`（`:50,67`）。
  - 应用侧：`ReplicaApp.kt:102-105` `data.progressRepository.startAutoFlush(data.scope)`（注释："阅读期间由 reader 触发 flushIfDue"）；`core/data/.../api/Repositories.kt:104-136` 的 `ProgressRepository`（`update/flush/flushIfDue/saveNow/lastChapterId/startAutoFlush`）**只有 `:core:data` 自己的测试在调用**（`RepositoriesTest.kt:316-329`）。
  - 读方：`feature/shelf/.../ShelfFragment.kt:383-390` `ShellServices.data?.progressRepository` → Room；显示 `progress.totalChapterProgressRate`。
  - grep 结果：`flushIfDue|startAutoFlush` 在 `feature/**` 中 **0 命中**。
- **问题**：同一次阅读会产生两份互不同步的进度。用户从书架进阅读器读到第 3 章，返回书架仍显示 0%/旧进度；`startAutoFlush` 是**空转的 20s 循环**（永远没有脏数据）。这也解释了为什么 reader 里的 5 处 `TODO(主控)` 至今留着——**依赖已就绪（`:core:data` 三件套已挂到 `ShellServices`），但接线没做**。
- **建议**：`ReaderActivity` 改为通过 `ShellServices.data` 注入 `ProgressRepository`（或由 `:app` 传入），删除 `PrefsReadingProgressRepository`；reader 的 `ReadingProgressSnapshot` 与 `core:model.ReadingProgress` 做单向映射（字段已一一对应，`ReaderRepository.kt:58-61` 自承）。同时补一条跨模块测试：reader 写 → shelf 读到同一进度。
- **验证方法**：见 `Q2-tech-recheck.md R7.1–R7.4`（R7.4 为设备端到端）。

#### P0-02 交付基线不稳定：审查窗口内 `gradle test` 两红一绿 [P0]

- **证据**（命令原始输出见 §10）
  - 16:39 `BUILD FAILED in 17s`：`:feature:search:compileDebugKotlin`、`:feature:home:compileDebugKotlin`（`HomeModels.kt:51:93 Unresolved reference 'it分'`、`PullRefreshLayout.kt:47:64 Unresolved reference 'Gravity'`、`SearchUi.kt:97:38` 等 11 条 `e:` 错误）。
  - 16:40:31 `BUILD FAILED in 4s`：`:feature:detail:testDebugUnitTest FAILED`，`SwipeToReadControllerTest > fast fling completes even below distance threshold` 等 **2 例断言失败**（`16 tests completed, 2 failed`）。
  - 16:40:55 `BUILD SUCCESSFUL in 1s`（前一次失败任务已被并发 agent 重跑通过）。
  - 同期 `feature:shelf/build/test-results/` 下存在 suite 名 `…search.SearchContractsTest` 的 XML 且 **XML 解析失败**（P3-06）。
  - **其它组的交付记录也承认了这段红绿**：`WAVE1-SECONDARY-STATUS.md:34`「`:feature:detail` 的 `SwipeToReadControllerTest` 遗留 XML 有 2 个失败（并行组…）」、`:40`「16:40 之后并行组完成修复」；`WAVE1-HOME-STATUS.md:29-32` 称 `gradle test`「全仓 debug 单测 **221** 个」。
  - **用例数三份文档对不上**：我按 XML 统计（16:40 快照）为 238 条记录 / 去掉 shelf 下 11 条污染记录 = **227**；`WAVE1-HOME-STATUS.md:30` 记 221；`WAVE1-READER-STATUS.md:32` 另记 "reader 54 + core 66"。⇒ 用例总数目前**没有单一权威口径**，这也属于本条。
- **问题**："全仓 200+ 测试全绿 / APK 已构建"这类陈述在本仓库**不可复现**：13 个模块由多个 agent 并发写入，`gradle test` 的结论取决于执行瞬间的代码状态。用这样的基线做验收签字，等于没验收。
- **建议**：验收流程加一道"冻结闸门"：(1) 主控宣布冻结（所有 agent 停写）；(2) 记录 `git status`/文件 mtime 快照；(3) 连续两次 `gradle test` + `assembleDebug` 通过；(4) 把这两次输出（含时间戳）作为验收证据附件。顺带修 P3-06（清理 build 目录、禁止手工拷贝测试报告）。
- **验证方法**：见 `Q2-tech-recheck.md R0、R1.1–R1.4`。

---

## 1. 选型正确性：Kotlin+XML 自绘分页 vs 原版原生引擎+CSS

### 1.1 逐项数值对照（硬编码 vs `design-spec/original/reader-spec.md v2`）

| 规格项 | 原版实测/文档值 | 实现值（`文件:行`） | 判定 |
|---|---|---|---|
| 行 pitch（24dp，小/较小/适中/大） | 113/129/138/153–154 px（spec §7.2） | `ReaderTypography.kt:48` 113/129/138/153 | **一致**（153 落在 152–154 区间） |
| 段间额外 | +41/+49/+50/+63 px（spec §7.2） | `ReaderTypography.kt:51` 41/49/50/63 | 一致 |
| 正文字号 | 24dp = 63px @420dpi（spec §2） | `ReaderTypography.kt:153` `(dp*density).roundToInt()` | 一致 |
| 每行字数 | 普通 15 字 / 段首 13 字（spec §2、§7.1） | 由 CJK=1em 断行隐式得到（`AndroidLineMeasurer.kt:18-23`） | 一致（但见 P1-02：仅假测度验证） |
| 首行缩进 | 2em = 126px（spec §2） | `ReaderTypography.kt:171` `2*fontSizePx` | 一致 |
| 页边距 5 档 | 20/24/28/32dp + 智能=适中（spec §7.3） | `ReaderTypography.kt:62`（0→20,1→24,2→28,3→32,4→24） | **映射一致，但默认值有两套真相（P1-06）** |
| 内容盒 | 954 × 2187px（spec §2.2） | `ReaderTypography.kt:165,168` → 954×2187 ✓（当且有 mode=1 时） | 一致（依赖 mode=1） |
| 顶栏/底栏 | 44.2dp(116px) / 37dp(97px)（spec §1） | `ReaderTypography.kt:39,42` | 一致 |
| 页脚/顶栏字号 | **14sp**（spec v2 §1，像素复算 27/23≈14/12） | `ReaderBars.kt:32,75,76` `context.textView(...,14,...)`（`textSize` 单位=sp） | 一致 |
| 章标题 | 1.47em / bold / 宋体 / 上间距 46px / 距正文 64px（spec §2） | `ReaderTypography.kt:30,33,36`；`ReaderPageView.kt:69-71,102-114` | **数值照抄，但几何未被验证，且 46px 的参照原点在文档里自相矛盾（P1-07）** |
| 章标题→正文 | 标题块 203px（=46+92.6+64） | `ReaderTypography.kt:96-101` | 与 architecture 自洽，与 spec 实测 ink 值不自洽（P1-07） |
| 主题 7 档色值 | `#F6F6F6/#E8E3CE/#E4F0D8/#D8E4F0/#0E0E0E/#1A1A1A/#262626` | `core/ui/.../ReaderTheme.kt:36-114` | 一致（5/6/7 本身是原版"推断值"，双方同样不可验证） |
| 正文/次要文字色 | `#141000` / `#938E7C`（=40% 文字色叠加纸色） | `ReaderTheme.kt` 提供 `text/textSecondary=0x66141000`，**但顶栏/底栏未在启动时应用（P1-03）** | **不一致（启动态硬编码 #666666/#333333）** |
| 页码文案 | `1/8696`（全书页序/全书总页数，spec §1/§5） | `ReaderActivity.kt:638-641` → `章内页/章内页数` | 已文档化差异（`reader-engine-design.md §2.4` 裁决），P2-01 |
| 返回箭头 | 13×26px 图标（spec §1） | `ReaderBars.kt:27` 文本 `"←"` 20sp | 视觉偏差 P3-01 |
| 菜单三格图标 | 24×24dp PNG/vector（spec §3） | `ReaderMenuView.kt:133-135` Unicode `☰ ☾ ⚙` | 视觉偏差 P3-01 |
| 错误页返回 | 24dp 图标 / marginStart 20dp / marginTop 11dp（spec §9.3） | `ReaderStatusOverlay.kt:66-70` 44dp 容器 / marginStart 9dp | 偏差 P3-02 |

**选型判定（观察）**：把"每行字数/每页行数/pitch"这三项做成**可查表的整数几何 + 行盒内垂直居中**，是本项目最正确的技术裁决——它把原版 native 引擎"不可验证的行距映射"（`reader-engine-design.md §2.5` 已证伪线性公式）隔离成常量表，使端到端误差只可能来自"字形"而非"行距"。这一点值得保留，不应在后续重构中被"公式化"。

**但选型的精度承诺没有兑现**：spec 的精度是**像素级**的（138±1、954、63、126），而实现的验证手段只有**算术级**的（见 P1-02）。"能否达成几何精度"目前**无法判定**，只能判定"常量表正确"。

### 1.2 逐条问题

> 说明：每条给出 ID/级别/证据/问题/建议/验证方法。P0/P1 在正文里展开，P2/P3 以表格给齐。

#### P1-01 页渲染在 UI 线程 `onDraw` 内同步完成，违背设计文档 [P1]

- **证据**
  - `feature/reader/.../ui/ReaderActivity.kt:422-434`：`bitmapProvider = { index -> bitmapCache.get(index) ?: renderPageBitmap(index)?.also{...} }`；`renderPageBitmap` 内 `view.bind(...)` + `view.renderToBitmap(width, height)`。
  - `feature/reader/.../ui/ReaderPagerView.kt:105-118`：`onDraw` 中 `val current = provider(currentPage) ?: return`、`val target = ... provider(targetPage)`。
  - `feature/reader/.../ui/ReaderPageView.kt:79-86`：`renderToBitmap` = `Bitmap.createBitmap(1080,2400,ARGB_8888)`（=**9.9 MiB/页**）；`:120-123` + `:160-188`：逐行 `StaticLayout.Builder.obtain(...).build()`，**每行新建一个 StaticLayout**。
  - 设计原文（被违反）：`architecture/ARCHITECTURE.md:227`「页位图缓存 **计算在 Default**…」；`architecture/reader-engine-design.md:277`「每页在分页后**异步**渲染成 Bitmap…不在动画帧里做文本绘制」；`:316`「分页与 Bitmap 渲染在 `Dispatchers.Default`…`ReaderPageView` 只在主线程 `onDraw`」；预算 `:357-358`「页 Bitmap 渲染 ≤8ms/页」。
  - 交付陈述（与代码不符）：`WAVE1-READER-STATUS.md:103`「页在 `Dispatchers.Default` 分页、**主线程只 blit Bitmap**」。
- **问题**：分页确实在 `Dispatchers.Default`（`ReaderActivity.kt:383`），但**渲染没有**。每次翻到新页的首帧都要在 UI 线程做：1 次 9.9MiB 分配 + 14–15 次 StaticLayout 构建（含文字整形）+ 14–15 次 draw + `renderPages` 惰性全章规划（`ReaderPaginator.kt:37-39`）。按设计预算 8ms/页估算，单页至少 3–8 次超时；同时每翻 3 页产生一次 9.9MiB 垃圾（`LruCache` 计数淘汰），GC 抖动直接落在滚动/动画帧上。
- **建议**：把"页 → Bitmap"改为 `Dispatchers.Default` 上的预渲染任务（当前页 ±1 预取），UI 线程只 `drawBitmap`；`ReaderPageView` 改为离屏复用 Canvas；缓存按**字节**（`LruCache<String, Bitmap>` + `sizeOf`）而非页数计。渲染失败/未就绪时必须画"纸色 + loading"，不能像 `ReaderPagerView.kt:107-108` 那样 `return`（黑屏）。
- **验证方法**：
  1. 静态：`grep -n "renderToBitmap\|bitmapProvider" feature/reader/src/main/java/.../ui/*.kt`，确认调用链只经过 `onDraw`。
  2. 动态（需设备）：`adb shell am start -n com.example.novelreplica/.feature.reader.ui.ReaderActivity`，用 `adb shell dumpsys gfxinfo com.example.novelreplica framestats` 抓 20 次翻页，统计 >16.7ms 帧占比；或 Perfetto 抓 `Choreographer#doFrame` + `Bitmap.createBitmap`/`StaticLayout` 调用栈。退出条件：页 Bitmap 渲染在 `RenderThread`/后台线程，且 UI 线程单帧 <8ms。

#### P1-02 几何规格无渲染级验证：0 个 androidTest、全部假测度、含同义反复断言 [P1]

- **证据**
  - `Get-ChildItem -Path implementation/android -Recurse -Directory -Filter androidTest` → **无输出**（全仓无 instrumented 测试目录）。
  - `feature/reader/src/test/.../ReaderTestFixtures.kt:16-19,35-37`：所有分页测试用 `FakeCharWidthMeasurer`（CJK=1em、拉丁=0.5em），**从不接触真实 `Paint`/字体**。
  - `feature/reader/src/test/.../ReaderTypographyTest.kt:36-41`：
    ```kotlin
    assertEquals(115, ReaderTypography.linePitchPx(20, 1, 2.625f))
    assertEquals(184, ReaderTypography.linePitchPx(32, 1, 2.625f))
    assertEquals(115, ReaderTypography.linePitchPx(32, 1, 2.625f) * 20 / 32 + 0)   // ← 同义反复
    ```
    最后一行是 `184*20/32==115` 的恒等式，**不验证任何规格**。
  - `architecture/ARCHITECTURE.md:238` 要求「androidTest 只覆盖阅读器渲染（`StaticLayout`/字体度量需要真实 Android 运行时）」——该要求 **0 实现**。
  - `WAVE1-READER-STATUS.md:192` 自承「几何像素断言…真实 Paint 几何留 T17/T19 的 androidTest」，但 T17/T19 不在本交付内。
- **问题**：T13 的"几何精度"验收（14 行/页、138 pitch、2em、两端对齐、标题位置）目前**只被"常量表自洽"证明**。常量表与 spec 一致 ≠ 渲染结果与 spec 一致：`StaticLayout` 重建、`letterSpacing` 补白、字体 advance、`getLineBaseline` 平移中的任何一个环节都可能让实际 ink 位置偏离 10–50px，而现有测试**一条都抓不到**。
- **建议**：新增 `feature/reader/src/androidTest`（Robolectric 不可靠，按 ARCHITECTURE 用 instrumented）：把 `ReaderPageView` 渲染到 1080×2400 Bitmap，用 `research/reverse-engineering/reader-pixels.py` 同款算法（背景色众数 + 行带检测）断言：首行 ink top、行 pitch、左/右 ink 边界、每行字数、页脚 14sp ink 高。先做 24dp/适中/米黄 1 组，再做 20/32dp × 4 档行距抽 6 组（`reader-engine-design.md §2.5` 明确要求）。
- **验证方法**：`adb -s emulator-5554 shell am instrument -w ...` 或直接跑 `gradle -p implementation/android connectedDebugAndroidTest`（需设备锁）。

#### P1-03 顶栏/底栏文字色启动时不应用主题（硬编码 #666666/#333333） [P1]

- **证据**：`feature/reader/.../ui/ReaderBars.kt:27`（返回 `0xFF333333`）、`:32`（标题 `0xFF666666`）、`:75`、`:76`（页码/时间 `0xFF666666`）；主题应用入口只有 `applyTheme(palette)`（`:57-60`、`:120-124`），而 `applyPalette()` 只在 `updateSettings` 里 `themeId` 变化时（`ReaderActivity.kt:524-526`）和 `applySystemTheme()`（`:569`）被调用。`buildContentView()`（`:179-211`）**不调用** `applyPalette`。
- **问题**：spec §1/§7.5 要求顶栏/页码为"次要文字色 = `#66141000` 叠加纸色 = `#938E7C`"（米黄）。实际首屏是 `#666666`/`#333333`，**且夜间主题 5/6/7 启动时也是浅灰**。只有用户手动切一次主题才会变对。验收截图（首屏）必然对不上。
- **建议**：`buildContentView()` 末尾调用 `applyPalette()`（或 bars 构造时接收 palette），并删除硬编码色；补一条 Robolectric 断言：默认主题下 `titleView.currentTextColor == palette.textSecondary`。
- **验证方法**：`grep -n "0xFF333333\|0xFF666666" feature/reader/src/main/java/.../ui/ReaderBars.kt`；设备截图取顶栏文字像素，与 `#938E7C` 比对（`reader-spec.md §1` 的复算方法）。

#### P1-04 旋转/尺寸变化不重排，且缓存的是整屏 Bitmap [P1]

- **证据**：`feature/reader/src/main/AndroidManifest.xml:14` `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"`；`ReaderActivity.kt` 全文无 `onConfigurationChanged`；`currentSpec()`（`:713-718`）只在加载/重排时调用；`renderPageBitmap`（`:426-434`）用**当时的** `root.width/height` 造整屏 Bitmap；`ReaderPagerView.onDraw`（`:120`）直接 `drawBitmap(current,0,0,null)`。
- **问题**：声明 `configChanges` 后 Activity **不会重建**，于是旋转后：分页几何仍是旧宽高、页 Bitmap 仍是旧尺寸、`ReaderPagerView` 按新尺寸画旧图 → 横屏出现大面积未绘制区域（该 View 无背景色）+ 文字被裁切。原版阅读器至少会重排（`reader-engine-design.md §3.2` 把"屏幕旋转"列为重排触发条件）。
- **建议**：实现 `onConfigurationChanged` → 重算 `currentSpec()` → 取消/重跑分页 → `bitmapCache.evictAll()` + `pager.refresh()`；或用 `onSizeChanged` 检测视口变化。另建议锁定竖屏（若产品如此要求），避免假支持。
- **验证方法**：`adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1`（或 `adb shell wm size 2400x1080`）后截图对比；检查 `dumpsys activity ... ReaderActivity` 是否重建。

#### P1-05 反射装配的沉默降级 + 契约测试不同义 [P1]

- **证据**
  - `app-shell/.../ShellFragmentResolver.kt:37-46`：`fragmentClassNames(tab).forEach { runCatching { Class.forName(...).getDeclaredConstructor().newInstance() }.getOrNull() }` → 失败/构造抛异常一律静默返回 null。
  - `app-shell/.../MainActivity.kt:145-154`：null 时换成 `PlaceholderFragment`；占位文案见 `app-shell/src/main/res/values/strings.xml:16-19`（「:feature:home 尚未装配；装配后将…」「分类页为范围裁剪后的 Tab；C 组未采集原版分类页」）——**工程内部用语直接展示给用户**。
  - `app-shell/.../nav/ReplicaNavigator.kt:153-157`：Activity 同样 `runCatching{Class.forName(...)}.getOrNull()`，失败即静默无跳转。
  - 测试反证：`app-shell/src/test/.../ShellContractTest.kt:110-123` 只 `assertEquals("com.…ui.ReaderActivity", ActivityNames.READER)`（常量 vs 字面量）；`ShellFragmentResolverTest`（同文件 `:192-207`）只断言 `fragmentClassNames(tab)` 的字面量列表，`:206` 的 `assertNotNull(...firstOrNull())` 断言的是"字符串列表非空"，不是"类存在"。
  - 更糟：`ShellContractTest.kt:209-212` 唯一一处调用 `resolve()` 的测试是 `assertNull(ShellFragmentResolver.resolve(ShellTab.HOME, classLoader = null))`，测试名 `unresolvable class returns null instead of crashing` —— **把"解析失败静默返回 null"写成受测的期望行为**。全仓**没有任何**测试断言 `resolve(tab) != null` 或 `ActivityNames.resolve(READER) != null`。
- **问题**：FQN 打错、模块未被 `:app` 依赖、Fragment 构造函数抛异常——这三种情况都会"构建绿、测试绿、运行显示占位页"，而占位页看起来像"尚未装配的预期状态"。这是**验收误判完成的最短路径**。当前 `feature:home` 正在改写（16:39 编译失败），`CategoryFragment` 亦为新增类，风险不是假设。
- **建议**：(1) 反射失败必须"响亮"：`Log.e` + 占位页顶部一行红字 `RESOLVE FAILED: <FQN>`（debug 构建）或直接 crash（验收构建）；(2) 增加 `ShellFragmentResolverTest.resolve_realFragments_areLoadable`（在 `:app` 的 `testDebug` 或 androidTest 中，用真实 classpath 断言 4 个 tab 全部 resolve 成功）；(3) 占位文案移出用户可见层。
- **验证方法**：`grep -rn "Class.forName" implementation/android --include=*.kt`；在 `:app` 加一个临时 `@Test` 调 `ShellFragmentResolver.resolve(ShellTab.HOME)` 断言非 null（当前会失败/或依赖 classpath），观察是否绿。

#### P1-06 页边距默认值两套真相（0 vs 1），内容盒会在 954/974 之间无声漂移 [P1]

- **证据**
  - `core/model/.../ReaderSettings.kt:48` `DEFAULT_PAGE_MARGIN_MODE: Int = 0`，而 `:64` `PAGE_MARGIN_INK_DP = mapOf(0 to 20, 1 to 24, …)`；同文件 `:9` 的注释却写「默认 0（实测 20/24/28/32dp，智能匹配按适中）」+`"UI 实测选中'适中'=24dp 墨迹边距"`——**同一段注释自相矛盾**。
  - `feature/reader/.../data/ReaderSettingsStore.kt:25-26`：注释已承认冲突，`ReaderSettingsDefaults` 改用 `ReaderTypography.DEFAULT_PAGE_MARGIN_MODE = 1`（`ReaderTypography.kt:65`）。
  - `core/data/.../repo/DefaultReaderSettingsStore.kt:53` `val defaults = ReaderSettings()` → 走 core:model 的 0（20dp）。
  - 两个 store 写的是**同一个** SharedPreferences 文件（`DataKeys.PREFS_READER_SETTINGS="reader_settings"`，`core/data/.../KvStore.kt:47` 与 `ReaderSettingsStore.kt:107`），键名也相同 → 谁后写谁生效，但**缺省值不同**。
- **问题**：运行时 reader 用 24dp（954px 内容盒，与 spec 一致），但 `:core:data` 的同一语义 store 缺省 20dp（974px）。`WAVE1-READER-STATUS.md §8-3` 把它记为"待主控裁决"，**至今未裁决**；一旦上层把 reader 换成 `ShellServices.readerSettings`（`ShellServices.kt:53`），几何精度会静默从 954 变成 974，而所有单测仍绿。
- **建议**：唯一真相源——把 `DEFAULT_PAGE_MARGIN_MODE` 改成 1、删除 `ReaderTypography.PAGE_MARGIN_DP` 或反之，并加一条跨模块测试（`:core:data` 与 `:feature:reader` 两处缺省必须相等）。`core:model/.../ReaderSettingsTest.kt` 目前只测校验函数，应加"默认边距档 == 1"。
- **验证方法**：`grep -rn "DEFAULT_PAGE_MARGIN_MODE" implementation/android --include=*.kt`；`grep -rn "pageMarginMode = " core/data/src/test core/model/src/test`。

#### P1-07 章标题几何未被验证，且 `margin:46px` 的参照原点在文档里自相矛盾 [P1]

- **证据**
  - 实现：`ReaderTypography.kt:96-101` 标题块高 = `46px + 1.47*fontSizePx + 64px`（24dp → 203px）；`ReaderPageView.kt:104` 标题基线 = `contentTop + titleMarginTopPx - fm.ascent`（把**字号**1.47em 当"行盒"的整体高度用）；正文首行 `topPx = 203`（`ReaderRenderPlanner.kt:87`）。
  - spec 实测（`reader-spec.md §2`）：「章标题上间距 46 px(内容区顶起算)」「章标题→正文首段：正文首行 ink 339，标题 ink 底 213」；`§7.1` 内容盒顶 = 115px。
  - 用 spec 的数反推：标题 ink 底 213（绝对 y）、内容顶 115.5 → 标题 ink 底距内容顶 = 97.5px；而 CSS `margin-top:46px` + 1.47em 行盒若为 ~130–140px，则 ink 底应在 46+~130=176px 以上 → **与 213 差 ~40px**；反过来若按 46px 起算，ink top 应为 161.5，实测却是 213−67=146（**低于** margin 起点，物理上不可能）。⇒ 文档里 `46px` 的参照原点/缩放比不确定，`203px` 是**在矛盾数据上做的选择**。
- **问题**：章首页的标题/正文垂直位置是读者第一眼能看出的视觉差异（±40px ≈ 半个行高）。当前无任何像素验证（P1-02），也无文档能自证 203px 正确。**这是"手术方案能否达成原版效果"的核心未决点**，不应以"✅"记入 `WAVE1-READER-STATUS.md:83`。
- **建议**：不做代码改动，先做**裁决性测量**：在设备上截 022 同款章首页，用 `reader-pixels.py` 量出（a）标题 ink top/bottom、（b）正文首行 ink top，与实现的预测值（contentTop+46−ascent、203+pitch/2…）逐项对比；若差 >8px，再决定是"1.47em 当行盒"还是"1.47em×自然行高 1.5 当行盒"。测量脚本与阈值写进 `reader-engine-design.md §2.5` 风险表。
- **验证方法**：`python research/reverse-engineering/reader-pixels.py`（对 022 与自建截图各跑一次，输出行带/ink 边界）；预期输出见 §9。

#### P2/P3 问题表

| ID | 级别 | 证据（文件:行） | 问题 | 建议 | 验证方法 |
|---|---|---|---|---|---|
| P2-01 | P2 | `reader-spec.md:37,216`；`ReaderActivity.kt:638-641`；`reader-engine-design.md:121-128` | 底栏页码口径改为"章内页/章内页数"，原版为"全书页序/全书总页数（1/8696）"；已裁决但**未进入任何"与原版差异清单"的验收检查项**，验收人若拿 022 截图比对必然判为不符 | 在验收清单显式登记为差异项；若要回原版口径，需 `book_page_index` 后台预分页（XL） | `grep -n "pageCount" feature/reader/.../ReaderActivity.kt`；设备截图看底栏文案 |
| P2-02 | P2 | `ReaderActivity.kt:638-641`（`"1/0"`）、`ReaderPagerView.kt:107-108`（bitmap null 直接 return 黑屏）、`ReaderPaginator.kt:43` | 空章/零页章（`blocks` 为空且标题为空）无兜底：显示 `1/0`、正文空白、无"本章暂无内容"提示；单测只覆盖 `restorePage` 返回 0（`ReaderReflowPositionTest.kt:106-118`） | 空章显示空态文案 + 禁用翻页；`updateChrome` 对 `pageCount==0` 显示 `-`/空 | 构造 `ChapterContent(blocks=emptyList(), title="")` 走 `commitPage`（Robolectric 或临时 debug 入口） |
| P2-03 | P2 | `ReaderActivity.kt:619-625,680-695,697-704` | 进度 flush 与 `scope.cancel()` 竞态：`saveSnapshot` 用 `scope.launch(Dispatchers.IO)`，`onDestroy` 立即 `scope.cancel()`；而 `takePending()` 已把内存快照清空 → 排队中的写入被取消即**永久丢失** | flush 用 `NonCancellable` 或独立 application scope；或直接 `prefs.edit().commit()`（同步） | 快速点返回/旋转，抓 `dumpsys` 或调试日志看是否调用了 save；或对 `ProgressAutoSaver.takePending` 加断言 |
| P2-04 | P2 | `ReaderTextJustifier.kt:180-192`；`ReaderPageView.kt:170-180` | 两端对齐用 `Paint.letterSpacing` 均摊差量，但 `letterSpacing` 在**末字后**也加间距，总宽≈availableWidth，浮点取整可能 > `StaticLayout` 的 width → 触发内部换行；代码只按 `getLineBaseline(0)` 平移，第二行会画到下一行基线区域（文字重叠） | 改为按 `(charCount-1)` 个间隔分摊，或复制 paint 减去末字间距；或直接按 `availableWidth` 用 `drawText` 逐 run 补白 | 写一条 instrumented 测试：`letterSpacing` 后 `StaticLayout.getLineCount()==1` 且 `getLineWidth(0) <= availableWidth` |
| P2-05 | P2 | `AndroidLineMeasurer.kt:18-23`；`ReaderFonts.kt:36-42` | 分页按"CJK 恒 1em"测量，绘制用 `StaticLayout` + 系统字体的真实 advance（楷体映射 serif）；一旦真实 advance ≠ 1em（全角标点/字体回退/emoji），断行结论与绘制宽度不一致 → 溢出或空半行 | 分页测量改用与绘制同一套 `Paint` + `StaticLayout` 断行（或对 `measureText` 结果做归一化校正） | 在 instrumented 测试里对同一段文本比较"断行器行宽"与"`Paint.measureText(line)`"，偏差应 <1px |
| P2-06 | P2 | mock 数据 `core/net/src/main/assets/mock/chapters/**`（grep `"image"` = 0 命中）；`ReaderPageView.kt:190-214` | 图片页/引文样式**没有任何 mock 数据可触发**，真机上永远走不到；图片实现是"圆角矩形 + alt 文本"占位，与原版"图片按页高等比缩放"（`reader-engine-design.md §2.3-4`）完全不同 | 补 1 个含 `image`/`quote` 块的 mock 章节并在目录中可达；图片实现按 `§2.3-4` 做等比缩放 | `grep -rn '"type": "image"' core/net/src/main/assets`（现应为 0）；补数据后跑阅读器看渲染 |
| P2-07 | P2 | `ReaderActivity.kt:739-740`（`BITMAP_CACHE_SIZE=3`）；全仓 `grep PerfConfig\|onTrimMemory` = **0 命中**；`implementation-plan.md:266`、`reader-engine-design.md:309-310` | 集中降级开关（`PerfConfig`）与 `onTrimMemory` 清理都未实现；3×9.9MB 的页缓存进入后台不解 | 新增 `PerfConfig`（缓存页数/预取/预渲染开关），`onTrimMemory` 按等级 `evictAll`/减半 | `grep -rn "onTrimMemory" implementation/android --include=*.kt`（0）；`adb shell dumpsys meminfo` 前后台切换观察 |
| P2-08 | P2 | `ReaderActivity.kt:323,366,507`（catch Exception）；模块内 `android.util.Log` **0 处**；`:720-723` | 所有异常（含分页/排版异常、`require` 失败）都显示「网络出错，请点击重试」，且无任何日志 → 真实缺陷被伪装成可重试的网络问题，现场不可诊断 | 按异常类型分流（`ApiException`→网络文案；其余→通用错误 + `Log.e` + 上报）；至少加 `Log.e(TAG, ..., e)` | `grep -rn "catch (e: Exception)" feature/reader/src/main`；断网/构造坏数据复现 |
| P2-09 | P2 | `WAVE1-READER-STATUS.md:142` vs `ReaderTypographyTest.kt:36-41`；`reader-engine-design.md:158` | 交付陈述称"单测覆盖 20/28/32dp"，实际 28dp 无 pitch 断言；design 要求"3 字号 × 4 档行距抽 6 组交叉实测"，**0 组**；字号极值 13/44、边距极值 20/32dp 无分页用例 | 补参数化测试：`fontSize ∈ {13,20,24,32,44} × mode ∈ {-1,0,1,2}` 断言 pitch/gap 与"实测表线性缩放"一致（先承认这是近似，误差阈值 ±2px 显式写入） | `grep -n "28" feature/reader/src/test/.../ReaderTypographyTest.kt`（无 pitch 断言） |
| P2-10 | P2 | `PageComposerTest.kt:35-43`（断言满页 **15** 行并命名为 `at24dpMediumSpacing`）；`ReaderPaginatorTest.kt:53-57`（`12..15` 区间） | spec §2.2/§7.1 实测满行页 **14** 行；测试把 15 行写成"24dp/适中"的验收断言，且真实章节用例的区间宽到无法发现行数回归 | 用 spec 的实测行首序列（154,292,434,621,…）构造"恰好 14 行"的样例，断言每页 14 行 + pitch 序列 | 用 1 个 3 段距/页的固定文本，断言 `usedHeightPx ∈ (2130,2190)` 且 `lines.size==14` |
| P2-11 | P2 | `implementation/android/build.gradle.kts:13` `minSdk=26`；`ARCHITECTURE.md:19`；`options-comparison.md:136` | 原版 minSdk 21，复刻 26 → 放弃 Android 5.0–7.1（API 21–25）；文档把"API 26+ 才能稳定做 CJK 两端对齐"写成**待 H 组结论**，未见结论 | 给出明确取舍记录（覆盖率数据）或降到 23/21 + 降级方案（无 `letterSpacing` 时不做两端对齐） | `grep -n "minSdk" implementation/android/build.gradle.kts`；查 `reports/environment-baseline.md` 是否有覆盖率结论 |
| P2-12 | P2 | `ReaderPagerView.kt:456-458`（`EDGE_TAP_FRACTION=0.28f`）；`WAVE1-READER-STATUS.md:135` | 左右边缘 28% 点击翻页，原版实测"左右点击不翻页" → **交互与原版相反**，且未进入验收差异清单 | 验收前二选一：关掉命中区（`0f`）或产品明确背书 | `grep -n "EDGE_TAP_FRACTION" feature/reader/src/main/java/.../ReaderPagerView.kt` |
| P2-13 | P2 | `app-shell/src/main/res/values/strings.xml:10-13`；`visual-spec.md:172`（实测四 Tab = 书城/短剧/书架/我的） | 底部 Tab 由「书城/短剧/书架/我的」改为「书城/分类/书架/我的」，且分类页为占位（`strings.xml:17` 自承未采集原版） → 信息架构与验收截图不一致 | 明确 IA 裁决：要么补短剧 Tab（范围外则隐藏），要么在验收差异清单登记；分类页不应以占位形态出现在主 Tab | `grep -n "shell_tab_" app-shell/src/main/res/values/strings.xml`；设备截图比对 010 |
| P2-14 | P2 | `ReaderActivity.kt:662-667,112-124` | 阅读期间常驻两个 `postDelayed` 循环（600ms 进度 tick、30s 时钟 tick），`onResume` 无期限重复投递 → 每 0.6s 主线程唤醒，影响待机功耗/后台电量 | 改为 `Choreographer` 无关的 `WorkManager`/`AlarmManager` 无关方案：仅在有待保存快照时 post；时钟用 `ViewTreeObserver`+分钟对齐 | `adb shell dumpsys batterystats` 对比；或 `adb shell top` 观察 |
| P3-01 | P3 | `ReaderMenuView.kt:133-135`；`ReaderCatalogSheet.kt:160`；`ReaderBars.kt:27` | 图标用 Unicode 字形（`☰ ☾ ⚙ ● ← ×`）代替原版 24dp 图标 → 不同 ROM/字体下字形、宽度、基线都不同，视觉不可控 | 用 `VectorDrawable` 复刻 24dp 图标（`research/apk-analysis/decoded/res/drawable` 已有原图可参考） | 截图对比 023/024 |
| P3-02 | P3 | `ReaderStatusOverlay.kt:66-70` vs `reader-spec.md:318` | 错误页返回按钮容器 44dp / `marginStart=9dp`，spec 为 24dp 图标 / `marginStart=20dp` / `marginTop=11dp` | 按 spec 改：容器 24dp、`marginStart=20dp`（保持 >44dp 的点击热区可用 `TouchDelegate`） | 像素量取错误页返回位置 |
| P3-03 | P3 | `feature/reader/build.gradle.kts:33,34`（`:feature:detail`、`:app-shell`）但 `grep -n "import com.example.novelreplica.shell\|feature.detail" feature/reader/src` = **0 命中**；`libs.versions.toml:16` coil 全仓未用 | 无用的模块依赖（且 `feature → feature`、`feature → app-shell` 是方向性架构风险），version catalog 有未使用条目 | 删除未用依赖；若书封页要复用 `:feature:detail`，先定接口再引依赖 | `gradle -p implementation/android :feature:reader:dependencies --configuration debugCompileClasspath` |
| P3-04 | P3 | `ReaderPagerView.kt:205-213` | 翻页动画每帧 `new LinearGradient(...)`（`onDraw` 内） | 复用/预建 shader，或在 `updateDrag` 里更新 | `dumpsys gfxinfo` 看动画帧分配 |
| P3-05 | P3 | `ReaderActivity.kt:595` | 目录"读到 X%" = `(pageIndex+1)*100/pageCount`（整除截断、按页而非按章内字符进度）；章末页显示 100% 但并未读完 | 用 `PositionRestorer` 的 `charOffsetInChapter / 本章字数` 计算 | 打开目录看当前章百分比与阅读位置是否一致 |
| P3-06 | P3 | `feature/shelf/build/test-results/testDebugUnitTest/` 下存在 suite=`…search.SearchContractsTest` 的 XML，且该 XML 解析失败（`[xml]` 报「…ShelfContractsTest 是一个意外标记」） | 测试产物被污染/拷贝过，`test-results` 目录不可作为"谁跑了什么"的可信证据 | 清理 `build/` 后重跑；CI 中禁止手工拷贝测试报告 | `Get-ChildItem -Recurse -Filter 'TEST-*.xml' \| % { [xml](Get-Content $_) }` 会抛错 → 修好前 §0.1 的计数都带噪声 |
| P3-07 | P3 | `ReplicaApp.kt:64-67`（`ReplicaData.mockApi`，场景读 `app_settings`）vs `ReaderActivity.kt:146-151`（`AssetMockApi`，场景读 intent） | 同进程两套 mock 场景开关：切"我的-设置"里的 mock 场景对阅读器无效，验收时容易误判 | 阅读器改为复用 `ShellServices.data`（同时解决 P0-01 的装配问题） | `grep -rn "AssetMockApi(" implementation/android --include=*.kt`（2 处） |
| P3-08 | P3 | `ReaderSettingsStore.kt:86-104` | 每次设置变更全量写 15 个键（`apply()`，主线程）；连点 A+ 会高频触发 | 只 `put` 变更的键，或合并到一次写 | `adb shell dumpsys meminfo`/StrictMode |

---

## 2. 分页与重排：代码走查结论

### 2.1 哪些做对了（观察）

- 严格按行断页，段落可跨页；页首不加段间距（`PageComposer.kt:108-112,88-96`），规则与 `reader-engine-design.md §2.3` 一致。
- 章标题独占新页（`PageComposer.kt:75-82`），内嵌 `Title` 块不重复合成（`ReaderPaginator.kt:122-138`），图片 `break-before/after` 独占页（`PageComposer.kt:60-73`）。
- 提供 `isActive` 取消探针，在块/行循环内抛 `CancellationException`（`PageComposer.kt:58,86`），配合 Activity `loadJob.cancel()` 可打断长时间分页。
- 页锚点齐全（`blockIndex + charStart/charEnd + lineIndexInBlock`，`PaginationTypes.kt:10-19`），支持"字符锚点优先、行偏移兜底"的重排恢复（`ReaderProgress.kt:54-58`），与 `reader-engine-design.md §4` 一致。
- **页容量与实测几何自洽**（这点容易被误判为 bug，特此澄清）：`2187/138 = 15.85` → 15 行可容纳；spec 实测满页 14 行是"该页含 3 个段距（3×50）"的**构成产物**，不是硬上限。实现的 15 行容量与实测几何不冲突。

### 2.2 未覆盖边界矩阵（★ = 有测试；空白/☆ = 无测试或只有间接覆盖）

| 边界 | 分页引擎（JVM） | 渲染/UI（需设备） | 证据/说明 |
|---|---|---|---|
| 超长段（单段跨 ≥3 页） | ★ 部分（`PageComposerTest.kt:35-43` 30 行=2 页；`CjkTextBreakerTest` 40 字） | 无 | 无 100+ 行单段的翻页锚点用例 |
| 空章（blocks 空 + title 空） | ★（`ReaderReflowPositionTest.kt:106-118`） | **无**（UI 会显示 `1/0` + 空白，P2-02） | |
| 图片页 | ★ 引擎（`ReaderPaginatorTest.kt:74-88`、`PageComposerTest.kt:116-130`） | **无数据/无渲染测试**（mock 无 image 块，P2-06） | |
| 字号极值 13dp / 44dp | **无** | 无 | `ReaderTypographyTest` 只测 24/20/32 |
| 行距极值 −1/2 × 字号交叉 | **无**（只测 24dp × 4 档） | 无 | design 要求 6 组交叉实测，0 组（P2-09） |
| 页边距极值 20/32dp | **无**（只测 dp 映射，`ReaderTypographyTest.kt:44-54`） | 无 | |
| CJK+ASCII 混排 | ★（`CjkTextBreakerTest.kt:69-98`，含超长西文词硬拆） | 无（绘制侧 `letterSpacing` 对 ASCII 的影响未测） | |
| 标点避头尾 | ★ 单个禁则字符（`CjkTextBreakerTest.kt:45-62`） | 无 | **未覆盖**：连续禁则（`"。"` 连串）、"整行禁则字符"兜底分支（`CjkTextBreaker.kt:111-115` 无测试）、西文词后接禁则 |
| 页边界从段中间开始 | ★（`PageComposerTest.kt:143-149` 锚点=225） | 无 | 页首行不再加缩进（正确） |
| 跨章翻页（末页→下章首页 / 首页→上章末页） | ★（`ReaderPaginatorTest.kt:115-128`） | 无（真机跨章加载路径未测） | |
| 标题块 + 图片块相邻 | **无** | 无 | 会生成"只有标题的空页"（`PageComposer.kt:75-82` 后跟图片 flush），语义上可接受但无人验证 |
| 重排后锚点保持 | ★（`ReaderReflowPositionTest.kt` 7 例） | 无（真机重排 + Bitmap 失效路径未测） | 用例断言"目标页包含锚点字符"，符合 design 不变式 |

**判定（观察）**：分页引擎的边界覆盖在**纯逻辑层**算中等偏上（超长段/空章/图片/混排/避头尾/跨章都有）；缺口集中在**极端参数组合**（字号/行距/边距极值）和**所有渲染/UI 层**，而后者正是"几何精度"验收所在层。

---

## 3. 状态管理

1. **进程死亡恢复**：只依赖 `PrefsReadingProgressRepository`（`ReaderActivity.kt:152,307-318`）。design `reader-engine-design.md §3.1` 的三级链（DB → `key_last_chapter_id_list` → 书架首本）被简化为"SP 单级"，且没有 `lastChapterId` 快路径。**判定：可接受的范围裁剪，但必须登记为差异**；风险是与 `:core:data` 已有的 `ProgressRepository.lastChapterId()`（`Repositories.kt:104-136`，方法见 `:131,133`）重复建设。
2. **ViewPager 与阅读器状态共存**：本项目**未使用 ViewPager2**（`ReaderPagerView` 是自绘 View，`grep ViewPager2` 只命中 `feature:home/RankCardView`）。任务书里"ViewPager 与阅读器状态共存"的前提不成立——**这是对审查项本身的纠正**。真正共存的是自绘 Pager 的 `currentPage` 与 Activity 的 `currentPageIndex`（`ReaderPagerView.kt:56` vs `ReaderActivity.kt:108`），二者靠 `setPage/onPageChanged/commitTurn` 同步，存在 `pager.setPage()` 与 `commitPage()` 双路径，当前未发现漂移，但缺少断言（P3，可忽略）。
3. **防抖保存丢帧**：`ProgressAutoSaver` 800ms 防抖 + 600ms tick 轮询（`ReaderProgress.kt:69-105`；`ReaderActivity.kt:112-117`）→ 实际落盘延迟 800–1400ms；叠加 P2-03 的取消竞态，快速退出有丢进度风险。**判定：设计可用，实现有竞态**。
4. **主题切换重排**：正确——`themeId` 不进 `layoutFingerprint`（`ReaderTypography.kt:138-139,187-195`），换主题只 `evictAll` + `refresh`（`ReaderActivity.kt:533-546`），与 spec 实测"换主题不重排"一致。**但在夜间主题下首屏顶栏/底栏颜色错误（P1-03）**。
5. **Mock 场景切换污染真实数据**：阅读器内 `scenarioProvider` 只读 intent（`ReaderActivity.kt:149`），不写库；`PrefsReadingProgressRepository` 按 `bookId:` 前缀分键（`ReaderRepositoryImpls.kt:50,67`）→ **不会**污染真实书进度。**判定：安全**。但两套 mock 装配本身是问题（P3-07）。

---

## 4. 性能隐患（含量化与验证方法）

| 隐患 | 量化（推断） | 证据 | 验证方法 |
|---|---|---|---|
| 页渲染在 UI 线程 | 单页：9.9 MiB 分配 + 14–15 次 `StaticLayout`；按 design 预算 ≤8ms/页，实测大概率 20–40ms（首帧掉 1–2 帧） | P1-01 | `dumpsys gfxinfo framestats` / Perfetto |
| 页 Bitmap 缓存 3×9.9MB | 常驻 ~29.7MiB + 动画期临时 2 张；ARCHITECTURE 计划 8 页 → 内存上限 79MiB（**实现取 3 是被迫的**，反而印证设计预算 40MB 站不住） | `ReaderActivity.kt:739-740`；`ARCHITECTURE.md:227`（8 页）；`reader-engine-design.md:361`（≤40MB） | `adb shell dumpsys meminfo com.example.novelreplica` 前后对比 |
| 分页在 Default 但**无 `Mutex` 串行化** | 快速改字号可并发 2 个 `paginate`（旧 job cancel 未必立刻停），CPU 峰值翻倍 | `ReaderActivity.kt:499`（`withContext(Default)`）；`reader-engine-design.md:316` 要求串行化 | 连点 A+ 10 次，观察 CPU/帧率 |
| `renderPages` 惰性全章规划 | 首次绘制时一次性为全章 ~15 页算 `RenderLine`（含每行 `substring` + `lastLineIndex` 线性扫描 = O(lines×blocks)） | `ReaderPaginator.kt:37-39`；`ReaderRenderPlanner.kt:106-111,141-142` | 临时在 `plan()` 打点计时（或 `Debug.startMethodTracing`） |
| Room 主线程 | **无问题**：DAO 全部 `suspend`/`Flow`（`Daos.kt` 全文） | — | `StrictMode` 冒烟即可确认 |
| 启动初始化顺序 | `ReplicaApp.onCreate` 同步 `ReplicaData(...)`（Room 打开 + KV 读）→ 冷启动主线程有磁盘 I/O；`BootGate` 弹窗另加一层 | `ReplicaApp.kt:43-47,64`；`BootGate.kt` | `adb shell am start -W` 冷启动耗时 + StrictMode 告警 |
| 进度 tick 常驻 | 600ms 唤醒 × 阅读时长 | P2-14 | `batterystats` |

**性能结论（推断）**：当前设计的"分页离线程、绘制在主线程、BitMap 全屏缓存"三件套，在 1080×2400@420dpi 参考机上**大概率不满足 design 自定的 ≤8ms/页**；`PerfConfig` 与 `onTrimMemory` 缺失使降级手段也不存在。上线前至少要拿到一组真实帧数据（P1-01 验证方法），否则"性能达标"不可声称。

---

## 5. 依赖与可复现性

| 项 | 现状 | 判定 |
|---|---|---|
| AGP/Kotlin/Gradle | AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9 / KSP 2.0.21-1.0.25（`gradle/libs.versions.toml:4-8`） | 观察：组合可用，构建通过（16:40:55 `BUILD SUCCESSFUL in 1s`） |
| Robolectric | 仅 1 个测试类用它（`PrefsReaderSettingsStoreTest`），版本硬编码 `org.robolectric:robolectric:4.13`（`feature/reader/build.gradle.kts:51`）而非 version catalog | P3：与"所有模块只从 catalog 取版本"的注释（`libs.versions.toml:1`）不符 |
| minSdk | 26 vs 原版 21 | P2-11 |
| version catalog 无用条目 | `coil`（`libs.versions.toml:16,35`）全仓 0 引用；`androidx-viewpager2` 仅 home 用 1 处；`material` 在 reader/core:ui 声明但 reading 代码未用（是否被 `themes.xml` 间接需要未查） | P3-03 |
| feature→feature 依赖 | `:feature:reader` 依赖 `:feature:detail`、`:app-shell`，零 import | P3-03 / 架构方向风险 |
| 可复现性 | `gradle test` 结果**依赖并行 agent 状态**：本窗口 16:39 编译失败、16:40:31 测试失败、16:40:55 通过 | **P0-02**：验收必须冻结代码后重跑 |

---

## 6. 稳定性与"沉默降级"

1. **反射装配**：见 P1-05。这是本仓库**最危险的沉默降级**——`ShellFragmentResolver` / `ActivityNames.resolve` 两处 `runCatching{Class.forName}`。
2. **占位实现**：`PlaceholderFragment`（`app-shell/.../PlaceholderFragment.kt`）展示内部工程文案；`feature:m{e}`/`shelf`/`search`/`home` 的 `*Feature.kt` 仍是"Wave 0 占位入口（可编译）"；`feature/mine/MineContracts.kt:91-106` 用 `MinePlaceholderActivity` 承接未实现入口（用户点进去看到占位页而不是"未开放"）。**判定：占位本身可接受，但占位文案暴露内部术语、且无测试区分"占位"与"真实装配失败"**。
3. **异常吞掉**：见 P2-08（一律"网络出错"，0 日志）。另有 `ReaderActivity.kt:675,686` 两处 `catch (_: SecurityException/IllegalArgumentException)`（电量广播注册），这类是合理降级，**不列为问题**。
4. **TODO 清单**：`grep TODO` 在 reader 模块有 5 处（`ReaderRepository.kt:12,58`；`ReaderRepositoryImpls.kt:22,42`；`ReaderSettingsStore.kt:10`；`ReaderActivity.kt:73`），全部是"**:core:data 已就绪但未接线**"（`:core:data` 的 `ProgressRepository/ChapterRepository/ReaderSettingsStore` 都已实现并挂在 `ShellServices` 上）。**这些 TODO 不是"等依赖"，而是"依赖已到、接线未做"** → 与 P0-01 同源。
5. **会不会让验收误判完成**：会，三条路径——(a) 反射失败 → 占位页（P1-05）；(b) 页 Bitmap 未就绪 → 黑屏无提示（P2-02）；(c) 任何异常 → "网络出错，请点击重试"（P2-08）。建议验收脚本对这三种状态**显式截图**并断言"不出现占位文案/不出现纯色空屏/错误页文案只出现在真网络场景"。

---

## 7. 范围裁剪是否破坏信息架构

| 裁剪 | 原版实测（`visual-spec.md`） | 实现 | 判定 |
|---|---|---|---|
| 底部主 Tab | 书城 / **短剧** / 书架 / 我的（`visual-spec.md:172`） | 书城 / **分类** / 书架 / 我的（`app-shell/src/main/res/values/strings.xml:10-13`） | **改变 IA 形状**：把一个内容型 Tab 换成"分类"占位页（`strings.xml:17` 自承未采集原版分类页）。P2-13 |
| 听书/社区/会员/短剧 | 存在 | 移除 | 可接受（明示范围裁剪），但阅读器菜单的"听书悬浮球"（`reader-spec.md §3`）缺失后，菜单顶部只剩"返回/加入书架/更多"，与原版 5 项截图差异明显；应登记进差异清单 |
| 阅读器书封页 | 有（`reader-engine-design.md §3.1`） | 未实现（`WAVE1-READER-STATUS.md §7-1`） | 入口链"详情页 → 左滑 → 正文"退化为"直接进正文"，与原版首屏不同 |
| 全书页序 | `1/8696` | 章内页 | 见 P2-01 |

**判定**：导航骨架（4 Tab + 二级页面）成立；但"分类"占位 Tab + 阅读器缺书封页 + 底栏改口径，三处叠加会让**首屏/入口链与原版截图明显不同**，验收若按截图比对会大量判红。建议主控在验收前先固化一份"允许的差异清单"，否则这些已知裁剪会被误当缺陷。

---

## 8. 对 task-17 审查项的逐项回答

| 审查项 | 回答 | 依据 |
|---|---|---|
| 1 选型能否达成几何精度 | **常量表正确；渲染精度未被验证**，章标题位置有 ~40px 级风险 | §1.1、P1-02、P1-07 |
| 2 是否按行断页/标题独占页/段锚点恢复 | **是**（代码与设计一致）；缺口在极值组合与渲染层 | §2.1/§2.2 |
| 3 状态管理 | 主题不重排正确；进程恢复可用；**有 flush 竞态与进度双写** | §3、P0-01、P2-03 |
| 4 性能 | **页渲染在主线程**、无 PerfConfig/onTrimMemory、无串行 Mutex；Room 无主线程问题 | §4、P1-01、P2-07 |
| 5 依赖与可复现性 | catalog 有未用条目、Robolectric 版本未入 catalog、minSdk 26 vs 21；**构建结果依赖并行状态** | §5、P0-02 |
| 6 沉默降级 | **反射 + 占位页 + 异常全映射为网络错误 + 0 日志** | §6、P1-05、P2-08 |
| 7 范围裁剪 | 底部 Tab 形状改变（分类占位）、缺书封页、底栏口径改变 | §7 |

---

## 9. 无法验证清单（逐条说明原因）

| # | 项 | 原因 | 谁来验 / 怎么做 |
|---|---|---|---|
| 1 | 实际 ink 位置（首行 y、行 pitch、左右 ink 边界、标题位置） | 无设备锁（`docs/RESEARCH-CONVENTIONS.md §3`），且全仓无 androidTest | T17/T19 或本报告的 `recheck` 命令 + 设备截图 + `reader-pixels.py` |
| 2 | 帧率/单帧耗时/内存峰值 | 同上，且需 `gfxinfo`/Perfetto | 设备冻结期跑 |
| 3 | 两端对齐是否真的触发 StaticLayout 二次换行（P2-04） | 需要真实 `StaticLayout`（JVM 无字体度量） | instrumented 测试（模拟器即可，不需业务设备） |
| 4 | 章节标题 46px 参照原点（P1-07） | spec 文档自相矛盾，无原始 CSS 的 devicePixelRatio 证据 | 重读 `research/apk-analysis/reader-css/prefer_standard_v581.css` 与引擎 viewport 配置；或设备测量 |
| 5 | 夜间主题 5/6/7 底色 | 原版本身只标"推断待验证"（`reader-spec.md §4.1`），双方都无实测 | 需原版设备确认 |
| 6 | 5 种翻页动画时长/缓动/卷曲参数 | 原版未抽帧（`reader-spec.md §7.7`） | D 组 screenrecord 抽帧 |
| 7 | 原版行距非线性映射的内部规则 | native 引擎内，`reader-engine-design.md §2.5` 已判"不可验证" | 只能做黑盒拟合，不做 |
| 8 | 首页/书架/我的的完整视觉 | 本次任务范围只到阅读器 + 模块装配，home/shelf/mine 仍在并发改写（16:39 编译失败） | 主控冻结后整屏比对 |

---

## 10. 本次实测记录（可直接复现）

```
# 1) 全仓 test —— 16:39 首次（失败：feature:search / feature:home 编译错误）
BUILD FAILED in 17s
e: .../feature/home/model/HomeModels.kt:51:93 Unresolved reference 'it分'
e: .../feature/home/ui/PullRefreshLayout.kt:47:64 Unresolved reference 'Gravity'
e: .../feature/search/SearchUi.kt:97:38 Unresolved reference ... fun Context.dp(value: Number): Int

# 2) 模块内 test —— 16:38–16:40（绿）
gradle -p implementation/android :feature:reader:testDebugUnitTest :core:util:test :core:model:test
     :core:data:testDebugUnitTest :core:ui:testDebugUnitTest :core:net:testDebugUnitTest :app-shell:testDebugUnitTest
BUILD SUCCESSFUL in 4s
feature:reader = 54 tests / 0 failed（9 个测试类；Robolectric 用例 1 个，1.68–2.55s）
全仓 XML 汇总（含 JVM 模块）：238 条 testcase 记录 / 0 failed（其中 11 条为 shelf 目录下的重复/污染记录，见 P3-06）

# 3) 全仓 test —— 16:40:31（失败：真实断言失败）
:feature:detail:testDebugUnitTest FAILED
  SwipeToReadControllerTest > fast fling completes even below distance threshold FAILED
  SwipeToReadControllerTest > drag follows finger and clamps to screen width FAILED
16 tests completed, 2 failed

# 4) 全仓 test —— 16:40:55（绿，全 up-to-date）
BUILD SUCCESSFUL in 1s
```

> 结论：**代码正在被其它 agent 并发修改**，同一分钟内 `test` 由红转绿。任何"测试全绿/APK 已构建"的陈述必须附**时间戳 + 代码状态**；本报告的所有结论以 16:40–16:55 读到的源码为准。

---

## 附：审查过程中发现的最严重 8 条（给主控速览）

1. **P0-01** 阅读进度双写分裂：reader 写 SP（`ReaderActivity.kt:152`、`ReaderRepositoryImpls.kt:44-93`），书架读 Room（`ShelfFragment.kt:383-390`），`ReplicaApp.kt:104` 的 20s 聚合循环永远无数据 → 书架进度恒 0。
2. **P0-02** 交付基线不稳定：16:39 编译失败 + 16:40:31 两例测试失败，16:40:55 才绿 → 现有"全绿"陈述不可作为验收证据。
3. **P1-01** 页渲染在 UI 线程 `onDraw`（`ReaderPagerView.kt:105-118` → `ReaderActivity.kt:422-434` → `ReaderPageView.kt:79-188`），与 `ARCHITECTURE.md:227`、`reader-engine-design.md:277/316` 的"Default 渲染、主线程只 blit"相反；STATUS 陈述失实。
4. **P1-02** 几何精度无渲染级验证：0 个 androidTest，全部假测度，含同义反复断言（`ReaderTypographyTest.kt:40`）。
5. **P1-03** 顶栏/底栏启动态硬编码 `#666666/#333333`（`ReaderBars.kt:27,32,75,76`），不应用 `palette.textSecondary` → 首屏颜色与 spec `#938E7C` 不符，夜间主题同样错。
6. **P1-05** 反射装配静默降级到占位页（`ShellFragmentResolver.kt:37-46` + `MainActivity.kt:145-154`），且无任何测试验证类真的存在（`ShellContractTest.kt:110-123` 只比字面量）→ 验收误判完成的最短路径。
7. **P1-04** 旋转不重排（`feature/reader/src/main/AndroidManifest.xml:14` + 无 `onConfigurationChanged`）且缓存整屏 Bitmap → 横屏花屏/留白。
8. **P1-06** 页边距默认值两套真相（`ReaderSettings.kt:48` =0/20dp vs `ReaderTypography.kt:65` =1/24dp）→ 一旦接线 `:core:data` 存储，内容盒从 954 静默变 974，所有单测仍绿。
