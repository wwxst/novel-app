# WAVE2-STATUS — P4-W2 修复 P1 差异与占位页（task-23）

- **任务**：task-23（P4-W2「修复 P1 差异与占位页（视觉/功能）」）
- **负责人**：impl-polish
- **时间**：2026-11-23 17:40–17:5x（Asia/Shanghai）
- **输入依据**：`issues/VS-visual.md`、`comparison/visual-comparison.md`、`tests/smoke-report.md`（本轮已用 read 工具通读）、`design-spec/original/{visual-spec,reader-spec}.md` 的相关实测条目
- **改动边界**：只改 `implementation/android/**`；**未改** `research/`、`design-spec/`、`architecture/`、`comparison/`、`issues/`、`tests/`
- **约束遵守**：不引入 Compose / WebView；评论与分类数据为**项目自写 mock**（不复制原版 UGC/文案，不接原版服务）；新增入口均"真实行为或明确降级提示"，无无响应假按钮

---

## 1. 构建 / 测试（实测）

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 | 说明 |
|---|---|---|
| `gradle assembleDebug` | **BUILD SUCCESSFUL** | 13 模块、APK 产出正常 |
| `gradle test` | **BUILD SUCCESSFUL** | 110 个测试套件（debug+release 双变体）共 **580 次用例执行，failures=0 / errors=0** |

### 1.1 APK

| 项 | 值 |
|---|---|
| 路径 | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| 大小 | **8,259,753 B**（≈7.88 MiB；上轮 7,211,273 B） |
| SHA-256 | **`AEB72807C28BB162FB503FA22F042B7B3F446D6581FC786AC58E89A404C0AAAB`** |

> 说明：APK mtime（17:52:55）晚于全部源码最后修改（17:52:43）；已反查 `ReaderActivity.class` 含本轮新增方法（`openMoreMenu/toggleTts/startDownload/openComments/setAutoRead/setEyeCare/setPaperTexture`），确认 sha 对应最新代码。

---

## 2. 逐项结果（task-23 必修 1–8）

### ✅ 1. 详情扉页「热门书评」整块（VS-P1-01）

| 改动 | 文件 |
|---|---|
| 新增「热门书评」区块：header（"热门书评" + "N人追更"）+ 3 条长评卡（头像色圆/昵称/★5/阅读时长/正文），位于简介「更多」之后、底部「← 左滑开始阅读」之前 | `feature/detail/.../ui/DetailScreenView.kt` |
| mock 书评数据源（**项目自写文案**，确定性按 bookId 轮转；含追更人数/星级/时长格式化） | `core/model/.../MockReviews.kt`（新增） |
| 单元测试：3 条齐备/确定性/轮转/边界/格式化/"不复制原版内容"防回归 | `core/model/src/test/.../MockReviewsTest.kt`（新增 9 用例） |

- 原版证据对应：y≈1190 header + 3 条长评（`overlay/crop-detail-bottom.png`、`p5-struct.txt` DETAIL 段）。
- **取舍（已登记）**：详情页实测**单屏不可滚动**，为保证底部按钮仍在屏内，书评正文按 **2 行**截断（原版显示 3 行）；这是单屏约束下的结构取舍，不是数据缺失。

### ✅ 2. 阅读器菜单补齐 下载 / 评论 / ⋮ + 听书悬浮球（VS-P1-02 / VS-P1-03）

| 入口 | 真实行为 | 文件 |
|---|---|---|
| 顶栏返回 | 自绘**细 chevron**（原版 `fqreader_img_reader_back`，去掉带尾箭头；VS-P3-07） | `ui/ReaderIcons.kt`（新增）、`ui/ReaderBars.kt` |
| 加入书架（16sp，原 x518 起） | **真实写入 `:core:data` 书架**（`ShelfRepository.addToShelf`），已在架/失败/服务未就绪均有提示 | `ui/ReaderActivity.kt` |
| 下载 | **真实本地 IO**：把整本目录逐章写入 `files/downloads/<bookId>/NNNN_<chapterId>.txt` + `manifest.json`；每 5 章/结束时提示进度与结果，已缓存则提示"已缓存 N 章 · 大小"，图标高亮；失败有明确失败文案 | `data/ChapterDownloader.kt`（新增）、`data/ChapterDownloadQueue`（状态机） |
| 评论 | 打开**本地评论页**（大面板，mock 自写书评 + "本地示例数据"标注）；设置中关闭评论入口时给明确提示 | `ui/ReaderCommentsSheet.kt`（新增） |
| ⋮ | 弹出更多菜单：阅读设置 / 更多设置 / 书评 / 书籍详情（书籍详情真实跳转 `navigator.openDetail`） | `ui/ReaderActivity.kt` |
| 听书悬浮球 | 56dp 圆（147×147px）、右下（右 16dp/底 144dp）、底色 `#FFF1E0`；点击用系统 `TextToSpeech` 朗读当前页，再点暂停/继续；**无语音引擎/缺中文语音包时给明确降级提示**；播放态图标切换为暂停双竖条 | `ui/ReaderTtsBallView.kt`（新增）、`tts/ReaderTtsController.kt`（新增）、`tts/TtsTextBuilder.kt`（新增） |

