# WAVE1-HOME-STATUS — 首页（书城）+ 详情扉页（T08 / T12）

- **任务**：task-15 / P4-IMPL-W1C（T08 `:feature:home`、T12 `:feature:detail`）
- **负责人**：impl-home（实现工程师 · Wave 1C）
- **时间**：2026-11-23 16:3x–16:45（Asia/Shanghai）
- **证据范围**：本文件全部构建/测试数据来自本机实测命令输出；视觉/交互数值来自
  `design-spec/original/pages/01-home-recommend.md`、`02-channel-novel.md`、`07-book-detail.md`、
  `09-rank-full.md`、`11-states.md`、`design-spec/original/visual-spec.md`、
  `research/interaction-records/interaction-matrix.md`、`gestures-and-transitions.md`、`feedback-states.md`。
- **覆盖边界**：只写 `implementation/android/feature/home/**`、`implementation/android/feature/detail/**`、本文件；
  **未改动** `:app`、`:app-shell`、`:core/*`、其它 `feature/*`、`gradle/libs.versions.toml`。
- **验证方式**：静态构建 + JVM 单测；**未驱动模拟器做动态/像素级验收**（遵守 `docs/RESEARCH-CONVENTIONS.md §3`，未持设备锁；留 T17/T19）。

---

## 1. 验收命令与结果（实测）

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 | 说明 |
|---|---|---|
| `gradle assembleDebug` | **BUILD SUCCESSFUL**（348 actionable tasks，增量 1 s） | APK 产出正常 |
| `gradle test` | **BUILD SUCCESSFUL**（535 actionable tasks） | 全仓 debug 单测 **221** 个（含其它组），本任务新增 **42** 个全绿 |
| `:feature:home:testDebugUnitTest` | **BUILD SUCCESSFUL**，5 类 **26** 用例 / 0 失败 | `feature/home/build/test-results/` |
| `:feature:detail:testDebugUnitTest` | **BUILD SUCCESSFUL**，4 类 **16** 用例 / 0 失败 | `feature/detail/build/test-results/` |

### 1.1 APK 与合并 Manifest

| 项 | 值 |
|---|---|
| APK | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| 大小 / 时间 | **7,775,493 B** / 2026-11-23 16:40:46 |
| SHA256 | `4DE2CF35572B626BD44F2B7D3B1FF7EFEC02EDE4945BE4700445842C6E9C62EE`（重建会变） |
| 合并后 Manifest | 含 `com.example.novelreplica.feature.home.RankFullActivity`、`com.example.novelreplica.feature.detail.BookDetailActivity`（均由本组模块 manifest 自行注册，**:app 无需改动**） |

---

## 2. 交付物

```
feature/home/src/main/java/com/example/novelreplica/feature/home/
├─ HomeFragment.kt            # ★ 冻结 FQN，app-shell 反射装配；推荐/小说频道、四态、下拉刷新、长按负反馈
├─ CategoryFragment.kt        # ★ 冻结 FQN，分类 Tab 占位（无 C 组实测证据，显式标注）
├─ RankFullActivity.kt        # 完整榜单页（T08-5，manifest 注册）
├─ HomeFeature.kt             # 模块入口 + 冻结 FQN 常量
├─ data/HomeDataLoader.kt     # 唯一数据入口（BookRepository → 榜单 tab/分页/推荐 feed）
├─ model/HomeModels.kt        # 卡片投影/封面主色解析/榜单 4+4 分页/8 频道枚举/筛选文案
├─ model/HomeUiState.kt       # 四态 + 纯函数 Reducer（加载/内容/空/错误/刷新/切榜/切频道）
├─ model/NegativeFeedback.kt  # 8 个理由 + 多选逻辑（纯 JVM 可测）
└─ ui/  HomeCoverView / FourDotLoadingView / PullRefreshLayout / HomeStateViews /
        RankCardView / RankRowView / BookFeedCardView / HomeFeedAdapter /
        NovelChannelView / RankFullRowView / NegativeFeedbackSheet / UiUtils

feature/detail/src/main/java/com/example/novelreplica/feature/detail/
├─ BookDetailActivity.kt      # ★ 冻结 FQN（ActivityNames.DETAIL）= 原版「阅读器扉页」等价页
├─ DetailFeature.kt           # 模块入口 + 冻结 FQN 常量
├─ model/DetailUiState.kt     # 三态 Reducer（加载/内容/错误，手动重试）
├─ model/SwipeToRead.kt       # 左滑决策纯函数（阈值 0.35W / 快速轻扫 / 180–350ms 补齐）
├─ model/DetailFormatters.kt  # 三指标格式化 + 阅读器导航参数
├─ ui/DetailCoverView.kt      # T12-4 冻结公开 API：render(book, state)（供 reader 书封页复用）
├─ ui/SwipeToReadLayout.kt    # 1:1 跟手 + DecelerateInterpolator 补齐（无回弹/淡入）
├─ ui/DetailScreenView.kt     # 整屏不可滚动扉页 + 加载/错误态
└─ ui/{DetailUiUtils,DetailLoadingDots}.kt
```

