# P11 最终独立复核与项目终局判断（final-verdict）

- **任务**：P11 / task-30「最终独立复核 + 项目终局判断」（不参与开发）
- **负责人**：final-verify（独立复核组）
- **时间**：2026-11-23 19:13–19:2x（Asia/Shanghai；设备时间 19:14–19:19）
- **被测对象**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - host：**8,259,817 B**，SHA-256 **`5F04CC1640E86A168FCACCF92CDB9CF819379513629F630FEF21246519D2AD1F`**（与任务书 `5f04cc16…2ad1f` 一致）
  - 安装：HTTP 路线（host `python -m http.server 8000` → guest `busybox wget http://10.0.2.2:8000/app-debug.apk` → `pm install -r -t`）；设备内 `sha256sum /data/local/tmp/novel-fv2.apk` **同值**；`Success: streamed 8259817 bytes`；安装后 **`pm clear`** 再冷启动（`LaunchState: COLD / TotalTime 288ms`）
- **设备与通道**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0（Override 生效）；**adb 主机侧转发仍不可用**，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner finalverify --ttl 1200` → 结束 `release`
- **边界声明**：未修改任何实现代码/既有研究文档；只新增本报告、`comparison/measurements/p11-finalverify.txt`、`research/screenshots/replica/8xx-final-*` 与 `comparison/diff-v4/finalverify-*`；未对原版 App 写入；未登录真实账号；未改分辨率/字体缩放
- **自主性声明**：本报告全部结论来自本轮**自己安装、自己点击、自己截图/取数**；开发组 `SEARCH-FIX.md` / `visual-comparison-v4.md` 只作为对照基准，不作为结论依据

---

## 0. 结论摘要

| 项 | 本轮独立复核结果 | 判定 |
|---|---|---|
| 搜索入口结构 | 双列异形卡：左「热搜榜」**13 条** + 右「漫剧榜」**8 条**；卡底 `#FFF8F5`/`#F8F6FB`、左卡 x42–624、右卡 x646–1080（右缘裁切）、封面 116×173px、双 footer 可见 | ✅ 与开发组 P11 交付一致 |
| 热词点击 | 点「悬疑」→ 真实结果页 4 本（山海旧闻/北境列车/雾中灯塔/旧巷回声）；`search_history=山海,悬疑`（DB 实证） | ✅ 真实搜索，非假按钮 |
| 查看更多展开 | 左列 **13→20** 真实展开（第 20 条「漫剧」，footer 消失）；右列 **8→12** 真实展开（第 9–12 条出现，footer 消失） | ✅ 真实展开 |
| 系统 Back | 入口态单次 Back → `shell.MainActivity`；截图与首页 changed_gt8 **0.01%**（仅状态栏时间） | ✅ 回首页 |
| 回归抽测 | 首页/阅读器/书架/我的各一次进入与返回、加入书架（DB `bookshelf=1`）、夜间全局、冷启动 `COLD 286ms` | ✅ 通过 |
| 崩溃/ANR | `logcat -b crash` 行数 **0**；`FATAL EXCEPTION\|ANR in` 计数 **0** | ✅ 无崩溃/ANR |
| 视觉指标（017 ↔ 本次 804） | **changed_gt8 19.60%**（mean_abs 17.773）；开发组文档 18.76%（701 帧）→ **Δ=+0.84pp，在 ±2pp 容差内** | ✅ 与文档一致 |
| 新发现产品缺陷 | **P0=0，P1=0，P2=0，P3=0**（2 条过程性备注见 §6） | — |
| **P11 轮次验收** | **通过**（V-SEARCH-03 的 5 项交付全部设备复验成立） | ✅ |
| **整体产品验收 / 完整复刻达标** | **不满足（判否）**：剩余 1×P1 + 多项 P2/P3 + 页面覆盖缺口 + mock/范围差异（§5） | ❌ |

---

## 1. 设备实测：搜索入口（必做项 1）

操作链：`pm clear` 冷启动 → 过年龄门 `(860,1368)` → 隐私门 `(860,1520)` → 首页点搜索框 → 实测 → 入口态系统 Back。

### 1.1 双列结构与条数 — 通过

