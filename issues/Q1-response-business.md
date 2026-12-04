# Q1 设备裁决 · F 组（business）R-01~R-04 结论与原始输出

- 任务：task-11 / Q1 质疑的设备裁决部分（R-01~R-04，顺带 R-05/06/07 的可行性）
- 负责人：business（F 组）
- 时间：2026-11-23 16:10–16:55（+08:00）
- 输入：`issues/Q1-product-challenge.md`（CH-01/03/11/12）、`issues/Q1-response-product.md` §4（R 清单）、`issues/Q1-regression-checklist.md`
- 配套交付：`research/product-map/state-machine.md`、`research/product-map/business-rules.md`、`research/interaction-records/business-flows.md`、`research/screenshots/business-index.md`
- **通道声明（必须随结论引用）**：执行期 adb 主机侧转发故障（`emulator-5554` 恒 `offline`，VM/adbd/密钥均已排除），全部设备动作经 `MuMuManager sh -v 0 -c`（root）完成；`uiautomator dump` 在该通道不可用（`app_process` 缺 `libnativeloader.so`），故**无新 UI 树**，结构证据 = 截图 + `dumpsys activity activities/top/window`。规范文档：`docs/DEVICE-CHANNEL-FALLBACK.md`；故障全过程：`research/interaction-records/_business-wip.md` §1。
- **污染披露**：16:32:22–16:32:59 与 16:33:37–16:38 有他组（`__E__` 标记）并发输入，其中 16:33:38 的 `am force-stop + am start MainFragmentActivity` 冲掉过一次 R-01(a) 落点；受污染样本已重跑，作废清单见 `business-flows.md` §5。**本文件只采用 manager.log 无外来命令窗口内的产物。**

---

## R-01 `BookDetailActivity` 是否真实存在入口（对应 CH-01 / CH-12；P0）

**结论（观察+推断）：现行版本未观测到任何入口，`BookDetailActivity` 不是现行点书落点；「书籍详情 = 阅读器扉页（ReaderActivity）」成立，CH-01/CH-12 两份质疑均成立。**

| 入口 | 操作 | 实测落点 | 原始输出（路径） |
|---|---|---|---|
| ① 首页榜单卡（第 1 行卡片，tap 307,526） | `input tap 307 526` | `…/com.dragon.read.reader.ui.ReaderActivity`（16:34:38.606 START，16:34:38.835 Displayed +232ms） | `research/runtime/r01a-home-card-logcat.txt`、`research/runtime/r01a-home-card-full.txt`；截图 `research/screenshots/original/079-business-r01a-home-card/screen.png` |
| ①′ 返回栈 | `input keyevent 4` | `…/pages.main.MainFragmentActivity`（无中间 Activity） | `research/runtime/b1-return-after-reader-stack.txt` |
| ② 搜索（tap 540,125 → text 1988 → ENTER） | — | 搜索/结果均为 `…/component.biz.impl.FanqieSearchActivity`（16:37:22.772 START，`dat=dragon1967://search/...`） | `research/runtime/b8-login-gate-logcat.txt`、`research/runtime/r01b-search-result-full.txt` |
| ②′ 搜索结果点行（tap 540,480） | — | **未取得**：结果区为「网络出错，请点击重试」（重试/重启/wifi 重建均失败） | `research/runtime/r01b-search-result-logcat.txt`；截图 `080b/080c/080d-business-r01b-search-*/screen.png` |
| ③ 完整榜单列表行（tap 920,358 → tap 645,705） | — | 进入 `…/pages.bullet.BulletActivity`；点行无跳转（内容区网络错误） | `research/runtime/r01c-rank-row-clean.txt`；截图 `090-business-rank-page-state/screen.png` |
| ④ 书荒广场 | 需滚动首页至中段再进社区 Feed | **未验证**（需网络） | 定位依据 `research/runtime/ui-011-home-recommend-scrolled.tree.txt`（`书荒广场` b=[725,1821][849,1867]） |
| ⑤ 短剧（原著「去阅读」） | 短剧 Tab → 点「原著 · 去阅读」 | **未验证**（短剧 feed 需网络，当前未加载） | `091-business-app-network-check-series/screen.png` |
| 全量检索 | `logcat -d \| grep -cE 'BookDetailActivity'` | **0 次** | `research/runtime/r01-logcat-activity-census.txt` |