> 依赖方向遵守 `ARCHITECTURE.md §3.1`：feature → core + app-shell；`:feature:detail` **不依赖** `:feature:reader`，进正文走 `ReplicaNavigator.openReader`。

---

## 3. 首页（书城）实现对照

### 3.1 结构与几何（实测基准 → 实现）

| 项 | 实测基准 | 实现 |
|---|---|---|
| 顶部三段式 | 状态栏 24dp + 搜索行 47.2dp + 频道行 37.7dp，搜索/频道两行吸顶 | 复用 `:app-shell` 的 `HomeChromeLayout`（`includeStatusBarSpacer=false`，宿主已消费 inset）；48dp/38dp 两行固定于内容区之上即吸顶 |
| 页面底/卡片 | `#F6F6F6` / `#FFFFFF`、卡圆角 8dp、**无阴影** | `Tokens` 取值；`GradientDrawable` 圆角 8dp，未设置 elevation |
| 频道 tab | 8 文案横滑；选中 18sp Bold 黑、未选 16sp `#999`、**无下划线** | `HomeChromeLayout.setChannels` + `onChannelSelected`；推荐/小说有实现，其余 6 个空态占位 |
| 榜单卡 | 387.8×400.4dp、圆角 8dp；5 tab（15sp，选中 Bold）+「完整榜单 ›」；**4+4 双列、左右分页**、右侧窥视下一列 | `RankCardView`：高 400dp、页边距 12dp、`ViewPager2`（页内 4+4、内部 RecyclerView 右 padding 16dp 实现窥视）；tab 无 ripple |
| 榜单行 | 行高 65.9≈66dp；书封 44.2×65.9dp（2:3）；序号 22dp；书名 14sp 2 行；元信息 12sp（金 `#D7A461` + 灰 `#999`） | `RankRowView`（44×66 封面、22dp 序号、14sp/12sp、金色 review_tag Span） |
| 爆款 feed | 2 列不等高瀑布；卡宽 189.7dp；列距 8dp；页边距 12dp；封面 2:3 | `StaggeredGridLayoutManager(2)` + 卡宽自动 = (411.4−24−8)/2 = 189.7dp；`FeedSpacingDecoration`（12/8/12dp）；`HomeCoverView` 强制 2:3、`clipToOutline` 8dp |
| 爆款卡内部 | 左上「爆款」角标 `#F64623`/12sp 白；图上评分 16sp Bold 白；书名 14sp；描述 12sp `#999` 2 行；No.x 金 10% 底标签 | `BookFeedCardView` 全部对齐 |
| 悬浮球 | 右下 44.2dp 对话/反馈圆钮 | **未实现**（反馈入口范围外；长按书卡已覆盖负反馈需求） |

### 3.2 小说频道 / 其他频道 / 分类

