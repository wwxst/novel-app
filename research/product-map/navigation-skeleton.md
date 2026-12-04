# 路由骨架（Navigation Skeleton）· v2（含 Q1 修订）

- 任务：task-3 P1-B（静态推导）｜v2 = 回应 Q1 质疑（CH-03/06/07/11/12/13）
- 负责人：product-static（B 组）
- 时间：2026-11-23（v1 15:20 落盘；v2 修订见文首修订表）
- 证据范围：`research/page-inventory/_decoded/AndroidManifest.xml`（evidence `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`）、`_decoded/aapt2-resources.txt`、`research/runtime/ui-home2.xml`/`ui-rank-swiped.xml`/`ui-010`–`ui-031`、`research/runtime/book_detail.xml`、`research/runtime/logcat-snapshot1.txt`、`research/screenshots/original/001-031`、`design-spec/original/pages/07|09|10-*.md`（C 组）、`research/page-inventory/page-inventory.md` v2
- 覆盖边界：只画有证据的跳转；每条边标 `观察`（Manifest/UI dump/logcat/截图）或 `推断`（命名/文案推导）。**未取得 Intent extra 常量与 `sslocal://` 路由表**（原因见 §6）
- 未解决项：见 §7

## 修订记录（回应 Q1）

| 质疑 | 判定 | 本文件改动 |
|---|---|---|
| CH-12 主跳转链被实测否定 | 接受 | §3 主链改为「卡片 → `ReaderActivity` 扉页（观察）」；`BookDetailActivity` 移为虚线「存在但入口未观测（R-01）」 |
| CH-07 深链落点留作"未知" | 接受 | §1.2/§2 把 `dragon1967://` → `MainFragmentActivity` 改为**观察**（logcat L3484）；新增文件打开/通知/短链入口节点 |
| CH-03 完整榜单页目标"未知" | 接受 | §2/§4 把「完整榜单」节点设为已观测：载体 `BulletActivity`（C 组 031 + design-spec 09）|
| CH-11 4 Tab 载体冲突 | 部分接受 | §2.1 加「载体冲突→R-04」标注，不再断言单 Activity/Fragment |
| CH-06 桌面组件 | 接受 | §1.3 增桌面组件入口（18 provider，跳转参数未取证 R-06） |
| CH-13 结构模板 | 接受 | 本文件不写页面结构，只写跳转与证据等级（结构见 page-inventory 的「已观察结构」列） |

## 1. 入口层（观察）

### 1.1 Launcher 与启动链

| 入口 | 类型 | 目标 | 证据等级 |
|---|---|---|---|
| 桌面图标（MAIN + LAUNCHER） | activity-alias `com.dragon.read.pages.splash.SplashActivity` | targetActivity `…pages.main.MainFragmentActivity`（theme `AppTheme.Launcher`） | 观察（decoded manifest；截图 001→002） |
| 游戏中心独立图标（LAUNCHER） | Activity `…gamecenter.shortcut.GameCenterSplashActivity` | 游戏中心启动页（`Theme.GameCenterLauncher`） | 观察（decoded manifest） |
| 系统推荐位（miui SYSAPP_RECOMMEND） | 同一 alias 的 category | 同上 | 观察（decoded manifest） |

> 观察：主 Launcher 只有一个 alias，且 `MainFragmentActivity` 为 `singleTop`；`SplashActivity` 无同名真实 Activity → 启动页 UI 在 `MainFragmentActivity` 内（`SplashFragment` 类存在，推断）。

### 1.2 深链接 / 外部入口（Manifest intent-filter）

