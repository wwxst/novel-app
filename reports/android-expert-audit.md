# 附：Android 实现保留价值与迁移成本审计（独立评审 · Android 专家）

> 审计对象：`D:\Develop\Projects\novel-app\implementation\android`（13 个 Gradle 模块，`settings.gradle.kts:21-33`）。
> 审计方式：**只读静态审计**。未修改 `implementation/` 下任何文件；未启动模拟器 App；未重装 APK；未执行 Gradle 构建。
> 快照时间：最新源文件 mtime `2026-11-23 19:59:01`，最新测试报告 `2026-11-23 19:59:18`（仓库不是 git 仓库，`Test-Path .git` 为 False，故以文件时间戳为快照基准）。
> 标记约定：**【实测】**= 命令可复现的计数；**【推算】**= 由实测数按显式公式推导；**【估算】**= 需假设的人日，假设写在同段。

---

## 0. 一句话结论（先给结论，后给证据）

**【推算】** 22,627 行 main Kotlin 中，**7,139 行（31.6%）是不含任何 Android import 的纯逻辑**，**12,990 行（57.4%）是深度绑定 Android 的自绘 UI**，2,498 行（11.0%）是薄适配层。
因此：**换 Flutter/Web 可直接复用的代码为 0 行**；KMP 化最多搬走 **34.3%**（纯逻辑 100% + 适配层按 25% 计）。
现有实现真正的价值不在"可复用的代码量"，而在**已被测试与像素基线固化的规格**：429 个用例、198 行实测排版常量（`ReaderTypography`）、469 行视觉 token、182 份 mock 数据。

---

## 1. 模块与规模【实测】

| 模块 | main .kt 文件 | main 行 | test .kt 文件 | test 行 | XML 布局 | 布局行 | 备注 |
|---|---:|---:|---:|---:|---:|---:|---|
| app | 1 | 103 | 2 | 193 | 0 | 0 | 仅 `src/testDebug` |
| app-shell | 13 | 1,460 | 5 | 455 | 1 | 37 | 唯一 XML 布局 `activity_main.xml` |
| core:model | 4 | 505 | 2 | 168 | 0 | 0 | 纯 Kotlin/JVM 模块 |
| core:ui | 3 | 469 | 3 | 498 | 0 | 0 | 另有 res/values 5 文件 202 行 |
| core:net | 5 | 496 | 3 | 297 | 0 | 0 | 另有 182 份 JSON 资产 |
| core:data | 22 | 2,385 | 6 | 1,382 | 0 | 0 | 含 Room |
| core:util | 8 | 679 | 6 | 515 | 0 | 0 | 纯 Kotlin/JVM 模块 |
| feature:home | 27 | 3,829 | 7 | 763 | 0 | 0 | 另有 16 行 styles.xml |
| feature:detail | 11 | 1,361 | 4 | 333 | 0 | 0 | |
| feature:reader | 38 | 6,714 | 28 | 2,406 | 0 | 0 | 最大模块（29.7%） |
| feature:shelf | 6 | 1,158 | 2 | 199 | 0 | 0 | |
| feature:search | 6 | 1,896 | 3 | 406 | 0 | 0 | |
| feature:mine | 9 | 1,572 | 2 | 185 | 0 | 0 | |
| **合计** | **153** | **22,627** | **73** | **7,800** | **1** | **37** | |

补充规模【实测】：AndroidManifest 11 份 138 行；`build.gradle.kts` 14 份 557 行；res XML 共 9 份 290 行（其中 layout 仅 1 份 37 行）；mock JSON **182 份 / 21,577 行 / 761,303 字节（≈743 KiB）**；模块间依赖边 **61 条**（`app` 12、`app-shell` 5、`feature:reader` 7、其余 feature 各 6、`core:data` 3）。

**结构性事实【实测】**：`androidx.compose` 引用 **0 处**；自定义 `View/Dialog/FrameLayout/LinearLayout/ViewGroup` 子类 **40 个，分布在 34 个文件**；XML 布局只有外壳 1 个。→ **UI 几乎全部由 Kotlin 代码命令式构建**，这决定了任何换栈方案都无法通过"复用布局资源"降低 UI 成本。

<details><summary>复现命令 1-A（模块规模）</summary>

```powershell
cd D:\Develop\Projects\novel-app\implementation\android
$mods = @('app','app-shell','core\model','core\ui','core\net','core\data','core\util','feature\home','feature\detail','feature\reader','feature\shelf','feature\search','feature\mine')
foreach ($m in $mods) {
  $mainKt = Get-ChildItem "$m\src\main" -Recurse -File -Filter *.kt
  $testKt = Get-ChildItem "$m\src" -Recurse -File -Filter *.kt | Where-Object { $_.FullName -match '\\src\\(test|testDebug|androidTest)\\' }
  $layout = Get-ChildItem "$m\src\main\res" -Recurse -File -Filter *.xml -ErrorAction SilentlyContinue | Where-Object { $_.FullName -match '\\res\\layout' }
  $ml=0; $mainKt | ForEach-Object { $ml += (Get-Content -LiteralPath $_.FullName).Count }
  $tl=0; $testKt | ForEach-Object { $tl += (Get-Content -LiteralPath $_.FullName).Count }
  "{0,-16} main={1,3}f/{2,5}L test={3,2}f/{4,5}L layout={5}f" -f $m,$mainKt.Count,$ml,$testKt.Count,$tl,$layout.Count
}
```
关键输出：`TOTALS: mainFiles=153 mainLines=22627 testFiles=73 testLines=7800 layoutFiles=1 layoutLines=37`
</details>