- **小说频道**（`02-channel-novel.md`）：筛选 chips 行（完结 / 一年内上架 / 200万字以上 / 男生 / `∨`，14sp、浅灰 `#EEEEEE` 底）+ 双列书卡（复用爆款卡样式、隐藏「爆款」角标、封面 2:3）。筛选**选中态无实测证据**，按品牌橙 10% 底推断实现；筛选不改变数据（mock 无筛选接口）。
- **其余 6 频道**：显示「「X」频道暂无实测数据」空态（T08-4 要求"其余频道显示空态页 + 记录差异"）。
- **分类 Tab / 首页「分类」入口**：`CategoryFragment` 占位页，显式标注"无 C 组实测证据"（`visual-spec.md §9`、`WAVE1-STATUS.md §8-7`）。

### 3.3 四态与刷新

| 状态 | 实现 | 触发（便于演示） |
|---|---|---|
| 正常 | 榜单卡 + 瀑布 feed | `key_mock_scenario=normal`（默认） |
| 加载 | 内容区中央**四点圆形橙红动画**（无文案/骨架屏，`FourDotLoadingView` 900ms 呼吸） | 冷启动 / 重试 |
| 空 | 灰字 14sp `#999` + 品牌橙胶囊「重新加载」 | `key_mock_scenario=empty`（feed 空） |
| 错误 | 「网络出错，请点击重试」灰字 + 橙色胶囊「重试」，**手动重试、不自动刷新** | `key_mock_scenario=error` |
| 下拉刷新 | 自定义 `PullRefreshLayout`：页顶下拉内容 0.5 阻力下移（上限 96dp）、顶部同一四点动画、松手 ≥56dp 触发；刷新完成整体替换内容并回弹 | 页顶下拉 |
| 慢加载 | 加载态持续（四点动画） | `key_mock_scenario=slow`（1.5s 延迟） |

> mock 场景由 `:core:data` 的 `AppSettingsStore.mockScenario` 驱动，本组未改动该层。

### 3.4 交互

- **tab / 书卡无按压态、无 ripple**：全部使用纯 `TextView`/自定义 View + 点击监听，未使用 Material ripple。
- **点击书卡** → `ReplicaNavigator.openDetail(bookId, from="home")`（先到扉页；见 §7-1 与实测入口链的差异）。
- **长按书卡/榜单行** → 底部负反馈弹层：蒙层 **黑 60%**（`backgroundDimAmount=0.6`）、白色底顶部两角 16dp、拖动把手、标题「选择不喜欢的理由」、**8 个理由 2 列 chip**（底 `#F7F7F7`）、底部链接「完善兴趣爱好，推荐更准 ›」、**外点关闭**；多选 + 提交（选中态/提交行为无实测证据，推断实现）。
- **频道切换保留滚动位置**：推荐/小说/占位页为 addView 后 show/hide，各自 RecyclerView 状态保留（对齐 `interaction-matrix.md §6.5` 实测"0.00% 变化"）。
- **榜单 tab 切换**：无动画，异步只换榜单卡分页（保留 feed）。

### 3.5 完整榜单页（`RankFullActivity`，T08-5）

- 顶部标题区 156dp：`#FAF5F2 → #FFFFFF` 渐变、32sp Bold `#592D00` 大标题（随所选榜单变化）、14sp 副标题「根据阅读热度排行」、左上 `‹` 返回。
- 分类 Tab 行 49dp：小说/出版/短剧/漫剧/听书/短篇（小说选中 18sp Bold；其余显示"暂无 mock 数据"空态）。
- 左侧榜单类型栏 **80dp**、11 项（推荐榜/完本榜/新书榜/书友榜/追更榜/黑马榜/巅峰榜/书荒榜/礼物榜/阅读榜/作者榜），选中 14sp Bold 黑 / 未选 `#999`；有 mock 数据的是推荐/完本/新书/巅峰/漫剧 5 个。
- 右侧列表：行高 86dp、排名区 55dp（1 名金 `#DCAD6D`、2 名橙、3 名灰蓝推断、4+ `#B3B3B3`）、书封 44×62dp、书名 14sp、元信息 12sp。
- 加载/错误/空三态复用同一套视图；行点击 → `openDetail`。

