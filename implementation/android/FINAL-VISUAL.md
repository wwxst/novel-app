# FINAL-VISUAL — P12 消除最后 1×P1 与 3 条关键 P2 视觉项（task-31）

- **任务**：P12 / task-31「消除最后 P1（听书悬浮球）与关键 P2 视觉项」
- **负责人**：impl-final2
- **时间**：2026-11-23 19:21–19:40（Asia/Shanghai）
- **被测包**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - host：**8,259,817 B**，SHA-256 **`F221CD6120694A5C73B511A6D6DACDD25A49ADE62A60FBE5417FEE69EACEAE84`**
  - 设备内（HTTP 路线安装后）`sha256sum` **同值**；`pm install -r -t` → `Success: streamed 8259817 bytes`；`pm clear` 后冷启动 `COLD 439ms`
- **设备/通道**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0；adb 主机转发不可用，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner final2 --ttl 1200` → `release`
- **构建/测试**：`gradle -p implementation\android assembleDebug test --offline` → **BUILD SUCCESSFUL**；debug 单测 **416 用例 / 73+8 套件 / failures=0 / errors=0**；`test` 全变体执行 **768 次**（P11 口径 714 → 768，**+54 = 新增 27 用例 × debug/release**）
- **边界**：只改 `implementation/android/**`、`research/screenshots/replica/**`、`comparison/**`；未复制原版素材（图标全部自绘矢量近似），未接原服务

---

## 1. 修复项一览

| # | 问题 | 证据（原版实测） | 改动 | 结果（设备复验） |
|---|---|---|---|---|
| **P1** | V-MENU-02 / VS-P1-03 阅读器无听书悬浮球 | 原版 **023**（菜单展开）：56dp 圆 bbox `(891,1874)–(1037,2020)`，深棕 `#715E40` + 暖白「听」`#FFF1E0`；**022**（菜单收起）/ **024**（目录）均无球 | `ReaderTtsBallView` 重写 + 根因修复；`ReaderTtsBallSpec` 新规格；`ReaderMenuView` 新增开合回调；`ReaderActivity` 改层级/可见性同步 | ✅ 球可见：`dumpsys activity top` → `ReaderTtsBallView VFE...C.. 891,1875-1038,2022`（与原版差 ≤2px）；球底 `#715E40`、字形 `#FFF1E0`；点击 → 播放态暂停双竖条（`902`）；菜单收起/打开设置时球 GONE |
| **P2-a** | V-MINE-01 / VS-P2-12 我的宫格「浅灰底板 + 单字」非线性图标；V-MINE-04 多登录副标题 | 原版 **015**：白卡内 5 个**细线描边图标**（时钟/气泡/创作者/日历勾/心形），ink ≈55px（24dp 槽），描边纯黑，无底板；登录区仅「点击登录/注册」 | 新增 `MineIcons.kt`（`MineIcon` 枚举 + `MineLineIconView` 自绘 + `MineIconSpec`）；`MineEntry.icon`；`MineFragment` 换用线性图标、删除副标题 | ✅ 宫格区 changed_gt8 **34.82% → 29.19%（−5.63pp）**，整页 **64.20% → 63.09%**；无灰底板、无副标题 |
| **P2-b** | VS-P2-16 / V-SET-03/04 亮度滑杆橙色轨道/滑块、选中胶囊橙色描边 | 原版 **025**：轨道 `#DAD6C1`（52px≈20dp 胶囊）、滑块 `#EEE7D5`（≈64px=24dp）、选中胶囊 `#FAF2DE` **无橙描边**；选中色板用墨色描边 | 新增 `ReaderSettingsControlSpec`；`ReaderSettingsPanel` 自定义 SeekBar drawable + 胶囊/色板描边改纸色系 + Switch 去品牌橙 | ✅ 面板内「橙色像素（品牌橙）」**6700（v2 基线）/8869（P11）→ 0**（原版 025 同样为 0）；实测轨道 `#DAD6C1`、滑块 `#EEE7D5` 63×63px、选中胶囊 `#FAF2DE` |
| **P2-c** | 详情扉页书评用暖白圆角卡片（原版为纸面平铺行）；header 缺追更胶囊/更多书评蓝链 | 原版 **028**：评论行平铺纸面（无卡片）、20dp 头像、14sp 两行正文、星标 `#544E3E`（非金）、header `#FAF2DE` 橙字胶囊 + 蓝链「更多书评」 | 新增 `DetailReviewLayout`；`DetailScreenView` 评论区改平铺行 + header 胶囊/蓝链；`BookDetailActivity` 蓝链真实反馈 | ✅ 详情整页 changed_gt8 **43.88% → 26.16%（−17.72pp）**；评论区 **68.12% → 21.72%（−46.40pp）** |

---

## 2. P1 根因（为什么上一轮「有类但球不可见」）

旧 `ReaderTtsBallView` 初始化写成：

```kotlin
ball.addView(pauseIcon, LayoutParams(iconSize, iconSize, Gravity.CENTER).apply {
    visibility = View.GONE      // ← LayoutParams 没有 visibility 属性
})
```

该 `apply` lambda 内没有 `visibility`，Kotlin 解析到**外层 `ReaderTtsBallView.visibility`**，于是整个球在构造时被置为 GONE。
设备 `dumpsys activity top` 实证：`ReaderTtsBallView{... G.E...... 0,0-0,0}`（而非 `V`），所以类存在、Activity 也 `addView` 了，但画面上从未出现。

本轮修复：
1. 可见性写到 `pauseIcon.visibility` 自己身上；
2. 球体改为**外层 View 直接圆底**（`#715E40`）+ 居中「听」字，去掉嵌套 `ball` 容器；
3. 颜色/尺寸/可见性策略收口到纯逻辑 `ReaderTtsBallSpec`（JVM 单测）；
4. 增加 `onMeasure`（`super.onMeasure` + EXACT 56dp）避免子 View 0×0（与 `ContinueReadingBall` 此前的同类缺陷同因）；
5. 层级：球加在菜单层之上（否则菜单全屏层吞掉点击），初始 GONE，由 `ReaderMenuView.onOpenStateChanged` 同步——**只在阅读菜单展开时显示**，与原版 022/023/024 一致；
6. 「不得与其他悬浮球重叠」：听书球（阅读器，y1875–2022）与 app-shell「继续阅读」橙球（首页/我的/书架，y2126–2242）不同 Activity、不同纵向区间；新增单测断言不重叠。

---

## 3. 新增/修改文件

| 文件 | 类型 | 说明 |
|---|---|---|
| `feature/reader/.../ui/ReaderTtsBallSpec.kt` | 新增 | 球几何/配色/可见性纯逻辑（56dp、右 16dp、下 144dp、`#715E40`/`#FFF1E0`、menu-only） |
| `feature/reader/.../ui/ReaderTtsBallView.kt` | 重写 | 根因修复 + 新视觉 + onMeasure + 播放态暂停条 |
| `feature/reader/.../ui/ReaderMenuView.kt` | 修改 | 新增 `onOpenStateChanged`（open/close 真实回调） |
| `feature/reader/.../ui/ReaderActivity.kt` | 修改 | 球层级上移、初始 GONE、菜单回调同步可见性、常量改用 Spec |
| `feature/reader/.../ui/ReaderSettingsControlSpec.kt` | 新增 | 滑杆/胶囊/色板纸色系规格（`#DAD6C1`/`#EEE7D5`/`#FAF2DE`、20dp/24dp） |
| `feature/reader/.../ui/ReaderSettingsPanel.kt` | 修改 | 自定义 SeekBar progressDrawable/thumb、选中态去橙描边、色板墨色描边、Switch 去橙 |
| `feature/mine/.../MineIcons.kt` | 新增 | 5 个自绘线性图标 + 规格 |
| `feature/mine/.../MineContracts.kt` | 修改 | `MineEntry.icon`（替换 `iconGlyph`）、删除登录副标题常量 |
| `feature/mine/.../MineFragment.kt` | 修改 | 宫格换线性图标、删除登录副标题 |
| `feature/detail/.../model/DetailReviewLayout.kt` | 新增 | 评论行版式规格（20dp 头像、14sp、`#544E3E` 星标、header 胶囊/蓝链） |
| `feature/detail/.../ui/DetailScreenView.kt` | 修改 | 评论去卡片改平铺行；header 追更胶囊 + 「更多书评」蓝链 |
| `feature/detail/.../BookDetailActivity.kt` | 修改 | 「更多书评」→ 明确降级提示（复刻无评论列表页） |
| 测试（6 个新类，27 用例） | 新增 | `ReaderTtsBallSpecTest`(5)、`ReaderTtsBallViewTest`(5, Robolectric)、`ReaderMenuOpenStateTest`(3)、`ReaderSettingsControlSpecTest`(6)、`MineIconSpecTest`(4)、`DetailReviewLayoutTest`(4) |

---

## 4. 设备复验（截图证据）

| 帧 | 目录 | sha256 前 12 | 复验点 |
|---|---|---|---|
| 阅读菜单 + 听书球（idle） | `research/screenshots/replica/901-p12-reader-tts-ball/` | `a3443e1c5f2b` | 球 bbox、`#715E40`、`#FFF1E0`「听」；view hierarchy `VFE...C.. 891,1875-1038,2022` |
| 点击听书球（播放态） | `research/screenshots/replica/902-p12-reader-tts-click/` | `66986d88f015` | 「听」→ 暂停双竖条（`isPlaying`）；真实点击、非假按钮 |
| 我的页（线性图标） | `research/screenshots/replica/903-p12-mine/` | `92c59070dd4c` | 5 个线性图标、无灰底板、无登录副标题 |
| 阅读设置（纸色滑杆） | `research/screenshots/replica/904-p12-reader-settings/` | `339be39f350c` | 轨道 `#DAD6C1`、滑块 `#EEE7D5` 63px、选中胶囊 `#FAF2DE`、橙像素 0 |
| 详情扉页（评论平铺） | `research/screenshots/replica/905-p12-detail/` | `8c29ecc4e945` | 无卡片评论行、`#FAF2DE` 追更胶囊、蓝链「更多书评」 |
| P11 基线（阅读设置，对照用） | `research/screenshots/replica/891-p12-before-reader-settings/` | `fb5dd2c6e4d1` | 旧橙色滑杆/橙描边基线（该帧受既有护眼遮罩色偏影响，仅作控件色对照，见 v5 §2） |

设备收尾：`logcat -b crash | grep -c novelreplica` = **0**；`grep -c 'FATAL EXCEPTION'` = **0**；`grep -c 'ANR in'` = **0**；App 已回首页 `shell.MainActivity`；设备锁已 `release`。

---

## 5. 结果与未收敛项

**本轮收敛（有设备像素证据）**：听书球（P1，球体区域 changed_gt8 48.06%→7.66%）+ 我的网格线性图标（网格区 −5.63pp）+ 阅读设置纸色滑杆（品牌橙像素 6700→0）+ 详情评论区版式（整页 −17.72pp / 评论区 −46.40pp）。对照报告：`comparison/visual-comparison-v5.md`。

**仍登记未修（不在本轮 task-31 范围，保持既有口径）**：
1. 首页/书架/榜单/搜索等页的 mock 内容/封面素材差异（内容差，不计缺陷；首页 46.75%、书架有书 54.29% 等仍为 v3 口径未重跑）；
2. 榜单头部照片式纹理 vs 手绘近似（V-RANK-01/02）；
3. 搜索入口顶部热词条内容/引导气泡（V-SEARCH 内容差）；
4. 页面覆盖缺口（短剧域/听书播放器/评论列表页/下载管理/账号会员）与「更多书评」等入口按降级提示处理；
5. 我的页「追漫卡」与 feed、书架 mock 数量差（范围裁剪/内容差）。
