# ACC-010 [P2] 错误态文案被截断 + 重试无 loading 反馈

- **发现**：2026-11-23 17:41（acceptance，`key_mock_scenario=error`）
- **严重度**：P2（错误态可见但文案残缺，重试无反馈）
- **页面**：首页空/错态、阅读器错误页

## 复现
1. 设 `app_settings` 的 `key_mock_scenario=error`，force-stop 重启。
2. 首页：显示「网络出」+「重试」按钮 —— "网络出错，请重试"被截成 3 字（单行宽度不足）。
3. 阅读器（直接带 `mock_scenario=error` 拉起）：显示「网络出错，请」+「重试」，同样截断；深色主题下重试按钮文字对比度极低。
4. 点「重试」：无 loading、无任何可见变化（错误恒现，属 mock 预期，但缺少"正在重试"反馈）。

## 证据
- `research/screenshots/replica/273-acceptance-mock-empty-home/`（empty：暂无推荐内容+重新加载）
- `research/screenshots/replica/276-acceptance-mock-error-home/`（「网络出」）
- `research/screenshots/replica/277-acceptance-home-error-retry/`（与 276 同 sha `117b6fe1cc79`）
- `research/screenshots/replica/274-acceptance-reader-error/`、`275-acceptance-reader-error-retry/`（同 sha `f4f51b683439`）

## 影响
- 空态文案正常；错误态文案残缺会让用户不知道发生了什么。
- 重试无反馈会被当成死按钮。

## 建议
- 错误文案改为多行或多字宽容器（"网络出错，请重试"完整显示）；
- 重试点击立即显示 loading/按钮可用态，失败后回错误态。

---

## P17（task-36）修复记录 —— 2026-11-23 20:38–20:43（impl-bfix）

- **状态**：**已修复 + 设备复测通过**（新包 SHA-256 `8C7020B95C53…8541`；修复细节见 `implementation/android/BFIX.md §2`）。
- **改动**
  1. 首页 `HomeStateViews.stateView()`：状态视图左右 32dp 安全边距；文案 TextView `MATCH_PARENT` 整宽 +
     `maxLines=3` + `ellipsize=END`，不再用 `WRAP_CONTENT` 被压窄裁切。
  2. 阅读器 `ReaderStatusOverlay`：错误列 `MATCH_PARENT` + 左右 48dp；文案整宽 + 多行；重试按钮统一
     品牌橙 `#FA6725` 底 + 白字（`applyTheme` 同步，7 档主题可读，修「深色主题对比度极低」）。
  3. 重试反馈：新增 `core:util` `LoadingFeedback`（最短 loading 400ms）；首页失败分支/阅读器 `showLoadError()`
     在 loading 未满下限时延后回落错误态；阅读器新重试取消旧错误展示。
- **设备证据（1080×2400，MuMuManager sh + capture.mjs）**
  - `research/screenshots/replica/988-bfix-home-error-fullcopy/`：完整「网络出错，请点击重试」+ 橙底白字重试。
  - `989-bfix-home-retry-loading/` + `990-bfix-home-retry-error/`：点重试后第 1 帧即四点 loading，第 3 帧起回落错误态。
  - `991-bfix-reader-error-fullcopy/`：阅读器错误态完整文案 + 白字重试。
  - `992-bfix-reader-retry-loading/` + `993-bfix-reader-retry-error/`：点重试后 r1–r4 为「加载中」，r5 起回落错误态。
- **单测**：`HomeStateViewsTest`（4）、`ReaderStatusOverlayTest` +3（含 7 主题白字断言）、`LoadingFeedbackTest`（6），全绿。
- **遗留**：未做深色主题设备帧（仅 7 主题 Robolectric 断言覆盖）；连续帧 timing 以「最少可见帧数」表述，非毫秒级测量。

