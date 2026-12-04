# WAVE1-READER-STATUS — 阅读器（T13/T14/T15/T16）

- **任务**：task-14 / P4-IMPL-W1B（阅读器排版引擎 + UI + 菜单/目录/设置 + 进度恢复）
- **负责人**：impl-reader（实现工程师 · Wave 1B）
- **时间**：2026-11-23 16:35（Asia/Shanghai）
- **证据范围**：本文件命令输出均为本机实测（日志见 `implementation/android/feature/reader/build/`）；排版数值来源 `design-spec/original/reader-spec.md v2`、`architecture/reader-engine-design.md`、`research/reverse-engineering/reader-mechanics.md`、`research/interaction-records/reader-interactions.md`、`research/reverse-engineering/reader-cache-offline.md`；复用 `:core:util` 的 `CjkTextBreaker` / `PageComposer` / `PositionRestorer` / `ChapterNavigator`。
- **覆盖边界**：只实现「小说正文分页阅读器」（未做书封页/听书/下载/UGC/笔记/划线/自动阅读/背景图/护眼滤镜）。
- **未解决项**：见 §8；需要主控协调的接口事项见 §9。
- **验证方式说明**：本任务只做静态构建 + JVM/Robolectric 单测；**未驱动模拟器做动态验收**（未持有设备锁，遵守 `docs/RESEARCH-CONVENTIONS.md §3`，不与其他组抢设备）。像素级视觉比对留待 T17/T19。

---

## 1. 验收命令（实测）

