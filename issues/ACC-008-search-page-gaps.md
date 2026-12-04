# ACC-008 [P2] 搜索页缺热搜/漫剧榜/结果 Tab，「清空」历史是死按钮

- **发现**：2026-11-23 17:36–17:48（acceptance）
- **严重度**：P2（搜索主链路可用，但页面信息密度与操作缺失）
- **页面**：搜索入口/结果 `SearchActivity`

## 复现与观察
1. 首页搜索框进入：仅「搜索发现」10 个 chips（山海/悬疑/都市/穿越/完结/长夜/星尘/春山/旧巷/江湖）；**缺**原版「番茄热搜榜（13 条+热度值+热聊/神作/霸榜标签）」「漫剧榜」两栏。
2. 输入 zzz 搜索：空态正常（`没有找到相关书籍` + 去书城逛逛 + 关键词），**缺**原版「24小时最热搜」列表。
3. 结果页：单卡片列表，**缺**原版「综合/社区/短剧/漫剧/漫画/听书/书籍」Tab 与「筛选」。
4. 点搜索历史右侧「清空」(953,616) → 无任何变化；`search_history` 表仍 2 行（山海/zzz）。

## 证据
- `research/screenshots/replica/248-acceptance-search-entry/` vs `original/017-search-entry`
- `249-acceptance-search-results/` vs `original/019-search-results`
- `250-acceptance-search-empty/` vs `original/020-search-empty`
- `251-acceptance-search-history/`、`319-acceptance-search-history-persist/`（历史持久化正常）
- `314-acceptance-search-clear-history/`（与 251 imgdiff 0.18%，仅时钟）+ sqlite `search_history` 仍 2 行

## 影响
- 搜索是核心入口：入口页信息密度不足、结果页无分类 Tab，和原版差距明显；"清空"占位会被当成假按钮。
- 搜索输入框默认预填「山海」（疑似上次搜索或固定 mock），与原版空/热词行为不同，建议核对。

## 建议
- 补热搜榜/漫剧榜（可用 mock 榜单）、结果分类 Tab、清空实现；预填逻辑改为空 + hint。

---

## P17（task-36）复核记录 —— 2026-11-23 20:41（impl-bfix）

- **状态更新**：本文件描述的 10 热词 chips / 漫剧 6 条 / 单列，是 **P9 首测（17:36）** 的形态；
  P11（task-29，`implementation/android/SEARCH-FIX.md`）已改为 **13/8 双列异形卡 + 「查看更多」真实展开**，
  当前代码（`SearchEntryLayout.HOT_VISIBLE_COUNT=13`、`DRAMA_VISIBLE_COUNT=8`）即该状态。
- **P17 设备复核（新包 8C7020B9…）**：
  - `research/screenshots/replica/983-bfix-search-entry/`（sha `898e2c9b0922…`）：左「热搜榜」13 条、右「漫剧榜」8 条、
    双列卡同屏、两列「查看更多」可见；搜索框无预填（仅 hint）。
  - `research/screenshots/replica/998-bfix-search-view-more/`（sha `ec8caf7f34b3…`）：点左列「查看更多」后第 14 条
    「长夜灯火」出现、左 footer 隐藏 → 非假按钮。
- **判定**：本 issue 的「热榜 10/漫剧 6/单列」未在 P17 复现；13/8 双列已满足原版 017 结构。
  建议 `issues/OPEN-ISSUES-FINAL.md` B-01 由清单 owner 更正为「已修复（P11 + P17 复核）」。
  `issues/ACC-008` 正文「预填山海」一项也已在 task-26（P8）修复（`983` 帧输入框无预填）。

