# SEARCH-FIX — task-29 / P11 搜索入口双列热榜（V-SEARCH-03）

- **任务**：task-29（P11 修复搜索入口双列热榜）
- **负责人**：impl-search
- **时间**：2026-11-23 19:01–19:20（Asia/Shanghai）
- **输入依据（已 read）**：`issues/ACC-final-001-remaining-gaps.md`（V-SEARCH-03：热搜榜 10 条 + 漫剧榜 6 条、单列、无查看更多 → 原版 13/8、双列 + 查看更多）、`comparison/visual-comparison-v3.md`（搜索入口 82.81% 且指明主因是缺双列结构）、`design-spec/original/pages/06-search.md`（入口页 §1 结构/bounds/色彩）、原版证据 `research/screenshots/original/017-search-entry/screen.png`（1080×2400@420dpi，sha256 `04f22d39…c044d3`）。
- **改动边界**：只改 `implementation/android/**`、`research/screenshots/replica/**`、`comparison/**`；未改 `issues/`、`tests/`、`design-spec/`、`architecture/`、`research/`（研究文档）。
- **合规**：**未复制原版文案/素材** —— 热词取本项目 mock 词库，漫剧条目标题取本项目 12 本 mock 书，封面为自绘渐变色块 + 播放三角（非剧照），未接原服务。
- **设备**：MuMu Android 15，1080×2400@420dpi、font_scale 1.0；adb 主机侧转发仍不可用，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner search-fix --ttl 1200` → 结束 `release`。

---

## 0. 结论总表

| 项 | 修复前（v3 / P10） | 修复后（v4 / P11） | 判定 |
|---|---|---|---|
| 热搜榜条数 | 10 条 | **13 条**（首屏；本地 mock 共 20 条可展开） | ✅ 对齐原版 017（实测 13 条） |
| 漫剧榜条数 | 6 条 | **8 条**（首屏；本地 mock 共 12 条可展开） | ✅ 对齐原版 017（实测 8 条） |
| 榜单布局 | 上下两块单列，整页 10+6 行 | **左右双列异形卡**：左 222dp + 间距 8dp + 右 257dp（右列按原版被屏幕右缘裁切） | ✅ 结构收敛 |
| 「查看更多」 | 无 | 两列底部各有，**真实展开**（13→20 / 8→12），展开后隐藏 | ✅ 非假按钮 |
| 热词点击 | 有（行点击） | **有**（单行条 / 热搜榜行点击 → 真实 `repository.search()`，设备实测出结果） | ✅ 实测通过 |
| 色板 | 白底 + `#F7F7F7` 胶囊 | 保留；新增左卡 `#FFF8F5`、右卡 `#F8F6FB`、角标 `#FEEBE1`（017 实测） | ✅ 同色 |
| **changed_gt8%（017 ↔ 复刻）** | **82.81%** | **18.76%** | **−64.05pp** |
| 用例 | 702 | **714（138 套件 / failures=0 / errors=0）** | ✅ ≥702 |
| APK | `8D61714F…4C6C` | `5F04CC16…AD1F`（8,259,817 B） | — |

**构建/测试**：`gradle -p implementation\android assembleDebug test` → **BUILD SUCCESSFUL**；**714 次用例执行 / 138 套件 / 0 failed / 0 errors**（基线 702，本轮 +12 次执行：`SearchEntryLayoutTest` 5 用例 ×debug+release、`AppSkinTest` 1 用例 ×debug+release）。
**设备抽验**：HTTP 路线安装（host `python -m http.server 8000` → guest `busybox wget` → `pm install -r -t`；设备内 sha256 与 host 一致）→ `pm clear` → 过年龄/隐私门 → 首页点搜索框；`logcat -b crash` **空**、`FATAL EXCEPTION|ANR in` 计数 **0**。
**对照报告**：`comparison/visual-comparison-v4.md`；指标原文 `comparison/measurements/p11-v4-search.txt`；差异图 `comparison/diff-v4/search-017-vs-701/`。

---

## 1. 证据 — 原版 017 逐像素实测（1080×2400，px→dp 按 /2.625）

用 PIL/numpy 对 017 做卡底色段扫描 + 墨迹行带 + 色值采样；数值写入 `SearchEntryLayout` 常量（见 §2）。

