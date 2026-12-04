# P15 / task-34 视觉收敛记录（首页 · 完整榜单 · 书架）

- **任务**：task-34「P15 首页/榜单/书架视觉收敛」
- **负责人**：impl-p15（P15 视觉收敛工程师）
- **时间**：2026-11-23 20:11–20:35（+08:00；设备采集 20:24–20:28）
- **依据**：`comparison/visual-comparison-v5.md`、`issues/VS-visual.md`、`issues/ACC-final-001-remaining-gaps.md`、
  `design-spec/original/pages/{01-home-recommend,09-rank-full,04-tab-bookshelf}.md`；
  原版 `research/screenshots/original/{010,031,053,054}` + **原版 UI 树** `research/runtime/ui-{010,031}-*.tree.txt`
- **被测包**：`app-debug.apk` **8,259,817 B**，SHA-256 **`1360194A885BC4D008D9D7E94FC2916A78BC25F5CC7EB0292A643C0BFB60FBEC`**
- **设备**：MuMu Android 15 1080×2400@420dpi；`tools\mumush.cmd`（root）+ `node tools/capture.mjs`；HTTP 安装 + `pm clear`；设备锁 owner `p15`（ttl 1200，已 release）
- **产物**：P15 帧 `research/screenshots/replica/97{8,9}-p15-*`、`981-p15-shelf-with-book`；指标 `comparison/measurements/p15-v6-visual.txt`；对照 `comparison/visual-comparison-v6.md`

> 口径：只对同为 1080×2400 的帧做像素 diff，`changed_gt8%` 为主判据；mock 内容（书名/封面/热度/进度）差异不计缺陷。
> 本轮**没有**复制原版素材：封面为色块占位、装饰为自绘 Canvas、列表为原版文案。

---

## 1. 主判据（before → after）

| # | 对照对（原版 ↔ 复刻） | before 帧 | after 帧 | before | **after** | Δ |
|---|---|---|---|---|---|---|
| 1 | 首页 010 | `977-fv3-home-final` | `978-p15-home` | 46.75% | **41.83%** | **−4.92pp** |
| 2 | 完整榜单 031 | `605-v3-rank-full` | `979-p15-rank-full` | 29.46% | **24.58%** | **−4.88pp** |
| 3 | 书架(有书) 053 | `607-v3-shelf-with-book` | `981-p15-shelf-with-book` | 54.29% | **48.85%** | **−5.44pp** |

剩余差异的构成（子区域，详见 measurements）：
- 首页：header 17.95% / 榜单卡 26.02% / **爆款 feed 70.88%**（mock 色块封面 + mock 文案，占整页 40% 面积）；
- 榜单：侧栏 6.84% / 列表 16.64% / 标题装饰 58.99%（原版是照片级云纹+特制字体，本轮仅渐变近似）；
- 书架：header 36.27% / 网格 50.68%（原版 9 本真实封面，复刻 1 本 mock 色块）。

---

## 2. 首页：逐项（原版值 / 复刻修前 / 复刻修后）

