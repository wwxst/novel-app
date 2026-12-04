# ACC-005 [P1] 设置「夜间模式」切换无任何 UI 效果

> **状态：已修复（复测通过）** — 2026-11-23 18:04–18:15，acceptance-recheck 在新包 8,259,753 B / SHA-256 `E337241E…A27B70E` 上实测通过。详见文末「复测记录」。

- **发现**：2026-11-23 17:38–17:39（acceptance）
- **严重度**：P1（设置项宣称能力与实际不符；状态文案"深色"但界面仍全浅色）
- **页面**：设置 → 夜间模式（`SettingsActivity`）

## 复现
1. 我的 → 设置 → 点「夜间模式」行。
2. 行尾文案由「浅色」变「深色」（说明点击已被接收），但**设置页本身仍为浅色**；返回我的、切到书城首页、force-stop 重启后均仍为浅色。
3. DB/prefs：`app_settings.xml` 写入 `key_skin_mode=DARK`、`key_font_scale_level=4`（重启后仍在），但无视觉变化。

## 证据
- `research/screenshots/replica/265-acceptance-settings-night/`（值为"深色"但仍白底）
- `research/screenshots/replica/268-acceptance-mine-night/`（我的页仍浅色）
- `research/screenshots/replica/269/270`（首页仍浅色；重启后同）
- prefs：`shared_prefs/app_settings.xml`（`key_skin_mode=DARK` 实测）
- 矛盾点：我的月亮图标 toast 自称「设置页可切全局皮肤」，与实际不符

## 影响
- 夜间模式是阅读类 App 核心设置之一；用户看到"深色"但界面不变会认为功能坏掉。
- 与阅读器内「夜间」按钮（有效）形成不一致：阅读器可切夜间，App 全局不行。

## 建议
- 把 `key_skin_mode` 接入 `AppThemeController` 并让各页根布局响应（或声明"仅阅读器支持夜间"并把设置项改名/置灰）；
- 加 1 条 UI 断言：切换后首页背景色变化。

## 复测记录（2026-11-23 18:04–18:15，acceptance-recheck）→ **通过**

| 复测点 | 结果 | 证据 |
|---|---|---|
| 设置页切换夜间 | ✅ 当页立即深色（底 #121212、卡片深灰、文字反白）+ toast「已切换为深色（全局）」；prefs `key_skin_mode=DARK` | `research/screenshots/replica/326-recheck-settings-night/`（sha `64cfe219…`） |
| 我的页 | ✅ 深色（正文底 RGB 18,18,18） | `327-recheck-mine-night/` |
| 首页 | ✅ 搜索/频道/榜单卡/爆款卡全部深色 | `328-recheck-home-night/`（sha `80e88578…`） |
| 跨重启保持 | ✅ force-stop 冷启动后首页与重启前 diff 0.011%（仅时钟），状态栏/卡片均深色 | `329-recheck-night-after-restart/`（sha `7a0fea40…`） |
| 切回浅色恢复 | ✅ prefs `LIGHT`，设置页底 (246,246,246)，恢复浅色 | `330-recheck-settings-light/`（sha `a3b6a37f…`） |
- 阅读器仍使用自身 7 套纸色主题（与全局皮肤正交），未受影响。