---

## 4. 详情扉页实现对照（`:feature:detail`）

| 项 | 实测基准（`07-book-detail.md`） | 实现 |
|---|---|---|
| 载体 | 原版无独立详情 Activity，详情 = ReaderActivity 封面页 | `BookDetailActivity`（冻结 FQN），即"扉页等价页"（见 §7-1） |
| 底色 | 米黄纸 `#E8E3CE`（顶部略深渐变） | 根视图纸色（`DetailColors.PAPER`）；未做顶部渐变带（证据缺口） |
| 书封 | 138.7×200.4dp、圆角 6dp、**无投影** | `DetailCoverView` 139×208dp（2:3）、圆角 6dp、无 elevation；`render(book, state)` 为 T12-4 冻结 API |
| 书名 | 居中 22sp Bold，最多 2 行 | 22sp Bold 2 行 |
| 作者 | 头像 20dp + 作者名 14sp + 「+ 关注」胶囊 42×22dp | 同结构（关注按钮无登录流程，仅样式） |
| 三项指标 | 评分 24sp Bold + 12sp 单位/说明；评分/正在阅读/字数三栏等分 | 24sp Bold + 12sp，三栏 `weight=1` |
| 简介 | 标签行（12sp 浅底胶囊）+ 正文 2 行 14sp + 「更多」蓝字 | 同结构；蓝字 `#1367C8`（`core:ui` 未导出，见 §7-6） |
| 底部提示 | 「← 左滑开始阅读」浅色描边胶囊 14sp；**无"开始阅读"按钮** | 同（刻意不加按钮） |
| 滚动 | **整屏不可滚动**（两次下滑 SHA 不变） | 无 ScrollView，固定高度纵向布局（实测内容 ~620dp 适配 914dp 屏） |
| 三态 | 加载 / 内容 / 错误（手动重试） | 四点动画 / 内容 / 「网络出错，请点击重试」+ 橙色「重试」胶囊 |
| 左滑进正文 | 跟手 1:1 水平平移（旧页左出、新页右入）；松手缓出补齐 **180–350ms**；无回弹/淡入 | `SwipeToReadLayout` + `SwipeToReadController`：阈值 **0.35W**（实测成功用例 0.69W，下限未测）、快速轻扫（<−600px/s）也可进入；补齐时长 `180 + 170×progress`（钳制 180–350ms），`DecelerateInterpolator`；补齐后 `ReplicaNavigator.openReader(showCover=false)` |
| 点击进正文 | 无 | 不实现（唯一入口是左滑） |

---

## 5. 接口使用（冻结接口，未重定义）

| 接口 | 使用点 |
|---|---|
| `core:data` `BookRepository.getRankTabs/getRank/getBookList/getBookDetail` | `HomeDataLoader`、`HomeFragment`、`RankFullActivity`、`BookDetailActivity`（经 `ShellServices.data`） |
| `core:model` `BookSummary/BookDetail/RankTab/RankPage/RankItem/CatalogSummary/CategorySchema` | 全链路数据模型 |
| `core:ui` `Tokens.Colors/Dimens/TypeSizes` | 所有颜色/尺寸/字号 |
| `core:net` `ListKind.RECOMMEND`（`MockScenario` 由 data 层消费） | 首页 feed / 频道卡 |
| `app-shell` `ReplicaNavigator.openDetail/openRankFull/openReader/openSearch`、`HomeChannel`、`ReaderLaunchParams`、`ReplicaExtras`、`ShellServices`、`ShellTab`、`HomeChromeLayout` | 导航 + 首页容器复用 |
| `app-shell` 冻结 FQN | `feature.home.HomeFragment`、`feature.home.CategoryFragment`、`feature.home.RankFullActivity`、`feature.detail.BookDetailActivity`（均按 WAVE1-STATUS §5.2 候选名实现） |

---

## 6. 单测（新增 42 个，0 失败）