| 观测点 | 实测（截图/像素） | 证据 |
|---|---|---|
| 入口页 Activity | `mCurrentFocus=...feature.search.SearchActivity` | `dumpsys window` 输出见 `p11-finalverify.txt` §B |
| 左榜条数 | **13 条**（序号 1–13，末条「春山可望」ink y2195–2231，行距 143px） | `804-final-search-entry`（sha `595bdd4ea1f70774`） |
| 右榜条数 | **8 条**（首封面 y459–631、116×173px，行距 233px） | 同上，像素扫描见 `p11-finalverify.txt` §A |
| 双列几何 | 左卡 x42–624（583px≈222dp）、列间距 22px、右卡 x646 起并裁切于 x1080（原版异形形态） | 同上；源码常量 `SearchEntryLayout.LEFT_CARD_WIDTH_DP=222 / RIGHT_CARD_WIDTH_DP=257` |
| 卡底色 | `(300,700)=#FFF8F5` 左卡、`(1000,700)=#F8F6FB` 右卡、`(20,500)=#FFFFFF` 页边、`(540,100)=#F7F7F7` 胶囊 | 均与开发组 `visual-comparison-v4.md §2.1` 同值 |
| 顶部单行热词条 | 8 个 mock 短词，横向可滚（原版为 2 条长短语 + 引导气泡，属已登记内容差） | `804` 截图 |
| 「搜索发现」chips | **不存在**（已按原版 017 移除） | `804` 截图 |

### 1.2 点热词进入结果 — 通过

- 操作：入口第 2 行「悬疑」（y≈790）→ `input tap 200 790`。
- 结果：`feature.search.SearchActivity` 结果页，关键词「悬疑」，**4 本**：山海旧闻 / 北境列车 / 雾中灯塔 / 旧巷回声（与 `SEARCH-FIX.md §3.2 #2` 一致）。
- 证据：`807-final-search-result-suspend`（sha `6e0518fd0db5ef6c`）；DB `search_history=山海,悬疑`。
- 反证：首次误点到第 1 行热值行时真实触发「山海」搜索（1 本），说明点击区域确为行级而非装饰。

### 1.3 查看更多展开 — 通过（两列均真实展开）

| 步 | 操作 | 结果 | 证据 |
|---|---|---|---|
| 1 | 下滑到底 | 左 footer ink y2327–2356、右 y2319–2348，均可点 | `808-final-entry-scrolled`（sha `75e2909a367a26b1`） |
| 2 | 点左 footer | 左榜 **13→20**（第 14 条「长夜灯火」出现在原 footer 位置；第 20 条「漫剧」；左 footer 消失） | `809-final-expanded-hotrank`（`4dcbb0307d0c4491`）、`810-final-expanded-hotrank-tail`（`2c5e50276acf9e93`） |
| 3 | 点右 footer | 右榜 **8→12**（第 9–12 条 雾中灯塔/旧巷回声/拾光邮局/深夜食堂手记；右 footer 消失） | `811-final-expanded-drama`（`5fc727b441c9bed7`） |

代码侧核对：`SearchActivity.buildHotRankCard/buildDramaRankCard` 用**全量** mock（20 热词 / 12 漫剧）渲染并在展开后隐藏 footer；`SearchHotRank.MAX_ITEMS=13`、`SearchDramaRank.ITEMS=12`、`VISIBLE_ITEMS=8`（`SearchEntryLayoutTest` 5 用例覆盖）——与设备行为一致，非「假按钮」或硬编码截图。

### 1.4 入口态系统 Back — 通过

`input keyevent 4` → `mCurrentFocus=com.example.novelreplica/com.example.novelreplica.shell.MainActivity`；`812-final-entry-back-home`（sha `89a46f53d37d6367`）与 `803-final-home`（`86a6b77d02021cbd`）逐像素差 **0.01%**（仅状态栏时钟）→ 单次系统 Back 真实回首页。

---

## 2. 回归抽测（必做项 2）