| 项 | 原版 010（px 证据） | 修前复刻（977） | 修后复刻（978） | 改动 |
|---|---|---|---|---|
| 顶部三段总高 | app_bar `[0,63][1080,273]`=210px（UI 树） | 200px（search 100 + channel 100） | **210px** | `HomeChromeLayout.CHANNEL_ROW_HEIGHT_DP` 38→**42dp**（100+110px） |
| 频道行文字 ink | y198–243 | y192–237（−5.5px） | **197–242** | 同上（行高增加使文字居中下移） |
| 搜索胶囊 | `[32,63][854,163]` 822×100px、r=19dp、`#FFF` | `[32,63][854,163]`（已命中） | 不变 | 无需改（核对确认） |
| 「分类」入口 | `[880,63][1048,162]` 168×99px 白胶囊+宫格+计数 | 已命中（P10 修） | 不变 | 无需改 |
| 频道 Tab 间距 | 相邻起点 136–137px | 136px | 136px | 无需改（逐项核对一致） |
| 榜单卡高度 | 白底 y284–**1334**（1050px=400dp） | y274–**1280**（1006px） | **y284–1335（1050px）** | `RankCardView.onMeasure` 强制 400dp |
| 榜单卡顶 | y284 | y274（−10px） | **284** | 由顶部三段 +10px 联动 |
| 榜单行列 top | 433/638(右652)/857(右871)/1076(右1098) | 424/650/876/1102（pitch 226px） | **434/649/864/1079**（pitch 215px） | 行距 20dp→**16dp**；pager 324dp→**312dp** |
| 右列书封 x | 593–708（左列 73–188、列距 52px） | 532–647（−61px） | **594–709** | 页内 padding 左右 16dp→**左 16/右 0**；列宽改**固定 178dp**、列距**20dp**；取消「窥视下一页」16dp 留白 |
| 卡内 tab 行文字 ink | y344–383 | y339–380（−5px） | y339–380 | 未改（行高 25dp 内居中，差 5px 属字体 metrics） |
| 爆款 feed 顶 | 1356 | 1313（−43px） | **1355** | 卡高修复 + 卡下间距 12dp→**8dp**（原版卡底1334→feed1356=22px） |
| 爆款封面 | 498×697px（高/宽 **1.40**，UI 树 `[32,1356][530,2053]`） | 498×747px（1.50） | **498×696px** | `HomeCoverView` 比例 3/2→**7/5=1.4**（详见 §5） |
| 爆款卡角标 | 「爆款」78×51 @(58,1382)、底 `#F64623` | 94×55 @(53,1334) | **78×51 @(58,1381)** | 角标 padding 6/2dp→**4/1dp**；外边距 8dp→**10dp** |
| 评分徽标 | 「9.9分」ink y1987–2032（距封面底 21px） | 随封面下移 50px | 封面回位后 y≈1986 | 随封面比修复联动（未单独改字号） |
| 悬浮球 | `[933,2126][1049,2242]` 116×116 | 已命中（`933,2127-1048,2242`） | 不变 | 无需改 |

**根因说明（榜单卡 1006px→1050px）**：`HomeFeedAdapter` 已给 full-span 条目设 400dp，但 dumpsys 实测
`RankCardView 32,11-1048,1018`（1007px）——StaggeredGrid full-span 路径下该 `LayoutParams` 高度未生效，
底部 19dp padding 被吃掉 44px。本轮在 `RankCardView.onMeasure` 用 `MeasureSpec.EXACTLY(400dp)` 强制，
设备复测 `32,11-1048,1061`=1050px，与原版逐像素对齐。

---

## 3. 完整榜单：逐项（原版 031 / 修前 605 / 修后 979）

| 项 | 原版 031 | 修前 | 修后 | 改动 |
|---|---|---|---|---|
| 侧栏项高（pitch） | 131px（ink 610/741/872/1003/1135/1266/1394/1528/1660/1791/1922） | 105px（575→1626） | **131px（609→1920，逐项 ≤3px）** | `SIDEBAR_ITEM_HEIGHT_DP` 40→**50dp** |
| 侧栏首项位置 | ink 610（body 539 + 21 + 居中） | 575 | **609** | 侧栏容器 `paddingTop 8dp` |
| 列表首行行顶 | 592（body 539 + 53px 空条） | 570 | **592**（dumpsys `0,53-870,279`） | RecyclerView `paddingTop 20dp` |
| 行高 | 226px（86.1dp） | 226px | 226px | 无需改 |
| 行内布局 | 书封顶对齐行顶（320,592）；书名 ink 630；元信息 693 | 书封 396；书名 650（CENTER_VERTICAL 致 +58） | **书封 320；书名 629；元信息 690** | 行 `gravity` CENTER→**TOP**；padding 左 16→**8dp**；序号列 55→**34dp**；文本列 paddingTop **10dp**（书名） |
| 分类 Tab 起点 | 43/194/327/464/602/737 | 43/215/370/528/687/844 | **43/194/328/465/603/739** | 分类项间距 28→**20dp** |
| 返回箭头 | ink x45–69 / y98–141 | x52–73 | x47–70 | back view `marginStart 2dp→0`、`topMargin 17→24dp` |
| 顶部装饰渐变 | `#FAF5F2`→白 + 云纹照片纹理 + 桂冠 | 自绘渐变+桂冠（P10 已补） | 不变 | **未改**（纹理无法在无素材前提复刻，见 §7） |
| 大标题 | ink y231–297（宽 289px） | y232–311（同宽、更高：字体 metrics 差异） | 不变 | **未改**（不复制原版字体，见 §7） |

