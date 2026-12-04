# 截图索引（Screenshot Index）· 001–009（v2，含 Q1 修订）

- 任务：task-3 P1-B（静态推导骨架，截图只做「已存在证据」登记与页面映射）｜v2 = 回应 Q1 质疑（CH-01/17/18/19/20）
- 负责人：product-static（B 组）
- 时间：2026-11-23（v1 落盘约 15:1x；v2 修订见文末「修订记录」）
- 证据范围：`research/screenshots/original/001..009/*/screen.png`（原图未改动，sha256 由读取工具返回）；`research/runtime/ui-*.xml`（含 v1 时未纳入的 5 份早期 dump）；`research/apk-analysis/inventory/*`；`research/page-inventory/_decoded/aapt2-strings.txt`（全量串池）；A 组 `research/apk-analysis/decoded/smali_classes16`（PopDefiner）
- 覆盖边界：只登记**已存在**的 9 张截图，不新增截图、不驱动设备；运行态结论标 观察，页面命名/归属中的推断标 推断
- 未解决项：见文末（411dp 首启链未复现 = R-09）

## 修订记录（回应 Q1）

| 质疑 | 判定 | 本文件改动 |
|---|---|---|
| CH-17 年龄门/隐私弹窗「资源名未知」 | 接受 | 002–004 行补 `PopDefiner$Pop$age_door_dialog` / `privacy_dialog` 与串池定位；「未知」范围收窄为「宿主 Activity/Fragment 未知」 |
| CH-18 「只有 4 份 UI dump」失真 | 接受 | 证据范围与文末清单改为实际存量（`research/runtime/` 67 个 ui-*/book_detail 文件＝33 组；其中早期批次 5 份含 `book_detail.xml`；`ui-home.xml` ≡ `ui-interest.xml`） |
| CH-19 首启链标静态已确认 | 接受 | 002–006 批次统一标注「720×1280 旧批次，411dp 未复现（R-09）」 |
| CH-20 006 的「归属页面 ID」易误读 | 接受 | 列名/单元格改为「关联页面（组件同款，页面未验证）」 |
| CH-01 详情页身份（与我批无关但需回填） | 接受 | 文末补「本批不含详情页；同项目 `book_detail.xml`+C 组 021/028 证明详情=阅读器扉页，见 `page-inventory.md` P-DETAIL-F1/§3」 |


## 0. 设备显示基线冲突（重要，供后续动态验证注意）

官方基线（`docs/RESEARCH-CONVENTIONS.md` §2）是 **1080x2400 @ 420dpi（411dp×914dp）**，但本批截图实际像素为：

| 组 | 截图 | 像素 | 说明 |
|---|---|---|---|
| 早期 | 001–007 | 720x1280 | 少分辨率截图；与 `research/runtime/ui-home2.xml`（720x1280 bounds）一致 |
| 基线 | 008–009 | 1080x2400 | 与文档基线一致（411dp） |

结论（观察）：001–007 与 008–009 **不是同一分辨率批次**，跨批对比布局尺寸（dp/px）时不能直接相减。008/009 才可用于 411dp 布局测量。

## 1. 映射总表