| 模块 | 测试类 | 用例 | 覆盖 |
|---|---|---|---|
| `:feature:home` | `HomeReducerTest` | 10 | 四态转移、刷新保留内容、刷新失败不打断内容、切榜/越界钳制、切频道 |
| | `RankPageChunkerTest` | 4 | 8 条→1 页 4+4、10 条→2 页、空列表、非法 pageSize 回退 |
| | `HomeCardMapperTest` | 4 | 卡片字段/评分"9.6分"/No.x、频道卡无角标、6/8 位 HEX 主色解析、非法回退 |
| | `NegativeFeedbackTest` | 5 | 8 理由顺序、2 列布局、toggle、提交载荷顺序稳定、未知 code 忽略 |
| | `HomeChannelsTest` | 3 | 8 频道文案、仅推荐/小说实现、下标越界回退 |
| `:feature:detail` | `DetailReducerTest` | 4 | 初始加载、内容、错误默认文案、重试 |
| | `SwipeToReadControllerTest` | 7 | 跟手钳制、0.69W 完成、短拖取消、快速轻扫完成、阈值边界、补齐时长 180–350ms、宽度 0 不崩 |
| | `DetailFormattersTest` | 4 | 万单位/一位小数、点评推断、字数单位切换、评分/连载状态 |
| | `DetailNavigationTest` | 1 | 阅读器参数（bookId/名称/封面/from=detail/showCover=false/targetParagraph=-1） |
| 合计 | 9 类 | **42** | 全绿（`gradle test` 含 debug+release 变体） |

---

## 7. 偏离项 / 差异（供主控裁决）

| # | 偏离 | 原因 / 影响 |
|---|---|---|
| 1 | **首页书卡点击 → `openDetail`（本组扉页）→ 左滑 → `openReader(showCover=false)`**；而不是一步 `openReader(showCover=true)` 直达 ReaderActivity 封面页 | `:feature:reader` 当前**没有 `MODE_COVER`**（`WAVE1-READER-STATUS.md §7-1`，书封页待 T12 的 `DetailCoverView` 接入），`openReader` 会直接进正文。为保留"点书先看扉页"的实测体验，把扉页放在 `:feature:detail`。待 reader 接入书封页后，`HomeFragment.openBook` 改一行即可回到 `openReader(showCover=true)`（代码已留注释）。 |
| 2 | 榜单卡行距取 20dp、卡内底部留 19dp | 实测行 pitch 83.4dp − 行高 65.9dp ≈ 17.5dp；为对齐 4dp 栅格且保持卡高 400dp，取 20dp。 |
| 3 | 榜单卡"右侧窥视下一列"取 16dp | 实测只给出"分页窥视设计"文字（`T08-2`），未给像素值；用 `ViewPager2` 内部 RecyclerView 右 padding 实现。 |
| 4 | 爆款 feed 的"不等高"由描述行数 + No.x 标签有无产生 | mock 卡片结构一致且封面固定 2:3；原版不等高成因无逐卡证据。未做像素比对。 |
| 5 | 首页搜索条文案固定「搜索书名/作者」 | `HomeChromeLayout` 既有实现；原版为轮换热词，未采集到热词接口。 |
| 6 | 详情「更多」蓝字 `#1367C8`、米黄纸等 `core:ui` 未导出 token，以常量落在 feature 内 | 颜色 token 只应定义在 `:core:ui`（`ARCHITECTURE §5`）；本组不能改 core，登记为偏离，建议 T05 补 `token_blue_link_light`/详情纸色导出。 |
| 7 | 详情三项指标中「点评人数」= `readCount / 50000` | mock `BookSummary` 无点评数字段；推断值，并在单测中固定口径。 |
| 8 | 小说频道筛选 chips 选中态为品牌橙 10% 底（推断） | `02-channel-novel.md §4` 明确"选中态未采集"；筛选不改变数据（mock 无筛选接口）。 |
| 9 | 负反馈弹层为多选 + 「提交」按钮 | 实测只拍到 8 chip + 链接，未采到选中态/提交行为；提交仅写日志（无服务端接口）。 |
| 10 | 加载动画 900ms 呼吸节奏、下拉阈值 56dp/上限 96dp | 实测只确认"四点圆形动画/下拉出现"，未给时长与阈值。 |
| 11 | 详情底色固定米黄纸，未跟随 `ReaderSettingsStore` 主题 | 实测默认即米黄；夜间/白纸态待 C/E 补采。 |
| 12 | 详情未做顶部渐变带、听书胶囊、热门书评/评论列表 | 证据不足（渐变带 y<850 只是采样推断）或超出 T12 必做范围；书评在 mock 中无数据。 |
| 13 | 悬浮球（首页右下 44dp 反馈钮）未实现 | 反馈链范围外；长按书卡已覆盖负反馈核心需求。 |
| 14 | 未做真机/模拟器动态验收（截图、像素比对、滚动/手势实测） | 遵守 `RESEARCH-CONVENTIONS.md §3` 设备互斥与"静态工作优先"；留 T17/T19。 |