---

## 2. 页面清单【实测】

### 2.1 八个 Activity（`grep ':\s*AppCompatActivity\(\)'` 计数 = 8，与 8 份 manifest `<activity>` 一致）

| # | 页面 | 实现文件 | 行数 | 页面私有配套（文件 · 行） | 小计 |
|---|---|---|---:|---|---:|
| 1 | 主壳（宿主 + 4 tab） | `app-shell/.../shell/MainActivity.kt` | 259 | 底栏 82 + 悬浮球 120 + 顶部 chrome 300 + PlaceholderFragment 146 | 907 |
| 2 | 搜索 | `feature/search/.../SearchActivity.kt` | 1,049 | SearchUi 218 + SearchResultAdapter 129 + SearchEntryLayout 112 + SearchContracts 380 | 1,888 |
| 3 | 榜单全屏 | `feature/home/.../RankFullActivity.kt` | 477 | RankFullRowView 97 + RankHeaderDecorView 153 | 727 |
| 4 | 书籍详情 | `feature/detail/.../BookDetailActivity.kt` | 155 | ui 939（DetailScreenView 509 等 5 个）+ model 252 | 1,346 |
| 5 | 阅读器 | `feature/reader/.../ui/ReaderActivity.kt` | 1,231 | 其余 15 个 ui 文件 3,506（其中页绘制/翻页 3 文件 780：ReaderPagerView472 + ReaderPageRenderer263 + ReaderPageView45） | 4,737 |
| 6 | 阅读历史 | `feature/mine/.../HistoryActivity.kt` | 244 | — | 244 |
| 7 | 消息 | `feature/mine/.../MessagesActivity.kt` | 132 | — | 132 |
| 8 | 设置 | `feature/mine/.../SettingsActivity.kt` | 368 | — | 368 |

### 2.2 四个 tab（`ShellTab`，`ReplicaNavigator.kt:77-88`：HOME/CATEGORY/SHELF/MINE；由 `ShellFragmentResolver` 反射装配 Fragment，`MainActivity` 用 add/show/hide 保活）

| tab | 实现文件 | 行数 | 同页配套 | 小计 |
|---|---|---:|---|---:|
| 书城 HOME | `feature/home/HomeFragment.kt` | 358 | home/model 654 + home/ui 2,230 + HomeDataLoader 31 + HomeFeature 21（见 2.3） | 3,294（不含榜单全屏页与分类 tab） |
| 分类 CATEGORY | `feature/home/CategoryFragment.kt` | 58 | CategoryPageView 330 | 388 |
| 书架 SHELF | `feature/shelf/ShelfFragment.kt` | 634 | ShelfGridAdapter 145 + ShelfUi 75 + ShelfDeleteDialog 75 + ShelfContracts 221 | 1,150 |
| 我的 MINE | `feature/mine/MineFragment.kt` | 346 | MineUi 80 + MineIcons 165 + MineContracts 135 + MineLocalData 94 | 820 |

（另有 `app-shell/PlaceholderFragment.kt` 146 行作为装配失败降级页，非业务页面。）

### 2.3 三个最复杂页面的文件级构成

**A. 首页（`feature:home` 全模块 27 文件 / 3,829 行，占全仓 16.9%）**

| 分组 | 文件 · 行 | 小计 |
|---|---|---:|
| Fragment/入口 | HomeFragment 358、CategoryFragment 58、HomeFeature 21、data/HomeDataLoader 31 | 468 |
| 纯逻辑 model（7 文件） | HomeUiState 136、CategoryCatalog 118、HomeModels 117、RankCategoryCatalog 79、NegativeFeedback 69、ChannelCatalog 68、RankHeaderSpec 67 | 654 |
| 自绘视图（15 文件） | CategoryPageView 330、RankCardView 229、NovelChannelView 182、HomeFeedAdapter 175、PullRefreshLayout 157、RankHeaderDecorView 153、NegativeFeedbackSheet 152、BookFeedCardView 147、ChannelFeedView 144、RankRowView 122、RankFullRowView 97、FourDotLoadingView 91、HomeCoverView 88、HomeStateViews 87、UiUtils 76 | 2,230 |
| 榜单全屏页 | RankFullActivity 477 | 477 |

**B. 阅读器（`feature:reader` 全模块 38 文件 / 6,714 行，占全仓 29.7%）**

| 分组 | 文件 · 行 | 小计 |
|---|---|---:|
| ui（16 文件） | ReaderActivity 1231、ReaderSettingsPanel 661、ReaderCatalogSheet 512、ReaderPagerView 472、ReaderMenuView 281、ReaderPageRenderer 263、ReaderStatusOverlay 209、ReaderBars 194、ReaderIcons 191、ReaderCommentsSheet 188、ReaderChapterProgressBar 167、ReaderTtsBallView 123、UiUtils 68、ReaderSettingsControlSpec 67、ReaderTtsBallSpec 65、ReaderPageView 45 | 4,737 |
| engine（5 文件） | ReaderTypography 198、ReaderPaginator 183、ReaderRenderPlanner 182、PaperTexture 43、AndroidLineMeasurer 27 | 633 |
| data（8 文件） | ChapterDownloader 222、ReaderSettingsStore 119、ReaderRepositoryImpls 103、CoreDataReadingProgressRepository 81、ReaderUiPrefs 73、ReaderRepository 67、AddToShelfAction 60、ReaderSettingsMutator 58 | 783 |
| model（5 文件） | ReaderSettingsContract 54、CatalogModels 46、ReaderFonts 39、ReaderPageTurnMode 33、ReaderTapZones 27 | 199 |
| tts（2 文件） | ReaderTtsController 206、TtsTextBuilder 42 | 248 |
| progress（1 文件） | ReaderProgress 97 | 97 |
| 入口 | ReaderFeature 17 | 17 |