| scheme / host / mime | 目标 Activity | 落点证据 |
|---|---|---|
| `dragon1967://` | `…push.AppSdkActivity` | **观察（运行时）**：`logcat-snapshot1.txt` L3484 `START u0 {dat=dragon1967://main/... cmp=.../pages.main.MainFragmentActivity}`（15:05:35）→ 总入口再分发到主框架 |
| `dragon1967shortcut` | `…polaris.shortcut.ShortcutActivity` | 观察（Manifest）；落地页未观测（R-07） |
| `http(s)` + host `zlink.fqnovel.com` | `…push.AppSdkActivity` | 观察（Manifest）；落地未观测（R-07） |
| `http(s)` + host `fqnovel.ugurl.cn` | 同上 | 同上 |
| `http(s)` + host `reading.snssdk.com` + pathPrefix `/z/` | 同上 | 同上 |
| `http(s)` + host `""`（BROWSABLE 全匹配） | 同上 | 观察（Manifest）；与浏览器候选竞争（推断） |
| mime `text/plain` / `application/epub+zip` / `application/x-mobipocket-ebook` | 同上 | 观察（Manifest）；文件打开落点未观测（R-07） |
| action `com.ss.android.sdk.dragon1967` | 同上 | 观察（Manifest） |
| action `…pushsdk.action` / `…push.action.button` | `com.bytedance.push.notification.PushActivity` / `…PushActionButtonActivity` | 观察（Manifest）；落点未观测（R-07） |
| scheme `tencent1107848469` | `com.tencent.tauth.AuthActivity` | 观察（Manifest） |
| action `com.dragon.read.action.KMP_AUDIO_PLAYER_DEBUG`（exported=false） | `…audio.impl.ui.debug.KmpAudioPlayerDebugActivity` | 观察（Manifest，仅内部调试） |

### 1.3 桌面小组件入口（v2 新增，回应 CH-06）

`com.dragon.read.appwidget.*` 共 19 组件（18 provider + 1 系统广播 Receiver），见 `page-inventory` §5。入口形态是**桌面组件**而非 Activity；每类的跳转参数未取证。
运行时佐证：`logcat-snapshot1.txt` L5811（15:07:15）`CONFIRM_PIN_APPWIDGET`（添加组件动作）。
**组件点击落点未知（R-06）**：可能是搜索/书架/短剧最近/热书详情/福利页等，静态无法确定。

### 1.4 内部动态化 URL（字符串资源，观察）

- `sslocal://webcast_lynxview?...`（`POLARIS_LYNX_SHOPPING_URL`，商城 Lynx 模板）
- `sslocal://polaris/lynx?...`（`POLARIS_LYNX_TASK_PAGE_URL`/`..._TASK_TAB_URL`，福利任务页）
- `sslocal://lynxview?sur=...`（`POLARIS_PRE_FORMAT_URL`）
- `://webview?url=...`（`basic_data_usage_url`）

> 推断：存在 `sslocal://` 内部路由协议，由动态容器（`FqdcActivity`/`PolarisMultiTabActivity`/Lynx 容器）解析；**路由表未取得**（§6）。

## 2. 主框架层（UI dump 观察 + 推断）

```mermaid
graph TD
  L["桌面图标 / LAUNCHER"] -->|观察| A["MainFragmentActivity 主框架 P-START-02"]
  L2["游戏中心图标（独立 LAUNCHER）"] -->|观察| G0["GameCenterSplashActivity P-GAME-02"]
  D5["dragon1967://"] -->|观察 logcat L3484| A
  D1["短链 zlink.fqnovel.com"] -->|观察 Manifest| PUSH["push.AppSdkActivity P-MSG-22"]
  D2["短链 reading.snssdk.com/z/"] -->|观察 Manifest| PUSH
  D3["短链 fqnovel.ugurl.cn"] -->|观察 Manifest| PUSH
  D4["文件打开 text/plain · epub · mobi"] -->|观察 Manifest| PUSH
  PUSH -->|推断| A
  D6["dragon1967shortcut"] -->|观察 Manifest| SC["polaris.shortcut.ShortcutActivity P-CONTAINER-09"]
  SC -->|推断| A

  A --> T1["书城 Tab P-MALL-F1"]
  A --> T2["短剧 Tab P-SERIES-F1（载体冲突 R-04）"]
  A --> T3["书架 Tab P-SHELF-F1"]
  A --> T4["我的 Tab P-MINE-F1"]

  T1 --> C1["频道 Tab 推荐/小说/经典/知识/听书/看剧/视频/短篇"]
  T1 --> S["搜索入口 new_search_area"]
  T1 --> CAT["分类入口 top_right_holder"]
  S -->|推断| SEARCH["FanqieSearchActivity P-SEARCH-01（C 组 017/019/020 已观测画面）"]
  CAT -->|观察文案+推断| CATE["BookCategoryActivity P-MALL-01"]
  C1 --> RANK["榜单卡 rank_tab_list"]
  RANK -->|观察（跨组 031 + design-spec 09）| RF["完整榜单页 P-MALL-09 载体 BulletActivity"]
  T1 --> SQ["书荒广场区块"]
  SQ -->|推断| UGCSQ["KmpCommunitySquareActivity P-UGC-01"]
```

