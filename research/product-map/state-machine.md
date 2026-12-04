# 业务状态机（state-machine）· P2-F / task-11

- **任务**：task-11 业务状态转换实测 + Q1 导航事实裁决
- **负责人**：business（F 组）
- **时间**：2026-11-23 16:10–16:55（+08:00）
- **证据范围**：设备 `emulator-5554`（1080×2400 @420dpi，`font_scale=1.0`，Override 未变，见 `research/runtime/r00-baseline.txt`、`r00-final-state.txt`）；原始输出全部在 `research/runtime/`，截图在 `research/screenshots/original/070…091-business-*`
- **通道限制（必读）**：本任务执行期 adb 主机转发故障（`emulator-5554` 恒 offline，已排除 VM/adbd/密钥），全部设备动作经 **`MuMuManager sh -v 0 -c`（root）** 完成，截图经 `screencap + base64` 解码（`tools/capture.mjs`）。因此 `uiautomator dump` **不可用**，页面结构证据为「截图 + `dumpsys activity activities/top/window`」。详见 `docs/DEVICE-CHANNEL-FALLBACK.md` 与 `research/interaction-records/_business-wip.md` §1。
- **并发污染**：16:32:22–16:32:59 与 16:33:37–38 有他组（`__E__` 通道）同时输入，其中 16:33:38 的 `am force-stop + am start` 已确认冲掉一次 R-01(a) 落点；受污染产物已按要求改名/作废并在 §4 列出。本文件只采用**manager.log 无外来命令窗口**内的观测。
- **标注**：`观察` / `推断` / `未知`。

---

## 1. 应用级状态机（App 层）

```mermaid
stateDiagram-v2
  [*] --> Main : LAUNCHER/冷启
  Main : MainFragmentActivity（单 Activity，4 Tab 为 Fragment）
  Main --> Main : 底部 Tab 切换（bookstore/series/bookshelf/mine，不重建 Activity）
  Main --> Reader : 点书籍卡片/榜单行/搜索结果（观察：ReaderActivity，扉页）
  Main --> Search : 点搜索框（观察：FanqieSearchActivity）
  Main --> Bullet : 首页「完整榜单 ›」（观察：BulletActivity）
  Main --> SeriesFeed : 短剧 Tab（观察：仍在 Main 内，全屏 vFeed）
  Main --> Login : 未登录点「加入书架」等需登录动作（观察：LoginActivity）
  Search --> Search : 输入并回车（观察：结果页仍在 FanqieSearchActivity 内）
  Search --> Main : BACK（返回箭头/系统 BACK）
  Reader --> Main : BACK（观察：直达 Main，无 BookDetailActivity）
  Reader --> Login : 未登录点「加入书架」（观察）
  Login --> Reader : 返回箭头（观察：回阅读器，随后补写书架）
  Bullet --> Reader : 榜单行点击（**本次因 App 网络故障未能复测**；历史观测 078 那次落点是 ReaderActivity 但窗口外有污染，故列为未知）
  Bullet --> Main : BACK（观察：回到入栈前的 Activity）
  SeriesFeed --> Reader : 「原著 · 去阅读」（**未验证**：短剧 feed 需网络，当前网络故障）
  阅读正文 : Reader 内 PagerView（cover → 第1章 → …）
  Reader --> 阅读正文 : 左滑（设计文档 + 本次 087 仍停在扉页：正文加载失败）
  阅读正文 --> Reader : 点中部唤起菜单
```

### 1.1 顶层任务/回退栈（观察，`dumpsys activity activities`）

| 观测点 | Task / Hist 顺序 | 证据 |
|---|---|---|
| 首页 → 点书 → BACK | `Hist #1 ReaderActivity` → BACK → `Hist #0 MainFragmentActivity`（同一 task） | `r01a-home-card-full.txt`、`b1-return-after-reader-stack.txt` |
| 首页 → 完整榜单 | `Hist #2 BulletActivity` / `#1 ReaderActivity` / `#0 MainFragmentActivity`（Bullet 独立入栈） | `r02-rank-full-dump.txt` |
| 完整榜单 → BACK | 回到栈中上一层（本次回到 ReaderActivity，见 §4 污染说明） | `r02-rank-full-dump.txt` |
| 未登录加入书架 | `Hist #1 LoginActivity` / `#0 ReaderActivity`，`LAUNCH_SINGLE_TASK` | `b8-login-gate-stack.txt` + `b8-login-gate-logcat.txt`（16:38:01.623 START LoginActivity） |
| 4 Tab 切换 | 始终 `topResumedActivity=MainFragmentActivity`，app 侧仅 1 个 ActivityRecord | `r04-full-bookstore/series/bookshelf/mine.txt` |
| force-stop 冷启 | 新 task（t10/t11），`topResumedActivity=MainFragmentActivity` | `b4-force-stop-restart.txt`、`r00-final-state.txt` |