**C. 搜索（`feature:search` 全模块 6 文件 / 1,896 行）**

| 文件 | 行 | 角色 |
|---|---:|---|
| SearchActivity | 1,049 | 单 Activity 内含入口页/热词榜/短剧榜/历史/联想/结果/空/错 8 态渲染（`render()` 起于 L447） |
| SearchContracts | 380 | 状态机 + 排序/过滤纯函数 |
| SearchUi | 218 | 自绘控件 |
| SearchResultAdapter | 129 | 结果列表 |
| SearchEntryLayout | 112 | 入口页布局常量 |
| SearchFeature | 8 | 模块标记 |

---

## 3. Android 框架耦合度【实测】

### 3.1 各模块 `android.*` / `androidx.*` import 覆盖

| 模块 | 含 `import android.*` 文件 | 含 `import androidx.*` 文件 | 含任一 import 的行数占比 | A 类 | B 类 | C 类 |
|---|---:|---:|---:|---:|---:|---:|
| app | 1/1 | 0/1 | 103 / 103（100%） | 0 | 1 | 0 |
| app-shell | 11/13 | 5/13 | 1,379 / 1,460（94%） | 2 | 6 | 5 |
| core:model | 0/4 | 0/4 | 0（0%） | 4 | 0 | 0 |
| core:ui | 0/3 | 0/3 | 0（0%） | 3 | 0 | 0 |
| core:net | 1/5 | 0/5 | 21 / 496（4%） | 4 | 1 | 0 |
| core:data | 5/22 | 3/22 | 714 / 2,385（30%） | 17 | 5 | 0 |
| core:util | 0/8 | 0/8 | 0（0%） | 8 | 0 | 0 |
| feature:home | 18/27 | 8/27 | 3,123 / 3,829（82%） | 9 | 2 | 16 |
| feature:detail | 6/11 | 1/11 | 1,094 / 1,361（80%） | 5 | 1 | 5 |
| feature:reader | 21/38 | 3/38 | 5,394 / 6,714（80%） | 17 | 8 | 13 |
| feature:shelf | 4/6 | 2/6 | 929 / 1,158（80%） | 2 | 0 | 4 |
| feature:search | 3/6 | 2/6 | 1,396 / 1,896（74%） | 3 | 0 | 3 |
| feature:mine | 6/9 | 4/9 | 1,335 / 1,572（85%） | 3 | 1 | 5 |

（"行数占比"= 含 import 的文件的总行数 ÷ 模块 main 行数；因同一文件常同时 import 两者，故两列不可相加。）

### 3.2 直接出现 `Activity|Context|View|Canvas|Bitmap|Handler|SharedPreferences` 的文件与行

| 模块 | 命中文件 / 总文件 | 命中文件行数 | 出现次数 |
|---|---:|---:|---:|
| app | 1 / 1 | 103 | 9 |
| app-shell | 11 / 13 | 1,397 | 130 |
| core:model | 0 / 4 | 0 | 0 |
| core:ui | 1 / 3 | 204 | 1（KDoc 中的 "View"，**假阳性**） |
| core:net | 1 / 5 | 21 | 4 |
| core:data | 5 / 22 | 455 | 23（含 KDoc 假阳性） |
| core:util | 0 / 8 | 0 | 0 |
| feature:home | 19 / 27 | 3,144 | 496 |
| feature:detail | 7 / 11 | 1,109 | 186 |
| feature:reader | 23 / 38 | 5,534 | 630 |
| feature:shelf | 4 / 6 | 929 | 198 |
| feature:search | 3 / 6 | 1,396 | 96 |
| feature:mine | 7 / 9 | 1,470 | 203 |

自绘程度另测【实测】：命中 `Canvas|Bitmap|Paint|Path|onDraw|drawText|drawRect|drawBitmap` 的文件——reader 11 个文件 2,938 行、home 3 个 332 行、app-shell 2 个 420 行、detail 2 个 193 行、search 1 个 218 行、mine 1 个 165 行、core:util 1 个 153 行（`Path` 词假阳性）；core:model / core:ui / core:net / core:data / shelf 均为 0。

### 3.3 判定：A 纯逻辑 / B 薄适配 / C 深度绑定

判定规则（可复核）：**A** = 无任何 `android.*`/`androidx.*` import；**C** = 含 `: View(` / `: FrameLayout(` / `: AppCompatActivity()` / `: Fragment()` / `: Dialog(` 等继承声明，或含 `onDraw/dispatchDraw/Canvas(` 绘制调用；**B** = 其余有 Android import 者。