- 新增测试：`ChapterDownloadQueueTest`（7 用例）、`TtsTextBuilderTest`（5 用例）、`ReaderProgressBarGeometryTest`（6 用例，含 52px 轨道/32dp 滑块几何常量）。

### ✅ 3. 目录面板升级为全屏大面板（VS-P1-04）

| 原版结构 | 复刻实现 |
|---|---|
| 全屏面板（y=115 起，顶角 16.8dp） | 面板从顶栏下沿（44.2dp）铺到底，顶角 16dp，`panel` 全宽 |
| 书籍头部：封面 115×173 + 书名 + 作者/头像 + 关注 + 搜全文 | `DetailCoverView` 44×66dp + 书名 + 作者行 + `+ 关注`（真实本地切换为「已关注」）+ `搜全文`（**本地章节标题过滤**，非假按钮） |
| Tab：详情 / 目录 / 笔记（当前=目录） | 三 Tab 真实切换：详情=简介+分类标签；目录=章节列表；笔记=空态说明（无笔记数据，不造按钮） |
| 统计行「共N章 已完结」+ 精简/倒序 | 统计行按 `Catalog.isFinish` 显示；**精简**（每 10 章留 1 条，第 1 章与末章保留，推断步长）/ **倒序** 真实变换列表；按钮文案在「精简/原文」「倒序/正序」间切换 |
| 当前章 42px 图标 + 高亮 + 读到X% | 自绘图标 + 高亮色 + "读到 X%" |

- 文件：`ui/ReaderCatalogSheet.kt`（重写）；纯逻辑 `model/CatalogModels.kt`（新增，含 `CatalogTab`、`CatalogListBuilder`）。
- 新增测试：`ReaderPolishContractTest`（9 用例，覆盖 Tab 顺序/精简/倒序/组合/空表/单章）。

### ✅ 4. 设置面板信息架构对齐（VS-P1-05 / VS-P2-16 / VS-P3-17）

面板改为**贴底通栏**（全宽、顶角 16.8dp、无左右留白），下方保留**底栏三格（目录/夜间/设置）**；主行顺序：

| 行 | 行为 |
|---|---|
| 亮度滑杆 + **护眼模式**开关 | 亮度真实调 `screenBrightness`；护眼=暖色遮罩（真实像素变化，持久化） |
| 字号 [A−] 24 [A+] + `字体名 ›` | A± 真实重排；字体选择器进入二级对话框（原版字体入口在字号行尾） |
| 颜色 7 色板 | 7 档主题真实切换 |
| **背景图** 4 档 + 自定义 | 4 档**程序化纸纹**（纯色/格纹/横线/点阵）真实重渲染；「自定义」给明确降级提示（无相册图片管线） |
| 翻页 5 档 | 真实切换翻页模式 |
| **其他 ›** | 二级面板：间距设置（行距 4 档 + 页边距 5 档）/ 评论设置（评论入口开关）/ 更多（音量键翻页、屏幕常亮、阅读进度百分比、夜间跟随系统——全部真实生效） |
| **开启自动阅读** | 真实定时翻页（3s/页，离开页面暂停、回前台恢复） |

- 复刻旧版多出的「字体/行距/页边距」三个独立主行**已移除**，收进「其他 ›」（契约见 `model/ReaderSettingsContract.kt`，新增）。
- 文件：`ui/ReaderSettingsPanel.kt`（重写）；界面开关持久化 `data/ReaderUiPrefs.kt`（新增，独立 SP 文件，不污染原版阅读键空间）。
- 新增测试：`ReaderPolishContractTest` 中的主行/旧行/底栏/纸纹契约用例。

### ✅ 5. 分类页由占位改为真实页面（VS-P1-06）— **推断实现**

