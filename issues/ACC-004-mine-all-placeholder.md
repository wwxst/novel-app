# ACC-004 [P1] 「我的」5 个功能入口全部占位，无登录/账号能力

> **状态：已修复（复测通过）** — 2026-11-23 18:04–18:15，acceptance-recheck 在新包 8,259,753 B / SHA-256 `E337241E…A27B70E` 上实测通过。详见文末「复测记录」。

- **发现**：2026-11-23 17:37–17:38（acceptance）
- **严重度**：P1（用户中心整域不可用）
- **页面**：我的 Tab（`MineFragment`）、`MinePlaceholderActivity`

## 复现
1. 底部点「我的」。
2. 依次点「浏览历史 / 我的消息 / 创作中心 / 我的预约 / 我的点赞」。
3. 每个入口均打开占位页：「<功能名> · 功能入口 / 该功能入口未在本次复刻范围内 / 原版入口：<Activity>（本次未实现）/ 返回」。
4. 点「点击登录/注册」：仅 toast；点月亮图标：toast「夜间模式切换未采集到交互效果…」。

## 证据
- `research/screenshots/replica/253-acceptance-mine/`
- `254-acceptance-mine-history/`、`259-message/260-create/261-reserve/262-like/`
- `_acc-mine-shortcuts2.png`（4 个占位页标题拼图）
- `302-acceptance-mine-moon/`（toast 文案）

## 影响
- 原版我的页含登录、账号与安全、钱包/会员/福利、消息、创作中心、预约、点赞、笔记、下载、继续追漫、推荐 feed 等；复刻仅保留 5 个图标 + 设置。
- 无登录能力使任何依赖账号的页面（书架同步、历史、评论）不可用（复刻本就 mock，但入口连占位可接受、5/5 全占位不可接受）。

## 建议
- 优先级：登录/toast 说明 → 阅读历史（与 ACC-011 合并）→ 消息/点赞/预约占位收敛到"我的"页内提示，不要每项都开整页占位。
- 验收标准：用户中心至少 3 个入口有真实内容（历史/设置/关于），其余显式"未复刻"且不误导。

## 复测记录（2026-11-23 18:04–18:15，acceptance-recheck）→ **通过**

| 复测点 | 结果 | 证据 |
|---|---|---|
| 浏览历史（真实 DB 页） | ✅ 「山海旧闻 · 林间客 · 来自阅读器 · 1分钟前」；读器打开即写 `reading_history`（DB=1） | `research/screenshots/replica/319-recheck-history/`（sha `bb7383f3…`） |
| 历史可跳回阅读 | ✅ 点条目 → ReaderActivity，按进度恢复 | `320-recheck-history-jump-reader/` |
| 我的消息 | ✅ 5 条本地 mock 消息 + 「以上为本地 mock 示例数据」声明 | `321-recheck-messages/`（sha `95f7c84d…`） |
| 其余 3 入口 | ✅ 创作中心/我的预约/我的点赞均明确「未实现」toast，不再开整页占位、不再静默 | `322`/`323`/`324`（toast 裁图） |
| 设置入口 | ✅ 可进入 SettingsActivity | `325-recheck-settings/` |
- 遗留 P3：我的预约 toast 缺「原版入口 XxxActivity」线索（另两项有），见 ACC-new-004。