| 模块 | 判定 | 依据（代表文件） |
|---|---|---|
| core:util | **A** | 8/8 文件无 Android import；分页/锚点/TTL 全纯 |
| core:model | **A** | 4/4 纯数据模型 |
| core:ui | **A** | 3/3 仅颜色/尺寸/字号常量（`Tokens`、`AppSkin`、`ReaderTheme`） |
| core:net | **A（96%）** | 仅 `MockAssetSource` 21 行碰 `AssetManager` |
| core:data | **A 为主（70%）** | 纯逻辑 17 文件 1,671 行；B 5 文件 714 行（Room 3 + SharedPrefs 1 + DI 1） |
| feature:home | **C** | 16 文件 2,960 行自绘/适配器；仅 model 9 文件 706 行可复用 |
| feature:reader | **C** | 13 文件 4,537 行（ReaderActivity 1,231、PagerView 472、SettingsPanel 661…）；引擎 5 文件 633 行属 A |
| feature:detail | **C** | 5 文件 1,006 行自绘；model 5 文件 267 行属 A |
| feature:shelf | **C** | 4 文件 929 行；ShelfContracts 221 行属 A |
| feature:search | **C** | 3 文件 1,396 行；SearchContracts 380 + SearchEntryLayout 112 属 A |
| feature:mine | **C** | 5 文件 1,255 行；3 文件 237 行属 A |
| app-shell | **C** | 5 文件 907 行（MainActivity/PlaceholderFragment/3 个自绘控件）；B 6 文件 472 行（导航/主题/字体/引导） |
| app | **B** | `ReplicaApp` 103 行（Application 装配） |

**【推算】全仓汇总**：A = 77 文件 / 7,139 行（**31.6%**）；B = 25 文件 / 2,498 行（**11.0%**）；C = 51 文件 / 12,990 行（**57.4%**）。

### 3.4 换栈后"按行数"能保留多少

假设（明确写出）：

1. **KMP**：A 类纯 Kotlin 直接进 `commonMain`，按 100% 保留；B 类中"接口 + 算法"部分可保留，平台实现需 `expect/actual` 重写，按 25% 保留；C 类自绘 View 无法进 commonMain，按 0% 保留（即使改用 Compose Multiplatform 也需重写绘制与手势代码，只保留几何常量）。
2. **Flutter / Web**：Kotlin 代码 **0% 直接复用**（不能跨语言编译）；"可机械转写"部分仅限 A 类——其算法与常量可 1:1 翻成 Dart/TS，但仍是重写，按 0% 计代码、100% 计规格资产。
3. 数据资产（182 份 JSON）在三种方案下均 100% 复用，不计入上述比例。

| 模块 | KMP 保留（A+0.25B） | Flutter 保留 | Web 保留 | 可机械转写（A%） |
|---|---:|---:|---:|---:|
| core:model | **100%** | 0% | 0% | 100% |
| core:util | **100%** | 0% | 0% | 100% |
| core:ui | **100%** | 0% | 0% | 100% |
| core:net | **96.8%** | 0% | 0% | 95.8% |
| core:data | **77.5%** | 0% | 0% | 70.1% |
| app-shell | **13.6%** | 0% | 0% | 5.5% |
| feature:search | **26.4%** | 0% | 0% | 26.4% |
| feature:reader | **22.9%** | 0% | 0% | 19.7% |
| feature:detail | **21.2%** | 0% | 0% | 19.6% |
| feature:shelf | **19.8%** | 0% | 0% | 19.8% |
| feature:home | **19.5%** | 0% | 0% | 18.4% |
| feature:mine | **16.3%** | 0% | 0% | 15.1% |
| app | **25.0%** | 0% | 0% | 0% |
| **全仓** | **34.3%** | **0%** | **0%** | **31.6%** |

**结论【推算】**：任何跨栈迁移都会把 **57.4% 的代码（12,990 行自绘 UI）** 变成纯重写；KMP 的上限也只是把 7,139 行纯逻辑搬走，按行数计 **34.3%**。

<details><summary>复现命令 3-A / 3-B / 3-C</summary>

```powershell
# 3-A import 覆盖
$mods = @('app','app-shell','core\model','core\ui','core\net','core\data','core\util','feature\home','feature\detail','feature\reader','feature\shelf','feature\search','feature\mine')
foreach ($m in $mods) {
  $files = Get-ChildItem "$m\src\main" -Recurse -File -Filter *.kt
  $impF=0; $impL=0; $tot=0
  foreach($f in $files){ $c=Get-Content -LiteralPath $f.FullName; $tot+=$c.Count
    if($c | Where-Object { $_ -match '^\s*import\s+(android|androidx)\.' }){ $impF++; $impL+=$c.Count } }
  "{0,-16} {1}/{2} files {3}/{4} lines" -f $m,$impF,$files.Count,$impL,$tot
}

# 3-B UI 符号密度
$pat = '\b(Activity|Context|Canvas|Bitmap|Handler|SharedPreferences)\b'
foreach($f in $files){ ($c | Select-String -Pattern $pat -AllMatches) ... }   # 另加 '\bView\b'

# 3-C A/B/C 判定
$uiRe = ':\s*(AppCompatActivity|Fragment|View|FrameLayout|LinearLayout|ViewGroup|Dialog|SurfaceView|ImageView|TextView|RecyclerView\.ViewHolder)\s*[\(\.]|\bonDraw\b|\bdispatchDraw\b|Canvas\('
# imp==0 -> A ; 命中 $uiRe -> C ; 其余 -> B
```
关键输出：`A=7139 (31.6%)  B=2498 (11.0%)  C=12990 (57.4%)  total=22627`；`KMP retention (A + 0.25B)/T = 34.3%`
</details>

---

## 4. 测试可移植性【实测，附口径纠偏】

### 4.1 口径纠偏（必须先说）

任务书写"63 个测试文件、714 个用例"，但按当前源码**无法复现**：

