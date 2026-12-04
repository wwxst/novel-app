# P7-R 独立验收复测报告（ACC-001..006 + 回归抽测）

- **任务**：P7-R / task-25「对 task-24 修复后的最新复刻 APK 复测此前不通过项」（独立复测，不参与开发）
- **负责人**：acceptance-recheck
- **时间**：2026-11-23 18:04–18:15（Asia/Shanghai）
- **被测对象**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - 大小 **8,259,753 B**；host SHA-256 `E337241E2E72743938D78DA93D6B5804B898D9CA27AAF21BA37C6C389A27B70E`（与 ACCEPT-FIXES.md §7 一致）
  - 设备内下载后 `sha256sum` = `e337241e…a27b70e`，**一致**；`pm install -r -t` 成功（lastUpdateTime 18:04:55）
- **安装与初态**：HTTP 路线（host `python -m http.server 8000` → guest `busybox wget http://10.0.2.2:8000/app-debug.apk` → `pm install -r -t`），安装后 `pm clear` 再冷启动，通过年龄门/隐私门（复测首启链正常）。
- **设备与通道**：MuMu Android 15，1080×2400 @420dpi（Override size/density）；**adb 不可用**，全部操作经 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；`uiautomator dump` 不可用，元素坐标用截图像素分析定位（文字行/橙色按钮聚类）。设备锁 `acquire --owner recheck --ttl 1800`，测试结束已 `release`。
- **证据范围**：`research/screenshots/replica/301–357-recheck-*`（截图 + evidence.json，1080×2400）、设备 DB/prefs/logcat/gfxinfo 输出（见 §8）。原版 App 未做任何写入；未登录真实账号。

---

## 0. 结论摘要

| 指标 | 数值 |
|---|---|
| 复测项（P0/P1 清单） | **6 项** |
| 通过 | **6 项（100%）** |
| 部分通过 | 0 |
| 仍不通过 | 0 |
| 回归抽测 | **4/4 通过**（书架多选/删除、搜索、榜单、冷启动与翻页稳定性） |
| 新发现 | **P0=0 / P1=0 / P2=2 / P3=3** |
| 崩溃/ANR | `logcat -b crash` 为空；`FATAL EXCEPTION|ANR` 计数 0 |
| 性能 | 冷启动 269/242/268/263 ms；翻页 45 帧 janky 0（P99 6ms）；全程 gfx janky ≤0.52% |

**判定：本轮 P0/P1「修复达标」可宣布（6/6 全通过）；但「整体产品验收达标」仍判否**——既有 P2（ACC-007 榜单 5/6 分类空、ACC-008 搜索页信息密度/预填、ACC-009 视觉差异）未清零，本轮又新增 2 个 P2 与 3 个 P3（见 §5）。按"不足即判否"口径，不宜对外宣布"完整复刻验收通过"。

---

## 1. 复测方法

| 项 | 做法 |
|---|---|
| 安装 | HTTP 路线（adb 故障降级通道），装前校验设备内 APK sha256 = host 基线 |
| 坐标 | 截图文字/图标像素聚类（暗色文字行、橙色按钮 RGB 阈值）取中心点；关键点击后看 `dumpsys window mCurrentFocus` + 截图确认 |
| 证据 | 每次操作后 `node tools/capture.mjs research\screenshots\replica\<3xx>-recheck-<名>`（新目录，含 sha256/宽高/时间） |
| 数据核验 | root 直读 `databases/replica.db`（bookshelf/reading_history/search_history/reading_progress）与 `shared_prefs/*.xml` |
| 判定 | 每条给出 操作序列→截图→DB/窗口焦点→结论；对比基线（task-22 旧 APK）是否复现原缺陷 |

> 说明：本报告所有截图均来自 **8,259,753 B / E337241E… 新包**（task-22 报告的旧结论基于 7,211,273 B 旧包，不适用）。

---

## 2. P0/P1 复测逐条结果