### 2.1 底部 Tab（控件 id + 文案，观察；载体冲突）

| Tab | 控件 id | 文案 | 载体（冲突未定，R-04） |
|---|---|---|---|
| 书城 | `bottom_tab_bookstore` | 书城 | `NewBookMallFragment`（类名级） |
| 短剧 | `bottom_tab_series` | 短剧 +「免费」气泡 | **冲突**：Fragment（`VideoFeedTabFragment` 等）vs 独立 `ShortSeriesActivity`（design-spec 10 L60） |
| 书架 | `bottom_tab_bookshelf` | 书架 | `BookshelfTabFragmentV2`（类名级） |
| 我的 | `bottom_tab_mine` | 我的 | `FanqieMineFragmentV2`（类名级） |

> 观察（C 组 013）：短剧 Tab 是**全屏竖版视频 Feed**，与「Fragment 内嵌 feed」和「独立 Activity」两种说法都能相容 → 必须 dumpsys 定论（R-04）。v1 把「单 Activity + 4 Tab」写成「静态已确认」是错的（CH-11）。

## 3. 内容消费主链（v2 修正：CH-12）

```mermaid
graph LR
  HOME["书城首页 / 榜单 / 搜索 / 收藏卡"] -->|观察 book_detail.xml + C组 021/028| COVER["ReaderActivity 扉页 P-DETAIL-F1"]
  COVER -->|推断（左滑/翻页）| READER["ReaderActivity 正文 P-READER-01"]
  READER -->|观察 C组 023| MENU["阅读菜单（加入书架/下载/评论/更多/目录/夜间/设置）"]
  MENU -->|观察 C组 024| CATALOG["目录弹层（详情/目录/笔记）P-DETAIL-F2"]
  READER -->|推断| CHC["段评/书评 P-COMM-01/02（R-05）"]
  READER -->|推断| END["BookEndActivity 书末页 P-DETAIL-02"]
  COVER -.->|"书评「更多」推断"| BCL["书评列表 P-COMM-02"]
  HOME -.->|"存在但入口未观测 R-01"| BD["BookDetailActivity P-DETAIL-01"]
```

- **观察**：`research/runtime/book_detail.xml`（mtime 15:10:39，早于 v1 清单）根链为 `reader_view → frame_pager_container → frame_pager → reader_lib_pageview → book_cover_view_pager → book_top_area_container/layout_book_cover/layout_book_name/ll_author_area`，文案含「左滑开始阅读/听书/上一章/下一章/目录/夜间/加入书架」，`tab_layout`/`book_detail_tab` 命中 **0**。
- **观察**：C 组 021（搜索空态推荐→扉页）、028（首页推荐榜 No.1→扉页）、029/030（返回回顶刷新）。
- **结论**：v1 的「卡片 → `BookDetailActivity` → 阅读器」链**与同项目实测冲突**，已撤销；`BookDetailActivity` 退为「存在但入口未观测」（R-01）。

## 4. 各业务域跳转（推断，标注证据等级）