| 改动 | 文件 |
|---|---|
| 一级页：标题「分类」+ 分类总数 + 男生/女生/出版分组 chips + 二级分类宫格（名称 + 书数） | `feature/home/.../ui/CategoryPageView.kt`（新增） |
| 二级页：返回 + 分类名 + 书数 + 双列书卡（复用 `BookFeedCardView`）；点书卡→详情页 | 同上 + `CategoryFragment` |
| mock 分类树（3 组 22 个分类，通用题材词，自写）+ 书籍软匹配过滤（category→tags→书名，无命中兜底全部）+ 书数格式化 | `feature/home/.../model/CategoryCatalog.kt`（新增） |
| 首页「分类」入口计数 = mock 分类树总数 | `HomeFragment` 调 `chrome.setCategoryCount(...)` |

- **推断实现声明**：原版分类页无 C 组实测（`visual-spec §9`、`WAVE1-STATUS §8-7`），本页结构为"通用分类页"推断，页面底部与本文档均显式标注；补采原版证据后需再校准。
- 新增测试：`CategoryCatalogTest`（6 用例：树规模/唯一 id/分组归属/过滤/兜底/文案）。

### ✅ 6. 阅读页 / 详情扉页沉浸（VS-P2-04 / VS-P2-06）

- 阅读器：`WindowInsetsControllerCompat.hide(systemBars())` + 临时唤出行为（下滑），状态栏/导航栏均隐藏；正文/页脚排版不变（`ReaderActivity.configureWindow`）。
- 详情扉页：隐藏系统栏、不再消费状态栏 inset（原版 028 无状态栏），内容从 y=0 起；「听书」胶囊（VS-P2-05，P2 顺手补）右上显示，点击进入阅读器并自动开始听书（`ReaderLaunchParams.autoTts` + `ReplicaExtras.AUTO_TTS`）。

### ✅ 7. 章标题字号 90px → ≈67px（VS-P2-07）

- 实测重标定（依据 `p5-pairs.txt` READER 段：原版 ink y147–213 h67 / 首行 340；复刻 90 / 357）：
  - 字号系数 `1.47em → 1.10em`（93px → 69px 字号；按 ink 比例 90/93 反推 ink ≈ 67px）
  - 上间距 `46px → 27px`（标题 ink 顶 166 → ≈147）
  - 标题→正文 `64px → 90px`（标题块总高 186px，正文首行 ink ≈340）
- 文件：`feature/reader/.../engine/ReaderTypography.kt`；测试 `ReaderTypographyTest` 已更新为断言 186/69/27/90 并校验 ink 换算区间。

### ✅ 8. 首页外壳（VS-P2-01 / VS-P2-02 / VS-P3-01 / VS-P3-02 / VS-P2-03）

| 项 | 实现 |
|---|---|
| 顶部底色 | 状态栏+搜索行+频道行统一**浅绿白渐变** `#EDF6EB → #F4F6F1`（原版 010 三段实测；**按 issues 证据方向修正**） |
| 三段间距 | 搜索行 38dp（原版胶囊 y63–163=100px；复刻原 48dp 导致 +12~15px 下移）、频道行 38dp、状态栏由宿主 inset 消费 |
| 分类入口 | 白胶囊 64×38dp + **自绘宫格图标** + 「N分类」计数（原版 168×99px）；与搜索胶囊间距 10dp（修 +26px 拉宽） |
| 悬浮球 | 44dp 橙色圆（原版 116px）、右 12dp / 底 60dp；首页/书架/我的显示、分类页隐藏；点击**继续阅读**（阅读历史→书架第一本→明确提示） |
| 底栏底色 | 未改（`#FAFAFA` 属 P3，见 §3） |

- 文件：`app-shell/.../ui/HomeChromeLayout.kt`（重写）、`app-shell/.../ui/ContinueReadingBall.kt`（新增 + `FloatingBallPolicy`）、`app-shell/.../MainActivity.kt`、`res/layout/activity_main.xml`。
- 新增测试：`FloatingBallPolicyTest`（3 用例）。
- **口径说明**：任务描述写的是「顶部底色 `#EDF6EB→#F6F6F6`」，但 issues/VS-visual.md VS-P2-01 与实测证据均为「原版 `#EDF6EB` / 复刻 `#F6F6F6`（错）」；按**证据为准**实现为 `#EDF6EB` 渐变。

---

## 3. 未修 / 偏差项（明确原因）