| 回归项 | 操作 → 观测 | 证据 / DB |
|---|---|---|
| 首页进入/返回 | 冷启动首页 → 搜索入口 → 系统 Back 回首页 | `803` → `804` → `812`；Back 后 changed_gt8 0.01% |
| 阅读器进入/返回 | 首页书卡 `(280,1200)` → `BookDetailActivity` → 左滑 `swipe 950 1200 200 1200 900` → `ReaderActivity` → 单击出菜单 → 两次 Back 回 `BookDetailActivity` → 再 Back 回首页 | `813-final-book-cover`（`7ae5727be0f2bc7f`）→ `814-final-reader`（`64861f526e3d82f1`）→ `815-final-reader-menu`（`d58541d17e764930`）→ `817`（扉页，focus=BookDetailActivity）→ `818-final-home-return`（`89a46f53d37d6367`） |
| 加入书架 | 阅读器菜单「加入书架」→ 按钮变「已在书架」；DB `bookshelf 0→1`（book_id `9000000000000000004`）；书架页显示「北境列车 / 已读 1%」 | `816-final-reader-added-shelf`（`a94921c0f5bb1981`）、`819-final-shelf-with-book`（`cbc72cee3c4163ff`） |
| 书架 Tab | 底栏「书架」→ 筛选 chips（全部/阅读/听书/短剧 + 筛选｜编辑）+ 网格书卡 | `819` |
| 我的 Tab / 设置 | 底栏「我的」→ 设置 → 夜间模式 | `820-final-mine`（`5a4dbfdcb6311e3e`）、`821-final-settings`（`376fb0657d6ddc21`） |
| 夜间全局 | 设置切夜间：当页变深色 + toast「已切换为深色（全局）」；prefs `key_skin_mode=DARK`；我的/首页均深色；切回浅色 prefs `LIGHT` | `822-final-settings-night`（`a8f12070626bbe9c`）、`823-final-mine-night`（`771b038b5516b374`）、`824-final-home-night`（`77cc6a467f695f7e`）、`826-final-settings-restored-light`（`72ece7016ab68d44`） |
| 冷启动 | `am force-stop` + `am start -W -n .../.shell.MainActivity` → `LaunchState: COLD / TotalTime 286ms`；夜间跨冷启动保持（`825` 与 `824` **sha 完全相同**） | `825-final-cold-start-night`（`77cc6a467f695f7e`） |
| 崩溃/ANR | `logcat -b crash` 行数 **0**；`logcat -d \| grep -cE 'FATAL EXCEPTION\|ANR in'` = **0** | 原始输出见 `p11-finalverify.txt` §C |
| 性能旁证 | `gfxinfo`（force-stop 后会话）：53 帧 / janky 5（9.43%）/ P99 200ms；模拟器 ARM 转译环境，仅记录，无 ANR | 同上（不用于达标判定） |

---

## 3. 对照：复刻入口截图 vs 原版 017（必做项 3）

| 指标 | 文档口径（701 帧） | **本次独立复测（804 帧）** | Δ | 判定 |
|---|---|---|---|---|
| **全图 changed_gt8%** | **18.76%** | **19.60%** | **+0.84pp** | ✅ 在 ±2pp 内，一致 |
| mean_abs_diff | 17.367 | 17.773 | +0.406 | ✅ |
| 页边（x0–41） | 0.00% | 0.02% | — | ✅ |
| header（y0–183） | 6.22% | 6.27% | — | ✅ |
| 顶部热词条（y183–300） | 25.15% | 26.16% | +1.01pp | ✅（mock 词内容差） |
| 左榜卡（y300–2400，x42–624） | 14.31% | 14.46% | +0.15pp | ✅ |
| 右榜列（x645–1080） | 29.04% | 31.27% | +2.23pp | ⚠️ 仍为内容/素材差主导（封面自绘色块+剧名） |
| 双列 footer（y2280–2400） | 5.97% | 6.43% | +0.46pp | ✅ |

- 命令：`python tools/imgdiff.py diff research/screenshots/original/017-search-entry/screen.png research/screenshots/replica/804-final-search-entry/screen.png comparison/diff-v4/finalverify-017-vs-804`（产物 `diff.png / diff-x4.png / overlay-50.png`）。
- 交叉一致性：`701`（开发组 P11 帧）vs `804`（本次帧）changed_gt8 **0.93%**、mean_abs 0.466 → 开发组主对照帧可独立复现。
- 结论：**P11 的 v4 指标（18.76%）不是伪造/不可复现的**；本次以独立安装包+独立截图得到 19.60%，差异来自状态栏时钟/一次重绘，在任务允许 ±2pp 内。

---

## 4. 终局判断：按项目目标逐项

> 目标拆解：**系统性逆向研究 + 证据体系 + 多专家/质疑机制 + 高保真复刻 + 全部报告/对照/问题清单**。

