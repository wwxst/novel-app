# ACC-009 [P2] 视觉明显不一致 5 组：首页/搜索入口/搜索结果/我的/书架

- **发现**：2026-11-23 17:49–17:52（acceptance，imgdiff 量测）
- **严重度**：P2（整体观感与原版差距集中处；部分为素材 mock，部分为结构缺失）
- **判定口径**：高度一致（结构+视觉层级重合）/ 有差异 / 明显不一致

## 对照数据（均 1080x2400，`python tools/imgdiff.py diff`）

| 页面 | 原版 | 复刻 | changed_px | mean_abs_diff | 判定 |
|---|---|---|---|---|---|
| 首页 | `original/008-home-411dp` | `2*278-acceptance-restored-home` | 60.16% | 49.33 | 明显不一致 |
| 搜索入口 | `original/017-search-entry` | `2*248-acceptance-search-entry` | 99.60% | 22.47 | 明显不一致 |
| 搜索结果 | `original/019-search-results` | `2*249-acceptance-search-results` | 82.12% | 68.68 | 明显不一致 |
| 我的 | `original/015-tab-mine` | `2*253-acceptance-mine` | 89.53% | 58.14 | 明显不一致 |
| 书架 | `original/038-interaction-bookshelf` | `2*283-acceptance-shelf-grid` | 99.92% | 64.81 | 有差异 |
| 书籍扉页 | `original/021-reader-coverpage` | `2*223-acceptance-card-taps` | 39.49% | 14.81 | 有差异 |
| 目录 | `original/024-reader-catalog` | `2*226-acceptance-reader-catalog` | 32.94% | 26.18 | 有差异 |
| 阅读器设置 | `original/025-reader-settings` | `2*228-acceptance-reader-settings` | 73.79% | 56.98 | 有差异 |
| 阅读器正文 | `original/022-reader-page` | `2*224-acceptance-reader-text` | 10.69% | 16.40 | 高度一致 |
| 阅读器菜单 | `original/023-reader-menu` | `2*225-acceptance-reader-menu` | 15.91% | 13.47 | 高度一致 |
| 完整榜单 | `original/031-rank-full` | `2*217-acceptance-rank-full` | 39.83% | 26.25 | 高度一致 |

产物：`research/screenshots/replica/_acc-diff-<页面>/{diff.png,diff-x4.png,overlay-50.png}`。

## 最严重 8 处差异（人工比对）
1. 底部 Tab #2：原版「短剧·免费」→ 复刻「分类」（占位）。
2. 首页缺悬浮球/书荒广场/AI 浮泡；榜单行热度文案口径不同。
3. 搜索入口缺「番茄热搜榜」「漫剧榜」两大模块。
4. 搜索结果缺分类 Tab/筛选，信息密度骤降。
5. 书籍扉页缺「听书」与「热门书评」3 条模块。
6. 我的页缺「继续追漫」与推荐 feed，5 入口全占位。
7. 阅读器页脚计量口径不同（原版 1/8696 全书页 vs 复刻 1/8 章内页）；复刻正文含"（自建占位图，非原版素材）"可见说明文字。
8. 设置页仅 4 组，原版十余组。

## 影响
- 素材差异（封面为生成占位图）可接受；但 1/3/4/5/6/8 属信息结构缺失，会被用户直接感知为"功能少/不像"。

## 建议
- 优先补内容模块（热搜榜、书评、继续追漫），其次统一底部 Tab 语义（短剧 vs 分类）。