- 【实测】`src/test` + `src/testDebug` + `src/androidTest` 共 **73 个 .kt**、**429 个 `@Test`**；其中含 `@Test` 的文件 69 个（4 个是夹具/假实现：`Fakes.kt` 240 行、`TestData.kt` 207 行、`ReaderTestFixtures.kt` 67 行、`FileMockAssetSource.kt` 17 行）。
- 【实测】最近一次构建产物 `build/test-results` 共 152 个 `TEST-*.xml`；同一测试类在 debug / release 两个变体各跑一次，去重后为 **425 条单测**，与源码 425 条（429 − 4 instrumented）吻合；全部 786 条执行记录 **0 failures / 0 errors**（`testsuite` 属性统计）。
- 【实测】仓库内其它文档的数字互不一致：`reports/FINAL-REPORT.md:31` 写"634 测试"；`architecture/multiplatform-analysis.md:36` 写"63 个测试文件，714 个用例（取自 FINAL-REPORT §5）"；`reports/visual-comparison-v5.md:109` 写"debug 单测 416 用例 / 全变体 768 次执行"。
- **结论**：`714` 与 `634` 均无源码或构建产物支撑，**建议在正式报告中改用 429（源码 `@Test`）/ 425（JVM 单测）/ 4（instrumented）**，并注明口径。这是本次审计发现的**数字可信度问题**，属于报告级风险。

### 4.2 按运行时依赖三分

| 类别 | 文件 | 行 | `@Test` | 占比（用例） |
|---|---:|---:|---:|---:|
| 纯 JVM（无任何 Android import） | 56 | 6,205 | 371 | 86.5% |
| Robolectric（`@RunWith(RobolectricTestRunner)`） | 14 | 1,317 | 54 | 12.6% |
| instrumented（`src/androidTest`） | 3 | 278 | 4 | 0.9% |
| **合计** | **73** | **7,800** | **429** | 100% |

模块分布【实测】：纯 JVM 全部集中在 core:model(13)、core:util(37)、core:net(17)、core:ui(19)、core:data(53)、feature:home(47)、feature:detail(23)、feature:search(23)、feature:shelf(15)、feature:mine(13)、app-shell(18)、reader(93)。Robolectric 集中在 reader(36 用例/9 文件)、app-shell(7/2)、app(5/2)、core:data(6/1)。

### 4.3 Robolectric 的 54 个用例再细分

| 子类 | 用例 | 文件（用例数） | 迁移后可否复用 |
|---|---:|---|---|
| **绑定 View 树**（断言 `visibility`、`currentTextColor`、`backgroundColor`、`measure/layout`、`getChildAt`） | 30 | ReaderStatusOverlayTest(9)、ReaderTtsBallViewTest(5)、AppSkinUiTest(4)、ReaderBarsThemeTest(3)、ReaderMenuActionsTest(3)、ReaderMenuOpenStateTest(3)、ContinueReadingBallMeasureTest(3) | **不可复用**：断言的是 Android View 对象状态与绘制属性，换栈后连语义都要重新定义 |
| **只借 Android 运行时**（Room in-memory、SharedPreferences、`Paint.measureText`、反射类名） | 24 | ReplicaDatabaseDaoTest(6)、ReaderAddToShelfTest(4)、PrefsReaderSettingsStoreTest(4)、ShellAssemblyTest(3)、ReaderProgressBridgeTest(3)、CrossModuleProgressTest(2)、AndroidLineMeasurerTest(2) | **部分可复用**：断言的是数据/存储/测量结果，可用目标栈等价测试重写，预期值可照抄 |

### 4.4 迁到别的栈后还能不能复用

- **371 个纯 JVM 用例**：断言的是纯函数返回值（分页切片、锚点恢复、排行分块、搜索状态机、契约常量）。**代码 0 复用，预期值≈85% 可直接照抄**（【估算】其余 15% 断言 Kotlin 特有语义：`data class` 相等性、`Flow` 发射序、`sealed` 分支穷举）。
- **54 个 Robolectric 用例**：30 个绑定 View 树 → **作废**；24 个借用 Android 运行时 → 换成目标栈存储/测量测试后**预期值可保留**。
- **4 个 instrumented 用例**（`ReaderGeometryInstrumentedTest` 185 行等）：**作废**，但它们是阅读器 ink 几何的唯一真实设备证据，迁移后必须在新栈重建等价基线。

<details><summary>复现命令 4-A</summary>

```powershell
$all = Get-ChildItem -Recurse -File -Filter *.kt | Where-Object { $_.FullName -notmatch '\\build\\' -and $_.FullName -match '\\src\\(test|testDebug|androidTest)\\' }
foreach($f in $all){
  $c = Get-Content -LiteralPath $f.FullName
  $kind = if($f.FullName -match '\\androidTest\\'){'androidTest'}
          elseif($c | Select-String -Pattern 'RobolectricTestRunner' -Quiet){'robolectric'} else {'jvm'}
  "{0} lines={1} tests={2}" -f $kind,$c.Count,(($c|Select-String -Pattern '^\s*@Test\b').Count)
}
```
关键输出：`robolectric files=14 lines=1317 tests=54` / `jvm files=56 lines=6205 tests=371` / `androidTest files=3 lines=278 tests=4`
View 绑定判据：`\.visibility|\.currentTextColor|\.backgroundColor|\.layoutParams|measuredHeight|\.measure\(|getChildAt`
</details>

---

## 5. 可复用资产清单（文件级）【行数为实测；人日为估算】

估算假设（三端同一套，后文成本结论共用）：

