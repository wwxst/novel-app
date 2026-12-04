# ACC-new-001 [P2] 搜索页系统返回键在入口态无效（导航 dead-end）

- **发现**：2026-11-23 18:11（acceptance-recheck，独立复测）
- **严重度**：P2（可感知导航缺陷；用户只能用顶部 `←` 退出，系统 Back 无响应）
- **页面**：搜索 `SearchActivity`（入口态）

## 复现
1. 首页 → 搜索框进入 `SearchActivity`（默认预填「山海」）。
2. 输入 `zzz` 点「搜索」→ 空态结果页 → 按系统 Back → 回到搜索入口页（正常）。
3. 在搜索入口页（无键盘）再按系统 Back：**无任何反应**；连按 2 次仍停留 `SearchActivity`（截图与前一态同 sha）。
4. 改用顶部 `←` 连点两次才能回首页/Tab 页。

## 证据
- `research/screenshots/replica/346b-recheck-rank-full/screen.png` 与 `348-recheck-search-back2/screen.png`：**sha 同为 `d3ab438c6bba981c8cc8f667e842e0abea908afbfed48972803ab0147aafbfdf`**（0 变化）。
- `dumpsys window | grep mCurrentFocus`：两次 Back 后仍 `com.example.novelreplica/...feature.search.SearchActivity`（见 `tests/acceptance-recheck.md §8.2`）。
- `dumpsys input_method`：`mInputShown=false`（非键盘吞掉返回键的常见情形）。
- 点顶部 `←`（65,125）后正常回 `...shell.MainActivity`（`349-recheck-search-back3/`）。

## 影响
- 搜索是核心入口；习惯实体/手势返回的用户会认为"返回键坏了"，需寻找屏幕左上角按钮才能退出。
- 与其它页面（详情/阅读器/设置）Back 行为不一致。

## 建议
- `SearchActivity` 在"入口态（无结果）"下 `OnBackPressed` 应 `finish()`；结果态 → 入口态，入口态 → finish（两级返回）。
- 补 1 条返回栈 instrumentation/Robolectric 测试：结果→入口→finish。

## 状态
**待修（2026-11-23 复测新增）**