### 2.1 ACC-001（P0）加入书架：[通过]

| 复测点 | 结果 | 证据 |
|---|---|---|
| 阅读器菜单「加入书架」真实写库 | ✅ `bookshelf` **0→1**（book_id `9000000000000000001`），按钮变「已在书架」 | `311-recheck-add-shelf/`（sha `c4ac6b16…`）；DB 输出 §8.1 |
| 书架即时出现 | ✅ 切书架 Tab 立即显示「山海旧闻」封面 + 「已读 0%」 | `315-recheck-shelf-with-book/`（sha `82cd8a49…`） |
| force-stop 重启仍在 | ✅ 冷启动后书架网格与重启前**逐像素相同**（同 sha `82cd8a49…`），DB 仍 1 行 | `316-recheck-cold-restart-home/`、`317-recheck-shelf-after-restart/` |
| 重复点击幂等 | ✅ 第二次点击后 DB 仍 1 行、按钮仍「已在书架」、截图与首次**同 sha** | `312-recheck-add-shelf-idempotent/`（同 `c4ac6b16…`） |

补充：加入书架后 `reading_history`=1（读器打开即记录），为 ACC-004 提供真实数据。

### 2.2 ACC-002（P1）阅读器顶栏：[通过]

- 顶栏现状：`←` / 加入书架 / 下载 / 评论 / `⋮`（WAVE2 新布局，坐标经像素定位：← x≈107，加入书架 x≈583，下载 736，评论 852，⋮ 968，y≈101）。
- 「加入书架」：真实写库并回显「已在书架」（见 ACC-001）。
- 「⋮」：弹出真实菜单「更多 / 阅读设置 / 更多设置 / 书评 / 书籍详情 / 取消」——`313-recheck-reader-more-menu/`（sha `25766bff…`）。
- 「←」：单击**直接返回扉页**，`mCurrentFocus=BookDetailActivity`，截图与扉页基线**同 sha** `7bc8ceee…`（不再只收菜单）——`314-recheck-reader-back/`。
- 系统返回仍保留「先收菜单、二次退出」：符合设计说明。

### 2.3 ACC-003（P1）8 频道 + 分类 + 底部 Tab：[通过]（附 P2 内容质量见 §5）

| 复测点 | 结果 | 证据 |
|---|---|---|
| 推荐频道 | ✅ 榜单卡（推荐/完本/巅峰/新书/漫剧/完整榜单）+ 爆款双列 | `305-recheck-home/` |
| 小说频道 | ✅ 筛选 chips（完结/一年内上架/200万字以上/男生）+ 双列书卡 | `355-recheck-channel-novel/` |
| 经典/知识/听书/看剧/视频/短篇 6 频道 | ✅ **全部为书单页**（标题 + 12本 + 双列书卡），顶部标注「该频道页为推断实现：原版频道页无 C 组实测，内容为本地 mock 书单」；**不再整页占位** | `331`–`336-recheck-channel-*`、拼图 `_recheck-channels-sheet.png` |
| 分类一级 | ✅ 「分类」22个分类 + 男生/女生/出版分组 + 8 宫格（玄幻/都市/历史/科幻/仙侠/游戏/悬疑/军事），底部「分类结构为推断实现」标注 | `337-recheck-category/`（sha `aef0e4e9…`） |
| 分类二级 | ✅ 点「玄幻」→ 二级列表（返回 + 分类名 + 书卡「青崖行记」），点书卡可进详情 | `338-recheck-category-level2/`、`339b` |
| 底部 Tab 文案 | ✅ 书城/分类/书架/我的（**与原版「短剧」不同**，但 task-24 允许二选一；ACCEPT-FIXES §3 已登记依据：短剧域完全未实现，分类已真实化） | `305`/`355` 等全页截图 |

### 2.4 ACC-004（P1）我的入口：[通过]

