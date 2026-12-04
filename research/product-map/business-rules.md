# 业务规则与数据变化（business-rules）· P2-F / task-11

- **任务**：task-11 业务状态转换实测
- **负责人**：business（F 组）
- **时间**：2026-11-23 16:10–16:55（+08:00）
- **证据范围**：设备 `emulator-5554`（1080×2400@420dpi）；原始输出 `research/runtime/`；截图 `research/screenshots/original/070…091-business-*`
- **通道**：adb 故障期，全部经 `MuMuManager sh -v 0 -c`（root）；`uiautomator dump` 不可用（见 `docs/DEVICE-CHANNEL-FALLBACK.md`）
- **标注**：`观察`（直接测到）/ `推断`（由观察推导）/ `未知`（无法验证）
- **前置知识来源（跨组引用，未复制结论）**：`research/reverse-engineering/data-models.md`（表结构）、`data-flow.md`（21.5s 聚合）、`research/product-map/feature-map.md`、`navigation-skeleton.md`、`design-spec/original/pages/07-book-detail.md`、`09-rank-full.md`

---

## 1. 已确证的业务规则

### BR-01 书籍详情 = 阅读器扉页，不存在独立详情页入口
- **规则**：任何「点书」动作进入的都是 `com.dragon.read.reader.ui.ReaderActivity`，其首屏（扉页）承担书籍详情信息（书封/书名/评分/字数/简介/听书/上一章-下一章滑条/目录-夜间-设置）。复刻时**不得**为 detail 建独立 Activity，也不应加「开始阅读」按钮。
- **证据（观察）**：首页榜单卡点击 → logcat `START u0 {cmp=…/com.dragon.read.reader.ui.ReaderActivity (has extras)}`（16:34:38.606）+ `topResumedActivity=…ReaderActivity`（`r01a-home-card-logcat.txt`、`r01a-home-card-full.txt`、`079-business-r01a-home-card/screen.png` sha `24ab3d7711b8265b`）；BACK → `MainFragmentActivity`（`b1-return-after-reader-stack.txt`）；全量 logcat 检索 `BookDetailActivity` = **0 次**（`r01-logcat-activity-census.txt`）。
- **静态印证（跨组）**：`BookDetailActivity` 全 APK 仅 9 个引用节点、其中 4 个是自身/回调（`research/apk-analysis/callchains.md` §4，`ev_85c439ca…`）。
- **影响**：`reader` 模块必须自带 detail（扉页）视图；`page-inventory` P-DETAIL-01 应永久降级为「存在声明、现行版本无入口」。

### BR-02 主框架 = 单 Activity + 4 个 Fragment/容器
- **规则**：底部 4 Tab（书城/短剧/书架/我的）切换**不重建 Activity**，属于同一 `MainFragmentActivity` 内的容器切换；Tab 切换保留各 Tab 滚动位置（interaction 组 F 组交叉观测）。
- **证据（观察）**：4 次切换后 app 侧 ActivityRecord 恒为 1 个 `MainFragmentActivity`（`r04-full-bookstore/series/bookshelf/mine.txt`，各 26 KB 全量 dumpsys）；`topResumedActivity`/`mCurrentFocus` 均指向同一窗口（`r04-tab-*-focus.txt`）。
- **限制（未知）**：Tab 文案是否随 AB/运营配置变化未验证（本次恒为 书城/短剧/书架/我的）。

### BR-03 完整榜单 = 通用 Lynx/Bullet 容器的参数化实例
- **规则**：`com.dragon.read.pages.bullet.BulletActivity` 是**通用动态页容器**，页面身份由 `Intent.data` 决定；「完整榜单」只是它承载的一种业务。
- **证据（观察）**：首页「完整榜单 ›」→ `topResumedActivity=…/pages.bullet.BulletActivity`，其 Intent 为
  `dat=dragon1967://lynxview?bounceDisable=1&client_ab_key=[…"rank_list_opt_v651_1"…]&customBrightnessScheme=1&hideNavigationBar=1&hideStatusBar=1&url=sslocal://lynxview?enable_code_cache=1&hide_status_bar=1&loader_name=forest&surl=https%3A%2F%2F…`
  （`r02-rank-full-dump.txt`、`r02c-rank-entry-full.txt`、`r02c-rank-entry-logcat.txt` 16:32:04 段）。