- 1 人日 = 6 小时有效产出；单人有本仓库领域知识、不重新调研原版行为；有现成测试用例作规格（可对照改写）。
- **A 类纯逻辑 150 行/人日**（重写 + 改写单测）；**B 类适配 80 行/人日**；**C 类自绘 UI 60 行/人日**（含本地自测，**不含**像素基线校准）。
- 敏感性：乐观 200/120/90；保守 120/60/40（见 §7）。

| # | 资产 | 文件 | 行数【实测】 | 依赖【实测】 | 迁 TS 人日 | 迁 Dart 人日 | 迁 KMP 人日 |
|---|---|---|---:|---|---:|---:|---:|
| 1 | **分页断行 + 装页引擎**（`core/util/pagination`） | CjkTextBreaker.kt 153、PageComposer.kt 115、PaginationTypes.kt 74 | **342** | 无（仅注入 `CharWidthMeasurer` 接口；`CancellationException` 来自 java.util.concurrent） | 4 | 4 | 0.5 |
| 2 | **阅读分页编排 / 渲染计划** | ReaderPaginator.kt 183、ReaderRenderPlanner.kt 182 | **365** | core:model `ContentBlock`、core:util 分页/锚点 | 4 | 4 | 0.5 |
| 3 | **进度锚点 + 布局指纹**（`core/util/progress`） | PositionRestorer.kt 191 | **191** | `java.security.MessageDigest`（跨端需自实现同算法哈希，**否则跨端进度不互通**） | 3 | 2 | 1 |
| 4 | 章节导航/切分 | ChapterNavigator.kt 70、ChapterSplitter.kt 25 | **95** | 无 | 1 | 1 | 0.25 |
| 5 | **排版常量表** `ReaderTypography` | ReaderTypography.kt 198 | **198** | core:model `ReaderSettings`、`PaginationParams`、`LayoutFingerprint` | 1.5 | 1.5 | 0.25 |
| 6 | **视觉 token** | Tokens.kt 146、AppSkin.kt 204、ReaderTheme.kt 119（另 res/values 5 文件 202 行与之镜像，`TokenResourceTest` 293 行断言一致） | **469** | 无 Android import；`java.util.Locale` | 2 | 2 | 0.5 |
| 7 | **Mock 数据 + API 层** | MockApi 93、AssetMockApi 168、MockDtos 113、MockMappers 101、MockAssetSource 21 ＋ **182 份 JSON / 21,577 行 / 761,303 B** | **496 + 数据** | kotlinx.serialization；`AssetManager`（仅 21 行） | 3（JSON 0 成本复用） | 3 | 1 |
| 8 | 首页业务规则 | HomeUiState 136、CategoryCatalog 118、HomeModels 117、RankCategoryCatalog 79、NegativeFeedback 69、ChannelCatalog 68、RankHeaderSpec 67、HomeFeature 21、HomeDataLoader 31 | **706** | core:model / core:data 接口 | 2 | 2 | 0.5 |
| 9 | 详情业务规则 | DetailFormatters 87、SwipeToRead 64、DetailReviewLayout 53、DetailUiState 48、DetailFeature 15 | **267** | core:model、`ReaderLaunchParams` | 1 | 1 | 0.25 |
| 10 | 阅读器其余规则（13 文件，不含 #2/#5/#15 已列项） | ReaderProgress 97、CoreDataReadingProgressRepository 81、ReaderSettingsControlSpec 67、ReaderTtsBallSpec 65、AddToShelfAction 60、ReaderSettingsMutator 58、ReaderSettingsContract 54、CatalogModels 46、PaperTexture 43、ReaderFonts 39、ReaderPageTurnMode 33、ReaderTapZones 27、ReaderFeature 17 | **715** | core:util/model/data | 3 | 3 | 0.5 |
| 11 | 书架业务规则 | ShelfContracts.kt 221、ShelfFeature.kt 8 | **229** | core:model `BookshelfItem` | 1 | 1 | 0.25 |
| 12 | 搜索业务规则 | SearchContracts.kt 380、SearchEntryLayout.kt 112、SearchFeature.kt 8 | **500** | core:data `SearchRepository` | 1.5 | 1.5 | 0.25 |
| 13 | 我的业务规则 | MineContracts 135、MineLocalData 94、MineFeature 8 | **237** | 无 | 1 | 1 | 0.25 |
| 14 | 数据层纯逻辑 | core:data 17 个无 Android import 文件（Repositories 158、DefaultReaderSettingsStore 173、Mappers 175、DefaultChapterRepository 131、DefaultShelfRepository 119、DefaultProgressRepository 96、KvStore 82、DefaultSearchRepository 69、ProgressAggregator 67、DefaultBookRepository 66、DefaultAppSettingsStore 64、InMemoryKvStore 65、ChapterFileCache 105、ChapterContentCodec 100、CacheEnvelope 78、ReaderSettingsStore 101、DataModule 22） | **1,671** | Room DAO 接口、kotlinx.coroutines、`java.io.File`（仅 ChapterFileCache） | 8 | 8 | 2 |
| 15 | TTS 文本构建 | TtsTextBuilder.kt 42 | **42** | reader `RenderPage` | 0.5 | 1 | 0.25 |
| 16 | **数据模型**（`core:model`） | BookModels 133、LibraryModels 172、MockReviews 117、ReaderSettings 83 | **505** | 无（含 `java.util.Locale`） | 1.5 | 1.5 | 0.25 |
| | **合计** | | **7,028**（覆盖全仓 A 类 7,139 行中的 7,007 行，另含 21 行 B 类 `MockAssetSource`） | | **≈40** | **≈39.5** | **≈9.0** |