| 复测点 | 结果 | 证据 |
|---|---|---|
| 读一本书→浏览历史有记录 | ✅ 「浏览历史」真实页：山海旧闻 · 林间客 · 来自阅读器 · 1分钟前 | `319-recheck-history/`（sha `bb7383f3…`）；DB `reading_history`=1 |
| 历史可跳回阅读 | ✅ 点击条目 → `ReaderActivity`，恢复进度页 | `320-recheck-history-jump-reader/` |
| 我的消息列表 | ✅ 5 条本地 mock 消息 + 底部「以上为本地 mock 示例数据」声明 | `321-recheck-messages/`（sha `95f7c84d…`） |
| 其余 3 入口 | ✅ 创作中心/我的预约/我的点赞均为明确「未实现」toast，不再开整页占位、不再静默 | `322`/`323`/`324`（toast 裁图） |
| 设置入口 | ✅ 仍可进入 SettingsActivity | `325` |

### 2.5 ACC-005（P1）夜间模式：[通过]

| 复测点 | 结果 | 证据 |
|---|---|---|
| 设置页点击夜间 | ✅ 当页**立即变深色**（#121212 底/深色卡片/浅色文字）+ toast「已切换为深色（全局）」；prefs `key_skin_mode=DARK` | `326-recheck-settings-night/`（sha `64cfe219…`） |
| 我的页变深色 | ✅ | `327-recheck-mine-night/`（正文底 (18,18,18)） |
| 首页变深色 | ✅ 搜索/频道/榜单卡/爆款卡全部深色、文字反白 | `328-recheck-home-night/`（sha `80e88578…`） |
| 跨重启保持 | ✅ force-stop 冷启动后首页与重启前 diff **0.011%**（仅时钟） | `329-recheck-night-after-restart/`（sha `7a0fea40…`） |
| 切回浅色恢复 | ✅ 再点夜间 → prefs `LIGHT`，页面恢复浅色（状态栏 (246,246,246)） | `330-recheck-settings-light/`（sha `a3b6a37f…`） |

### 2.6 ACC-006（P1）点击翻页：[通过]（产品化增强，取舍已登记）

| 复测点 | 结果 | 证据 |
|---|---|---|
| 右 1/3 点击 | ✅ (900,1200) → 页脚 `1/8 → 2/8` | `307-recheck-reader/` → `308-recheck-reader-tap-right/`（sha `01c42d35…`） |
| 左 1/3 点击 | ✅ (100,1200) → 回到 `1/8`；与 307 diff 仅 21px（时钟） | `309-recheck-reader-tap-left/`（sha `8cd2163d…`） |
| 中间点击 | ✅ (540,1200) → 呼出菜单（保留原版单击语义） | `310-recheck-reader-menu/` |
| 连续翻页 | ✅ 再点右 5 次：`1/8 → 6/8`，无崩溃 | `352-recheck-reader-paging/` |

---

## 3. 回归抽测

| # | 项 | 结果 | 证据 |
|---|---|---|---|
| 1 | 书架长按多选 | ✅ 长按进入多选：取消全选/完成、已选择 1 个、封面橙色对勾、底部「加入书架/删除」 | `340-recheck-shelf-longpress/`（sha `dd27f1ec…`） |
| 2 | 书架删除 + 二次确认 | ✅ 弹「确定删除浏览历史吗？/取消/确认」；确认后 `bookshelf` **1→0**，列表清空 | `341`、`342`（DB 0） |
| 3 | 搜索 结果/空态/历史持久化 | ✅ 「山海」→ 1 条结果；「zzz」→「没有找到相关书籍+去书城逛逛+关键词: zzz」；`search_history` 落盘并可跨页显示 | `343`、`344`、`345` |
| 4 | 搜索历史「清空」 | ✅ 点击后 `search_history` **3→0**（旧 ACC-008/011 的"清空"死按钮已修复）；但离开搜索页后出现 1 条「长夜」（疑似离页时回写当前关键词，未进一步归因） | `356`、`357` |
| 5 | 完整榜单 | ✅ 「完整榜单」进入 RankFullActivity：小说分类 8 条数据、榜单类型切换正常 | `351-recheck-rank-full/`（sha `b79a8784…`） |
| 6 | 冷启动 | ✅ COLD TotalTime 269/242/268/263 ms（4 次）；首启门链正常 | `301`、`316`、`329`、`353` |
| 7 | 翻页性能/无崩溃 | ✅ 5 次点击翻页：45 帧、janky 0（0.00%）、P99 6ms；全程 `logcat -b crash` 空、FATAL/ANR=0 | gfxinfo/logcat §8.3 |
| 8 | 进度恢复（附加） | ✅ 读到 `1/8` 第 6 页后 force-stop → 历史页跳回 → 仍为 `6/8`（与 352 diff 0.001%） | `353`、`354` |