### 4.1 系统性逆向研究 — **满足**

- APK 静态：`research/apk-analysis/`（`static-overview.md`、`components-routing.md`、`design-tokens.md`、`native-and-assets.md`、`callchains.md`、`inventory/{activities,services,receivers,providers}.txt`、`resources.raw.json`、`decoded/`），给出 **656 组件 / 655 Activity / 244 自有页面 / 145,058 类 / 21,871 资源**等结论；`reports/FINAL-REPORT.md §2` 汇总。
- 动态：`research/screenshots/original/` **105 个目录**（001–034、040、047–053、09x 等，均 1080×2400 + 元数据），`design-spec/original/visual-spec.md` + **11 份**页面规格 + `reader-spec.md` v2（字号 19 档、pitch 113/129/138/153px、14 行/页、7 主题等）。
- 数据与行为：`research/reverse-engineering/`（storage-schema/data-models/data-flow/reader-mechanics/reader-cache-offline，Room 6 库/51 表、MMKV 键、三层缓存 TTL、进度锚点）；`research/product-map/`（feature-map/navigation-skeleton/state-machine/business-rules）。
- 页面/功能地图：`research/page-inventory/page-inventory.md`（244 页，含证据/实现/验收状态列）。
- 判断：研究覆盖「静态结构 → 动态视觉 → 数据层 → 业务状态」四层，形成可驱动实现的规格，不是仅截图描述。**满足**。

### 4.2 证据体系 — **满足**

- 截图证据：原版 **105** 目录 + 复刻 **329** 目录（含本轮的 27 个 `8xx-final-*`），每目录 `screen.png` + `evidence.json`（sha256/尺寸/时间/通道/命令溯源）。
- 量化证据：`comparison/measurements/` **19** 份指标原文（含本轮 `p11-finalverify.txt`）；`comparison/diff/`、`diff-v2/`、`diff-v3/`、`diff-v4/` 差异图；v1–v4 对照报告同口径（changed_gt8 / mean_abs / 子区域）。
- 问题证据：`issues/` 46 份，问题带 ID/级别/证据路径/复现动作（Q1/Q2/Q3、ACC-001..012、ACC-new-001..005、ACC-final-001、VS-visual）。
- 结论可复核：本报告给出的关键像素/DB/prefs/logcat 命令均可复跑（`p11-finalverify.txt`）。
- 判断：证据链「结论 → 截图 sha → 命令/DB → 对照指标」闭合。**满足**。

### 4.3 多专家 / 质疑机制 — **满足**

- 三组独立质疑 + 回应：产品 `issues/Q1-product-challenge.md`（22 条）→ `Q1-response-product.md` / `Q1-response-business.md`；技术 `Q2-tech-challenge.md`（31 条）→ `FIXES-Q2.md`；视觉 `Q3-visual-challenge.md`（83 项复核/29 项不通过）→ `Q3-response-visual.md` / `Q3-response-reader.md`。
- 独立验收链：J 组 `tests/acceptance-report.md` → 复测 `tests/acceptance-recheck.md` → P9 终验 `tests/acceptance-final.md`（6/6 组、新增缺陷 0）→ P10/P11 实现记录（`VISUAL-FIXES.md`/`SEARCH-FIX.md`）→ 本轮 final-verify。
- 质疑确实驱动了修复：ACC-001..012、ACC-new-001..005 等均有对应 `ACCEPT-FIXES.md`/`FINAL-FIXES.md` 逐项落地与测试，且本轮抽测（搜索 Back、热榜结构、书架、夜间）未回退。
- 判断：质疑不是形式文档，形成了「质疑 → 登记 → 修复 → 独立复测」闭环。**满足**。

### 4.4 高保真复刻 — **不满足（显著部分达成）**

**已达成（有像素证据）**：
- 阅读器正文/菜单/目录/设置：v2 指标 9.69% / 10.63% / 12.67% / 64.78→v3 结构收敛（沉浸、章标题 67px、胶囊进度条、全屏目录三 Tab、设置信息架构）。
- 搜索入口（本轮）：**changed_gt8 82.81% → 18.76%（本次 19.60%）**，双列结构/13+8/查看更多/热词点击全部设备复验通过。
- 首页顶部色 `#EDF6EB`、三页 44dp 悬浮球 `#FC7B3B`、搜索白底+`#F7F7F7` 胶囊、榜单渐变头+桂冠、详情封面 3:4、书架筛选 chips（P10 六项已收敛）。
- 核心链路可用：搜索→结果、书卡→扉页→左滑阅读、加入书架→书架出现、夜间全局、冷启动 286ms、FATAL/ANR=0。

