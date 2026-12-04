# VISUAL-FIXES — task-28 / P10 视觉收敛（顶部/悬浮球/搜索底/榜单头/封面比/书架 chips）

- **任务**：task-28（P10 视觉收敛）；本文件为验收依据 `V-<ID>` 的逐项「证据 → 改动 → 结果」。
- **负责人**：impl-visual2
- **时间**：2026-11-23 18:42–19:06（Asia/Shanghai）
- **输入依据（已 read）**：`issues/ACC-final-001-remaining-gaps.md`、`comparison/visual-comparison-v2.md`、`issues/VS-visual.md`、`design-spec/original/visual-spec.md`、原版 `research/screenshots/original/{010,014,015,017,028,031,053}`、复刻 `research/screenshots/replica/5xx-final-*`（v2 基线帧）。
- **改动边界**：只改 `implementation/android/**`、`research/screenshots/replica/**`、`comparison/**`；未改 `research/`（研究文档）、`design-spec/`、`architecture/`、`issues/`、`tests/`；**未复制原版素材**（桂冠/图标/渐变全部自绘或矢量近似），未接原服务。
- **设备**：MuMu Android 15，1080×2400@420dpi；adb 主机侧转发仍不可用，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner visual2 --ttl 1500` → 结束 `release`。

---

## 0. 结论总表

| # | 差异 ID | 级别 | 结论 | 关键证据（v2 → v3） |
|---|---|---|---|---|
| 1 | V-HOME-01 首页顶部底色 | P2 | **已收敛** | 状态栏带 `#F6F6F6 → #EDF6EB`；`(540,50)=#EDF6EB`；状态栏带子区域 changed_gt8 **96.85% → 28.86%** |
| 2 | V-HOME-05 / V-MINE-05 悬浮球 | P2 | **已收敛**（含根因修复） | 修复 `onMeasure` 子 View 未测量缺陷；三页 44dp 球体可见，球心 `#FC7B3B`；首页球区 **42.60% → 23.37%**、我的 **87.21% → 67.01%** |
| 3 | V-SEARCH-01/02 搜索页底/搜索框 | P2 | **已收敛** | 入口页页底 `#FFFFFF`、胶囊 `#F7F7F7`；页边 **100% → 0%**、顶部 300px **73.76% → 15.66%** |
| 4 | V-RANK-01/02 完整榜单顶部 | P2 | **结构收敛** | 5 段渐变 + 暖桃光晕 + 白弧 + 左右金桂冠自绘；分类行回到 y≈410px，列表区 **21.36% → 20.86%** |
| 5 | V-DETAIL-04 详情封面比 | P3 | **已收敛** | 2:3 → **3:4**（365×486px vs 原版 364×484px），底部提示钉底；封面框 **89.55% → 87.79%** |
| 6 | V-SHELF-03 筛选 chips（可选第 6 项） | P2 | **已收敛（真实过滤）** | chips 行 `全部/阅读/听书/短剧 + 筛选｜编辑`；听书/短剧显示范围裁剪空态；chips 区 **86.45% → 75.68%** |

**构建/测试**：`gradle test` + `assembleDebug` 通过；**702 次用例执行（136 套件）/ failures=0 / errors=0**（P8 基线 668，本轮 +34 次执行）。  
**APK**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，**8,259,817 B**，SHA-256 `8D61714F584EDD553D4E02EA22E0DC053EE4171D89D09117A9FF32EC349A4C6C`（设备内 `base.apk` sha 一致）。  
**设备抽验**：`pm clear` 后 HTTP 安装新包 → 过首启门 → 逐页截图 `research/screenshots/replica/60x-v3-*`；`logcat -b crash` 空、`FATAL EXCEPTION|ANR in` 计数 **0**。  
**对照报告**：`comparison/visual-comparison-v3.md`；指标原文 `comparison/measurements/p10-v3-pairs.txt`；差异图 `comparison/diff-v3/<pair>/`。

---

## 1. V-HOME-01 首页顶部底色 `#F6F6F6 → #EDF6EB`

### 证据
- 原版 010：`(540,20/50)=#EDF6EB`、`(540,220)=#F0F5EE`、`(540,280)=#F4F6F1`（顶部为 `#EDF6EB → #F4F6F1` 渐变）。
- 复刻 v2（`503-final-home`）：`(540,50)=#F6F6F6`，仅 y≥63 的搜索行下面是渐变——**状态栏带没有跟着首页色**。