| 元素 | 原版 017 实测 | dp | 复刻实测（701 帧） |
|---|---|---|---|
| 页边距 / 列间距 | 卡左 x=42、列间 22px | 16 / 8 | x=42、22 ✓ |
| 左榜卡 | x 42–623（582px），top y=300，圆角 20px | 222dp / r8 | x 42–624、top 300 ✓ |
| 右榜卡 | x 645 起，宽 674px（延伸到屏幕外被裁切） | 257dp | x 646 起、裁切于 1080 ✓ |
| 左卡底色 | `#FFF8F5`（(300,700)） | — | `(255,248,245)` ✓ |
| 右卡底色 | `#F8F6FB`（(1000,700)） | — | `(248,246,251)` ✓ |
| 左榜标题 ink | y 367–409、x 75 起（「番茄」黑 +「热搜榜」橙） | 16sp Bold、内边距 12dp | 橙标题 ink y 366–405 ✓ |
| 左榜首行词 ink | y 470–504（14sp Bold 黑） | — | y 470–503 ✓ |
| 左榜行距 | 143px（词 y470→613） | 54.5dp | 143–145px ✓ |
| 左榜热度行 | y 518–547，12sp `#999` | — | y 526–554（+8px，行内布局差） |
| 序号 1–3 | 金色 `#DCAD6D`（(104,480) 实测） | — | `Tokens.Colors.GOLD_NUMBER_1` 同值 ✓ |
| 角标 | 底 `#FEEBE1`、文字 `#FA6725`、bbox 70×45px | 10sp / r4 | 同色 ✓ |
| 左榜 13 条 + 查看更多 | 末条词 y 2183；「查看更多 ›」ink y 2321–2350，居中 | 12sp `#999` | 末条词 y 2195；footer ink y 2328–2356 |
| 右榜标题 | ink y 356–405、x 678（16sp Bold 黑） | — | 366–405、x 676 ✓ |
| 右榜封面 | 116×173px（2:3），首条 y 459–631；行距 234px | 44×66dp / r8 | **y 459–631、116×173px、行距 233px ✓（逐像素命中）** |
| 右榜文案 | 剧名 16sp 两行 + 类型·集数 12sp `#999` | — | 同版式（内容为 mock） |
| 右榜 8 条 + 查看更多 | 首封面 y 459、末条 y 2097–2269；footer ink y 2321 | — | 末条 y 2090–2262；footer y 2320–2348 ✓ |
| 顶部单行热词条 | header 下 y183–300（高 117px≈44dp），单行横向可滚，14sp 深色 | — | 高 44dp、14sp、横向可滚 ✓ |

> 说明：原版两列宽度不等（582px vs 674px）且右列延伸到屏幕外——这是 017 的「双列异形瀑布」实测形态（不是截图裁切误差：`查看更多` 居中位置反推右卡宽 674px）。复刻按实测复刻该裁切，**不是布局 bug**；`SearchEntryLayout.columnsOverflowDp() = 92` 有单测断言。

---

## 2. 改动清单