**未达成（判否依据）**：
1. 其余 6 组同分辨率 `changed_gt8` 仍高：首页 **46.75%**、详情 **43.88%**、我的 **64.20%**、书架未登录 **42.94%**、书架有书 **54.29%**、完整榜单 **29.46%**（`comparison/visual-comparison-v3.md §1`，本轮未改这些页面故未重跑，口径已声明）。
2. **1 个 P1 遗留**：阅读器缺听书悬浮球（147×147px，`V-MENU-02`，`issues/ACC-final-001-remaining-gaps.md §1`）。
3. P2/P3 未收敛：我的宫格仍为「浅灰底板+单字」非线性图标（V-MINE-01）、多出登录副标题（V-MINE-04）、阅读设置亮度滑杆橙色（V-SET-03/04）、榜单头为手绘近似非照片纹理（V-RANK-01/02 剩余）、搜索顶部热词条内容/一次性引导气泡未复刻。
4. 搜索入口右榜仍余 31.27%：封面自绘色块 vs 版权剧照、剧名 mock（按既定口径不计缺陷，但也不是「高保真」像素级）。
5. mock/范围差异本身意味着不是完整还原（见 §5）。

判断：**「高保真复刻」作为整体目标不满足**；但「核心页面结构+关键交互+阅读器几何」已达到高保真水平（部分达成）。若口径限定为「P11 轮次修复项」，则满足（§7）。

### 4.5 全部报告 / 对照 / 问题清单 — **满足**

- 最终报告：`reports/FINAL-REPORT.md`（已更新到 P11：含 APK `5f04cc16…`、714 测试、搜索 18.76%、整体验收「不可宣布达标」）；任务台账 `reports/MASTER-TASK-LEDGER.md`；环境/性能 `reports/environment-baseline.md`、`reports/performance-baseline.md`。
- 对照：`comparison/visual-comparison.md`（v1）+ `-v2/-v3/-v4` 三版刷新 + 19 份 measurements + 4 组 diff 产物，口径连续、变量可追溯。
- 问题清单：46 份 issues（含 Q1/Q2/Q3 三组质疑及回应、12 条 ACC、5 条 ACC-new、ACC-final-001 剩余缺口、VS-visual 分级清单），`tests/` 下 4 份验收/复测/冒烟报告。
- 交付记录：`implementation/android/` 下 `BUILD-STATUS / WAVE1-* / WAVE2-STATUS / FIXES-Q2 / ACCEPT-FIXES / FINAL-FIXES / VISUAL-FIXES / SEARCH-FIX / BASELINE` 逐轮可追溯。
- 小瑕疵（不改变「满足」判定）：Team Task Board 上 task-12（pending）、task-19/task-20（in_progress）为历史遗留状态，与已落盘交付物不一致，属看板卫生问题（见 §6）。
- 判断：**满足**（报告/对照/问题清单三件套齐全且带证据）。

---

## 5. 整体产品验收：**不满足（判否）**

> 口径：把当前 APK 当作「可对外的完整复刻产品」验收。

| 未满足类别 | 具体项（本轮实测/既有证据） |
|---|---|
| **功能/视觉 P1（1）** | 阅读器缺听书悬浮球（147×147px，`V-MENU-02`；原版 023 有，复刻无） |
| **视觉 P2/P3** | 首页 `changed_gt8 46.75%`（顶部/搜索行/榜单卡间距余差）、我的 `64.20%`（宫格非线性图标、多登录副标题）、书架有书 `54.29%`（mock 数量差+chips 字号）、详情 `43.88%`、榜单头照片纹理近似、阅读设置亮度滑杆橙色、搜索顶部热词条内容与引导气泡、搜索右列素材差 |
| **页面覆盖缺口（范围裁剪）** | 短剧域（原版底部「短剧」Tab/播放链路）、听书播放器/系列播放页/悬浮球、评论/社区页、下载管理、账号/登录/会员支付、分类真实服务端结构（现为「推断实现」标注）、搜索「筛选」二级面板（现为视觉入口） |
| **内容/mock 差异** | 12 本 mock 书与自绘封面色块、热词/热度/角标、漫剧剧名/类型/集数、评论、消息、榜单数据均为本地 mock；不接原服务、不复制原版文案/素材/正文（合规约束，非缺陷，但决定「完整复刻」不成立） |
| **行为差异（既定口径）** | 搜索框不预填（ACC-008 结案口径，原版 017 带入首页热词）；书架删除文案保留原版缺陷「确定删除浏览历史吗？」；点击翻页为产品化增强（原版单击=toggle 菜单） |
| **未设备复现项** | 完整榜单「空分类空态」UI 不可达（mock 均有数据，由单测覆盖）；需登录的账号/会员域未验证 |