### 改动
| 文件 | 改动 |
|---|---|
| `app-shell/.../MainActivity.kt` | `applySkinBackground(tab)` 把 `shellContent`（消费状态栏 inset 后露出的那层）底色改为 `AppSkin.shellTopColor(tabName)`；`selectTab` 时同步调用。底栏仍用 `AppSkin.tabBarBackground()`（`#FAFAFA`），避免覆盖成页底灰。 |
| `core/ui/.../AppSkin.kt` | 新增 `shellTopColor(tabName)`：HOME `#EDF6EB`（= 首页容器渐变起点，拼接无断层）、MINE `#EDF7EB`（015 实测）、SHELF `#F4FEF2`（053 实测）、其它页 `#F6F6F6`；夜间统一深色页底。新增 `LIGHT_MINE_STATUS` / `LIGHT_SHELF_STATUS` 常量。 |

### 结果
- 601/603/602 截图：状态栏带分别为 `#EDF6EB` / `#EDF7EB` / `#F4FEF2`；首页状态栏带子区域 changed_gt8 **96.85% → 28.86%**（余量为状态栏时间/信号图标本身）。
- 回归测试：`AppSkinTest.shell status bar band uses measured per-tab colors`（日/夜 + HOME 与 `homeTopColor(top=true)` 同值）。

---

## 2. V-HOME-05 / V-MINE-05 悬浮球缺失 —— 根因是测量缺陷（不是没写）

### 证据（设备 `dumpsys activity top` 实测）
- 旧 APK 的 View 树里 View 存在且 VISIBLE：
  `ContinueReadingBall{... VFE...C.. 933,2127-1048,2242 #app:id/shell_continue_ball}`，
  但其子层 `android.widget.FrameLayout{... 0,0-0,0}`、`BookIconView{... 0,0-0,0}`。
- 根因：`ContinueReadingBall.onMeasure` 只调 `setMeasuredDimension(44dp,44dp)`，**跳过了 `FrameLayout` 的子 View 测量**；`FrameLayout.onLayout` 用 `child.getMeasuredWidth()=0` 布局，圆球/图标永远是 0×0 → 橙色像素 0，v2 在 `(990,2183)` 只能采到白色。
- 原版 010：球 bbox (933,2126)–(1048,2242)，球心 `#FC7B3B`。

### 改动
| 文件 | 改动 |
|---|---|
| `app-shell/.../ui/ContinueReadingBall.kt` | `onMeasure` 改为 `super.onMeasure(EXACTLY 44dp, EXACTLY 44dp)`，让 FrameLayout 正常测量子层；`ORANGE` 由品牌橙 `#FA6725` 改为原版实测 **`#FC7B3B`**。位置/尺寸常量保持 44dp / 右 12dp / 下 60dp（与原版 bbox 逐像素一致）。 |
| `app-shell/src/test/.../ContinueReadingBallMeasureTest.kt`（新增） | Robolectric：44dp 精确测量后球体/图标均非 0；`ORANGE == #FC7B3B`；三页可见策略。 |

### 结果
- 601/602/603/607 截图右下角出现橙色球；像素采样 `(960,2160)=#FC7B3B`（与原版球心同色）。
- 首页球体子区域 changed_gt8 **42.60% → 23.37%**；我的 **87.21% → 67.01%**（余量为书本图标形状差异）。
- 点击行为不变（读最近阅读/书架第一本 → 阅读器；无记录时明确提示），非假按钮。

---

## 3. V-SEARCH-01/02 搜索页白底 + 灰胶囊

### 证据（按证据实现，未按任务描述"结果页也白底"一刀切）
- 原版 017 **入口页**：`x=30` 列 2395/2400 行 `#FFFFFF`（页底白）；搜索胶囊 `#F7F7F7`、bbox x115–911 / y63–163。
- 原版 019 结果页 / 020 空结果页：整页 `#F6F6F6` + 白卡，胶囊 `#EEEEEE`。
- 复刻 v2：页底 `#F6F6F6`、胶囊白底。

### 改动
| 文件 | 改动 |
|---|---|
| `core/ui/.../AppSkin.kt` | 新增 `searchPageBackground()`（入口页白 / 夜间深色）、`searchInputBackground()`（`#F7F7F7`）、`searchResultPillBackground()`（`#EEEEEE`）。 |
| `core/ui/.../Tokens.kt` + `res/values/colors.xml` | 新增 `SEARCH_PILL_BG = #F7F7F7` / `token_search_pill_bg`（`TokenResourceTest` 同步扩展）。 |
| `feature/search/.../SearchActivity.kt` | `root`/`header` 底色与胶囊底色改为**随状态切换**：Entry/Suggest → 白底 + `#F7F7F7`；Loading/Results/Empty/Error → 页底 `#F6F6F6` + `#EEEEEE`（对齐 019/020 实测）。 |