---

## 4. 书架：逐项（原版 053 / 修前 607 / 修后 981）

| 项 | 原版 053 | 修前 | 修后 | 改动 |
|---|---|---|---|---|
| header 高度 | 208.5px（63→271.5） | 200px（76dp） | **207px（79dp）** | `HEADER_HEIGHT_NORMAL_DP` 76→**79dp** |
| header 内部行高 | 标题 ink 中心 105.5；chips y162–240 | 标题行 40dp + chips 行 36dp | **标题行 30dp + chips 行 49dp** | `HEADER_TITLE_ROW_DP` 40→30、`HEADER_CHIPS_ROW_DP` 36→49 |
| header 底色 | x=540 竖扫 `#F6FCF2`(y0) → `#F9FFF9`(y260) | 纯白（`#FFFFFF`） | **`#F4FEF2`→白 渐变**（y0=244,254,242 / y200=251,255,251） | `buildNormalHeader` 加 `GradientDrawable(TOP_BOTTOM, shellTopColor("SHELF")→shelfPageBackground())`；夜间单色 |
| chips 行竖位 | chip y162–240（79px 高） | y176–254 | **y167–246** | header 行高调整联动（5px 余量=字号 metrics） |
| chips 横向 | 全部/阅读/听书/短剧，chip 间 22px | 起 x42、间 21px | 起 x42、间 21px | 无需改（核对一致） |
| 网格三列 | 封面 x49–332 / 393–676 / 737–1020（pitch 344px，空隙 61px） | x43–370（328px，pitch 339，空隙 21） | **x53–339（286px，pitch 344，空隙 58）** | 网格 `padding` 12dp→**`GRID_PAGE_H_DP=9dp`**；卡内边距 4dp（仅左）→**左右各 11dp** |
| 封面比 | 284×398 = **1.40** | 328×492 = 1.50 | **286×400 = 1.40**（dumpsys `29,0-315,400`） | `ShelfMetrics.COVER_HEIGHT_RATIO` 1.5→**1.4** |
| 网格首行 y | 282 | 274 | **281** | header +7px 联动 |
| 进度文字 | 「2集/134集」「第1章, 我叫郝大力」等真实进度 | 「已读 0%」 | 「已读 0%」 | **不改**：复刻书架只有阅读域 mock 进度（内容差，见 §7） |
| 子 Tab / 右侧入口 | `书架 历史 收藏 圈子`（历史选中）+ 搜索图标 + ⋮ | `书架` 选中（书架 Tab）+「搜索 筛选∨」文字 | 不变 | **不改**：本次按 053 只校准几何；图标/子 Tab 选中态属既有 V-SHELF-10/VS-P3-10（未纳入本任务） |

> 关于 054（书架下滚一屏）：复刻书架当前只有 1 本 mock 书，**无法产生第二屏**，故 054 无对应复刻帧；
> 已在 `comparison/visual-comparison-v6.md §5` 如实登记为「内容量差，非实现差」。

---

## 5. 封面比例 1.40 的跨页证据（本轮新发现）

三处独立证据一致指向 **高/宽 = 1.40（7:5）**，而非设计文档沿用的 2:3：

| 位置 | 原版 bbox（px） | 比例 | 来源 |
|---|---|---|---|
| 首页爆款卡 | `[32,1356][530,2053]` = 498×697 | 1.400 | `ui-010-home-recommend.tree.txt` |
| 完整榜单行 | `[320,592][436,755]` = 116×163 | 1.405 | `ui-031-rank-full.tree.txt` |
| 书架网格 | 284×398 | 1.401 | 053 截图像素量取 |