- **页内切换（观察）**：左栏切「完本榜」后 ActivityRecord 不变（`ActivityRecord{124119947}`，`r03-switch1-complete-full.txt`），说明列表切换是页内 ViewPager/容器路由。
- **复用性（推断）**：`url`/`surl` 由调用方拼接 → 任何业务都可通过 `dragon1967://lynxview?url=sslocal://lynxview?surl=<业务URL>` 打开它；因此复刻时应把它建成「Lynx 容器页」，业务页由参数区分，而不是给榜单单独建壳。

### BR-04 未登录时「加入书架」被登录拦截，但本地仍落库
- **规则**：未登录点阅读器顶栏「加入书架」→ 拉起 `com.dragon.read.component.biz.impl.mine.LoginActivity`（`LAUNCH_SINGLE_TASK`，全屏「登录后更精彩」，手机号 + 获取验证码 + 协议勾选，未勾选时 toast「请先勾选，同意后再登录」）。返回阅读器后按钮变「已加书架」，**同时写本地书架两库**，`is_sync=0`。
- **证据（观察）**：
  - 登录拦截：`b8-login-gate-logcat.txt`（16:38:01.623 `START … LoginActivity`）、`b8-login-gate-stack.txt`、`086-business-b8-login-gate/screen.png`（sha `735119791e7fb881`）
  - 按钮态：`087-…/screen.png`（sha `8900a89e9c4a0464`，顶部「已加书架」）
  - DB 变化：操作前 `t_bookshelf=0`、`t_bookshelf_v2=0`（`biz-snap-b2-before-add-shelf.txt`）；操作后 `t_bookshelf=1`（`book_id=7613717270325365822, book_type=0, add_type=0, is_delete=0, is_sync=0, create_time=1795423206193`）、`t_bookshelf_v2=1`（`b2-after-login-back.txt`）
- **时序（观察）**：登录页 16:38:01 → 落库 create_time ≈16:40:06，**晚约 2 分钟**，与「返回阅读器后补写」一致（推断）。
- **复刻要求**：未登录时的「加入书架」必须是「先本地成功 + 拉登录/异步同步」而不是「必须登录才能加」；`is_sync` 为待同步位。

### BR-05 收藏态权威在书架表，`t_book.is_in_bookshelf` 是可能不更新的冗余字段
- **规则**：判断「是否在书架」应以 `reading_db_0.t_bookshelf` / `reading_bookshelf_db_0.t_bookshelf_v2` 为准；`t_book.is_in_bookshelf` 在该次操作后仍为 0（命中 0 行）。
- **证据（观察）**：`b2-after-login-back.txt`（`t_book` 中 `is_in_bookshelf=1` 无行，而 `t_bookshelf` 有 1 行）。
- **推断**：`t_book` 行来自服务端书详情回包缓存，服务端未回包前不会回填冗余位；复刻时该字段只作展示缓存，不能作判定依据。

### BR-06 阅读进度是「原始消费库 + 权威进度库」双写
- **规则**：打开书籍即产生 `reader_progress_db_0.t_recent_book_read_progress` 与 `reader_real_consume_progress_db_0` 同名行；前者 `update_state=1` 为已加工，后者 `update_state=0` 为原始口径；翻页写 WAL，业务行落库为延迟聚合（G 组实测 21.5s）。
- **证据（观察）**：打开书籍后 `update_state=0, page_index=0, paragraph_id=10000`（哨兵）的行出现（`b3-before-reading.txt` / `b3-after-reading.txt`）；两库并存 `update_state=0/1`（`b3-after-reading.txt` 中 real_consume 三行 update_state 全 0，progress_db 中 2 行为 1）。
- **未验证**：21.5s 延迟本身（本次正文加载失败，无法翻页）。