**交叉印证（静态，跨组引用）**：`BookDetailActivity` 全 APK 只有 9 个引用节点，其中 4 个为自身内部类/回调，其余为混淆类，**无启动方**（`research/apk-analysis/callchains.md` §4，`ev_85c439ca…2848`）。
**边界**：②′/③/④/⑤ 因 App 网络故障未完成「点书」，**不作为反证**；结论强度为「已完成入口 2 类全部指向 ReaderActivity + 全量 logcat 零命中 + 静态无启动方」。

**对下游的处理建议（已同步给主控）**：`page-inventory` P-DETAIL-01 保留为「Manifest 已声明、现行版本无入口（L1）」；detail 归入 reader 模块的扉页视图；`app-shell` 不需要 detail Activity 槽位。

---

## R-02 完整榜单页的身份与载体（对应 CH-03；P0）

**结论（观察）：完整榜单页 = `com.dragon.read.pages.bullet.BulletActivity`（独立 Activity，入当前任务栈 Hist #2），页内为 Lynx 渲染；`BulletActivity` 不是「阅读内嵌弹幕页」。CH-03 成立。**

- **原始输出**：`research/runtime/r02c-rank-entry-full.txt`（全量 dumpsys，含 BulletActivity 的完整 Intent）、`research/runtime/r02c-rank-entry-logcat.txt`、`research/runtime/r02-rank-full-dump.txt`、`research/runtime/r02b-entry-stack.txt`、`research/runtime/r02-rank-stack.txt`、`research/runtime/r02-rank-logcat.txt`
- **Intent 原文（关键）**：
  `Intent { dat=dragon1967://lynxview?bounceDisable=1&client_ab_key=[%22author_rank_list%22,%22rank_list_opt_v651_1%22,…]&customBrightnessScheme=1&hideNavigationBar=1&hideStatusBar=1&loadingButHideByFront=1&url=sslocal://lynxview?enable_code_cache=1&hide_status_bar=1&loader_name=forest&surl=https%3A%2F%2F… }`
- **页面结构（截图）**：标题卡「❮推荐榜❯ / 根据阅读热度排行」+ 分类 Tab（小说/出版/短剧/漫剧/听书/短篇）+ 左栏 11 项（推荐榜/完本榜/新书榜/书友榜/追更榜/黑马榜/巅峰榜/书荒榜/礼物榜/阅读榜/作者榜）+ 右侧榜单列表（名次/封面/书名/元信息）→ `074-business-rank-full/screen.png`（sha `2afaeeae…`）、`075-business-rank-full-confirm/screen.png`（sha `b95af6d1…`）
- **页内切换**：左栏切「完本榜」后 ActivityRecord 不变（`ActivityRecord{124119947}`）→ `research/runtime/r03-switch1-complete-full.txt`、`076-business-rank-type-complete/screen.png`

---

## R-03 `BulletActivity` 用途矩阵（对应 CH-03 / 挑战报告 U-3）

**结论（观察+推断）：`BulletActivity` = 通用 Lynx/Bullet 容器，页面身份由 `Intent.data` 的 `url`/`surl` 决定，**不是榜单专用**。应登记为「容器类页面（身份由参数决定）」而非具体业务页。**