实现层：`HomeCoverView.COVER_HEIGHT_RATIO = 1.4f`（默认 wrap 测量）、`ShelfMetrics.COVER_HEIGHT_RATIO = 1.4f`；
榜单行/首页榜单卡仍用显式尺寸（44×62dp、44×66dp 容器），保持原版实测值不变。

---

## 6. 验证

| 项 | 命令/方式 | 结果 |
|---|---|---|
| 构建 | `gradle assembleDebug` | **BUILD SUCCESSFUL**（8,259,817 B / `1360194A…FBEC`） |
| 测试 | `gradle test` | **BUILD SUCCESSFUL**，796 用例 / 0 失败 / 0 错误 |
| 新增测试 | `P15GeometryTest`(3) + `P15ChromeGeometryTest`(2) | 锁死榜单卡 400/312/16/178/20dp、封面比 1.4、榜单 20/50/8/20/86dp、首页 38+42dp |
| 安装 | HTTP `python -m http.server 8000` → guest `busybox wget` → `pm install -r -t` | 成功；设备内 sha 与宿主一致 |
| 冷启动 | `pm clear` + `am start -W` | **COLD 373ms** |
| 崩溃 | `logcat -b crash` / `FATAL EXCEPTION` / `ANR in` | **0 / 0 / 0** |
| 回归 | 阅读器菜单帧 `980-p15-reader-menu` | sha256 `a3443e1c5f2b…` 与 P12 `901-p12-reader-tts-ball` **完全相同**（零回归） |
| 设备锁 | `node tools/device-lock.mjs acquire/release --owner p15` | acquire ttl 1200 → 结束 release |

---

## 7. 未收敛 / 不修（如实登记）

1. **原版字体不可复制**：两版同为 32sp 的榜单大标题，原版 ink 高 61px、复刻 79px（宽度相同）——原版使用
   自有字体（CJK 更扁宽），复刻仅系统字体。属「不复制原版素材」约束下的固有差，标题区 58.99%。
2. **顶部云纹照片纹理**：031 头部是位图云纹 + 暖桃光晕，复刻为 Canvas 渐变 + 桂冠近似（P10 已实现），
   本轮未再改动；色值停点已对齐，纹理细节不可近似到像素级。
3. **爆款 feed 70.88%**：mock 封面为色块占位（原版为版权封面图），2 列 × ~700px 高 ≈ 整页 27% 面积必然
   全差；文案/书名/热度亦为 mock。几何已对齐（封面 bbox 差 ≤1px）。
4. **书架内容量差**：原版 053 为「历史」子 Tab、9 本书（真实封面，2 行网格）；复刻为「书架」Tab、1 本
   mock 书 → 网格区 50.68% 主要为「空白 vs 内容」。子 Tab/搜索图标/⋮ 属既有 VS-P3-10、V-SHELF-10，未纳入本任务。
5. **首页榜单第 2 页窥视**：原版右列是在卡片内被右缘裁切（证据：原版书名到 x1038、卡右缘 1049）；本轮已按此
   实现并删除「下一列窥视」留白。当前页右列裁切边与原版差 ≤2px，**不是**未收敛项，仅记录口径变化。

---

## 8. 证据索引

| 内容 | 路径 |
|---|---|
| P15 复刻帧（1080×2400） | `research/screenshots/replica/{978-p15-home,979-p15-rank-full,980-p15-reader-menu,981-p15-shelf-with-book}/` |
| 指标原文 | `comparison/measurements/p15-v6-visual.txt` |
| 差异图/叠图 | `comparison/diff-v6/{home-010-vs-978,rank-031-vs-979,shelf-053-vs-981}/` |
| 对照报告 v6 | `comparison/visual-comparison-v6.md` |
| 原版树（几何基准） | `research/runtime/ui-010-home-recommend.tree.txt`、`ui-031-rank-full.tree.txt` |