> 未列入的 132 行 = `app-shell` 两个标记/服务文件 81 行（`AppShellFeature` 9 + `ShellServices` 72）+ `core:util` 的 `CacheTtl` 40 + `Clock` 11，无独立迁移工作量，成本已含在 §7.2 模块单价内。
> 校验：7,028 ÷ 40 人日 ≈ 176 行/人日，高于 §5 设定的 150 行/人日——因为 token/常量/JSON 映射属"抄写级"，不适用算法重写单价；§7.2 的整仓成本仍用统一单价，属偏保守估计。

**可复用性关键判断【实测+推算】**：
- `#1/#2/#3` 是**唯一与 UI 无关、且已被单测固化的算法资产**（CjkTextBreakerTest 94 行 + PageComposerTest 146 行 + PositionRestorerTest 159 行 + ReaderPaginatorTest 124 行）——这是三端共享的最大公约数。
- `#5/#6` 是**数值资产**：ReaderTypography 里的 113/129/138/153 px 行 pitch、41/49/50/63 px 段距、1.10em 标题、27/90 px 间距均为实测标定值；换栈后数值照抄即可，重新测一遍的代价远高于抄。
- `#3` 的 `MessageDigest` 指纹是**隐性跨端陷阱**：TS 的 Web Crypto 是异步 API，需自实现同步 SHA-1/等价哈希，否则"跨端进度同步"从一开始就不成立。
- `#7` 的 182 份 JSON（21,577 行）是**唯一 100% 跨栈复用**的资产，且带 `manifest.json` 校验（12 本书 / 148 章节文件 / 5 榜单 tab）。

---

## 6. 重复实现面（三端并存时被迫实现多遍的能力）【行数实测；人日估算】

按"平台无关但必须逐端落地"排序。人日按 §5 的 A/B/C 单价估算（每端）。

| # | 能力 | Android 现有行数（文件） | 需实现份数 | 每端重写估算 | 是否会重复 |
|---|---|---:|---:|---:|---|
| 1 | 分页/断行/锚点/重排 | **898**（CjkTextBreaker153 + PageComposer115 + PaginationTypes74 + ReaderPaginator183 + ReaderRenderPlanner182 + PositionRestorer191） | 3 | 3–4 人日 | **必然**（除非 KMP 共享） |
| 2 | 阅读器页绘制 + 5 种翻页 + 位图缓存 | **850**（ReaderPagerView472 + ReaderPageRenderer263 + ReaderPageView45 + AndroidLineMeasurer27 + PaperTexture43） | 3 | 8–12 人日 | **必然**，且是阅读器差异最大处 |
| 3 | 阅读器 chrome/面板（目录、设置、菜单、状态层、TTS 球、评论） | **3,957**（13 文件） | 3 | 20–25 人日 | **必然** |
| 4 | 排版常量 + 主题 token（含日夜切换） | **667**（ReaderTypography198 + Tokens146 + AppSkin204 + ReaderTheme119） | 3 | 2–3 人日 | 数值可复制，**绑定机制必然重写** |
| 5 | 首页 feed/榜单视图（15 个自绘控件） | **2,230** | 3 | 12–16 人日 | **必然** |
| 6 | 搜索页 8 态视图 + 结果列表 | **1,888**（5 文件） | 3 | 10–13 人日 | **必然** |
| 7 | 书架/我的/详情视图 | **3,190**（shelf 929 + mine 1,255 + detail 1,006） | 3 | 16–20 人日 | **必然** |
| 8 | 导航/路由/Intent 契约 | **326**（ReplicaNavigator156 + RootNavigator116 + ShellFragmentResolver54） | 3 | 1–1.5 人日 | **必然**（各栈路由模型不同） |
| 9 | 持久化（Room 表/DAO + 6 个仓储 + KV + 章节文件缓存） | **≈1,860**（Room 732 + 仓储 718 + KV 205 + 文件缓存 205） | 3 | 8–10 人日 | **必然**；⚠ 进度/设置 schema 若不一致会导致跨端数据不兼容 |
| 10 | mock API + DTO + 映射 | **496** | 3 | 2–3 人日 | 代码重复，**数据（182 JSON）可共用** |
| 11 | TTS（引擎接入 + 句子切分 + 状态机） | **248** | 3 | 3–4 人日 | **必然**，且三端引擎能力差异最大 |
| 12 | 自绘图标（Path 绘制） | **356**（ReaderIcons191 + MineIcons165） | 3 | 3–5 人日 | **必然**（需转 SVG/矢量或重画） |
| 13 | 下拉刷新 + 加载动画 | **326**（PullRefreshLayout157 + FourDotLoadingView91 + DetailLoadingDots78） | 3 | 2–3 人日 | **必然**（各栈都有现成控件，但复刻动画需重写） |
| | **合计** | **≈17,292 行** | | **≈90–120 人日/端** | 两端并存 → **≈180–240 人日** 重复投入 |

> 不重复的部分：mock JSON 数据（182 份，0 份重写）、token 数值表（复制粘贴级）、原版测量规格（文档）、测试预期值（对照改写）。

<details><summary>复现命令 6-A（能力分组行数）</summary>

```powershell
function SumFiles($paths){ $t=0; foreach($p in $paths){ $t+=(Get-Content -LiteralPath $p).Count }; $t }
$base='core\util\src\main\java\com\example\novelreplica\core\util'
$eng='feature\reader\src\main\java\com\example\novelreplica\feature\reader\engine'
SumFiles @("$base\pagination\CjkTextBreaker.kt","$base\pagination\PageComposer.kt","$base\pagination\PaginationTypes.kt",
            "$base\progress\PositionRestorer.kt","$eng\ReaderPaginator.kt","$eng\ReaderRenderPlanner.kt")   # => 898
```
</details>