`MainFragmentActivity` 的 Intent 观测为 `Intent { dat=dragon1967://main flg=0x10008000 pkg=… cmp=…/pages.main.MainFragmentActivity (has extras) }`（`r02-rank-full-dump.txt`）→ 主框架是深链落点，`AppSdkActivity` 中转（跨组引用 `navigation-skeleton.md`）。

---

## 2. 业务状态：收藏（加入书架）

```mermaid
stateDiagram-v2
  [*] --> 未收藏
  未收藏 --> 登录拦截 : 点「加入书架」（未登录，观察）
  登录拦截 --> 未收藏 : 返回阅读器（若放弃）
  登录拦截 --> 已加书架 : 返回阅读器（观察：按钮变「已加书架」，随后落库）
  未收藏 --> 已加书架 : 已登录直接加入（**未验证**：禁止真实登录）
  已加书架 --> 已加书架 : force-stop 后仍在（观察：DB 行跨重启保留）
  已加书架 --> 未收藏 : 移出书架/删除（**未验证**，见 §5）
```

**转换表（收藏）**

| # | 起始态 | 触发 | 终态 | 观测数据变化 | 证据 | 类型 |
|---|---|---|---|---|---|---|
| C1 | 未收藏（`t_bookshelf=0`，`t_bookshelf_v2=0`） | 阅读器扉页菜单点「加入书架」（未登录） | 登录页 `LoginActivity` | 无 DB 变化 | `biz-snap-b2-before-add-shelf.txt`；`b8-login-gate-logcat.txt`；`086-business-b8-login-gate/screen.png`（sha `735119791e7fb881`） | 观察 |
| C2 | 登录页 | 点返回箭头（55,150）回阅读器 | 阅读器，按钮文案 `加入书架`→`已加书架` | — | `087-business-b3-reader-read-pages/screen.png`（sha `8900a89e9c4a0464`，顶部「已加书架」+ toast「加载失败，请退出重试」） | 观察 |
| C3 | 未收藏 | 同一次加入流程完成后 | 已收藏（本地） | `reading_db_0.t_bookshelf` 0→**1** 行：`book_id=7613717270325365822, book_type=0, add_type=0, is_delete=0, is_sync=0, create_time=1795423206193`；`reading_bookshelf_db_0.t_bookshelf_v2` 0→**1** 行 | `b2-after-login-back.txt`（16:41:14 快照） | 观察 |
| C4 | 已收藏 | force-stop + 冷启 | 仍已收藏 | `t_bookshelf=1` / `t_bookshelf_v2=1` 跨重启保留 | `b4-after-restart.txt`、`biz-snap-b2-after-add-shelf-v2.txt` | 观察 |
| C5 | 已收藏 | — | 冗余字段不一致 | `t_book.is_in_bookshelf=1` 命中 **0 行**（该书 `t_book` 行未回填） | `b2-after-login-back.txt` | 观察 |

**关键量化（反直觉）**：登录页出现于 **16:38:01.623**，但 `t_bookshelf.create_time=1795423206193`（= **16:40:06**）——**落库比登录拦截晚约 2 分钟**，对应「返回阅读器后补写」。且 `is_sync=0`：未登录时书架只写本地、不置同步位。「已加书架」按钮态在落库后与 DB 一致（推断：先乐观置位、再由落库确认）。

---

## 3. 业务状态：阅读进度 / 历史

```mermaid
stateDiagram-v2
  [*] --> 无记录
  无记录 --> 原始记录 : 打开书籍（观察：progress_db 出现该书行，update_state=0，page_index=0，paragraph_id=10000 哨兵）
  原始记录 --> 权威进度 : 翻页 + 定时聚合（G 组 21.5s 窗口；**本次未复现**，正文加载失败）
  权威进度 --> 待上报 : t_read_chapter_progress_upload_record 有行（现有 4 行，均为历史会话）
  权威进度 --> 历史 : t_book_record/t_reading_record/t_reading_time 写入（观察：11 条历史 / 4 条时长行）
  历史 --> 权威进度 : 再次打开（**未验证**：正文加载失败，未见跳回具体页）
```

| # | 触发 | 数据变化（观测） | 证据 | 类型 |
|---|---|---|---|---|
| P1 | 打开书籍（从首页榜单卡） | `reader_progress_db_0.t_recent_book_read_progress` 新增/更新该书行，`update_state=0`、`ms_timestamp=1795422691942`、`create_timestamp_ms=1795422691944`；`reader_real_consume_progress_db_0` 同步有行 | `b3-before-reading.txt`、`b3-after-reading.txt` | 观察 |
| P2 | 左滑翻页 ×10（幂等失败） | 无新进度行、`page_index` 仍 0；正文区报「加载失败，请退出重试」 | `087-business-b3-reader-read-pages/screen.png` | 观察 |
| P3 | 等 25s | `t_chapter_read_progress` 仍 6 行、`t_read_chapter_progress_upload_record` 仍 4 行，无新增 | `b3-after-reading-25s.txt`、`b3-after-reading.txt` | 观察 |
| P4 | 历史对照（既有数据） | `update_state=1` 的行 `create_timestamp_ms` 晚于 `ms_timestamp`（例：book `7440455000653827096`，ms=1795420626742 → create=1795422553923，差 ≈1927s，属多会话），`reader_real_consume_progress_db_0` 保留 `update_state=0` 原始行 → 与 G 组「原始消费 → 聚合权威」双库模型一致 | `b3-after-reading.txt` | 观察（延迟数值本次未验证） |
| P5 | force-stop + 冷启 | 进度行跨重启保留（时间戳不变）；`t_reading_record` / `t_reading_time` 仍在 | `b4-after-restart.txt` | 观察 |