| 序号 | 目录 | 截图 SHA-256 | 像素 | 页面（真实文字/语义） | 页面类型 | 归属页面ID | 证据类型 | 结论 |
|---|---|---|---|---|---|---|---|---|
| 001 | `001-cold-start/screen.png` | `9e533ddac3643b128e0da2c3ee99a1d213d0c9a13c7764eb6651b82088ade23e` | 720x1280 | 系统桌面（启动前），可见「番茄小说」图标 | 非 App 页面（前置态） | —（对应 P-START-01 启动前态） | 观察 | 冷启动前置截图，不能作为 App 页面验收 |
| 002 | `002-first-run-permission/screen.png` | `2b70ddf8b77c2cd58226d9824386c94d1465f54c1c2a9c8e92d6256084e3af2a` | 720x1280 | 系统通知权限弹窗「要允许“番茄小说”向您发送通知吗？」+ 允许/不允许；背景为启动页（App 名 + 「火山引擎提供云和AI服务」） | 系统权限弹窗 + Splash 背景（**720×1280 旧批次**） | P-START-01 叠加层（弹窗本体为 Android 系统 UI，非 App 页面） | 观察 | 首次启动第 1 个系统弹窗（通知权限）；411dp 基线未复现（R-09） |
| 003 | `003-after-permission/screen.png` | `75f14a5888aecc51d2c047b4d20b18118c5fb778cf888daca5eb6ecc52a26fec` | 720x1280 | 年龄确认弹窗「本服务仅面向年满18岁的用户，请确认您已满18岁」+「未满18岁 / 我已满18岁」；背景为开屏广告图（免费尽情看/海量短剧） | App 自绘弹窗（**720×1280 旧批次**） | P-POPUP-01（18+ 年龄门弹窗） | 观察 + 资源已定位 | 18+ 年龄门；资源 **`PopDefiner$Pop$age_door_dialog`**（A 组 smali 解码）+ 串池 String #21621「本服务仅面向年满18岁的用户…」；**宿主 Activity/Fragment 仍未知**；411dp 未复现（R-09） |
| 004 | `004-after-agegate/screen.png` | `f82dd7e9fd9ff6eaacff5392c9a4c871ba8fcc5c5d1c3ac592b59366b637f9d5` | 720x1280 | 隐私/协议弹窗「欢迎使用番茄小说 / 以下是个人信息保护指引：…」+「不同意 / 同意并继续」；背景同 003 开屏广告 | App 自绘弹窗（**720×1280 旧批次**） | P-POPUP-02（隐私协议弹窗） | 观察 + 资源已定位 | 首次启动必过弹窗；资源 **`PopDefiner$Pop$privacy_dialog`** + 串池「以下是个人信息保护指引：」×6、「《用户服务协议》」、「同意并继续」；**宿主未知**；411dp 未复现（R-09） |
| 005 | `005-home/screen.png` | `7a01a50ba0d475be6c92325fb1d6af9db43d2e5fa5374854dcd76e2bbb566b0c` | 720x1280 | 书城首页首屏（频道 Tab「推荐/小说/经典/知识/听书/看剧/视频」；榜单卡「推荐榜/完本榜/巅峰榜/新书榜/完整榜单」；底部 4 Tab） | 主框架 → 书城 Tab | P-START-02（书城 Tab 内首页，无独立 Activity） | 观察 | 书城首页；封面图未加载（灰占位），底部第二 Tab 文案为「分类」（与 007 不同） |
| 006 | `006-interest-dialog/screen.png` | `5d0ff0cf5eb42ea9f00be231170934a31485190609df2986548d33a6a8d0b0c5` | 720x1280 | 「选择你感兴趣的类型 / 为你推荐更优质的内容」半屏弹窗：女生小说、男生小说、短剧影视、经典出版、真人讲书 +「我选好了」 | App 自绘半屏弹窗（Dialog） | 关联页面：P-POPUP-03（兴趣选择半屏弹窗）／组件与 P-MINE-18 兴趣偏好页同款（**页面未验证**） | 观察 | 与 `ui-interest.xml` 完全对应（`recycler_view`/`tv_genre_name`/`iv_select_status`/`btn_confirm`）；PopDefiner 164 键中无 interest 命名 → 宿主未定 |
| 007 | `007-home-clean/screen.png` | `f1e0005e26c7e950ef07632fbf5e572e739742d8f2ba25531bfddc5fbb8799e5` | 720x1280 | 书城首页（封面/推荐图已加载；搜索框有热词「都想起大号密码了，谁还谈恋爱」；底部「书城/短剧/书架/我的」，短剧带红点气泡） | 主框架 → 书城 Tab | 同 005 | 观察 | 书城首页加载完成态；榜单卡下方为「爆款」双列推荐卡 |
| 008 | `008-home-411dp/screen.png` | `76c8af8999583d7cfde663d0ac29366e44f9793bef19ed2dc2ab801136df95bd` | 1080x2400 | 书城首页（411dp 基线）：频道 Tab 出现「短篇」；榜单卡 Tab 出现「漫剧榜」；底部「书城/短剧(免费气泡)/书架/我的」 | 主框架 → 书城 Tab | 同 005 | 观察 | **411dp 唯一可用布局基准**；热词「经典老歌400首」 |
| 009 | `009-rank-swiped/screen.png` | `e5fe1b2f919bb0eccedbef2b3ef742917ee05b49138f576c48fa0e23ac1ddf` | 1080x2400 | 书城首页榜单模块**向上滑动后**（榜单 9–16 名）；下方「书荒广场」区块（3 条话题 + 入口） | 主框架 → 书城 Tab（滚动状态） | 同 005 | 观察 | 榜单卡为「双列 8+8 条 + 内部横向翻页」；书荒广场文案 `topic_square=书荒广场` |

## 2. 逐图说明（按研究价值排序）

### 008 / 009（411dp 基线，最重要）
- 顶部结构（观察）：搜索框（热词占位）+ 右侧「分类」按钮 → 频道 Tab 横向列表（推荐/小说/经典/知识/听书/看剧/视频/短篇）→ 榜单卡 → 「爆款」双列推荐卡 →「书荒广场」区块 → 底部 4 Tab。
- 与 UI dump 的关系（观察）：`ui-rank-swiped.xml`（1080x2400，289 节点）与 009 同态；`ui-home2.xml`（720x1280）与 007 同态。两者节点 id 一致（`book_mall_view_pager`、`rank_tab_list`、`book_mall_tab`、`bottom_tab_*`）。
- 未解释差异（未知）：008 底部「短剧」带「免费」气泡、排行榜 Tab 比 007 多「漫剧榜」、频道 Tab 多「短篇」——是版本差异、A/B 实验还是分辨率自适应，静态无法判定。