**因此**：
- **P11 轮次验收**：**通过**（V-SEARCH-03 修复项 5/5 设备复验成立，且无新缺陷、无回归）。
- **整体产品验收 / 完整复刻达标**：**不满足**；**不可对外宣布「整体产品验收通过」**。可对外口径为：「P11 搜索入口双列热榜修复独立复测通过，`changed_gt8` 82.81%→19.60%（±2pp 内与 18.76% 一致），全局无崩溃/ANR；剩余 1 个 P1 听书悬浮球、多项 P2 视觉与页面覆盖缺口，整体产品验收仍未达标。」

---

## 6. 新发现问题（产品缺陷 = 0）

| # | 类别 | 内容 | 级别 | 处置 |
|---|---|---|---|---|
| 1 | 过程/取数 | `tools\mumush.cmd` 的 `%*` 在命令含管道/重定向时会被 host cmd 重新解析（本次 `grep`/`wc` 复现失败），需直接调 `MuMuManager.exe sh -v 0 -c`；该限制在 `tests/acceptance-report.md §9` 已登记 | 工具链备注（非产品） | 本报告全部管道命令改用直连通道；建议后续固化到 `tools` |
| 2 | 证据标注 | `817` 首采 label 误写「首页」，实际为 `BookDetailActivity` 扉页；已把目录名改为 `817-final-detail-after-reader` 并更正 `evidence.json` 的 label/path/note（sha/像素未变） | 证据卫生（非产品） | 已修正 |
| 3 | 性能观察 | 本轮会话 `gfxinfo`：53 帧 / janky 5（9.43%）/ P99 200ms（P9 会话为 1.92%/26ms）；模拟器 ARM 转译+冷启动/连续操作下波动大，无 ANR/崩溃 | 观察项（环境受限） | 不作为缺陷；如需要，建议在固定会话重测性能基线 |
| 4 | 看板卫生 | Team Task Board 中 task-12（pending）、task-19/task-20（in_progress）与已落盘交付物不一致 | 过程项（非产品） | 建议 lead 收尾时置为 completed/删除 |

**产品功能/视觉/崩溃类新问题：P0=0，P1=0，P2=0，P3=0。**

---

## 7. 本轮 P11 修复项验收（V-SEARCH-03）

| # | SEARCH-FIX 声称 | 本轮独立复验 | 判定 |
|---|---|---|---|
| 1 | 热搜榜 13 条（原 10） | 13 条（ink 行 13，末行 y2195） | ✅ |
| 2 | 漫剧榜 8 条（原 6） | 8 条（8 个 116×173px 封面，行距 233px） | ✅ |
| 3 | 双列异形卡（222dp + 8dp + 257dp 右缘裁切） | 左 x42–624、右 x646 起裁切于 1080 | ✅ |
| 4 | 两列「查看更多」真实展开 | 13→20 / 8→12，footer 展开后消失 | ✅ |
| 5 | 热词点击 → 真实搜索 | 「悬疑」→ 4 本结果 + DB search_history | ✅ |
| 6 | 入口态系统 Back → 首页 | `shell.MainActivity`，与首页差 0.01% | ✅ |
| 7 | changed_gt8 82.81%→18.76% | 本次 19.60%（+0.84pp，容差内） | ✅ |
| 8 | 无崩溃/ANR | crash buffer 空、FATAL/ANR=0 | ✅ |

---

## 8. 设备收尾 / 复现命令

**收尾状态**：App 回首页 `shell.MainActivity`（浅色，prefs `LIGHT`），分辨率/density/font_scale 未改（1080×2400/420/1.0），设备锁 `release` 已执行。