---

## 4. 与旧验收报告（task-22）的差异核对

| 旧结论（7,211,273 B 旧包） | 本轮实测（8,259,753 B 新包） |
|---|---|
| ACC-001 加入书架只弹提示、DB 0 行 | 真实写库、按钮「已在书架」、重启保持、幂等 |
| ACC-002 顶栏三项无响应、← 不返回 | 三项全部真实行为，← 单击回扉页，⋮ 弹真实菜单 |
| ACC-003 6 频道 + 分类整页占位 | 8 频道均有书单（6 个带推断标注）；分类一级/二级真实可用 |
| ACC-004 我的 5 入口全占位 | 历史/消息真实页，其余 3 入口明确 toast |
| ACC-005 夜间只改文案 | 全局深色（设置/我的/首页）+ 跨重启保持 + 可恢复 |
| ACC-006 点击无翻页 | 左右 28% 点击翻页，中间保留菜单 |
| 阅读器顶栏缺下载/评论/⋮ | 已补齐（下载/评论/⋮ 均在，本轮抽查 ⋮ 菜单） |

---

## 5. 新发现（P0–P3）

### P2（2 个）

1. **[P2] 搜索页系统返回键无效（搜索入口态）**：从搜索结果返回一次到入口页后，再按系统 Back 无任何响应（`346b` 与 `348` **同 sha** `d3ab43fc…`，`mCurrentFocus` 仍为 `SearchActivity`）；只能点顶部 `←` 两次才退出。属可感知导航 dead-end。
   - 建议：`SearchActivity` 的 OnBackPressed 在"入口态"应 `finish()`；补 1 条返回栈测试。
2. **[P2] 6 个推断频道书单 100% fallback 到同一全量列表**：经典/知识/听书/看剧/视频/短篇首屏均为同 4 本（山海旧闻/长夜灯火/青崖行记/北境列车）、均显示「12本」，频道关键词未命中任何 mock 书，内容与频道语义无关（仅靠顶部"推断实现"标注兜底）。
   - 证据：`331`–`336` 及拼图 `_recheck-channels-sheet.png`。
   - 建议：给 mock 书补 channel/category 标签，或每频道至少换 2–3 本，避免"8 频道=同一书单"。

### P3（3 个）

3. **[P3] 书架删除确认文案仍是「确定删除浏览历史吗？」**（书架删除却提示浏览历史），`341` 截图；沿用原有缺陷未修，建议改为「确定删除所选书籍吗？」。
4. **[P3] 「我的预约」toast 缺原版 Activity 线索**：创作中心/我的点赞 toast 为「…未实现（复刻范围外，原版入口 XxxActivity）」，我的预约仅「…未实现（复刻范围外）」，三项文案不一致（`322`/`323`/`324`）。
5. **[P3] 分类页计数与二级列表不一致**：一级「玄幻」卡显示「1.2万本」，二级页头显示「1本 · 1.2万本」而列表实际只有 1 本（`337`/`338`），mock 统计与过滤结果不同源。

### 仍存在、本轮未复测的既有问题（供下轮）