### BR-07 搜索是「单 Activity 胖页面」，结果不换 Activity
- **规则**：搜索入口 = `component.biz.impl.FanqieSearchActivity`（`Intent dat=dragon1967://search/...`）；输入回车后结果页仍在该 Activity 内（Fragment/容器切换），**不要**为搜索结果另建 Activity。
- **证据（观察）**：16:37:22.772 `START … FanqieSearchActivity`（`b8-login-gate-logcat.txt` 同窗口）；回车后三次 dump `topResumedActivity` 均为 `FanqieSearchActivity`（`r01b-search-result-full.txt`）。
- **限制（未知）**：点结果行的落点未取得（App 网络故障，结果为空态「网络出错，请点击重试」）。

### BR-08 force-stop 冷启后：本地数据全保留、不重放首启链
- **规则**：`am force-stop` + 冷启 → 直接回 `MainFragmentActivity`（已 onboarded，不再出现通知权限/18+ 门/隐私/兴趣选择）；阅读进度、书架、搜索历史均保留。
- **证据（观察）**：`b4-force-stop-restart.txt`（16:41 起）→ 9s 后 `topResumedActivity=MainFragmentActivity`；`b4-after-restart.txt`（进度行不变、`t_search_record=6`、`t_bookshelf=1`）；`088-business-b4-after-restart-home/screen.png`。
- **复刻要求**：首启链只跑一次（有 onboarded 标志），冷启不得重复弹窗。

---

## 2. 数据变化矩阵（本轮实测）

| 业务动作 | `reading_db_0` | `reading_bookshelf_db_0` | `reader_progress_db_0` | `reader_real_consume_progress_db_0` | 证据 |
|---|---|---|---|---|---|
| 浏览首页/榜单（不点书） | `t_book` 增行缓存 | — | — | — | `biz-snap-b2-before-add-shelf.txt`（t_book=12 行） |
| 打开书籍 | `t_book_record` +1 / `t_reading_record` 计时开始 | — | `t_recent_book_read_progress` 写行（update_state=0） | 同名行（update_state=0） | `b3-before-reading.txt` |
| 点「加入书架」（未登录） | `t_book.is_in_bookshelf` **未变** | `t_bookshelf_v2` 0→1 | — | — | `b2-after-login-back.txt` |
| （同上，主表） | `t_bookshelf` 0→1（is_sync=0） | — | — | — | 同上 |
| force-stop + 冷启 | 全部行保留 | 保留 | 保留 | 保留 | `b4-after-restart.txt` |
| 搜索回车（无网络） | `t_search_record` 未增（本次 6→6） | — | — | — | `b3-after-reading.txt` vs `b4-after-restart.txt` |
| 翻页（失败） | — | — | 无新行 | 无新行 | `b3-after-reading-25s.txt` |

> 注：`t_search_record` 是否只在成功搜索时写入——本次网络故障下未增加，**不能**据此断言「失败不写历史」（可能是防抖/成功回调写），标记为未知。

---

## 3. 状态与错误文案（可直接用于复刻验收）

| 场景 | 文案 / 表现 | 证据 |
|---|---|---|
| 搜索失败 | 「网络出错，请点击重试」+ 蓝色地球插画（居中） | `080b/080c/080d-*/screen.png`、`090-business-rank-page-state/screen.png` |
| 榜单内容加载失败 | 同上（左栏与标题仍在，仅内容区报错） | `090-business-rank-page-state/screen.png`（sha `f90688656fc365f9`） |
| 正文加载失败 | 黑色圆角 toast：「加载失败，请退出重试」 | `087-business-b3-reader-read-pages/screen.png` |
| 未勾选协议登录 | 深灰 toast：「请先勾选，同意后再登录」 | `086-business-b8-login-gate/screen.png` |
| 已加入书架 | 顶栏文案「已加书架」 | `087-…/screen.png` |

---

## 4. 无法验证清单

见 `research/product-map/state-machine.md` §5（U1–U8）。核心原因两条：**App 侧网络自 16:33 起持续故障**（guest 网络正常，`network-check.logcat.txt`）、**禁止登录真实账号**。另：`uiautomator dump` 在本次降级通道不可用，页面结构结论只基于截图 + `dumpsys`。