| 文件 | 改动 |
|---|---|
| `feature/search/.../SearchEntryLayout.kt`（新增） | 017 实测布局规格常量（页边/列宽/间距/圆角/行高/封面尺寸/首屏条数 13/8）+ `visibleHotCount` / `visibleDramaCount` / `visibleRightColumnWidthDp` / `columnsOverflowDp`；`SearchEntryAction` + `SearchEntryClicks`：热词/单行条/漫剧条 → `Search(keyword)`，两列 footer → 展开动作（无更多时返回 `null`，不产生假按钮）。 |
| `feature/search/.../SearchActivity.kt` | 入口页重写：`buildHotStrip`（单行热词条）+ `buildRankColumns`（左 222dp / 间距 8dp / 右 257dp 双列异形卡）+ `buildHotRankCard`（标题+13 条+查看更多）+ `buildDramaRankCard`（标题+8 条+查看更多）+ `hotRankItem`（序号列 22dp 居中、词 14sp 粗、角标、次行热度 12sp 灰）+ `dramaRankItem`（序号+44×66dp 封面+剧名 16sp 两行+类型·集数 12sp）；`查看更多` 真实展开（`hotRankExpanded`/`dramaRankExpanded` 重渲染，全部展开后 footer 隐藏）；**移除**「搜索发现」chips 区块（017 入口页无该区块，它把榜单整体压低约 350px，是 V-SEARCH-03 的连带形态差异）。 |
| `feature/search/.../SearchContracts.kt` | `SearchHotRank.MAX_ITEMS` 10→**13**；`DramaRankItem` 由 `(rank,title,heat)` 改为 `(rank,title,meta,coverStart,coverEnd)`；`SearchDramaRank.ITEMS` 6→**12**（首屏 `VISIBLE_ITEMS=8`）；`SearchMetrics` 增加 `VIEW_MORE`、删除「本地 mock 榜」注记。 |
| `feature/search/.../SearchUi.kt` | 新增 `DramaCoverView`：44×66dp 圆角渐变色块 + 居中白色播放三角（自绘占位封面，非原版素材）。 |
| `core/ui/.../AppSkin.kt` | 新增 `searchHotRankCardBackground()`（`#FFF8F5` / 夜间深色卡）、`searchDramaRankCardBackground()`（`#F8F6FB`）、`searchHotTagBackground()`（`#FEEBE1`）。 |
| `core/net/src/main/assets/mock/search/hot_words.json` | 既有 10 个 mock 热词**保留**（顺序不变），追加 10 个本项目 mock 书名词（`纸上江湖`/`星尘档案`/`长夜灯火`…），共 20 条 → 首屏 13 条 + 查看更多有 7 条可展开。 |
| 测试 `feature/search/src/test/.../SearchEntryLayoutTest.kt`（新增） | 5 用例：13/8 首屏与 20 条可展开、footer 展开/隐藏判定、双列几何（222/8/257、可见右列 165dp 对应原版 435px、溢出 92dp、圆角 8、封面 44×66）、每个点击目标映射真实动作（含空白热词不产生空搜索）、入口状态仍消费既有热词/历史且不预填。 |
| 测试 `feature/search/src/test/.../SearchPageGapsTest.kt` | 漫剧榜用例适配新结构：`meta`/封面渐变色不透明且不相同、`ITEMS > VISIBLE_ITEMS`、合规（不含原版作品名）。 |
| 测试 `core/ui/src/test/.../AppSkinTest.kt` | 新增 1 用例：三处搜索卡/角标色与 017 实测一致，夜间走深色卡。 |

---

## 3. 结果（设备抽验，均 1080×2400 + `evidence.json`）

### 3.1 视觉指标（`tools/imgdiff.py diff` 同口径，A=原版 017）

| 区域 | v3（604 帧） | **v4（701 帧）** | Δ |
|---|---|---|---|
| **全图 changed_gt8%** | **82.81%** | **18.76%** | **−64.05pp** |
| 页边（x0–41） | 0.00% | 0.00% | — |
| header（y0–183） | 6.22% | 6.22% | 0（状态栏时间/预填词差异，见 §5） |
| 顶部热词条（y183–300） | 30.42% | 25.15% | −5.27pp |
| 左榜卡（y300–2400） | 99.82% | **14.31%** | **−85.51pp** |
| 右榜列（y300–2400） | 95.43% | **29.04%** | **−66.39pp** |
| 左榜条目区（y440–2300） | 99.83% | **14.08%** | −85.75pp |
| 右榜条目区（y440–2300） | 95.78% | **31.26%** | −64.52pp |
| 双列 footer（y2280–2400） | 93.80% | **5.97%** | −87.83pp |
| mean_abs_diff | 26.056 | **17.367** | −8.69 |

（v3 帧里左/右卡区域几乎全变：旧实现是单列白底行，017 是两块色块卡。）

采样色值（复刻 701）：`(300,700)=#FFF8F5`、`(1000,700)=#F8F6FB`、`(20,500)=#FFFFFF`、`(540,100)=#F7F7F7` —— 与原版 017 同值。

### 3.2 交互抽验（设备实测）