| 项 | 状态 | 原因 |
|---|---|---|
| 详情页封面裁切比（P3-05）、整体版式节奏（P3-06） | 未修 | 属 P3；本轮补书评后垂直空间已用满，改封面比例会连带影响单屏布局，留待像素复测轮统一调 |
| 「听书」胶囊精确尺寸/位置（P2-05 完成度） | 部分 | 原版 028 实测为 45dp 高胶囊（y40–159）；复刻为 26dp 高、顶部 20dp（避开状态栏隐藏后的安全区），未逐像素校准 |
| 书架/搜索页底色（P2-09/P2-14）、书架 chips 行（P2-10/P2-11） | 未修 | 不在本轮"关键 P2"清单；改动面在 `feature:shelf`/`feature:search`，未纳入 task-23 必修 |
| 我的宫格样式/追漫卡（P2-12/P2-13）、榜单顶部装饰（P2-15） | 未修 | 同上（P2 非关键项） |
| 底栏选中 18sp 状态（P3-04）、底栏底色 `#FAFAFA`（P3-03/P3-12） | 未修 | P3；`BottomTextTabBar` 未改动 |
| 目录「精简」步长 | **推断** | 原版只测到按钮位置，未测具体精简规则；取"每 10 章 1 条 + 首末章"并在代码 KDoc/测试登记 |
| 分类页结构 | **推断** | 原版无实测证据（见 §2-5） |
| 背景图 | **程序化替代** | 不引位图资源/图片管线；4 档纸纹为自绘程序化纹理，「自定义」为明确降级提示 |
| 下载缓存格式 | **复刻自定** | 原版缓存为加密/序列化格式（未逆向）；复刻下载产物为 txt + manifest，便于验收直接查看 |
| 听书音色/语速面板 | 未做 | 原版听书面板无离线证据；当前只做"播放/暂停当前页 + 引擎不可用提示"，不臆造面板 |
| 设备截图 / 像素复测 | **未做** | 设备由在线任务持有（smoke 报告 §7 亦提示证据完整性）；本轮只保证构建+单测，建议下一轮按 `comparison/visual-comparison.md` 11 组指标重采（重点：detail/catalog/settings/home 四组 changed_gt8% 与 32px 热行收敛） |

---

## 4. 新增/修改文件清单（便于 review）

**新增（主代码 16 + 测试 6）**
- `core/model/.../MockReviews.kt`、`core/model/src/test/.../MockReviewsTest.kt`
- `feature/reader/.../ui/ReaderIcons.kt`、`ReaderChapterProgressBar.kt`、`ReaderTtsBallView.kt`、`ReaderCommentsSheet.kt`
- `feature/reader/.../data/ChapterDownloader.kt`、`ReaderUiPrefs.kt`
- `feature/reader/.../engine/PaperTexture.kt`
- `feature/reader/.../model/CatalogModels.kt`、`ReaderSettingsContract.kt`
- `feature/reader/.../tts/TtsTextBuilder.kt`、`ReaderTtsController.kt`
- `feature/home/.../model/CategoryCatalog.kt`、`ui/CategoryPageView.kt`
- `app-shell/.../ui/ContinueReadingBall.kt`
- 测试：`ChapterDownloadQueueTest`、`TtsTextBuilderTest`、`ReaderPolishContractTest`、`ReaderProgressBarGeometryTest`、`CategoryCatalogTest`、`FloatingBallPolicyTest`

**重写/修改（15）**
- `feature/detail/.../ui/DetailScreenView.kt`、`ui/DetailUiUtils.kt`、`BookDetailActivity.kt`
- `feature/reader/.../ui/ReaderMenuView.kt`、`ReaderCatalogSheet.kt`、`ReaderSettingsPanel.kt`、`ReaderBars.kt`、`ReaderActivity.kt`、`ReaderPageRenderer.kt`、`engine/ReaderTypography.kt`
- `feature/home/.../CategoryFragment.kt`、`HomeFragment.kt`
- `app-shell/.../ui/HomeChromeLayout.kt`、`MainActivity.kt`、`res/layout/activity_main.xml`、`nav/ReplicaNavigator.kt`、`nav/RootNavigator.kt`

**测试更新（1）**：`feature/reader/src/test/.../engine/ReaderTypographyTest.kt`（章标题期望值 203/93/46/64 → 186/69/27/90 + ink 换算断言）。

---

## 5. 复跑命令

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
Get-FileHash implementation\android\app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256
```

> 后续若在设备上验收：建议按 `issues/VS-visual.md §7` 的修复顺序复测，并优先看 `diff/{detail,catalog,settings,home}*` 四组的 changed_gt8% 与热行位置是否收敛；同时确认新入口的可见行为（下载进度提示、评论页、听书球播放/降级提示、目录 Tab/精简/倒序、设置护眼/背景图/自动阅读、分类页二级列表、首页分类胶囊与悬浮球）。