环境：`JAVA_HOME=D:\Develop\tools\jdk-21`、`ANDROID_HOME/ANDROID_SDK_ROOT=D:\Develop\tools\android-sdk`、Gradle `D:\Develop\tools\gradle-8.9\bin\gradle.bat`。

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'; $env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:testDebugUnitTest   # BUILD SUCCESSFUL（54 tests / 0 failures）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug                        # BUILD SUCCESSFUL
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test                                # 见 §2 说明（并行构建文件锁）
```

| 命令 | 结果 | 关键证据 |
|---|---|---|
| `:feature:reader:testDebugUnitTest` | **BUILD SUCCESSFUL**，`54 tests completed, 0 failed` | `feature/reader/build/test-results/testDebugUnitTest/TEST-*.xml`（9 个测试类） |
| `:feature:reader:testReleaseUnitTest`（由全仓 `test` 触发） | **BUILD SUCCESSFUL**，54 tests / 0 failed | `feature/reader/build/test-results/testReleaseUnitTest/TEST-*.xml` |
| `assembleDebug` | **BUILD SUCCESSFUL**，`348 actionable tasks`（最终一次 `363 actionable tasks: 12 executed`） | `app/build/outputs/apk/debug/app-debug.apk`（7,775,063 B，2026-11-23 16:27:29） |
| 合并后 Manifest | `com.example.novelreplica.feature.reader.ui.ReaderActivity` **已在 APK manifest 中** | `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`（由 `:feature:reader` 模块清单合并，`:app` 无需再手动注册） |
| 全仓 `gradle test` | **BUILD SUCCESSFUL**（`505 actionable tasks`，含 `:feature:reader:test` debug/release 变体）；首次并行执行曾因 W1A 同时构建 `:core:data` 出现 `classes.jar 被占用` 文件锁，串行重跑通过（非本模块错误） | `BUILD SUCCESSFUL in 1s`（第二次执行） |

> `:feature:reader` 的 54 个单测全部通过；`:core:*` 原有 66 个测试不受影响。

---

## 2. 交付物（仅写 `feature/reader/**` 与本文件）

```
feature/reader/src/main/java/com/example/novelreplica/feature/reader/
├─ engine/
│  ├─ ReaderTypography.kt        # 实测常量表（行 pitch/段距/页边距/标题块）+ ReaderLayoutSpec + 指纹
│  ├─ ReaderPaginator.kt         # 章标题合成 + 复用 CjkTextBreaker/PageComposer + 块字符偏移 + PaginatedChapter
│  ├─ ReaderRenderPlanner.kt     # PageSlice → RenderPage/RenderLine（行 y/缩进/段距/末行）+ 两端对齐计算
│  └─ AndroidLineMeasurer.kt     # Paint 测量（CJK 固定 1em，其余 measureText）
├─ data/
│  ├─ ReaderRepository.kt        # ReaderRepository / ReadingProgressRepository / ReadingProgressSnapshot 接口
│  ├─ ReaderRepositoryImpls.kt   # MockApi 实现 + 内存 fake + SharedPreferences 进度实现（TODO :core:data）
│  ├─ ReaderSettingsStore.kt     # ReaderSettingsStore 接口 + InMemory + Prefs（键名对齐 MMKV 实测）
│  └─ ReaderSettingsMutator.kt   # 字号/行距/边距/主题/翻页/字体/日夜纯函数变更器
├─ progress/ReaderProgress.kt    # 页↔锚点映射 + ProgressAutoSaver（防抖 800ms + 退出 flush）
├─ model/
│  ├─ ReaderPageTurnMode.kt      # 1仿真/2覆盖/3平移/4上下/5无动画（默认 2）
│  └─ ReaderFonts.kt             # 系统/黑体/宋体/楷体 4 选项 → Typeface
├─ ui/
│  ├─ ReaderActivity.kt          # 全屏 edge-to-edge + 状态栏沉浸 + 装配/加载/重排/进度/生命周期
│  ├─ ReaderPageView.kt          # 自绘页：Canvas + StaticLayout 逐行、行盒居中基线、两端对齐、章标题/图片页
│  ├─ ReaderPagerView.kt         # 5 种翻页动画（Bitmap）+ 手势（单击/滑动/边缘点击）+ 边界回调
│  ├─ ReaderBars.kt              # 顶栏 44.2dp（返回+书名/章名 14sp）、底栏 37dp（页码/时间/电量 14sp）
│  ├─ ReaderMenuView.kt          # 菜单层：顶栏（返回/加入书架/更多）+ 进度条+上一章/下一章+目录/夜间/设置
│  ├─ ReaderCatalogSheet.kt      # 目录底部弹层（顶角 16dp、项高 74.7dp、当前章 #CC8114）
│  ├─ ReaderSettingsPanel.kt     # 亮度/字号 A±/字体/行距 4 档/页边距 5 档/7 档色板/翻页 5 格；选中胶囊 #FAF2DE
│  ├─ ReaderStatusOverlay.kt     # loading / error（手动重试，不自动刷新）/ 首末页提示
│  └─ UiUtils.kt                 # dp/圆角/主题色工具
├─ ReaderFeature.kt              # 模块入口标记（更新为 Wave 1B 交付）
└─ src/main/AndroidManifest.xml  # 注册 ReaderActivity（library 清单合并进 :app）
feature/reader/src/test/java/…/ # 9 个测试类、54 个用例（纯 JVM + Robolectric 4.13）
feature/reader/build.gradle.kts # 增加 testOptions + JUnit/Robolectric(4.13 固定版本)
```

---

## 3. 排版实现与实测数值对照（不得"大概相似"）

| 项 | 实测基准（reader-spec v2 / E 组） | 本实现 | 一致性 |
|---|---|---|---|
| 字号 | 19 档 `13,15,17,18,19,20,21,22,23,24,25,26,27,28,29,32,36,40,44` dp | `ReaderSettings.FONT_SIZE_STEPS_DP`；A± 沿数组 ±1 档 | ✅ |
| 行 pitch（24dp） | 小/较小/适中/大 = **113/129/138/153 px** | 查表 + `round(表值×fontSizeDp/24×density/2.625)` | ✅（单测断言四档） |
| 段间额外（24dp） | **41/49/50/63 px** | 同上查表 | ✅ |
| 首行缩进 | 2em = **126px** @24dp | `2×fontSizePx` | ✅ |
| 正文内容盒 | **954×2187 px**（1080−2×63；(2400−116−97)） | 顶栏 44.2dp=116px、底栏 37dp=97px、左右 24dp=63px | ✅（单测断言） |
| 页边距 5 档 | 小/适中/较大/大 = **20/24/28/32dp**，智能匹配=适中 | `ReaderTypography.PAGE_MARGIN_DP`（0..4） | ✅（默认=适中 24dp） |
| 每行字数 | 普通行 **15**、段首行 **13** | CJK 1em 断行（复用 `CjkTextBreaker`） | ✅（单测断言） |
| 章标题 | 1.47em / bold / 宋体 / 上间距 46px / 距正文 64px → 标题块 **203px** | `titleBlockHeightPx=46+round(1.47×63)+64=203` | ✅ |
| 章首页行数 | 实测 12 行（T13 验收区间 11–13） | 合成标题块 + 段距，单测断言 11–13 | ✅ |
| 行盒居中基线 | `top+(pitch−(descent−ascent))/2−ascent` | `ReaderPageView` 同公式 | ✅ |
| 章标题/正文绘制 | 逐行 StaticLayout、两端对齐、末行左对齐 | `Paint.letterSpacing` 拉伸 + StaticLayout 逐行 | ✅（近似：原版 native 引擎，字体为系统字体） |
| 页脚/顶栏 | 14sp；顶栏章首页显示书名、章内页显示章名 | 14sp；书名/章名切换 | ✅ |
| 主题 | 7 档：`#F6F6F6/#E8E3CE/#E4F0D8/#D8E4F0/#0E0E0E/#1A1A1A/#262626` | 复用 `:core:ui ReaderTheme.palette(1..7)` | ✅ |
| 夜间跟随系统 | 键 `key_intelligent_theme` 默认 true；手动切夜间会关闭跟随（原版有确认框） | 设置面板"夜间跟随系统"开关；`onCreate` 按系统 `uiMode` 选 day/dark 主题；手动选色/切夜间自动关闭跟随 | ✅（简化：无确认框） |
| 选中胶囊/控件底 | `#FAF2DE` / `#DAD6C1`（米黄主题实测） | `ReaderThemePalette.cardBackground/controlBackground` | ✅ |
| 当前章高亮 | `#CC8114`（米黄） | `ReaderThemePalette.highlight` | ✅ |
| 翻页模式 | 1仿真/2覆盖/3平移/4上下/5无动画，默认 **2** | `ReaderPageTurnMode` + `ReaderPagerView` 5 种均实现 | ✅（仿真为折角近似，见 §7） |
| 页面切换边界 | 本章末→下一章首页；本章首页→上一章末页；全书首/末提示 | `ChapterNavigator` + `已到第一页/最后一页` 覆盖提示 | ✅ |
| 加载/错误态 | loading；错误文案「网络出错，请点击重试」，**手动重试、不自动刷新** | `ReaderStatusOverlay`（重试按钮显式触发） | ✅ |
| 进度锚点 | `paragraphIndex + charOffsetInParagraph` 主锚点、`pageIndex` 仅同指纹快路径 | `ReaderProgressMapper` + `PositionRestorer` | ✅ |
| 防抖/退出保存 | 翻页写内存、切章/退出 flush | `ProgressAutoSaver`（800ms 防抖）+ `onStop` flush + 600ms tick | ✅（原版约 21s 聚合写权威库，复刻缩短为可测窗口） |

---

## 4. UI / 交互实现清单

- **全屏沉浸**：`WindowCompat.setDecorFitsSystemWindows(false)`、透明状态栏/导航栏、`LAYOUT_FULLSCREEN`；状态栏图标随日/夜主题切换。
- **自绘正文**：`ReaderPageView` 使用 `Canvas` + `StaticLayout` 逐行绘制，`onDraw` 内无断行/测量；页在 `Dispatchers.Default` 分页、主线程只 blit Bitmap。
- **翻页**：默认「覆盖」；仿真=折角裁剪 + 折线渐变阴影（简化）；平移=双页同速；上下=垂直位移；无动画=直切。动画只操作 Bitmap，常数集中在 `ReaderPagerView.ReaderAnimConfig`（250/300/350/280ms，待 D 组回填）。
- **手势**：中央单击 toggle 菜单；左右边缘单击上一页/下一页（**本任务要求**，原版实测左右点击不翻页，见 §7 差异）；水平滑动（上下模式为垂直滑动）阈值 = 位移 >屏宽 18% 或速度 >600px/s；章边界回调加载上一/下一章或弹提示。
- **菜单**：上工具栏（返回/加入书架/更多）+ 底部面板（进度条 SeekBar + 上一章/下一章 + 目录/夜间/设置三格，尺寸 68.2/57.9/46.5dp 对齐实测）。
- **目录**：底部弹层，顶角 16dp、面板底色=纸色、列表项 74.7dp、当前章高亮 + "读到X%"，点击跳章。
- **设置面板**：亮度滑杆（改窗口亮度，不落库，见 §8）、字号 A−/值/A+、字体 4 选项、行距 4 档、页面边距 5 档、颜色 7 色板、**夜间跟随系统开关**、翻页 5 格；选中胶囊 `#FAF2DE`；改动立即持久化（SharedPreferences，键名对齐 MMKV 实测键）。
- **即时重排 + 位置保持**：字号/字体/行距/页边距变化 → 记录当前页段落锚点 → 120ms 防抖重排 → `PositionRestorer` 定位（已测：重排后目标页包含锚点字符）；主题切换只换色不重排（符合实测"换主题不重排"）。
- **进度**：进入时 DB→SP→章首三级恢复链在复刻中简化为 `ReadingProgressRepository`（当前 SharedPreferences 实现）+ 段落锚点；翻页防抖保存、切章 flush、`onStop` flush。
- **数据接口**：`ReaderRepository` / `ReaderSettingsStore` / `ReadingProgressRepository` 均已定义接口 + fake / Prefs 实现，UI 只依赖接口（便于替换 `:core:data`）。

---

## 5. 测试（54 个，0 失败）

| 测试类 | 用例 | 覆盖 |
|---|---|---|
| `ReaderTypographyTest` | 9 | 24dp 四档 pitch/段距、线性缩放、页边距 5 档、内容盒 954×2187、标题块 203、主题不进指纹、字号 19 档 |
| `ReaderPaginatorTest` | 8 | 15/13 字每行、章首页 11–13 行、满页 ≤15 行且不超内容盒、块偏移、图片独占页、内嵌标题不重复、取消、章节边界导航 |
| `ReaderRenderPlannerTest` | 5 | 行 y 序列/pitch、段距、标题页首行 y、缩进、末行、quote 样式 |
| `ReaderReflowPositionTest` | 7 | 字号/行距变化后目标页含锚点字符、`charOffsetInChapter` 稳定、改回幂等(±1 页)、同指纹快路径、越界回退章首、空章 |
| `ReaderTextJustifierTest` | 5 | 两端对齐拉伸/末行左对齐/上限/异常输入 |
| `ReaderSettingsMutatorTest` | 8 | A± 沿 19 档 ±1、边界、限幅、非法主题/翻页忽略、日夜切换、未知字体回退、默认值 |
| `ReaderProgressTest` | 5 | 页↔锚点回环、快照字段、防抖保存（最新值/未到期不写）、退出 flush、章内百分比 |
| `ReaderPageTurnModeTest` | 3 | 5 模式值/顺序、默认 2、非法值回退 |
| `PrefsReaderSettingsStoreTest` | 4 | **Robolectric 4.13**（`@Config(sdk=[34])`）：默认值、字号持久化、主题/翻页持久化、非法持久化值回退 |

> Android 依赖测试仅此一个 Robolectric 类（版本固定 `org.robolectric:robolectric:4.13`）；其余为纯 JVM。`androidTest` 未新增（动态设备验收由 T17/T19 统一执行）。

---

## 6. 与 reader-spec / 原版的偏离（必须由主控知悉）

1. **左右边缘点击翻页**：原版实测「左右点击不翻页，只有 1px 边缘提示区」`[E:reader-interactions.md §2]`，但本任务书明确要求「左右点击/滑动翻页」，故按任务实现（3 分区点击：左 28% 上一页 / 中 44% 菜单 / 右 28% 下一页）。要恢复原版行为只需把 `ReaderPagerView.EDGE_TAP_FRACTION` 命中区关掉。
2. **仿真翻页**：原版为 native 引擎卷曲，复刻为「折角裁剪 + 渐变阴影」近似；时长/卷曲/阴影参数集中在 `ReaderAnimConfig`，待 D 组回填。
3. **主题切换**：任务书写作「主题切换即时重排」，但 E 组实测换主题**不重排**（只换色），本实现遵循实测（`themeId` 不进 `layoutFingerprint`）；字号/行距/边距/字体才触发重排+位置保持。
4. **页码口径**：默认 `章内页/章内页数`（如 `3/12`）+ 可选百分比（`key_reader_progress_type=2`），**不实现原版全书页序 `1/8696`**（依据 `reader-engine-design.md §2.4` 的裁决，全书预分页复杂度 XL 且原版自身提供章内页口径）。
5. **字体**：原版「方正悠黑」字库不可复用（版权/27MB 服务端下发）；复刻用系统字体（字形不同，但实测行位与字体无关，行 pitch/每行字数不受影响）。"楷体"映射到系统 `serif`（Android 无独立楷体族）。
6. **控制底色其它主题**：仅米黄主题 `#DAD6C1/#FAF2DE` 有实测；其余 6 主题 `ReaderTheme.controlBackground` 沿用占位值（`:core:ui` 既有标注，待 C/E 补测）。
7. **夜间 3 档色值**：5/6/7 底色为推断值（实测被确认框拦截），沿用 `:core:ui ReaderTheme` 的 token 值。
8. **行距/段距非 24dp 字号的线性缩放**：按 `reader-engine-design.md §2.5` 查表+线性近似，±2px 风险待 H 组实测；单测覆盖 20/28/32dp。
9. **重排位置保持精度**：强不变式「目标页包含锚点字符」已单测通过；但「24→28→24 回到同一页」在页边界上可能 ±1 页（锚点字符落在上一页末尾），与 T16 验收「恢复误差 ≤1 页」一致，已写入测试注释。
10. **夜间切换确认框**：原版手动切夜间会弹「切换夜间模式」确认框（关闭"夜间跟随系统"），复刻改为直接切换并自动关闭跟随；不弹框（记为差异）。
11. **页面 bitmaps 缓存**：设计文档建议 5 页 LRU；本实现取 **3** 页（1080×2400 ARGB_8888 单页≈10MB），以控制阅读器内存增量，待 H 组实测后可调。

---

## 7. 未实现清单（范围外/依赖未就绪）

| # | 项 | 原因 |
|---|---|---|
| 1 | **书封页 `MODE_COVER`**（封面大图/书名/评分/简介 + 「← 左滑开始阅读」） | 依赖 T12 `DetailCoverView`（`:feature:detail`），Wave 1B 时该 View 未就绪；本模块 `:app-shell`/`:feature:detail` 依赖保留，待主控派 T12 后接入 |
| 2 | 听书悬浮球 / 下载 / UGC 开关 / 笔记 Tab / 背景图 / 护眼滤镜 / 自动阅读 / 更多设置 | 原版实测存在但不在复刻范围（`reader-engine-design.md §7` 已登记差异） |
| 3 | 全书页序 `1/8696` | 见 §6-4（设计裁决） |
| 4 | 真实网络/离线缓存（24h TTL、离线配额、离线推广卡） | `:core:data` 缓存层未就绪；当前 `ReaderRepository` 直接委托 `:core:net` MockApi（无网失败 → 错误态 + 手动重试可测） |
| 5 | 与书架/历史/详情页的联动、加入书架真实落库 | 依赖 `:core:data` 书架仓库与 `:app-shell` 路由；菜单「加入书架」当前仅提示 |
| 6 | 亮度设置持久化 | 只作用于当前窗口（`window.screenBrightness`）；未加 KV 键（原版键名未在研究中定位） |
| 7 | 音量键翻页 / 单手模式 / 常亮设置的 UI 开关 | 原版存在，复刻未做（`key_volume_key_page_turn` 等键已在 `ReaderSettings` 模型保留） |
| 8 | 动态设备验收（真机截图/像素比对/帧率/内存） | 未持有设备锁，按规范不做动态操作；留 T17/T19 |

---

## 8. 需要主控集成 / 协调的事项

1. **Activity 注册（已完成，无需 :app 改动）**：`ReaderActivity` 已写进 `:feature:reader/src/main/AndroidManifest.xml`，已确认出现在合并后的 APK Manifest 中。启动方式：
   ```kotlin
   startActivity(ReaderActivity.newIntent(context, bookId = "...", chapterId = "..."))  // chapterId 可空
   ```
   建议 `:feature:detail` 的「开始阅读」与书架/历史入口直接调用该工厂方法。
2. **`:core:data` 接口对接（TODO，已在代码标注）**：本模块自建 3 个接口，接口签名已按 `data-schema.md §3.4` 对齐，替换点唯一：
   - `data/ReaderRepository.kt` → 换成 `:core:data` 的章节/目录仓库；
   - `data/ReaderSettingsStore.kt` → 换成 `:core:data` 的 `KvStore`（键名已用 MMKV 实测键名：`reader_font_dp_size` / `reader_lib_font_name` / `reader_lib_key_line_spacing_mode` / `key_page_space_setting` / `reader_lib_theme` / `reader_lib_page_turn_mode`）；
   - `data/ReaderRepositoryImpls.kt` 的 `PrefsReadingProgressRepository` → 换成 Room 进度仓库（`paragraphIndex/charOffsetInParagraph/charOffsetInChapter/layoutFingerprint` 字段一一对应）。
3. **`:core:model ReaderSettings.pageMarginMode` 默认值冲突（需裁决）**：`core:model` 默认 `0` 且其 `PAGE_MARGIN_INK_DP[0]=20dp`，但实测 UI 默认选中「适中」=**24dp**（内容盒 954px 的前提）。`:feature:reader` 在 `ReaderSettingsDefaults` 里把默认值改为 `1`（适中）并自建映射表 `ReaderTypography.PAGE_MARGIN_DP`（0=小…4=智能）。建议 `:core:model` 统一默认值为 1 或修正映射，否则其他 feature 读默认设置会出现 20dp 边距。
4. **`:feature:reader` 依赖精简（可选）**：模块仍声明 `:feature:detail`、`:app-shell` 依赖（Wave 0 遗留），当前未实际 import；书封页接入后 `:feature:detail` 会真正使用，`app-shell` 可删。
5. **封面页（T14-7）待接**：需要 T12 的 `DetailCoverView` 公开 API；接入点建议：`ReaderActivity` intent 增加 `show_cover`，命中时渲染封面 View + 左滑手势进入正文。
6. **`ReaderActivity` 启动参数**：`book_id`（缺省回退 mock 第一本 `9000000000000000001`，便于 debug 直启）、`chapter_id`、`mock_scenario`（`normal/error/slow`，用于验收错误态与手动重试）。错误态验收方式：
   ```powershell
   adb shell am start -n com.example.novelreplica/.feature.reader.ui.ReaderActivity --es book_id 9000000000000000001 --es mock_scenario error
   ```
   （实际类全名为 `com.example.novelreplica.feature.reader.ui.ReaderActivity`，需 `-n com.example.novelreplica/...`）
7. **测试命令提示**：全仓 `gradle test` 会跑 release 变体；若与 W1A 的 `:core:data` 构建并行，可能出现 `classes.jar 被占用` 的文件锁失败（实测一次），串行重跑即可，与本模块代码无关。

---

## 9. 已知告警 / 未解决项

| # | 项 | 状态 |
|---|---|---|
| 1 | Kotlin 编译告警 | 仅 2 条 Deprecated（`window.statusBarColor/navigationBarColor`，API 35 推荐 `WindowInsetsController`；为保持 minSdk 26 兼容保留） |
| 2 | `:feature:reader` 的 androidTest | 未新增；几何像素断言（pitch/边距/行数）在 JVM 中用假测量器覆盖，真实 Paint 几何留 T17/T19 的 androidTest |
| 3 | 动画参数 | 待 D 组回填（`ReaderAnimConfig` 单点可改） |
| 4 | 性能实测（分页 ≤60ms、Bitmap ≤8ms、内存 ≤40MB） | 未测（无设备锁）；代码结构已按"Default 分页 + Bitmap 缓存 + 主线程仅 blit"设计 |
| 5 | 原版 `#DAD6C1` 在其余 6 主题的取值 | 沿用 `:core:ui` 占位值，待 C/E 补测 |
| 6 | `gradle test` 全仓结果 | 首次执行被并发文件锁阻塞（§1），串行重跑待 W1A 构建结束后确认；`:feature:reader:testDebugUnitTest` 已绿 |

---

## 10. 复现

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'; $env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:testDebugUnitTest
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```