---

## 8. 未实现清单

1. 首页其它 6 频道页（经典/知识/听书/看剧/视频/短篇）：仅空态占位（无实测证据）。
2. 分类页（`CategoryFragment`）：占位（无实测证据）。
3. 完整榜单：出版/短剧/漫剧/听书/短篇分类、以及 11 个榜单类型中无 mock 数据的 6 项，仅空态。
4. 搜索页、书架、我的由其它 feature 组实现；首页搜索条/分类入口的跳转已接好（目标就绪即生效）。
5. 悬浮球、书荒广场卡（`ARCHITECTURE §2.2` 范围外，T08-6 要求移除）、登录/关注真实流程。
6. 详情：听书胶囊、「更多」展开完整简介、热门书评/书评列表、关注/登录流程。
7. 下拉刷新分页加载更多（上拉）：`interaction-matrix.md §5.3` 未实测。
8. 图片加载（Coil/真实 webp）：mock 封面为 `color_dominate` 纯色占位（T04 既有决定）。

---

## 9. 需要主控 / :app 侧配合的事项

1. **无需 :app 改动**：`RankFullActivity`、`BookDetailActivity` 已在本模块 manifest 注册，合并后 Manifest 已确认包含二者（§1.1）。
2. **阅读器书封页（T14-7）接线（建议）**：若主控希望还原"点书卡直达 ReaderActivity 封面页"的栈结构，请让 reader 侧实现 `MODE_COVER` 并复用 `com.example.novelreplica.feature.detail.ui.DetailCoverView.render(book, state)`；随后把 `HomeFragment.openBook()` 改调 `ShellServices.navigator.openReader(ReaderLaunchParams(..., showCover=true))` 即可，无需其它改动。当前 `gradle test` 不因此阻塞。
3. **`:feature:detail` 已提供 reader 可复用的公开 API**：`DetailCoverView.render(book, state)`（另见 `DetailFeature.BOOK_DETAIL_ACTIVITY_FQN`）。reader 的 gradle 已声明 `:feature:detail` 依赖，可直接 import。
4. **补证据请求**：分类页、其它频道页、详情夜间/白纸态、负反馈选中态、下拉刷新阈值、榜单卡窥视宽度；对应补采后可去掉本文件 §7 的推断项。
5. **颜色 token 补齐请求（T05）**：`token_blue_link_light`（`#1367C8`）、详情纸色/次要文字色已在 `core:ui` 有部分（`reader_bg_yellow` 等），但"更多蓝字"与"纸色胶囊描边"缺 token；建议统一后再把 feature 内的字面值迁走。

---

## 10. 复现

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:home:testDebugUnitTest :feature:detail:testDebugUnitTest

# 四态演示（安装 APK 后，先改 mock 场景再进书城）
# adb shell am start -n com.example.novelreplica/.shell.MainActivity
# 场景键 key_mock_scenario ∈ normal / empty / error / slow（AppSettingsStore，prefs app_settings）
# 详情扉页直启（debug 预览）：
# adb shell am start -n com.example.novelreplica/com.example.novelreplica.feature.detail.BookDetailActivity \
#   --es book_id 9000000000000000001
```