| 触发 | 观测 | 原始输出 |
|---|---|---|
| 榜单页 | `dat=dragon1967://lynxview?…url=sslocal://lynxview?…loader_name=forest&surl=https://…` | `research/runtime/r02c-rank-entry-full.txt` |
| 榜单页内切榜单类型 | ActivityRecord 不变（页内路由） | `research/runtime/r03-switch1-complete-full.txt` |
| 榜单页顶部「出版」分类 Tab | **退出榜单页落到 `MainFragmentActivity`**（新任务 t7，`Intent flg=0x10000000 cmp=…/MainFragmentActivity`）→ 该 Tab 疑似走跨页跳转；**仅 1 个样本，标「待复核」** | `research/runtime/r03-switch3-category-publish-full.txt`；截图 `077-business-rank-category-publish/screen.png` |
| 深链 `dragon1967://main` | 栈内 `MainFragmentActivity` 持该 Intent（`flg=0x10008000`） | `research/runtime/r02-rank-full-dump.txt` |
| 书荒广场 / 阅读器菜单等其他潜在入口 | **未验证**（网络故障 / 时间） | — |

---

## R-04 四个底部 Tab 的载体（对应 CH-11；P1，架构前置）

**结论（观察）：单 Activity + 4 个 Fragment/容器。切 Tab 不重建 Activity，`topResumedActivity`、`mCurrentFocus`、`mFocusedApp` 恒为 `MainFragmentActivity`；短剧 Tab 虽是全屏竖版 Feed，载体仍是 Fragment。**

| Tab | tap 坐标 | `topResumedActivity` | app ActivityRecord 数 | 原始输出 |
|---|---|---|---|---|
| 书城 | 151,2342 | `…/pages.main.MainFragmentActivity` | 1 | `research/runtime/r04-full-bookstore.txt`（26 KB 全量） |
| 短剧 | 410,2342 | 同上 | 1 | `research/runtime/r04-full-series.txt`、`research/runtime/r04-tab-series-stack.txt`、`-focus.txt`、`-logcat.txt` |
| 书架 | 670,2342 | 同上 | 1 | `research/runtime/r04-full-bookshelf.txt`、`research/runtime/r04-tab-bookshelf-*.txt` |
| 我的 | 929,2342 | 同上 | 1 | `research/runtime/r04-full-mine.txt`、`research/runtime/r04-tab-mine-*.txt` |

- 截图（Tab 内容差异）：`071-business-tab-series/screen.png`（sha `d865f186…`）、`071-business-tab-bookshelf/screen.png`（`074558a0…`）、`071-business-tab-mine/screen.png`（`da40a436…`）、基线 `070-business-home-baseline/screen.png`（`2fcff9b5…`）
- **Tab 文案**：本次会话恒为「书城 / 短剧 / 书架 / 我的」（070/071 截图）；是否随 AB/运营配置变化 → **未验证**（无切换手段）。
- **对 `design-spec/original/pages/10-navigation-and-state.md` L57 vs L60 冲突的裁决**：L57（单 Activity + ViewPager、切 Tab 不重建）**成立**；L60（短剧 Tab 是独立 `ShortSeriesActivity`）**不成立**（短剧 Tab 下 app 侧仅 MainFragmentActivity；`ShortSeriesActivity` 只在点短剧内容/相关入口时才入栈）。

---

### 口径说明（重要）
本任务存在两种 R 编号口径，两者指向的内容不同，本文件**都覆盖**：
- `issues/Q1-response-product.md` §4 与 `Q1-regression-checklist.md` 口径：**R-03 = BulletActivity 用途矩阵、R-04 = 4 Tab 载体**（本文件上面已裁决）；
- `task-11` 任务书正文口径：**R-03 = 底部 Tab 结构、R-04 = 分类页入口与结构**。R-03 同结论（单 Activity + Fragment，见上）；**R-04 分类页**见下。