- ACC-007（P2）完整榜单 5/6 分类空 + 「重新加载」无响应：本轮仅验证「小说」分类正常，未逐分类复核。
- ACC-008（P2）搜索页缺番茄热搜榜/漫剧榜、结果页缺分类 Tab 与筛选；**搜索框进入时仍默认预填「山海」**（`343` 可见）。
- ACC-009（P2）视觉差异（首页/搜索/我的/书架）：本轮未做 imgdiff 复测；新包新增了书评/下载/评论等模块，需下轮重跑对照。
- ACC-010（P2）错误态文案截断/重试无 loading：未复测。
- ACC-011（P2）：本轮抽查「搜索历史清空」「关于」行：清空已修复；关于行现为静态信息（无死按钮）；扉页关注/更多未复测。
- ACC-012（P3）细节：未复测。
- 页面覆盖缺口（短剧域、听书、下载管理、评论/社区等）与 task-22 §8 一致，属既定范围裁剪，未变化。

---

## 6. 判定

### 6.1 是否可宣布达标：**分口径**

- **可按「P7 轮次（P0/P1 修复）达标」宣布**：复测清单 6/6 全部通过，task-22 的 1 个 P0 + 5 个 P1 均已消除，回归抽测无崩溃/ANR，性能无退化。
- **不可按「整体产品验收达标 / 完整复刻达标」宣布**（判否）：仍有 2 个新增 P2（搜索返回键无效、6 频道同质书单）+ 至少 3 组既有 P2（ACC-007/008/009）未清零，且页面覆盖缺口仍在（短剧/听书/评论/下载/账号域等）。按"不足即判否"的严格口径，对外只能声明"P0/P1 修复复测通过"，不能声明"整体验收通过"。

### 6.2 建议下一步（优先级）

1. 修 P2：搜索入口态 Back 退出；6 频道书单差异化。
2. 清既有 P2：榜单 5 分类补 mock / 空态文案改为"未在复刻范围"并移除假重载；搜索页补热搜榜/结果 Tab（或明确列入"不实现清单"）；重跑 imgdiff 收敛 ACC-009。
3. P3 文案/数据一致性（删除确认、预约 toast、分类计数）。
4. 下一轮验收建议：以本报告 §8 命令复跑，重点回归搜索返回、频道内容、榜单分类与夜间跨重启。

---

## 7. 证据索引（截图均含 evidence.json）

| 用途 | 目录（`research/screenshots/replica/`） | sha256 前 12 |
|---|---|---|
| 首启年龄门/隐私门 | `301-recheck-launch-gate`、`302`、`304` | c8d0d9a9f9cf / 00222d6738db / 232871815154 |
| 首页（浅色） | `305-recheck-home` | 3aff55dad577 |
| 详情扉页（含热门书评/听书） | `306-recheck-detail` | 7bc8cedee023 |
| 阅读器正文/点击翻页/菜单 | `307`、`308`、`309`、`310`、`352`、`354` | 2e68fbe507b6 / 01c42d3591a3 / 8cd2163d5355 / 6bb4a56ebfac / bd2e75765159 / 9c35a5e9cc75 |
| 加入书架（前后/幂等） | `311`、`312` | c4ac6b1652df（两次相同） |
| 更多菜单 / 顶栏返回 | `313`、`314` | 25766bffd519 / 7bc8cedee023 |
| 书架（即时/重启后/多选/删除） | `315`、`317`、`340`、`341`、`342` | 82cd8a496b21（315/317 相同）/ dd27f1ecae66 / c8ae143b93e4 / 20a7d4bb62a8 |
| 冷启动首页 | `316`、`329`、`353` | 414f08cb61bd / 7a0fea40b393 / 025819567a9c |
| 我的 | `318`、`327`（夜） | 98894ed578d9 / 985c5f67b7a5 |
| 浏览历史/跳读/消息/未实现 toast | `319`、`320`、`321`、`322`、`323`、`324` | bb7383f326bc / 7ee5a7b0412c / 95f7c84d5768 / a50c0697d962 / 1e94c147cac7 / da7035234c39 |
| 设置（浅/深/恢复） | `325`、`326`、`330` | a66acd752a4f / 64cfe2198f59 / a3b6a37fc6c1 |
| 首页夜间（当页/重启后） | `328`、`329` | 80e8857833e7 / 7a0fea40b393 |
| 6 频道 | `331`–`336` + `_recheck-channels-sheet.png` | 见同目录 evidence.json |
| 分类一级/二级 | `337`、`338`、`339b` | aef0e4e900a0 / 2a3b4db1b877 / 6fdef06a8649 |
| 搜索（入口/结果/空/清空/返回 bug） | `343`、`344`、`345`、`356`、`357`、`346b`、`348` | b37e012d9119 / e0591e8f70a9 / f5a72a1a7d2b / 939d40ed4547 / b8d3d0a1542a / d3ab438c6bba（346b=348） |
| 完整榜单 | `351` | b79a87849e0a |
| 小说频道 | `355` | eca81b9bf185 |
| 最终回到首页 | 冷启动后 `mCurrentFocus=MainActivity`（§8.4） | — |