### 006 / ui-interest / ui-home.xml
- 观察：三份证据同为一屏（`ui-home.xml` 与 `ui-interest.xml` 的 34 节点内容一致，均为该弹窗的 dump），因此 `ui-home.xml` **不是**首页证据，命名有歧义（建议后续动态验证时更名为 `ui-interest2.xml`）。
- 观察：弹窗元素 ids：`btn_close`、`tv_title`、`tv_content`、`recycler_view`、`iv_genre_name`、`iv_select_status`、`btn_confirm`（`swipeBackLayout`/`content_view` 为外层容器）。
- 推断：该弹窗在首次启动流程后出现（006 出现在 005 首页之后），入口为「兴趣选择」引导；对应 Activity 未在 Manifest 中找到独立声明 → 推断为 Dialog/Fragment，非独立 Activity。

### 005 / 007
- 观察：两图同一页面、不同加载状态；005 封面为灰色占位（图片加载中/失败），007 已加载。
- 观察（差异）：005 底部第二 Tab 文案为「分类」，007/008/009 为「短剧」；005 频道 Tab 少「短篇」。
- 推断：005 可能是更早构建或不同实验分组；不可作为底部栏最终文案依据，**以 008（411dp/最新）为准**。

### 002 / 003 / 004（首次启动弹窗链）
- 观察顺序：002 系统通知权限 → 003 年龄门（18+）→ 004 隐私协议（同意并继续）→ 随后进入首页（005）。
- 观察：002 背景为启动页（App 名 + 火山引擎标识）；003/004 背景为开屏广告图（「免费尽情看」「海量短剧 免费看」）。→ 推断：开屏广告（`OpeningScreenADActivity`）与首启弹窗并行展示，弹窗为 App 自绘、盖在广告之上。
- 资源（v2 已定位）：003 = `PopDefiner$Pop$age_door_dialog`；004 = `PopDefiner$Pop$privacy_dialog`（A 组 `research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop/`）＋全量串池文案（`aapt2-strings.txt` L21621 附近）。
- **仍未知**：两个弹窗的宿主 Activity/Fragment（PopDefiner 是弹窗注册表，不直接说明宿主）；需 R-09 用 `dumpsys window` / logcat 定位。
- 批次警告（回应 CH-19）：002–006 均为 **720×1280 旧批次**；C 组 411dp 会话（15:21–15:37）**未出现**首启链（`captures.jsonl` 010 起即已 onboarded 首页）→ 「首启链顺序」是旧批次观察，**不能当作当前 build 的验收基线**，需 R-09。

### 001
- 观察：系统桌面（MuMu 模拟器桌面），「番茄小说」图标位于第二屏图标区；状态栏 15:03。
- 结论：仅证明「冷启动前」状态，可作 002 的前置证据，**不计入 App 页面**。

## 3. 无法验证清单

1. **截图时间戳/构建号未知**：目录名未含时间与版本；只能按命名顺序推断为同一会话（15:03→15:06，观察状态栏时间）。
2. **005 与 007/008 的底部 Tab 文案差异原因未知**（版本/实验/适配三者之一）。
3. **弹窗宿主**：003/004 资源名已定位（`age_door_dialog`/`privacy_dialog`），但**宿主 Activity/Fragment 未知**（未在 Manifest 找到独立 Activity；UI dump 只有 View id）→ R-09。
4. **本批截图覆盖面很小**：001–009 只覆盖启动/首启弹窗/书城首页 3 类；搜索、分类、详情、阅读器、书架、我的、设置、听书等页面**不在本批**（v1 写「~230 页面无截图」已过期：C 组 010–034 与 E 组 035–037 已补大量页面，见 `research/screenshots/index.md`）。
5. **`ui-home.xml` 命名与实际内容不符**（与 `ui-interest.xml` 内容完全相同，实为兴趣选择弹窗）；`research/runtime/` 现共 67 个 ui-*/book_detail 文件（33 组），其中 v1 时已存在但被漏记的早期 dump 有 5 份：`ui-home.xml`、`ui-home2.xml`、`ui-interest.xml`、`ui-rank-swiped.xml`、**`book_detail.xml`**（mtime 15:10:39）。`book_detail.xml` 正是详情页身份的反证（见 `page-inventory.md` P-DETAIL-F1 / CH-01）。
