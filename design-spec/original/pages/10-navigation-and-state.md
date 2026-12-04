# 页面规格 · 导航与返回状态（页面栈实测）

> **修订记录（Q3 质疑后，v1.1）**：按 `issues/Q3-visual-challenge.md` 修正本文件相关条目；逐条判定与复算命令见 `issues/Q3-response-visual.md`。

- **任务**：task-4 / P2-C ｜ **负责人**：ui-visual ｜ **时间**：2026-11-23
- **证据**：`029-home-before-nav`（ev_aa662320…）、`030-home-after-return`（ev_4b4922d3…）、`032-home-after-rank-return`（ev_0641bb70…）三张截图 + 各页 UI 树；`adb shell dumpsys activity activities` 输出
- **覆盖**：首页 → 详情/阅读器 → 返回；首页 → 完整榜单 → 返回；tab 切换；搜索 Activity 栈；路径记录

## 1. 页面栈类型（观察）

| 页面 | 载体 | 与上一页关系 |
|---|---|---|
| 书城/短剧/书架/我的 首页 | `MainFragmentActivity`（单 Activity + 4 个 ViewPager Fragment） | 根 |
| 搜索（入口/结果/历史） | `FanqieSearchActivity` | 独立 Activity，可被 BACK 或左上「‹」退出 |
| 书籍详情（=扉页） | `ReaderActivity` 的 cover page（不是独立详情页） | 从首页/搜索/榜单点书**直接进 ReaderActivity** |
| 阅读器正文 | 同上 `ReaderActivity` 内的 ViewPager 页 | 扉页与正文同 Activity，左右滑切换 |
| 阅读器菜单/目录/设置 | `ReaderActivity` 内浮层（`reader_menu_view_container`） | 不新建 Activity |
| 短剧 feed 详情/播放 | `ShortSeriesActivity` | 独立 Activity |
| 完整榜单 | `BulletActivity` | 独立 Activity |

## 2. 实测路径（本次采集顺序）

```
冷启动后首页(010)
 ├─ 频道「小说」(012) → 回「推荐」
 ├─ 底部「短剧」(013) → 底部「书架」(014) → 底部「我的」(015 → 016 下滚)
 ├─ 顶部搜索条 → 搜索入口(017) → 输入 1988 (018) → 搜索(019)
 │    └─ 改查 ???!!! → 空态(020) → 点推荐书 → 阅读器扉页(021) → 左滑进正文(022)
 │         └─ 点中央 → 菜单(023) → 目录(024) → 设置(025) → 间距(026)
 ├─ 首页点推荐榜 No.1 → 阅读器扉页(028)
 ├─ 首页下滚 1 屏(029) → 爆款卡 → 阅读器扉页 → BACK → 首页(030，已回顶)
 ├─ 首页「完整榜单」→ 榜单页(031) → BACK → 首页(032，与 030 同帧)
 └─ 搜索条 → 历史态入口(033)；我的页下滚(034)
```

## 3. 返回状态实测结论（重要产品行为）

| 场景 | 前 | 后 | 结论 |
|---|---|---|---|
| 首页下滚 1 屏 → 进详情 → BACK | `029`（首屏为 神序001/诸神愚戏 卡，榜单卡已滚出） | `030`（首屏为 推荐榜卡 + 爆款 feed 顶部） | **滚动位置丢失，回顶**；且榜单/feed 数据已刷新（No.1 变化） |
| 首页（顶部）→ 完整榜单 → BACK | `030` 帧 | `032` 帧（SHA 与 030 **完全一致**） | 顶部进入，返回后仍在顶部；**无法区分**是「保持」还是「回顶」 |
| 搜索 → 阅读器 → BACK | 阅读器 | 回到 `FanqieSearchActivity`（若从搜索结果进入） | 搜索 Activity 栈被保留 |
| 阅读器菜单/目录/设置 → BACK | 菜单态 | 依次关闭浮层（BACK 每次关一层） | 浮层不产生新 Activity |

**复刻建议**：首页 feed 的「返回后回顶 + 刷新」是原版既有行为；若产品未要求，建议复刻为「保持滚动位置」，并作为差异点记录（本组不改 page-inventory 主表）。

## 4. 返回手势与按钮

| 页面 | 返回方式（实测/推断） | 证据 |
|---|---|---|
| 首页 | 系统 BACK/侧滑退出 App（或回到桌面） | 未采集退出立刻的画面 |
| 搜索 Activity | 左上「‹」[26,81][89,144] 或 BACK；结果页 BACK 先回入口页，再 BACK 退出 | 实测：BACK 两次才退出（`FanqieSearchActivity` 内部有页栈） |
| 阅读器 | 扉页/正文左侧热区 [0,0][1,2400]（`view_left_tip`）+ 菜单返回按钮 [42,89][105,152] | UI 树 `view_left_tip` |
| 短剧播放 | 左上「‹」+ BACK | 027 截图 |
| 完整榜单 | 左上「‹」[42,89][74,152] + BACK | 031 树 |

## 5. 底部 Tab 切换实测

- 4 个 Tab 由 `MainFragmentActivity` 的 ViewPager 承载，切 Tab 不重建 Activity（`dumpsys` 始终为同一 ActivityRecord）
- **底栏选中字号定论（v1.2，T-05/X-02，047–051）**：**选中态=18sp（ink 46–47px）**；冷启动默认帧（047）停在 16sp（41px），用户切换后（048–051）稳定 46–47px → 此前「两种实测」是**冷启动首帧未完成选中放大**，不是按 Tab 位不同。`font_scale=1.3` 时选中 ink 53/59px（等比），且**底栏被撑高 15px**（2284→2269）。
- 切 Tab 会保留各 Tab 自己的滚动状态（本次只验证「短剧→书架→我的」后返回书城仍在顶部）
- 底部 Tab 点击偶尔会被上一帧的触摸动画吞掉（本次采集出现 2 次「首次 tap 未生效」，二次点击生效）→ **复刻时注意触摸热区必须足够大（实测热区 ≥99×44dp）**
- 短剧 Tab 是独立 `ShortSeriesActivity`（`dumpsys` 显示 `com.dragon.read.component.shortvideo.impl.ShortSeriesActivity`），不是 Fragment 页

## 6. 未解决项

- 首页退出 App 的行为（前台栈、桌面返回）
- 深链/通知跳转的栈结构
- 登录流程对页面栈的影响