### 结果
- 604 入口页：`(30,500)=#FFFFFF`、胶囊 `(540,100)=#F7F7F7`；页边区域 changed_gt8 **100% → 0%**，顶部 300px **73.76% → 15.66%**。
- 整页 changed_gt8 由 72.24% 升到 82.81% 的原因已在 `comparison/visual-comparison-v3.md §1` 写清：原版入口页左右内容列分别有 `#FFF8F5` / `#F8F6FB` 底板，复刻没有双列热榜结构（V-SEARCH-03，范围外），旧灰底 `#F6F6F6` 恰好比白底更接近这两块底板——属"缺结构"不是"底色改错"；页边/顶部子区域可反向证明底色修对了。

---

## 4. V-RANK-01/02 完整榜单顶部渐变 + 桂冠

### 证据
- 原版 031：顶部 y0–410px（156dp）横向多段渐变（y=20 行：`(10,20)=#FFF9F9`、`(200,20)=#FEFCFD`、`(540,20)=#F0F9FE`、`(880,20)=#E7F3FF`、`(1070,20)=#DAEDF6`）+ 右上暖桃光晕 `(880,200)=#F5D5AD` + 白色大弧；标题「推荐榜」ink y231–297、两侧金色桂冠；副标题 ink y324–353；分类行 y410–539。
- 复刻 v2（518）：纯白、无桂冠；标题区整体被状态栏 63px 下推（分类行 ink y517–562 vs 原版 454–499）。

### 改动
| 文件 | 改动 |
|---|---|
| `feature/home/.../model/RankHeaderSpec.kt`（新增） | 纯数据/纯函数：156dp 头高、32sp 标题、5 段采样渐变色、暖桃光晕 `#F5D5AD`、桂冠金 `#C9A063`、桂冠中心比例、白弧数；`left/rightLaurelCenterX`、`matchesMeasuredHeader`。 |
| `feature/home/.../ui/RankHeaderDecorView.kt`（新增） | 自绘（不使用原版素材）：横向 5 段 `LinearGradient` + 右上 `RadialGradient` 暖桃光晕 + 2 条白/淡蓝大弧 + 左右镜像金桂冠（茎 Path + 6 片椭圆叶）；夜间退化为 `AppSkin.rankTop()` 深色底。 |
| `feature/home/.../RankFullActivity.kt` | 顶部区改为 `RankHeaderDecorView` 背景 + 绝对落位（返回 top 17dp、标题 top 79dp、副标题 top 118dp，对齐原版 ink 坐标）；`applyEdgeToEdge` 不再消费顶部 inset（装饰画到状态栏下），仅消费底部导航 inset；标题/副标题字号取自 `RankHeaderSpec`。 |

### 结果
- 605：渐变/暖桃光晕/双白弧/左右金桂冠/副标题齐全；分类行回到 y≈410px；列表区 changed_gt8 **21.36% → 20.86%**、分类行 59.82% → 59.77%。
- 头部区域 57.84% → 58.89% 基本持平：原版头部是**照片式青/粉/桃纹理**（非单色渐变），按"不复制原版素材"约束只能手绘近似，逐像素仍差；装饰的存在性由 605 截图与 `RankHeaderSpecTest` 保证（4 用例：采样色/桂冠镜像/头部尺寸/光泽色）。

---

## 5. V-DETAIL-04 详情封面 2:3 → 3:4

### 证据
- 原版 028：书封 bbox x358–721 / y175–657 = **364×484px ≈ 138.7×184.4dp = 3:4**。
- 复刻 v2：约 361×541（2:3，139×208dp），且整页版式被高封面推低。

### 改动
| 文件 | 改动 |
|---|---|
| `feature/detail/.../ui/DetailCoverView.kt` | 新增 `COVER_WIDTH_DP=139` / `COVER_HEIGHT_DP=185`；`onMeasure` 比例 2:3 → **3:4**（UNSPECIFIED 时按高反算宽也改 3/4）。 |
| `feature/detail/.../ui/DetailScreenView.kt` | 封面容器改为 139×185dp、距顶 `COVER_TOP_MARGIN_DP=67`（原版 y175px）；书名上间距 8→16dp；书评区之后插入 `weight=1` 占位把「← 左滑开始阅读」钉到屏底（原版 y2269–2357、距底 16dp）；页面底部 padding 20→16dp。 |
| `feature/detail/src/test/.../ui/DetailCoverSpecTest.kt`（新增） | 3 用例：139×185 与原版 364×484px 换算误差 ≤3px、比例 3:4 且不得回退 2:3、顶部偏移 67dp≈y175px。 |

### 结果
- 606：封面实测 **365×486px（x357–721 / y176–661）**，与原版 364×484 基本重合；提示贴底 y≈2280–2350。
- 封面框子区域 changed_gt8 **89.55% → 87.79%**（余量来自 mock 纯色封面 vs 真实封面图，属内容差异不修）；底部提示区 13.34% → 11.86%。

---