```powershell
# 安装（本次实际使用）
$MM='D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe'
& $MM sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-fv2.apk http://10.0.2.2:8000/app-debug.apk; sha256sum /data/local/tmp/novel-fv2.apk; pm install -r -t /data/local/tmp/novel-fv2.apk; pm clear com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"
# 点击/截图（tools\mumush.cmd 适用于无管道命令；含管道用上面的直连形式）
node tools\capture.mjs research\screenshots\replica\804-final-search-entry "搜索入口页（双列热榜）"
# 视觉对照
python tools\imgdiff.py diff research\screenshots\original\017-search-entry\screen.png research\screenshots\replica\804-final-search-entry\screen.png comparison\diff-v4\finalverify-017-vs-804
# DB / prefs / 崩溃
& $MM sh -v 0 -c "sqlite3 /data/data/com.example.novelreplica/databases/replica.db 'select count(*) from bookshelf; select keyword from search_history;'"
& $MM sh -v 0 -c "cat /data/data/com.example.novelreplica/shared_prefs/app_settings.xml"
& $MM sh -v 0 -c "logcat -d -b crash | wc -l; logcat -d | grep -cE 'FATAL EXCEPTION|ANR in'"
```

---

## 9. 证据索引

| 用途 | 路径 / sha256 前 12 |
|---|---|
| 本轮指标原文（含色值/几何/DB/prefs/logcat 原始输出） | `comparison/measurements/p11-finalverify.txt` |
| 视觉差异图（017 vs 804） | `comparison/diff-v4/finalverify-017-vs-804/`（diff / diff-x4 / overlay-50） |
| 视觉差异图（701 vs 804，一致性） | `comparison/diff-v4/finalverify-701-vs-804/` |
| 首页 vs Back 后首页 | `comparison/diff-v4/finalverify-home-vs-backhome2/` |
| 搜索入口主帧 | `research/screenshots/replica/804-final-search-entry/`（`595bdd4ea1f70774`，1080×2400） |
| 热词结果 | `807-final-search-result-suspend`（`6e0518fd0db5ef6c`） |
| 左列展开 / 尾部 / 右列展开 | `809`（`4dcbb0307d0c4491`）/ `810`（`2c5e50276acf9e93`）/ `811`（`5fc727b441c9bed7`） |
| 系统 Back 回首页 | `812-final-entry-back-home`（`89a46f53d37d6367`） |
| 阅读器 / 菜单 / 加入书架 | `814`（`64861f526e3d82f1`）/ `815`（`d58541d17e764930`）/ `816`（`a94921c0f5bb1981`） |
| 书架 / 我的 / 设置 / 夜间 / 冷启动 | `819`–`825`（sha 见 `p11-finalverify.txt` §D） |
| 复核基线文档 | `implementation/android/SEARCH-FIX.md`、`comparison/visual-comparison-v4.md`、`tests/acceptance-final.md`、`issues/ACC-final-001-remaining-gaps.md` |

---

## 10. 复核限制

1. adb host 转发不可用，动态证据全部经 MuMuManager root shell；`uiautomator dump` 不可用，坐标为截图像素测量（本报告已标注测量点）。
2. 单设备（MuMu ARM 转译）、单分辨率（1080×2400@420dpi）、font_scale 1.0；性能绝对值不代表真机。
3. 未登录真实账号、未接原服务、未做网络抓包；账号/会员/支付域不可验证。
4. `visual-comparison-v4.md` 只重跑搜索入口一组，其余 6 组沿用 v3 指标（文档已声明未伪造）；本报告 §4.4 引用时已注明。
5. 空分类空态等 UI 不可达分支未设备复现，以单测覆盖为准。

---

**终局一句话**：P11 的搜索入口双列热榜修复已在设备上独立复验通过（13+8 双列、真实搜索、13→20/8→12 展开、系统 Back 回首页、changed_gt8 19.60% 与文档 18.76% 在 ±2pp 内一致、0 崩溃/ANR），但按「整体产品验收/完整复刻达标」口径仍**不满足**（1×P1 听书悬浮球 + 多项 P2/P3 视觉 + 短剧/听书/评论/下载/账号等页面覆盖缺口 + mock/范围差异），可宣布「P11 轮次通过」，不可宣布「整体产品验收通过」。