---

## 8. 关键命令与原始输出

### 8.1 安装与 DB

```powershell
$MM='D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe'
& $MM sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-replica.apk http://10.0.2.2:8000/app-debug.apk; sha256sum /data/local/tmp/novel-replica.apk; pm install -r -t /data/local/tmp/novel-replica.apk; pm clear com.example.novelreplica; echo __RC__"
& $MM sh -v 0 -c "sqlite3 /data/data/com.example.novelreplica/databases/replica.db 'select count(*) from bookshelf; select count(*) from reading_history; select count(*) from search_history; select book_id,chapter_index,page_index from reading_progress;'; echo __RC__"
```

实测：

- 安装前：`bookshelf=0`；点「加入书架」后：`bookshelf=1`（`9000000000000000001`）；重复点击后仍 1。
- force-stop 冷启动后：`bookshelf=1`；书架页与重启前同 sha。
- 删除后：`bookshelf=0`；`reading_history=1`；`reading_progress = 9000000000000000001|0|5`（第 6 页锚点持久化）。
- `search_history`：搜索 3 条（山海/zzz/长夜）→ 点「清空」后 0；最终 1（长夜，见 §3 #4 说明）。

### 8.2 窗口/Activity 核验

```powershell
& $MM sh -v 0 -c "dumpsys window | grep mCurrentFocus; echo __RC__"
```

- 阅读器「←」后：`...feature.detail.BookDetailActivity`
- 历史条目点击后：`...feature.reader.ui.ReaderActivity`
- 搜索入口态连按 Back：仍 `...feature.search.SearchActivity`（P2 证据）
- 冷启动后：`...shell.MainActivity`

### 8.3 崩溃/性能

```powershell
& $MM sh -v 0 -c "logcat -d -b crash | tail -30; logcat -d | grep -E 'FATAL EXCEPTION|ANR in'; dumpsys gfxinfo com.example.novelreplica | grep -E 'Total frames|Janky frames|50th|99th'; echo __RC__"
```

- crash buffer 空；`FATAL EXCEPTION|ANR` 计数 **0**。
- 阅读器翻页窗口：`Total frames rendered: 45 / Janky frames: 0 (0.00%) / 90th 5ms / 99th 6ms`。
- 全程 gfxinfo：289 帧 janky 0.35%；385 帧 janky 0.52%（含页面切换）。

### 8.4 测试后状态

- App 已冷启动回首页（`mCurrentFocus=...shell.MainActivity`），皮肤 `LIGHT`（`app_settings.xml key_skin_mode=LIGHT`），旋转/分辨率未改动（1080×2400@420）。
- 未对原版 `com.dragon.read.oversea.gp` 做任何写入；设备锁已 release。