## 6. V-SHELF-03 书架筛选 chips（可选第 6 项）

### 证据
- 原版 053：chips 行 y162–240px（≈30dp 高）：`全部`（选中：底 `#FEEBDB`、字 `#FA6725`）/`阅读`/`听书`/`短剧`，右侧 `筛选 ｜ 编辑`；常规 header 由标题行 + chips 行组成（网格从 y≈264px 起）。
- 复刻 v2：整行缺失（header 只有单行标题）。

### 改动
| 文件 | 改动 |
|---|---|
| `feature/shelf/.../ShelfContracts.kt` | `HEADER_HEIGHT_NORMAL_DP 60→76`（= 标题行 40dp + chips 行 36dp）、`CHIP_HEIGHT_DP=30`；新增 `ShelfFilter`（全部/阅读/听书/短剧）、`ShelfFilterPolicy.apply/emptyHint`（纯函数：全部/阅读 = 全部阅读域书籍；听书/短剧 = 空 + 范围裁剪空态文案）。 |
| `feature/shelf/.../ShelfFragment.kt` | 常规 header 改两行：标题行（书架/历史/收藏/圈子/搜索/筛选）+ chips 行（4 个 chip + 筛选｜编辑）；选中 chip `#FEEBDB` 底 + 橙字（`AppSkin.shelfChipSelectedBackground()`）；`编辑` 进入既有长按多选态；网格/空态/全选改用筛选后的列表；`听书/短剧` 空态显示原因文案。 |
| `core/ui/.../AppSkin.kt` | 新增 `shelfChipSelectedBackground()`（日间 `#FEEBDB` / 夜间 `DARK_CARD`）。 |
| `feature/shelf/src/test/.../ShelfFilterTest.kt`（新增） | 4 用例：ALL/READING 返回全量、AUDIO/DRAMA 为空且空态文案说明原因、chips 顺序/文案、header 两行之和=76dp。 |
| `feature/shelf/src/test/.../ShelfContractsTest.kt` | 旧断言 60→76（并注释新口径来源）。 |

### 结果
- 602/607：chips 行出现；607 选中「全部」为橙字 + `#FEEBDB` 胶囊；608 点「听书」→ 真实过滤为空 + 文案「「听书」类型暂无书籍（复刻范围裁剪）」（不是假按钮）。
- chips 区子区域 changed_gt8：有书 **86.45% → 75.68%**、未登录 **98.15% → 91.56%**；书架状态栏带 64.58%→28.21%（015/053 顶部带色同源修复）。
- 行为回归：长按多选、删除确认框、`加入书架` 均未改动路径。

---

## 7. 构建 / 测试 / 抽验留证

| 项 | 结果 |
|---|---|
| `gradle -p implementation\android test` | **BUILD SUCCESSFUL**；136 套件 / **702 次用例执行 / failures=0 / errors=0**（基线 668，新增 34 次执行：RankHeaderSpec 4、DetailCoverSpec 3、ContinueReadingBallMeasure 3、ShelfFilter 4、AppSkin +3（×debug/release 双变体为主）） |
| `gradle -p implementation\android assembleDebug` | **BUILD SUCCESSFUL**；APK 8,259,817 B，sha256 `8D61714F…4C6C` |
| 安装 | HTTP 路线（宿主 `python -m http.server 8123` → 设备 `busybox wget` → `pm install -r -t`）；设备内 sha 与宿主一致；安装前 `pm clear` |
| 设备抽验截图 | `research/screenshots/replica/601-v3-home`、`602-v3-shelf-empty`、`603-v3-mine`、`604-v3-search-entry`、`605-v3-rank-full`、`606-v3-detail`、`607-v3-shelf-with-book`、`608-v3-shelf-filter-audio`（均 1080×2400 + evidence.json） |
| 崩溃/ANR | `logcat -b crash` 行数 **0**；`FATAL EXCEPTION\|ANR in com.example.novelreplica` 计数 **0** |
| 设备锁 | `acquire --owner visual2 --ttl 1500` → 结束 `release`（已确认 unlocked） |

---

## 8. 未做 / 范围说明

1. **搜索热榜结构**（V-SEARCH-03：13+8 条、双列、查看更多）——本轮只收敛底色/胶囊，未改信息结构（超出 task-28 必修范围）。
2. **我的宫格线性图标**（V-MINE-01 剩余部分）与**阅读设置亮度滑杆配色**（V-SET-03/04）——可选第 6 项选择了影响面积更大的书架 chips，其余留待下一轮。
3. **榜单头照片纹理**无法在不复制原版素材的前提下逐像素复现，按"手绘近似 + 结构对齐"交付，并在 v3 对照中如实记录色差。
4. 所有 mock 内容差异（书名/封面/评分/热榜文案/评论）按 v1 既定口径不修。