| 跳转 | 等级 | 依据 |
|---|---|---|
| Launcher alias → `MainFragmentActivity` | 观察 | Manifest + 截图 001→002 |
| `dragon1967://` → `MainFragmentActivity` | 观察（运行时） | logcat L3484 |
| 卡片 → `ReaderActivity` 扉页 | 观察 | book_detail.xml + C 组 021/028 |
| 首页榜单卡「完整榜单」→ `BulletActivity`（完整榜单页） | 观察（跨组） | C 组 031 + design-spec 09 L4；dumpsys 未留档（R-02） |
| 扉页「听书」→ 听书播放 `P-AUDIO-01` | 推断 | 文案「听书」+ Activity 存在 |
| 首页/搜索 → `FanqieSearchActivity` | 观察（画面）+ 推断（Activity 归属） | C 组 017/019/020 |
| 分类按钮 → `BookCategoryActivity` | 观察（按钮）+ 推断（目标） | ui-home2 `top_right_holder`；strings `book_category=分类` |
| 书荒广场区块 → `KmpCommunitySquareActivity` | 推断 | 截图 009 区块；strings `topic_square=书荒广场` |
| 书架 Tab → 分组/筛选/最近删除/下载管理 | 推断 | 资源 `bookshelf_group_*`/`bookshelf_filter`/`bs_book_recycle`/`download_manager` + Activity 命名 |
| 我的 → 登录/消息/设置/笔记/点赞/兴趣偏好 | 推断 | `fanqie_function_*_title`/`sidebar_default_item_*` 文案与 Activity 对应（R-10 待核） |
| 设置 → 账号与安全 → 换绑手机（V1/V2） | 推断 | `mine_account_and_safe` + `changenum*` Activity |
| 桌面组件 → ? | **未知** | 组件点击落点未观测（R-06） |
| 文件打开（txt/epub/mobi）→ 本地书导入 | 推断 | Manifest mimeType + `P-SHELF-04`；落点未观测（R-07） |
| 通知点击 → PushActivity → 业务页 | 推断 | Manifest action；落点未观测（R-07） |

## 5. 路由层级关系（结构化视图）

```
入口层:  LAUNCHER(alias) | dragon1967 | dragon1967shortcut | http(s)短链×3+任意 | 文件打开 | push action | 游戏中心LAUNCHER | 桌面组件×18
   ↓
容器层:  MainFragmentActivity（4 Tab 宿主，载体冲突 R-04） | AppSdkActivity（深链分发） | BulletActivity（完整榜单容器） | Fqdc/Polaris/Lynx/WebView 容器
   ↓
域页层:  书城(Fragment) | 短剧 | 书架 | 我的 | 搜索 | 分类 | 书荒广场 | 听书 | 漫画 | 商城 | 游戏中心 | 设置 | 消息
   ↓
内容层:  阅读器扉页(=书籍详情信息) | 完整榜单 | 书籍详情 Activity(入口未观测) | 短剧详情 | 听书详情 | 漫画详情 | 话题/帖子/评论(含段评/书评/名场面) | 个人主页 | 作品页
   ↓
消费层:  阅读器正文 | 听书播放 | 短剧播放 | 漫画阅读 | 活动/福利动态页
```

## 6. Intent extra / 路由参数：未取得（重要缺口，证据已留痕）

- 尝试：`tools\rea.cmd search-android-classes <apk> "RouterKey" --format json --full-output`
- 结果：`ok=false, code=unreadable_output`；JVM `os::commit_memory(...) failed; error='页文件太小，无法完成操作' (DOS error/errno=1455)`，`exit_code=1`（记录文件：`research/page-inventory/_decoded/classes-routerkey.json`）。
- 判定：**环境内存/页面文件限制**，不是查询本身错误（同会话早前 `Fragment` 查询成功，890 命中 / 50s）；未变更输入的重试不预期成功，故未重试。
- 因此本文件**不列任何 Intent extra 字段名**（避免编造）。补证路径：① `inspect-android-class` 反编译 `<Activity>Intent/Arguments` 与 `Router`/`UriHandler` 类；② 动态 `adb shell dumpsys activity intents` / `am start -W` 抓真实 extras；③ 反编译 `AppSdkActivity` 的 `getIntent().getData()` 解析逻辑。

## 7. 无法验证清单

1. **深链内部路由表**：只知入口 `AppSdkActivity` 与一条实测（`dragon1967://main` → 主框架），其余 path 未知。
2. **`sslocal://` 内部 scheme 路由表**：未知。
3. **4 Tab 载体**：冲突未定（R-04）。
4. **完整榜单载体原始输出**：`BulletActivity` 为跨组推断（R-02/R-03）。
5. **`BookDetailActivity` 是否存在真实入口**：未知（R-01）。
6. **未定位入口落地页**：会员中心、我的钱包、反馈与帮助、番茄指南、我的预约、看过的人、阅读偏好页（R-10）。
7. **桌面组件点击落点**：未知（R-06）。
8. **文件打开 / 通知 / 三条短链落地**：未知（R-07）。
9. **Intent extra 常量**：环境阻塞（§6）。
10. **跳转触发条件**（登录态/未成年模式/地区/AB 实验）：静态不可见。