---

## 7. 审计结论

### 7.1 现有 Android 实现的保留价值

| 维度 | 量化 | 判断 |
|---|---|---|
| 可直接带走的代码（KMP） | **7,139 行 / 31.6%**（纯逻辑）+ B 类按 25% 计 → **34.3%** | 只有 core:util / core:model / core:ui / core:net / core:data 值得搬 |
| 换 Flutter / Web 的代码复用 | **0 行** | 语言不通，只能"照着重写" |
| 必须重写的 UI | **12,990 行 / 57.4%**，40 个自绘 View 类，XML 布局仅 1 个 | 这是成本主体，且**无法通过资源迁移摊薄** |
| 规格资产（可迁移） | 429 用例 / 198 行排版常量 + 469 行 token / 182 份 mock 数据（21,577 行）/ 像素基线 | **这才是真正的护城河**：迁移省下的不是代码，是"不用重新逆向原版" |
| 跨端一致性风险 | `PositionRestorer` 的 `MessageDigest` 指纹、Room schema、进度锚点格式 | 若三端各自实现，进度/书架数据不互通，返工成本已计入 §7.2 的"隐性"项 |

一句话：**现有实现的账面代码价值约 1/3（KMP 口径），但规格与验证资产接近 100% 可迁移；因此"保留价值"应表述为"保留验证资产 + 31.6% 逻辑"，而不是"保留 22,627 行实现"。**

### 7.2 迁移的真实成本区间【估算，含假设】

**纯代码重写**（13 模块、22,627 行）：

| 情景 | A 行/人日 | B 行/人日 | C 行/人日 | 全量重写 | KMP（仅重写 UI + 适配） |
|---|---:|---:|---:|---:|---:|
| 乐观（规格熟悉、无返工） | 200 | 120 | 90 | **201 人日** | 160 人日 |
| 中位 | 150 | 80 | 60 | **295 人日** | 240 人日 |
| 保守（含像素校准返工） | 120 | 60 | 40 | **426 人日** | 356 人日 |

加项【估算】：测试重建（425 单测 + 4 instrumented，按 8–14 用例/人日）**30–55 人日**；视觉/交互基线校准（8 页 + 5 种翻页 + 7 主题）**30–50 人日**。

> **迁移总成本区间：约 260–530 人日（中位 ≈ 375 人日 ≈ 17.9 人月，按 21 工作日/月）。其中：阅读器 95.1 人日、首页 56.1、搜索 26.6、我的 23.5、app-shell 21.6、core:data 20.1、详情 19.6、书架 17.0、其余 core 14.4（util 4.5 + model 3.4 + net 3.4 + ui 3.1）、app 1.3，合计 295.3；另加测试重建 30–55 与视觉校准 30–50。**
> **KMP 相对全栈重写在代码侧只省约 48 人日**（7,139 行纯逻辑 ÷ 150 行/人日），因为 57.4% 是 UI——这是"KMP 能救多少"的硬上限，不应被高估。

敏感性说明：以上区间不含"三端并存后的双维护成本"（每端每轮需求约 ×端数），也不含灰度/发布/合规成本；若目标端需要重新做真实设备性能调优（阅读器位图缓存、翻页帧率），另加 10–20 人日。

### 7.3 重写代价最高的 3 个模块

| 排名 | 模块 | 行数 | C 类占比 | 中位人日 | 为什么贵 |
|---|---|---:|---:|---:|---|
| 1 | **feature:reader** | 6,714 | 67.6% | **95.1** | 自绘分页阅读器：页位图后台渲染 + 5 种翻页 + 7 主题 + 19 档字号重排 + 位置恢复 + TTS 状态机，且必须逐像素对齐 |
| 2 | **feature:home** | 3,829 | 77.3% | **56.1** | 15 个自绘控件 + 频道/榜单/负反馈多状态，布局细节密（图片占位、渐隐、角标） |
| 3 | **feature:search** | 1,896 | 73.6% | **26.6** | 单个 1,049 行 Activity 承载 8 种页面态 + 热词/短剧双榜 + 结果 tab |

**稳健性提示**：第 3 名与第 4 名差距在估算误差内（search 26.6 vs mine 23.5 vs app-shell 21.6 vs core:data 20.1）。若按"迁移后遗留风险"而非人日排序，**core:data 应替换 search 进入前三**——它的 Room schema + 6 个仓储 + 进度聚合是三端数据一致性的根，重写错一处会导致跨端进度/书架不可恢复，而这类缺陷不会被单测之外的任何手段发现。**前两名（reader、home）在所有口径下都稳定。**

### 7.4 本次审计的边界（未做/不能做）

1. 未运行 App、未跑测试、未构建——所有行为性结论均来自源码阅读与文档，**未经验证**；测试"全绿"只能引用 `build/test-results` 的历史产物（0 failures / 0 errors）。
2. 未核对像素基线（`comparison/` 下截图与本实现的对应关系），§7.2 的视觉校准人日为估算。
3. 仓库无 git，无法给出 diff/复杂度趋势；快照以文件 mtime 为准。
4. `714 / 634 / 63` 三个数字与源码不符（§4.1），建议报告作者在引用前统一口径，否则任何"按测试数折算质量"的结论都会被质疑。