### R-04（任务书口径）分类页入口与结构 → **未验证（本轮）**
- **已知（静态/UI 文案，非本组实测）**：首页顶栏右侧「分类」按钮 `top_right_holder` b=[880,63][1048,162]（`research/runtime/ix-home2.tree.txt`，15:57 采集），文案「分类」；目标页 `com.dragon.read.component.biz.impl.category.BookCategoryActivity`（`page-inventory.md` P-MALL-01，L2 文案已佐证）。
- **本轮未做原因**：设备时间被 adb 故障恢复 + 污染重跑 + 网络故障排查占满；且点「分类」后为需网络的服务端分类页（同批次其它网络页均报「网络出错」），即便点击也无法取得结构。
- **补证建议**：联网恢复后 `input tap 964 112` → `dumpsys activity activities` 落盘 `research/runtime/r04b-category-*.txt` 并截图；判据：是否 `BookCategoryActivity`、是否容器（Lynx/Fqdc）承载。
- **原始输出**：无（标 `未知`，不编造）。

## R-05 / R-06 / R-07（顺带项，本轮未完成，给原因）

| 项 | 状态 | 原因 |
|---|---|---|
| R-05 段评/书评/名场面入口 | **未做** | 需先进入正文并可长按选段；本轮正文加载失败（App 网络故障），且 `uiautomator` 不可用难以定位长按目标 |
| R-06 桌面小组件 | **未做** | 需回桌面长按空白 → 小组件面板；时间不足，且桌面操作不在本轮 P0/P1 目标内 |
| R-07 深链/通知/文件打开 | **部分** | 深链的 `dragon1967://main` 落点已由 `r02-rank-full-dump.txt` 间接证实（MainFragmentActivity 持有该 Intent）；三条短链 host、文件打开、通知点击未做 |

---

## 环境侧阻塞（影响可复现性，必须知悉）

1. **adb 主机转发故障**（16:14 起，持续至本轮结束）：`emulator-5554`/`127.0.0.1:16384` 恒 offline；VM 内正常（`sys.boot_completed=1`、adbd running、root shell 可用）。已尝试 `adb reconnect / kill-server+start-server / 重启 adbd / MuMuManager adb connect` 均无效；主控随后 kill/launch VM 亦未恢复 → 判定主机侧转发代理损坏。→ 只能走 `MuMuManager sh`，**REA 的 adb 类工具全部不可用**。
2. **`uiautomator dump` 在降级通道不可用**：`CANNOT LINK EXECUTABLE "app_process": library "libnativeloader.so" not found`（NemuShell 处于 `nemuinit` 域）。→ 本轮无新 UI 树。
3. **并发操作污染**：16:32:22–16:32:59、16:33:37–16:38 他组并发输入；已抓到 `am force-stop + am start` 一条（16:33:38，`__E__` 通道），据此作废 R-01(a) 首跑并重做。外部证据：`%APPDATA%\Netease\MuMuPlayer\logs\manager.log`（可按 `__BIZ__` / `__E__` / `__END__` 区分通道）。
4. **App 侧网络自 16:33 起持续故障**：界面统一报「网络出错，请点击重试」/「加载失败，请退出重试」，而 guest 网络验证正常（WiFi VALIDATED、DNS 解析、ICMP 通、`global_http_proxy_host` 等 4 个 proxy 键已清空）。→ 直接导致 R-01 的 3 类入口、B3 翻页、B5/B7 无法完成（详见 `state-machine.md` §5 U1–U8）。**建议主控在有效网络环境重派这些子项**。

---

## 交付物清单

| 文件 | 内容 |
|---|---|
| `research/product-map/state-machine.md` | App 级/收藏/进度/搜索状态机（Mermaid）+ 转换表 + 无法验证清单 U1–U8 |
| `research/product-map/business-rules.md` | BR-01~BR-08 业务规则、数据变化矩阵、错误文案表 |
| `research/interaction-records/business-flows.md` | 操作序列（含命令/坐标/时间）、A/B 两部分证据映射、污染披露与作废清单 |
| `research/screenshots/business-index.md` | 070–091 截图索引（sha256/字节/用途/使用限制） |
| `research/runtime/r01*–r04*、b*、biz-snap-*、network-check*` | 原始 dumpsys / logcat / DB 快照（每条首行含执行时间与完整命令） |
| 本文件 | R-01~R-04 裁决 + 原始输出路径 + 环境阻塞 |