| # | 操作 | 结果 | 证据 |
|---|---|---|---|
| 1 | 首页搜索框 → 入口页 | 双列异形卡：左「热搜榜」13 条、右「漫剧榜」8 条，两列 footer 均可见 | `701-search-entry-hotrank`（sha `9374fabe531d`） |
| 2 | 点热搜榜第 2 行「悬疑」 | 真实发起搜索，结果页 4 本书（`山海旧闻`/`北境列车`/`雾中灯塔`/`旧巷回声`），搜索历史落库 `悬疑` | `703-search-result-from-hotword`（sha `4a315d36114f`）；DB `search_history` = `星尘档案,悬疑` |
| 3 | 返回入口页 | 出现「搜索历史」区块（顺序在双列榜之上，符合 033 结构）；两列下移 | `704-search-entry-with-history`（sha `0cf41521f54e`） |
| 4 | 上滑到页底 | 两列 footer「查看更多 ›」均可点、居中（左 x≈330、右 x≈985） | `705-search-entry-scrolled`（sha `4abb07d0e4a4`） |
| 5 | 点左列「查看更多」 | 左榜 13→20 条真实展开（第 14 条「长夜灯火」出现在原 footer 位置，左 footer 隐藏） | `702-search-expanded-hotrank`（sha `03ee91de1b71`） |
| 6 | 点右列「查看更多」 | 右榜 8→12 条真实展开（第 9 条「雾中灯塔」出现，右 footer 隐藏） | `706-search-expanded-drama`（sha `636f3336d60e`） |
| 7 | 入口态系统 Back | 回到 `shell.MainActivity`（ACC-new-001 行为未回归） | `dumpsys window mCurrentFocus=…shell.MainActivity` |
| 8 | 崩溃 | `logcat -b crash` 空；`FATAL EXCEPTION|ANR in` = 0 | — |

---

## 4. 构建 / 测试 / 产物

```
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug test
→ BUILD SUCCESSFUL；138 套件 / 714 次用例执行 / failures=0 / errors=0（基线 702）
```

- APK：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，**8,259,817 B**，SHA-256 **`5f04cc1640e86a168fcaccf92cdb9cf819379513629f630fef21246519d2ad1f`**
- 设备内 `sha256sum /data/local/tmp/novel-sf.apk` = 同值（HTTP 路线一致性）。
- 新增/更新测试：`SearchEntryLayoutTest`（5）、`AppSkinTest`（+1）、`SearchPageGapsTest`（适配）。

---

## 5. 仍未收敛（如实登记，非本轮目标）

1. **顶部热词条内容**：原版单行是 2 条长热词短语（右侧被截断 + 引导气泡），复刻是 8 个短 mock 词；一条 `marginTop 8dp` 的引导气泡（「点击直接搜索…」）不复刻（属一次性引导，且文案不复用）。该区域 changed_gt8 25.15%。
2. **榜单文案/数据**：热词名、角标分布、热度值、漫剧剧名/类型/集数均为本项目 mock（V-SEARCH-03 明确要求不复制原版文案）；右侧封面为自绘渐变色块 + 播放三角（原版为剧照，不复用素材）→ 右列 29% 剩余差异主要来自此。
3. **搜索框预填**：原版 017 带入首页热词；复刻按 ACC-008 结案口径**不预填**（输入框显示 hint）——这是既定的行为差异，未回退。
4. header 6.22%：状态栏时间/信号图标（设备时间与 017 采集时不同）+ 预填差异，非布局差。
5. 卡面装饰：原版两块卡顶部右侧有淡桃/淡紫装饰渐变，复刻为纯色卡底（色差 ≤5/channel，低于 changed_gt8 阈值，未计入主指标）。
6. 左榜 13 条累计行距差（145 vs 143px）导致末条 +12px、左 footer +7px；单测锁 54.5dp 行距，如需逐像素可再减 0.3dp/行。

---

## 6. 可回归证据（供验收直接复跑）

- 像素：`(300,700)=#FFF8F5`、`(1000,700)=#F8F6FB`、`(20,500)=#FFFFFF`、`(540,100)=#F7F7F7`；右列封面 bbox y459–631、116×173px（2:3）。
- 结构：左榜首屏 13 条（末条词 ink y≈2195）、右侧 8 条（首封面 y≈459、行距 233px），两列 footer ink y≈2320–2356。
- 行为：热词点击 → `SearchActivity` 结果页且 `search_history` 落库；两列「查看更多」展开后 footer 消失、条目数增加；入口态单次系统 Back → `MainActivity`。
- 单测：`SearchEntryLayoutTest`（13/8、几何、点击、footer 判定）、`AppSkinTest`（三处色值）。