> **21.5s 聚合延迟：本次未验证**（正文加载失败，无法产生翻页写入）。G 组 `data-flow.md` L22/L28 的 21.5s 结论**未被本次证伪，也未复现**，标记为「待可读网络环境复测」。

---

## 4. 业务状态：搜索 / 历史 / 设置 / 未登录

| # | 状态转换 | 观测 | 证据 | 类型 |
|---|---|---|---|---|
| S1 | 首页 → 搜索页 | `MainFragmentActivity` → `FanqieSearchActivity`，Intent `dat=dragon1967://search/...` | `r01a-home-card-logcat.txt` 同窗口 logcat；`b8-login-gate-logcat.txt`（16:37:22.772 START FanqieSearchActivity） | 观察 |
| S2 | 输入关键词回车 → 结果 | **仍在 `FanqieSearchActivity` 内**（三次 dump 顶部均为该 Activity，无新 ActivityRecord） | `r01b-search-result-full.txt`、`r01b-search-result-logcat.txt` | 观察 |
| S3 | 结果内容加载 | 「网络出错，请点击重试」（重试 2 次仍失败）→ 结果行为空，无法点书 | `080b/080c/080d-business-r01b-search-*/screen.png` | 观察 |
| S4 | 搜索历史 | `t_search_record` = **6** 行；force-stop 后仍 6 行 | `biz-snap-b2-after-add-shelf-v2.txt`、`b4-after-restart.txt` | 观察 |
| S5 | 未登录限制 | 「加入书架」→ `LoginActivity`（全屏「登录后更精彩」，手机号 + 获取验证码 + 未勾选提示「请先勾选，同意后再登录」） | `086-business-b8-login-gate/screen.png`、`b8-login-gate-logcat.txt` | 观察 |
| S6 | 登录态判定 | `t_user_info` = 1 行（未登录也存在；未记录任何凭证/uid） | `biz-snap-b2-after-add-shelf-v2.txt` | 观察 |
| S7 | 阅读设置持久化 | **未验证**（本次未做设置修改；MMKV 键位与语义见 G 组 `data-models.md` §2.6，未实测） | — | 未知 |
| S8 | 冷启首启链 | force-stop 后冷启**未出现**首启弹窗链（已达 onboarded 态） | `088-business-b4-after-restart-home/screen.png`、`b4-after-restart.txt` | 观察 |

---

## 5. 无法验证清单（逐条原因）

| # | 项 | 原因 |
|---|---|---|
| U1 | 搜索/榜单/短剧入口「点书」后的落点（R-01 b/c/e） | **App 侧网络自 16:33 起持续故障**：搜索、榜单内容区、阅读正文、短剧 feed 全部返回「网络出错/加载失败」。Guest 网络本身正常（WiFi VALIDATED、DNS 解析、ICMP 通、无 http_proxy 残留，见 `network-check.logcat.txt` 与下条），故为 App 进程内网络状态未恢复（推断：他组 16:33 的无网实验 `global_http_proxy_host=127.0.0.1:9` 残留，虽已 `settings delete` 仍未能恢复；App 经两次 force-stop 重启未修复） |
| U2 | 21.5s 进度聚合延迟 | 同上，正文加载失败 → 无法翻页写入 |
| U3 | 加入书架「已登录」直通路径 | 禁止登录/注册真实账号，且验证码不可达 |
| U4 | 移出书架/删除书籍（B5） | 未登录态书架为空态（引导登录）；且他组观测到的长按删除作用于「历史」Tab（弹窗文案「确定删除浏览历史吗？」）→ 我无法构造"本地书架有书且可删除"的合法前提（唯一那本是未登录乐观写入） |
| U5 | 阅读设置持久化（B7） | 时间与网络限制，未做修改态采集；MMKV 字段映射只有 G 组静态/半实测证据 |
| U6 | 书荒广场入口（R-01 d） | 首页书荒广场区块需先滚动到 feed 中段（`ui-011` 中 `书荒广场` 位于 y≈1821–1867），且进入后为社区 Feed（需网络）→ 网络故障期不可达 |
| U7 | Tab 文案是否随配置/AB 变化（R-04 附带项） | 无 AB 切换手段；本次会话三张 tab 截图文案恒为「书城/短剧/书架/我的」，无法验证其他配置 |
| U8 | `BulletActivity` 全量用途矩阵 | 只测到「榜单 + 深链 `dragon1967://main`」；书荒广场/阅读器菜单等其他潜在入口因网络未达 |
