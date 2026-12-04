# 页面清单（Page Inventory）· v2（含 Q1 修订）

- 任务：task-3 P1-B 页面清单与产品地图骨架（静态推导，不驱动设备）｜v2 = 回应 Q1 质疑（issues/Q1-product-challenge.md）
- 负责人：product-static（B 组）
- 时间：2026-11-23（v1 15:20 落盘；v2 修订见「修订记录」）
- 证据范围：`research/apk-analysis/inventory/*`、`_decoded/AndroidManifest.xml`（evidence `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`）、`research/apk-analysis/manifest.structured.json`、`_decoded/classes-fragment.json`（890 命中 / 452 自有 Fragment）、`_decoded/aapt2-resources.txt` + `aapt2-strings.txt`（串池 28378）、`research/runtime/`（67 个 UI dump 文件）、`research/screenshots/original/001-009` 与 C 组 010-031、`research/runtime/logcat-snapshot1.txt`、A 组 `decoded/smali_classes16`（PopDefiner 164 键）
- 覆盖边界：Activity 级为全量机械核对（243/243）；Fragment 一级页/桌面组件/隐藏入口/首启弹窗为独立分节，**不是页面全集**（见 §0.3）
- 未解决项：见文末「无法验证清单」；设备补证项见 `issues/Q1-response-product.md` 的 R-xx

## 修订记录（回应 Q1）

| 质疑 | 级别 | 判定 | 本文件改动 |
|---|---|---|---|
| CH-01 详情页身份与载体写错 | P0 | 接受 | P-DETAIL-01 改为「独立 Activity，现行版本未观测到入口」；新增 P-DETAIL-F1 阅读器扉页（L3，`book_detail.xml` mtime 15:10:39 早于 v1）+ P-DETAIL-F2 目录层详情 Tab |
| CH-02 feature-map 页面 ID 整体错位 / 6 个幻影 ID | P0 | 接受 | 本表 ID 保持稳定（未重编号）；修正落在 `product-map/feature-map.md`：160 个引用改为「ID + 清单名」并删幻影 ID |
| CH-03 完整榜单页缺失 | P0 | 接受 | 新增 §3 P-MALL-09（载体 `BulletActivity`，跨组 031 证据）；P-READER-04 改名「动态容器页（已观测承载完整榜单）」 |
| CH-04 一级页无条目 | P1 | 接受 | 新增 §2：P-MALL-F1 书城首页 / P-SERIES-F1 短剧 Tab（载体冲突→R-04）/ P-SHELF-F1 书架 / P-MINE-F1 我的 |
| CH-05 community 评论模块被误归第三方 | P1 | 接受 | 新增 §4 P-COMM-01…12（段评/书评/名场面/短剧评论等）；附录 A 第三方 412→400 |
| CH-06 桌面组件零条目 | P1 | 接受 | 新增 §5 P-WIDGET-01…18（19 组件中的 18 个 provider） |
| CH-07 隐藏入口未进清单 | P1 | 接受 | 新增 §6 P-ENTRY-01…08；`dragon1967://` 落点改为「已观察」（logcat L3484） |
| CH-08 无状态维度 | P1 | 接受 | 全表新增「页面状态（五态）」列：已观察者写证据，其余「未观察」 |
| CH-09 静态已确认口径过宽 | P1 | 接受 | 「研究状态」改三级：`L1 Manifest 已声明` / `L2 文案已佐证` / `L3 运行时已观测` |
| CH-10 未成年模式结论错误 | P1 | 接受 | 回填见 `product-map/feature-map.md` §19（24 条 `teen_mode*` 文案与规则） |
| CH-11 4 Tab 载体三说冲突 | P1 | 部分接受 | §2 短剧 Tab 载体标「冲突→R-04」，不做静态定论 |
| CH-12 主跳转链被实测否定 | P1 | 接受 | 见 `navigation-skeleton.md`：主链改「卡片 → ReaderActivity 扉页」 |
| CH-13 结构列域级模板 | P1 | 接受 | 撤除域级结构模板，改「已观察结构（仅 L3）」列，其余 `—`（不提供结构结论） |
| CH-14 P-MSG-23 编造第二实现 | P2 | 接受 | 改名「我的消息页」；证据只留 `mymessage.MyMessageActivity`（243 中唯一） |
| CH-15 412 第三方计数混入自有 | P2 | 接受 | 附录 A 改 400 并注明 12 个已移入 §4 |
| CH-16 intent-filter 10 vs 9 | P2 | 不接受（本表数字正确） | 本表维持 9；A 组 `components-routing.md` L41 需自改（S-08，非本组文件） |
| CH-17 首启弹窗「资源名未知」 | P2 | 接受 | 新增 §7 P-POPUP-01…03（`age_door_dialog` / `privacy_dialog` + 串池行号） |
| CH-18 「只有 4 份 UI dump」失真 | P2 | 接受 | 改为「research/runtime 现有 67 个 UI dump 文件（33 组）；ui-home≡ui-interest」 |
| CH-19 首启链标静态已确认 | P2 | 接受 | P-START-01 为 L3 但注明旧批次 720×1280；状态列「411dp 未复现（R-09）」 |
| CH-20 006 归属措辞易误读 | P3 | 接受 | 见 `screenshot-index.md`（改为「关联页面（组件同款，页面未验证）」） |
| CH-21 MALL 域标题与内容不符 | P3 | 接受 | 标题改为「书城 · 榜单 · 分类（书城首页为 Fragment 页）」 |
| CH-22 数据来源全同质 | P3 | 接受 | 数据来源列分两级：`接口未取证·纯命名推断` / `有线索（见证据列）` |

### 0.1 口径声明（替代 v1 的「244 条页面全集」声称）

本文件含 4 类条目，下游引用必须区分：

1. **Activity 条目（244 条 = 243 自有 Activity + 1 alias）**：与 `inventory/activitys.txt` 机械 1:1（missing=0）。
2. **Fragment/容器页条目（§2/§3）**：一级 Tab 页与已观测二级页——**没有**独立 Activity，v1 整类缺失。
3. **非 Activity 载体条目（§4 community / §5 AppWidget / §6 入口 / §7 弹窗）**：其「Activity/Fragment」列不是 `com.dragon.read.*` Activity，脚本 A 的「非自有 Activity 行」因此 >0（v2 预期）。
4. **不是页面全集**：弹窗只列 3 个首启弹窗（PopDefiner 共 164 键）；Fragment 页只列已观测的 7 个。

### 0.2 输入与统计

| 项 | 数值 | 证据 |
|---|---|---|
| APK | `com.dragon.read.oversea.gp` 7.4.3.32 (74332) | `inventory/package-basics.json` |
| Activity 总数 | 655（+1 activity-alias） | `inventory/activitys.txt`、`activity-aliass.txt` |
| `com.dragon.read.*` 自有 Activity | **243** | 过滤统计；机械核对 243/243 |
| 自有业务但非 read 前缀 | **12**（`com.dragon.community.*` 评论/社区模块） | `manifest-tree.json`；v1 误归第三方（CH-05/CH-15） |
| 第三方/SDK Activity | **400**（v1 写 412） | 见附录 A |
| 自有 Fragment 顶层类 | 452，分布 234 个包 | `_decoded/classes-fragment.json` |
| 桌面组件 | 19（18 provider + 1 系统广播 Receiver）；14 个声明 `appwidget.provider` | `manifest.structured.json`（`_q1-recheck.mjs` 段 F） |
| 弹窗键（PopDefiner） | 164 | A 组 `decoded/smali_classes16`（段 I） |
| 有 intent-filter 的 Activity | 9（exported=8；全包 exported=25 + 1 alias） | decoded manifest / `manifest.structured.json` |
| Launcher | activity-alias `…pages.splash.SplashActivity` → target `…pages.main.MainFragmentActivity` | decoded manifest |
| UI dump 存量 | `research/runtime/` 67 个 ui-*/book_detail 文件（33 组）；ui-home.xml ≡ ui-interest.xml | 目录清点（v1「4 份」已失真，CH-18） |

本表主体 **244 行** = 243 个自有 Activity + 1 个 Launcher alias（按业务域归类去重）。另有 §2–§7 共 **48 行**非 Activity 载体页面。

### 0.3 等级/状态口径（三级，替代 v1 二元口径；回应 CH-09）

- **L3 运行时已观测**：`research/runtime/*.xml`、`research/screenshots/original/*`、logcat、或 C 组 design-spec 有该页面画面/落点证据（跨组会注明「跨组」）。
- **L2 文案已佐证**：有 aapt2 定名资源/串池文案与页面语义相符，但无画面证据。
- **L1 Manifest 已声明**：只有组件声明或类名，无任何文案/画面佐证。
- **页面状态（五态）**：默认 / 加载中 / 空 / 错误 / 无网（未登录另注）；`未观察` = 无证据，不得当作「无此状态」。
- **实现状态**：`implementation/android` 只有 `MainActivity.kt` 脚手架 → 一律 `未实现`；**验收状态**：一律 `未验收`。
- **数据来源**：两级——`接口未取证·纯命名推断` 与 `有线索（见证据列）`；**全表无抓包证据**（CH-22）。

### 0.4 如何读「已观察结构（仅 L3）」列

只有 L3 行有值，其余为 `—`。`—` 的准确含义是「**没有运行时结构证据，本表不提供结构结论**」（v1 用域级模板句填充，已撤除；回应 CH-13）。

## START 启动 · 主框架 · 权限引导（4 条）

- 域级数据来源（推断，无抓包）：本地配置 + 服务端下发启动配置（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-START-01 | 启动页（Splash，activity-alias 指向 MainFragmentActivity） | `com.dragon.read.pages.splash.SplashActivity` | 桌面图标/LAUNCHER；别名导出 | 已观察（截图 002–004）：启动页 + 开屏广告底图 + 首启弹窗叠加；SplashFragment 类存在 | 有线索（见证据列） | SplashFragment 存在；截图 002/003/004 可见启动广告底图+弹窗 | L3 运行时已观测 | 未实现 | 未验收 | Activity-alias | 首启链已观察（002→003→004，720×1280 旧批次）；411dp 未复现（R-09） |
| P-START-02 | 主框架（书城/短剧/书架/我的 4 Tab 宿主） | `com.dragon.read.pages.main.MainFragmentActivity` | 启动页 → 主框架（singleTop） | 已观察（ui-home2.xml / ui-010）：drawer_layout→view_pager_layout→book_mall_view_pager + rank_tab_list + KMP Feed；底部 4 Tab（bookstore/series/bookshelf/mine） | 有线索（见证据列） | UI dump ui-home2/ui-rank-swiped 证实底部 4 Tab；截图 005/007/008 | L3 运行时已观测 | 未实现 | 未验收 | Fragment | 默认/加载/空/错误/无网：默认已观察（010/011/030）；其余未观察 |
| P-START-03 | 权限使用说明弹窗页 | `com.dragon.read.pages.main.PermissionGuidanceDialogActivity` | 系统权限二次申请前（推断） | — | 有线索（见证据列） | Activity 命名；strings 有权限说明文案（camera/location 等） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-START-04 | 安全模式页 | `com.dragon.read.app.SafeModeActivity` | 启动异常时兜底（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## MALL 书城 · 榜单 · 分类（书城首页为 Fragment 页，见 §2 一级页表）（8 条）

- 域级数据来源（推断，无抓包）：服务端书城 Feed/榜单接口（推测）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-MALL-01 | 分类页 | `com.dragon.read.component.biz.impl.category.BookCategoryActivity` | 书城顶栏右侧"分类"按钮（ui-home2 #top_right_holder） | — | 有线索（见证据列） | UI 文案 分类；strings book_category=分类 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-02 | 分类详情/筛选结果页 | `com.dragon.read.component.biz.impl.category.categorydetail.CategoryDetailActivity` | 分类页 → 选择分类 | — | 接口未取证·纯命名推断 | Activity 命名 + CategoryDetail 子包 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-03 | 分类切换页（大类筛选） | `com.dragon.read.component.biz.impl.category.CategorySwitchActivity` | 分类页筛选入口 | — | 有线索（见证据列） | strings category_switch_choose_text=分类筛选 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-04 | 分类切换页（KMP 版） | `com.dragon.read.component.biz.impl.category.CategorySwitchKMPActivity` | 分类页筛选入口（新版本） | — | 接口未取证·纯命名推断 | Activity 命名 CategorySwitchKMP | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-05 | 短剧筛选页 | `com.dragon.read.component.biz.impl.bookmall.filter.SeriesFilterActivity` | 短剧频道 → 筛选 | — | 接口未取证·纯命名推断 | Activity 命名 + SeriesFilterFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-06 | 短剧榜单页 | `com.dragon.read.shortvideo.ranking.ShortSeriesRankingActivity` | 短剧频道榜单入口（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + ShortSeriesRankingFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-07 | 短剧分发榜单页（KMP） | `com.dragon.read.kmp.shortvideo.distribution.ShortSeriesKmpRankingActivity` | 短剧频道榜单入口（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MALL-08 | 分类内搜索页（KMP） | `com.dragon.read.component.biz.impl.categorysearch.CategorySearchKMPActivity` | 分类详情 → 搜索 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## SEARCH 搜索（5 条）

- 域级数据来源（推断，无抓包）：服务端搜索接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-SEARCH-01 | 搜索页（书籍搜索） | `com.dragon.read.component.biz.impl.FanqieSearchActivity` | 书城顶部搜索框（ui-home2 #new_search_area） | 已观察（跨组 C/017/019/020，Activity 归属为推断）：热词/番茄热搜榜 + 结果 Tab 栏 + 混合结果列表；空态「没有找到相关书籍」 | 有线索（见证据列） | UI 搜索框 + strings search=搜索 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 默认已观察（017/019）；空已观察（020「没有找到相关书籍」）；加载/错误/无网未观察 |
| P-SEARCH-02 | 商城搜索页 | `com.dragon.read.component.biz.impl.search.activity.EComSearchActivity` | 商城 → 搜索 | — | 接口未取证·纯命名推断 | Activity 命名 + EComSearchFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SEARCH-03 | 游戏搜索页 | `com.dragon.read.component.biz.impl.search.activity.GameSearchActivity` | 游戏中心 → 搜索 | — | 接口未取证·纯命名推断 | Activity 命名 + GameSearchFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SEARCH-04 | 拍立淘/图片搜索页 | `com.dragon.read.component.biz.impl.search.picturesearch.ecom.PictureSearchEComActivity` | 商城搜索 → 拍照搜（推断） | — | 接口未取证·纯命名推断 | Activity 命名 PictureSearch | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SEARCH-05 | 番茄AI搜索（对话式） | `com.dragon.read.biz.search.aisearch.impl.activity.AIBotActivity` | 搜索页 AI 入口 | — | 有线索（见证据列） | strings ai_bot_fanqie_name=番茄AI搜索 + AIBotFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## DETAIL 书籍/内容详情（12 条）

- 域级数据来源（推断，无抓包）：书籍/短剧/音频详情接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-DETAIL-01 | 书籍详情页（独立 Activity，现行版本未观测到入口） | `com.dragon.read.reader.detail.BookDetailActivity` | 未观测（R-01：5 类入口点书实测） | 未观测到该 Activity 画面；同项目观测：点书进入 ReaderActivity 扉页（book_detail.xml：reader_view→book_cover_view_pager，无 tab_layout） | 有线索（见证据列） | Manifest 声明 + NewDetailFragment；反证：`research/runtime/book_detail.xml` 根链 reader_view→book_cover_view_pager、文案「左滑开始阅读」、无 tab_layout；C 组 021/028 均为阅读器扉页 | L3 运行时已观测 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-02 | 书末页（小说） | `com.dragon.read.reader.bookend.BookEndActivity` | 阅读器读完最后一章 | — | 有线索（见证据列） | strings book_end_page=书末页 + reader.bookend | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-03 | 听书详情页 | `com.dragon.read.component.audio.impl.ui.detail.view.AudioDetailActivity` | 听书频道书籍 | — | 接口未取证·纯命名推断 | Activity 命名 + AudioDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-04 | 短剧详情页 | `com.dragon.read.component.shortvideo.impl.seriesdetail.ShortSeriesDetailActivity` | 短剧 Feed/榜单 | — | 接口未取证·纯命名推断 | Activity 命名 + SeriesDetailFragmentV2 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-05 | 视频合集详情页 | `com.dragon.read.component.shortvideo.impl.albumdetail.VideoAlbumDetailActivity` | 短剧频道 → 合集 | — | 接口未取证·纯命名推断 | Activity 命名 + KmpAlbumDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-06 | 视频推书详情页 | `com.dragon.read.social.videorecommendbook.VideoRecBookDetailActivity` | 社区 → 视频推书帖 | — | 接口未取证·纯命名推断 | Activity 命名 + VideoRecBookDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-07 | 推书详情页（社区） | `com.dragon.read.social.ugc.recommendbooks.RecBookDetailActivity` | 社区推书帖 | — | 接口未取证·纯命名推断 | Activity 命名 + RecBookDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-08 | 图文话题详情页（短剧） | `com.dragon.read.component.shortvideo.pictexttopic.SeriesPostTopicDetailActivity` | 短剧社区话题 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-09 | 图文详情页 | `com.dragon.read.component.shortvideo.pictext.PicTextDetailActivity` | 短剧/社区图文 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-10 | 作者作品页 | `com.dragon.read.kmp.community.profile.book.AuthorBookActivity` | 作者主页/书圈 → 作品 | — | 有线索（见证据列） | strings author_book_works_tab=作品 + AuthorBookFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-11 | 相似书推荐页 | `com.dragon.read.component.biz.impl.bookshelf.similarbook.SimilarBookActivity` | 详情页"找相似"（推断） | — | 有线索（见证据列） | strings bookshelf_edit_action_find_similarity=找相似书 + SimilarBook 子包 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-DETAIL-12 | 作者公告详情页 | `com.dragon.read.kmp.announcement.AuthorAnnouncementDetailActivity` | 短剧/作者公告 | — | 有线索（见证据列） | strings author_announcement_* 系列 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## READER 阅读器 · 目录 · 笔记（8 条）

- 域级数据来源（推断，无抓包）：章节内容接口 + 本地阅读进度（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-READER-01 | 阅读页（小说阅读器） | `com.dragon.read.reader.ui.ReaderActivity` | 书架/详情页"开始阅读"; 浏览历史 | 已观察（book_detail.xml / ui-022 / ui-023）：reader_view→frame_pager_container→reader_lib_pageview；菜单含 目录/夜间/设置/加入书架；正文页脚「1/8696」 | 有线索（见证据列） | reader.menu.* Fragment（目录/书评/相似书）+ strings catalog=目录 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 默认已观察（022/023）；加载/错误/无网未观察 |
| P-READER-02 | 简版阅读页 | `com.dragon.read.reader.simplenesseader.SimpleReaderActivity` | 低内存/简版阅读入口（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + simplenesseader 子包 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-READER-03 | 未成年模式阅读页 | `com.dragon.read.teenmode.reader.TeenModeReaderActivity` | 青少年模式 → 阅读（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-READER-04 | 动态容器页（Lynx/Bullet 宿主；已观测承载「完整榜单页」） | `com.dragon.read.pages.bullet.BulletActivity` | 首页榜单卡「完整榜单 ›」（C 组 031）；其他用途待 R-03 | 已观察（跨组 C/031 + design-spec 09）：完整榜单页＝标题卡 + 分类 Tab（小说/出版/短剧/漫剧/听书/短篇）+ 左侧 11 种榜单类型栏 + 榜单列表 | 有线索（见证据列） | Manifest 声明 + pages.bullet LynxFragment；跨组观测：`design-spec/original/pages/09-rank-full.md` L4 入口 → `BulletActivity`；用途矩阵未知 | L3 运行时已观测 | 未实现 | 未验收 | Activity | 默认已观察（031）；切换榜单类型/分类未观察 |
| P-READER-05 | 弹幕容器页（透明） | `com.dragon.read.bullet.widget.BulletContainerActivity` | 阅读内嵌弹幕/活动 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-READER-06 | 我的笔记（笔记中心） | `com.dragon.read.reader.bookmark.person.view.NoteCenterActivity` | 阅读菜单/我的"我的笔记" | — | 有线索（见证据列） | strings fanqie_function_note_center_title=我的笔记 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-READER-07 | 笔记详情页 | `com.dragon.read.reader.bookmark.person.view.NoteDetailActivity` | 我的笔记 → 单条笔记 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-READER-08 | 划线热评落地页 | `com.dragon.read.reader.bookmark.hotline.HotLineLandingActivity` | 阅读器划线/热评（推断） | — | 接口未取证·纯命名推断 | Activity 命名 HotLine | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## SHELF 书架 · 记录 · 下载（16 条）

- 域级数据来源（推断，无抓包）：本地 DB + 账号书架同步接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-SHELF-01 | 书架分组页 | `com.dragon.read.component.biz.impl.bookshelf.bookgroup.BookGroupActivity` | 书架 → 分组 | — | 有线索（见证据列） | strings book_group=分组 + bookshelf_group_* 系列 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-02 | 书单页（UGC 书单） | `com.dragon.read.component.biz.impl.bookshelf.booklist.UgcBookListActivity` | 书架/社区书单 | — | 有线索（见证据列） | strings book_list=书单 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-03 | 书单详情页 | `com.dragon.read.social.ugc.userbooklist.UgcBookListDetailActivity` | 社区书单帖 | — | 接口未取证·纯命名推断 | Activity 命名 + UgcBookListDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-04 | 本机导入书籍页 | `com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LocalDiskBookActivity` | 书架 → 本机导入 | — | 有线索（见证据列） | strings bookshelf_empty_import_local=从本机导入 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-05 | WiFi 传书页 | `com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LoadWifiBookActivity` | 书架 → WiFi 传书（推断） | — | 接口未取证·纯命名推断 | Activity 命名 LoadWifiBook | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-06 | 云同步管理页 | `com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LocalBookSyncManageActivity` | 书架 → 云同步管理 | — | 有线索（见证据列） | strings bookshelf_local_book_sync=云同步管理 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-07 | 书架筛选页 | `com.dragon.read.component.biz.impl.bookshelf.filter.filterpage.BookshelfFilterPageActivity` | 书架 → 筛选 | — | 有线索（见证据列） | strings bookshelf_filter=书架筛选 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-08 | 最近删除页 | `com.dragon.read.component.biz.impl.bookshelf.recycle.BookshelfRecentDeleteActivity` | 书架 → 更多 → 最近删除 | — | 有线索（见证据列） | strings bs_book_recycle=最近删除 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-09 | 连载更新提醒页 | `com.dragon.read.component.biz.impl.bookshelf.chase.ChaseUpdatesActivity` | 书架 → 更新提醒 | — | 有线索（见证据列） | strings chase_the_updates_notification=连载更新提醒 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-10 | 我的催更页 | `com.dragon.read.component.biz.impl.bookshelf.urgemanage.UrgeUpdateManageActivity` | 我的功能页 → 我的催更 | — | 有线索（见证据列） | strings fanqie_function_my_urge_update_title=我的催更 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-11 | 阅读历史筛选页 | `com.dragon.read.component.biz.impl.bookshelf.historyfilter.HistoryFilterActivity` | 阅读历史 → 筛选（推断） | — | 接口未取证·纯命名推断 | Activity 命名 HistoryFilter | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-12 | 已读完历史页 | `com.dragon.read.component.biz.impl.record.historyfinished.FinishedHistoryActivity` | 阅读历史 → 已读完 | — | 接口未取证·纯命名推断 | Activity 命名 FinishedHistory | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-13 | 阅读记录页（历史） | `com.dragon.read.component.biz.impl.record.RecordActivity` | 书架/我的 → 阅读历史 | — | 有线索（见证据列） | strings bookshelf_history=阅读历史 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-14 | 视频最近观看落地页 | `com.dragon.read.component.biz.impl.record.videorecent.landing.VideoCollLandingActivity` | 书架短剧 Tab → 最近观看（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-15 | 个人主页书架页 | `com.dragon.read.component.biz.impl.bookshelf.profile.ProfileBookActivity` | 个人主页 → 书架 Tab | — | 有线索（见证据列） | strings profile_bookshelf=书架 + ProfileBookFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SHELF-16 | 下载管理页 | `com.dragon.read.component.download.impl.DownloadManagementActivity` | 我的 → 我的下载；书架 → 下载 | — | 有线索（见证据列） | strings download_manager=下载管理；fanqie_function_download_title=我的下载 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## MINE 我的 · 账号 · 功能页（33 条）

- 域级数据来源（推断，无抓包）：账号服务接口 + 本地登录态（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-MINE-01 | 登录页（全屏） | `com.dragon.read.component.biz.impl.mine.LoginActivity` | 我的 → 去登录；需要登录的入口 | — | 有线索（见证据列） | strings login=登录 + LoginFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-02 | 半屏登录页 | `com.dragon.read.component.biz.impl.mine.HalfScreenLoginActivity` | 半屏拉起登录（推断） | — | 有线索（见证据列） | strings login=登录 + HalfScreen 子包 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-03 | 70% 屏登录页 | `com.dragon.read.component.biz.impl.mine.login.SeventyPercentScreenLoginActivity` | 半屏登录变体（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-04 | 半屏抖音授权绑定页 | `com.dragon.read.component.biz.impl.mine.HalfScreenBindDouyinActivity` | 我的 → 绑定抖音 | — | 有线索（见证据列） | strings bind_douyin_* 系列 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-05 | 扫码登录确认页 | `com.dragon.read.component.biz.impl.mine.scan.ScanWebLoginConfirmActivity` | 扫码登录（推断） | — | 有线索（见证据列） | strings show_qrscan=展示二维码 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-06 | 账号与安全页 | `com.dragon.read.component.biz.impl.mine.settings.account.AccountAndSafeActivity` | 设置 → 账号与安全 | — | 有线索（见证据列） | strings mine_account_and_safe=账号与安全 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-07 | 头条账号入口页 | `com.dragon.read.component.biz.impl.mine.settings.account.toutiao.ToutiaoEntryActivity` | 账号与安全 → 头条（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-08 | 抖音账号入口页 | `com.dragon.read.component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity` | 账号与安全 → 抖音 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-09 | 绑定手机号页 | `com.dragon.read.component.biz.impl.mine.settings.account.douyin.BindMobileActivity` | 账号与安全 → 绑定手机号 | — | 有线索（见证据列） | strings change_phone_title=是否更换绑定的手机号 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-10 | 换绑手机-验证原号码页 | `com.dragon.read.component.biz.impl.mine.settings.account.changenum.OldNumVerifyActivity` | 换绑流程 | — | 接口未取证·纯命名推断 | Activity 命名 changenum | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-11 | 换绑手机-验证新号码页 | `com.dragon.read.component.biz.impl.mine.settings.account.changenum.NewNumVerifyActivity` | 换绑流程 | — | 接口未取证·纯命名推断 | Activity 命名 changenum | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-12 | 换绑手机（V2）-验证原号 | `com.dragon.read.component.biz.impl.mine.settings.account.changenumV2.OldNumVerifyActivityV2` | 换绑流程（新版本） | — | 接口未取证·纯命名推断 | Activity 命名 changenumV2 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-13 | 换绑手机（V2）-验证新号 | `com.dragon.read.component.biz.impl.mine.settings.account.changenumV2.NewNumVerifyActivityV2` | 换绑流程（新版本） | — | 接口未取证·纯命名推断 | Activity 命名 changenumV2 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-14 | 手机区号选择页 | `com.dragon.read.component.biz.impl.mine.areacode.SelectAreaCodeActivity` | 登录/绑定手机 → 选择区号 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-15 | 编辑个人资料页 | `com.dragon.read.component.biz.impl.mine.NewChangeProfileActivity` | 我的 → 编辑资料 | — | 有线索（见证据列） | strings change_profile_title=编辑个人资料 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-16 | 单项资料修改页 | `com.dragon.read.component.biz.impl.mine.ProfileItemChangeActivity` | 编辑资料 → 单项（推断） | — | 接口未取证·纯命名推断 | Activity 命名 ProfileItemChange | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-17 | 更换个人背景图页 | `com.dragon.read.component.biz.impl.mine.ChangeProfileBackgroundActivity` | 我的 → 更换背景 | — | 有线索（见证据列） | strings change_profile_background=更换背景 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-18 | 兴趣偏好页 | `com.dragon.read.component.biz.impl.mine.pref.interest.PreferenceActivity` | 我的 → 兴趣偏好 | 未观察页面本体；截图 006 为其同款类型选择组件（tv_title/recycler_view/iv_genre_name/iv_select_status/btn_confirm） | 有线索（见证据列） | strings fanqie_function_reading_preference_title=兴趣偏好; 截图 006 同风格类型选择 | L3 运行时已观测 | 未实现 | 未验收 | Activity | 弹窗态已观察（006）；页面态未观察 |
| P-MINE-19 | 我的点赞页 | `com.dragon.read.component.biz.impl.mine.DiggContentActivity` | 我的 → 我的点赞 | — | 有线索（见证据列） | strings fanqie_function_mine_like_title=我的点赞 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-20 | 我的点赞（KMP/新版） | `com.dragon.read.component.biz.impl.mine.minelike.MineLikeActivity` | 我的 → 我的点赞（新版） | — | 有线索（见证据列） | strings fanqie_function_mine_like_title=我的点赞 + minelike 子包 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-21 | 空间清理页 | `com.dragon.read.component.biz.impl.mine.clean.DiskCleanActivity` | 设置 → 清理缓存（推断） | — | 接口未取证·纯命名推断 | Activity 命名 DiskClean | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-22 | 关于番茄页 | `com.dragon.read.component.biz.impl.mine.NewAboutActivity` | 设置 → 关于番茄 | — | 有线索（见证据列） | strings new_about_information=关于番茄 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-23 | 关于红果页 | `com.dragon.read.component.biz.impl.mine.about.HongguoAboutActivity` | 关于番茄 → 红果 | — | 接口未取证·纯命名推断 | Activity 命名 Hongguo | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-24 | 权限设置页 | `com.dragon.read.component.biz.impl.mine.about.PermissionSettingsActivity` | 设置 → 权限设置 | — | 有线索（见证据列） | strings 权限说明文案合集 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-25 | 界面缩放选择页 | `com.dragon.read.component.biz.impl.mine.scalepreview.ScaleSelectActivity` | 设置 → 字体/缩放（推断） | — | 接口未取证·纯命名推断 | Activity 命名 ScaleSelect | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-26 | 大字号缩放预览页 | `com.dragon.read.component.biz.impl.mine.scalepreview.BigPreviewScaleSelectActivity` | 设置 → 大字号（推断） | — | 有线索（见证据列） | strings big_word_size=大字号 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-27 | 创作中心页 | `com.dragon.read.component.biz.impl.mine.creatorcenter.CreatorCenterActivity` | 我的 → 创作中心 | — | 有线索（见证据列） | strings creation_center=创作中心 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-28 | 创作中心扫码授权页 | `com.dragon.read.component.biz.impl.mine.qrcodescan.CreatorCenterQrCodeScanAuthActivity` | 创作中心 → 扫码授权 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-29 | 账号申诉页 | `com.dragon.read.component.biz.impl.mine.banappeal.BanAppealActivity` | 封禁弹窗 → 申诉 | — | 有线索（见证据列） | strings ban_appeal_page_title=账号申诉 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-30 | 红果入口页 | `com.dragon.read.component.biz.impl.mine.HongguoEntryActivity` | 我的 → 红果（推断） | — | 接口未取证·纯命名推断 | Activity 命名 HongguoEntry | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-31 | 抖音同步页（KMP） | `com.dragon.read.kmp.mine.sync.SyncDouyinActivity` | 我的 → 抖音同步（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + kmp.mine.sync | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-32 | 皮肤定时切换页 | `com.dragon.read.component.biz.impl.mine.settings.SkinScheduleActivity` | 设置 → 皮肤定时（推断） | — | 接口未取证·纯命名推断 | Activity 命名 SkinSchedule | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MINE-33 | 抖音授权回调入口页 | `com.dragon.read.oversea.gp.douyinapi.DouYinEntryActivity` | 抖音 SDK 回调（外部） | — | 接口未取证·纯命名推断 | Activity 命名；oversea.gp 包 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## SET 设置（6 条）

- 域级数据来源（推断，无抓包）：本地设置 + 服务端配置（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-SET-01 | 设置页（原生） | `com.dragon.read.component.biz.impl.mine.settings.SettingsActivity` | 我的 → 设置 | — | 有线索（见证据列） | strings setting=设置 + mine_tab_settings_content_description | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SET-02 | 设置页（KMP） | `com.dragon.read.component.biz.impl.mine.settings.KmpSettingsActivity` | 我的 → 设置（新版本） | — | 有线索（见证据列） | strings setting=设置 + kmp_more_panel_setting | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SET-03 | 设置根页（KMP） | `com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity` | 我的 → 设置（新版本根页） | — | 接口未取证·纯命名推断 | Activity 命名 KmpRootSettings | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SET-04 | 默认倍速设置页 | `com.dragon.read.component.biz.impl.mine.settings.DefaultSpeedSettingActivity` | 设置 → 默认播放倍速（推断） | — | 接口未取证·纯命名推断 | Activity 命名 DefaultSpeed | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SET-05 | 推送通知设置页 | `com.dragon.read.component.biz.impl.mine.settings.push.NotificationPushSettingActivity` | 设置 → 通知设置 | — | 接口未取证·纯命名推断 | Activity 命名 NotificationPushSetting | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SET-06 | 应用内推送页 | `com.dragon.read.component.biz.impl.mine.settings.push.InnerPushActivity` | 设置 → 应用内推送（推断） | — | 接口未取证·纯命名推断 | Activity 命名 InnerPush | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## MSG 消息 · IM · 推送（23 条）

- 域级数据来源（推断，无抓包）：IM 长连接/消息接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-MSG-01 | 群聊/会话详情页 | `com.dragon.read.plugin.im.conversationdetail.activity.ConversationDetailActivity` | 我的消息 → 会话 | — | 有线索（见证据列） | strings chat_list=聊天列表 + IM plugin | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-02 | 创建群聊页 | `com.dragon.read.plugin.im.createconversation.CreateConversationActivity` | 我的消息 → 新建群聊 | — | 接口未取证·纯命名推断 | Activity 命名 createconversation | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-03 | 聊天室页 | `com.dragon.read.plugin.im.chatroom.base.NewChatRoomActivity` | 会话列表 → 聊天室（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + chatroom.base | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-04 | 聊天室（滚动版）页 | `com.dragon.read.plugin.im.chatroom.base.NewChatRoomScrollActivity` | 会话 → 聊天室变体 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-05 | 群聊聊天室页 | `com.dragon.read.plugin.im.chatroom.activity.GroupChatRoomActivity` | 群会话 → 聊天室 | — | 接口未取证·纯命名推断 | Activity 命名 GroupChatRoom | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-06 | 引用消息详情页 | `com.dragon.read.plugin.im.chatroom.activity.RefTextDetailActivity` | 聊天 → 引用内容 | — | 接口未取证·纯命名推断 | Activity 命名 RefTextDetail | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-07 | 表情详情页 | `com.dragon.read.plugin.im.chatroom.activity.EmoticonDetailActivity` | 聊天 → 表情 | — | 接口未取证·纯命名推断 | Activity 命名 EmoticonDetail | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-08 | 邀请粉丝进群页 | `com.dragon.read.plugin.im.chatroom.invite.InviteFansActivity` | 群聊 → 邀请 | — | 接口未取证·纯命名推断 | Activity 命名 InviteFans | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-09 | 群成员搜索页 | `com.dragon.read.plugin.im.conversationdetail.activity.SearchAllMemberActivity` | 群设置 → 搜索成员 | — | 接口未取证·纯命名推断 | Activity 命名 SearchAllMember | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-10 | 群管理页 | `com.dragon.read.plugin.im.conversationdetail.activity.ConManageActivity` | 群设置 → 管理 | — | 接口未取证·纯命名推断 | Activity 命名 ConManage | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-11 | 管理员设置页 | `com.dragon.read.plugin.im.conversationdetail.activity.ManagerActivity` | 群设置 → 管理员 | — | 接口未取证·纯命名推断 | Activity 命名 Manager | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-12 | 添加管理员页 | `com.dragon.read.plugin.im.conversationdetail.activity.AddManagerActivity` | 群管理 → 添加管理员 | — | 接口未取证·纯命名推断 | Activity 命名 AddManager | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-13 | 移除管理员页 | `com.dragon.read.plugin.im.conversationdetail.activity.RemoveManagerActivity` | 群管理 → 移除管理员 | — | 接口未取证·纯命名推断 | Activity 命名 RemoveManager | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-14 | 群禁言设置页 | `com.dragon.read.plugin.im.conversationdetail.activity.ConSilentActivity` | 群设置 → 禁言 | — | 有线索（见证据列） | strings action_message_donot_disturb=消息免打扰 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-15 | 禁言成员搜索页 | `com.dragon.read.plugin.im.conversationdetail.activity.SearchSilentMemberActivity` | 群禁言 → 搜索成员 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-16 | 加群条件设置页 | `com.dragon.read.plugin.im.conversationdetail.activity.JoinConditionActivity` | 群设置 → 入群条件 | — | 接口未取证·纯命名推断 | Activity 命名 JoinCondition | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-17 | 群公告编辑页 | `com.dragon.read.plugin.im.conversationdetail.activity.AnnouncementEditActivity` | 群设置 → 公告 | — | 有线索（见证据列） | strings check_publish_announcement 系列 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-18 | 群公告展示页 | `com.dragon.read.plugin.im.conversationdetail.activity.AnnouncementShowActivity` | 会话 → 公告 | — | 接口未取证·纯命名推断 | Activity 命名 AnnouncementShow | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-19 | 入群欢迎语设置页 | `com.dragon.read.plugin.im.conversationdetail.activity.WelcomeMessageActivity` | 群设置 → 欢迎语 | — | 接口未取证·纯命名推断 | Activity 命名 WelcomeMessage | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-20 | AI 假聊天室页 | `com.dragon.read.social.im.fakechatroom.FakeChatRoomActivity` | AI 角色/剧本聊天（推断） | — | 有线索（见证据列） | strings chat_with_recommend_book_robot + FakeChatRoomFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-21 | AI 多 Tab 会话页 | `com.dragon.read.social.im.tab.RobotMultiTabActivity` | AI 助手会话（推断） | — | 接口未取证·纯命名推断 | Activity 命名 RobotMultiTab + RobotListFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-22 | 推送（Push SDK）落地容器页 | `com.dragon.read.push.AppSdkActivity` | 系统推送点击（导出 scheme dragon1967） | — | 有线索（见证据列） | AndroidManifest intent-filter scheme=dragon1967 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-MSG-23 | 我的消息页 | `com.dragon.read.component.biz.impl.mine.mymessage.MyMessageActivity` | 我的 → 我的消息 | — | 有线索（见证据列） | Manifest 声明（本次 243 个自有 Activity 中 MyMessage 仅此 1 条）+ strings mine_message=我的消息 + fanqie_function_my_message_title | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## UGC 社区 · UGC · 个人主页（35 条）

- 域级数据来源（推断，无抓包）：社区内容接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-UGC-01 | 书荒广场（社区广场，KMP） | `com.dragon.read.social.square.kmp.KmpCommunitySquareActivity` | 书城 Feed 书荒广场卡片；书架社区 Tab | — | 有线索（见证据列） | strings topic_square=书荒广场 + KmpCommunitySquareFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-02 | 书圈广场页 | `com.dragon.read.social.forum.square.ForumSquareActivity` | 书圈入口（推断） | — | 有线索（见证据列） | strings book_forum=书圈 + ForumSquareFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-03 | 书圈称号/粉丝团页 | `com.dragon.read.social.fansclub.title.ForumFansTitlesActivity` | 书圈 → 称号（推断） | — | 接口未取证·纯命名推断 | Activity 命名 ForumFansTitles | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-04 | 社区话题页 | `com.dragon.read.social.ugc.communitytopic.CommunityTopicActivity` | 书荒广场 → 话题 | — | 有线索（见证据列） | strings topic=话题 + CommunityTopicTabFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-05 | UGC 话题列表页 | `com.dragon.read.social.ugc.UgcTopicActivity` | 社区 → 话题 | — | 接口未取证·纯命名推断 | Activity 命名 + UgcTopicFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-06 | 话题详情页 | `com.dragon.read.social.ugc.topic.TopicDetailActivity` | 话题列表 → 话题 | — | 接口未取证·纯命名推断 | Activity 命名 + TopicPostTabFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-07 | 话题详情页（新版） | `com.dragon.read.social.ugc.topic.topicdetail.NewUgcTopicDetailActivity` | 话题列表 → 话题（新） | — | 接口未取证·纯命名推断 | Activity 命名 NewUgcTopicDetail | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-08 | 话题详情页（KMP） | `com.dragon.read.social.ugc.topic.kmp.KmpUgcTopicDetailActivity` | 话题列表 → 话题（KMP） | — | 接口未取证·纯命名推断 | Activity 命名 + KmpUgcTopicDetailFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-09 | 话题评论详情页 | `com.dragon.read.social.ugc.topicpostv2.acitivity.UgcTopicCommentDetailActivity` | 话题帖 → 评论 | — | 有线索（见证据列） | strings comment_detail=评论详情 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-10 | 帖子详情页 | `com.dragon.read.social.post.details.UgcPostDetailsActivity` | 广场/书圈 → 帖子 | — | 有线索（见证据列） | strings post_details=帖子详情 + UgcPostDetailsFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-11 | 社区提问详情页 | `com.dragon.read.social.question.CommunityQuestionDetailsActivity` | 书荒广场 → 提问 | — | 接口未取证·纯命名推断 | Activity 命名 CommunityQuestion | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-12 | 章评详情页 | `com.dragon.read.social.comment.chapter.ChapterCommentDetailsActivity` | 阅读器 → 章评 | — | 有线索（见证据列） | strings chapter_comment_details=章评详情 + ChapterCommentDetailsFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-13 | 章评详情页（新版） | `com.dragon.read.social.comment.chapter.NewChapterCommentDetailsActivity` | 阅读器 → 章评（新） | — | 接口未取证·纯命名推断 | Activity 命名 NewChapterCommentDetails | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-14 | 作者有话说页 | `com.dragon.read.social.author.comment.AuthorSpeakActivity` | 详情页/阅读器 → 作者有话说 | — | 有线索（见证据列） | strings author_speak=作者有话说 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-15 | 用户个人主页 | `com.dragon.read.social.profile.ProfileActivity` | 社区头像/昵称/他人主页 | — | 有线索（见证据列） | strings 个人主页相关 + ProfilePageFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-16 | 抖音号个人主页 | `com.dragon.read.social.profile.douyin.DouyinProfileActivity` | 个人主页 → 抖音主页（推断） | — | 接口未取证·纯命名推断 | Activity 命名 DouyinProfile | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-17 | 成就详情页 | `com.dragon.read.social.profile.AchievementDetailActivity` | 个人主页 → 成就 | — | 有线索（见证据列） | strings achievement_detail_* 系列 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-18 | 成就墙/勋章墙页 | `com.dragon.read.social.achievement.AchievementGalleryActivity` | 个人主页 → 我的成就 | — | 有线索（见证据列） | strings achievement_my_achievements=我的成就 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-19 | 个人主页全部作品页 | `com.dragon.read.social.profile.ProfileAllBookActivity` | 个人主页 → 全部作品 | — | 接口未取证·纯命名推断 | Activity 命名 ProfileAllBook | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-20 | 隐私设置页（社区） | `com.dragon.read.social.profile.privacy.PrivacySettingsActivity` | 个人主页 → 隐私设置 | — | 有线索（见证据列） | strings privacy_settings=隐私设置 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-21 | 编辑资料页（社区） | `com.dragon.read.social.profile.view.ChangeProfileActivity` | 个人主页 → 编辑资料 | — | 有线索（见证据列） | strings profile_edit=编辑资料 + ChangeProfileFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-22 | 背景图结果页 | `com.dragon.read.social.profile.background.ImageResultActivity` | 更换背景 → 生成结果 | — | 接口未取证·纯命名推断 | Activity 命名 ImageResult | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-23 | 添加好友页 | `com.dragon.read.social.addfriend.AddFriendActivity` | 社区 → 添加好友 | — | 有线索（见证据列） | strings become_friends=成为好友 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-24 | 扫码加好友页 | `com.dragon.read.social.addfriend.AddFriendScanActivity` | 添加好友 → 扫一扫 | — | 有线索（见证据列） | strings add_friend_scan_my_code=我的二维码 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-25 | 表情管理页 | `com.dragon.read.social.sticker.StickerManagementActivity` | 聊天/编辑 → 表情管理 | — | 接口未取证·纯命名推断 | Activity 命名 StickerManagement | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-26 | AI 文本模板页 | `com.dragon.read.social.template.AITextTemplateActivity` | 发帖 → AI 文案模板 | — | 接口未取证·纯命名推断 | Activity 命名 AITextTemplate | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-27 | 打赏/充电页 | `com.dragon.read.social.reward.RewardActivity` | 详情页/阅读器 → 打赏 | — | 有线索（见证据列） | strings charge_for_author=为作者充电 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-28 | 打赏动画页 | `com.dragon.read.social.reward.RewardAnimationActivity` | 打赏成功动画（推断） | — | 有线索（见证据列） | strings reward_rule=打赏规则 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-29 | 运营话题页 | `com.dragon.read.social.operation.TopicActivity` | 运营位 → 话题 | — | 接口未取证·纯命名推断 | Activity 命名 + TopicFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-30 | 角色档案页（AI 角色） | `com.dragon.read.social.characterprofile.kmp.KmpCharacterProfileActivity` | AI/短剧角色 | — | 有线索（见证据列） | strings character_experience=人物经历 + KmpCharacterProfileFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-31 | 创作中心页（社区） | `com.dragon.read.social.creationcenter.CreationCenterActivity` | 社区 → 创作中心 | — | 有线索（见证据列） | strings creation_center=创作中心 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-32 | 灵感帖页 | `com.dragon.read.social.ideapost.view.IdeaPostActivity` | 社区发帖 → 灵感 | — | 接口未取证·纯命名推断 | Activity 命名 IdeaPost + IdeaPostFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-33 | 社区弹窗容器页 | `com.dragon.read.social.post.widget.CommunityPopupContainerActivity` | 社区内弹窗承载（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-34 | 短故事页（故事社区） | `com.dragon.read.story.impl.activity.ShortStoryActivity` | 短故事频道/Feed | — | 有线索（见证据列） | strings short_story=短故事 + story.impl.tab | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-UGC-35 | 故事提问编辑器页 | `com.dragon.read.story.impl.editor.question.StoryQuestionEditorActivity` | 短故事 → 提问发布 | — | 接口未取证·纯命名推断 | Activity 命名 StoryQuestionEditor | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## SERIES 短剧 · 短视频 · 短故事（17 条）

- 域级数据来源（推断，无抓包）：短剧/视频 Feed 接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-SERIES-01 | 短剧频道页 | `com.dragon.read.component.shortvideo.impl.ShortSeriesActivity` | 底部 Tab「短剧」（ui-home2 #bottom_tab_series） | — | 有线索（见证据列） | UI 文案 短剧 + video_series=短剧；截图 007/008 | L3 运行时已观测 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-02 | 短剧推荐页 | `com.dragon.read.component.shortvideo.impl.ShortSeriesRecommendActivity` | 短剧频道 → 推荐（推断） | — | 接口未取证·纯命名推断 | Activity 命名 ShortSeriesRecommend | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-03 | 短剧全屏播放页（横屏） | `com.dragon.read.component.shortvideo.impl.fullscreen.ShortSeriesLandActivity` | 短剧详情 → 播放 | — | 接口未取证·纯命名推断 | Activity 命名 + ShortSeriesLandFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-04 | 赞过的视频页（社区） | `com.dragon.read.component.shortvideo.impl.videolike.VideoLikeActivity` | 我的 → 赞过的视频 | — | 有线索（见证据列） | strings fanqie_function_video_like_title=赞过的视频 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-05 | 短剧创作者主页页 | `com.dragon.read.component.shortvideo.impl.profile.SeriesGuestProfileActivity` | 短剧 → 作者主页 | — | 接口未取证·纯命名推断 | Activity 命名 SeriesGuestProfile + SeriesGuestProfileFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-06 | 短剧账号隐私设置页 | `com.dragon.read.component.shortvideo.impl.profile.settings.AccountPrivacyActivity` | 短剧创作者 → 隐私 | — | 接口未取证·纯命名推断 | Activity 命名 AccountPrivacy | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-07 | 合集详情页（他人） | `com.dragon.read.component.shortvideo.impl.profile.collectionfolder.GuestCollectionFolderDetailActivity` | 短剧主页 → 合集 | — | 接口未取证·纯命名推断 | Activity 命名 GuestCollectionFolder | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-08 | 用户作品页（短剧） | `com.dragon.read.component.shortvideo.impl.userworks.PugcUserWorksActivity` | 短剧主页 → 作品 | — | 有线索（见证据列） | strings produce_video=作品 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-09 | 视频录制页 | `com.dragon.read.component.shortvideo.impl.videorecod.VideoRecordActivity` | 短剧/社区 → 拍摄 | — | 接口未取证·纯命名推断 | Activity 命名 VideoRecord + VideoRecordFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-10 | 相关视频更多页 | `com.dragon.read.component.shortvideo.impl.relatevideo.morepage.MoreRelateVideoActivity` | 详情页 → 更多相关视频 | — | 有线索（见证据列） | strings more_relate_video_page_title=视频 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-11 | 短剧续看通知落地页 | `com.dragon.read.component.shortvideo.impl.series.SeriesResumeNotificationClickActivity` | 系统通知点击（推断） | — | 接口未取证·纯命名推断 | Activity 命名 SeriesResumeNotificationClick | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-12 | 短剧 TTS Feed 落地页 | `com.dragon.read.component.shortvideo.impl.feedtab.tts.landing.TtsFeedLandingActivity` | 听书/短剧 TTS 入口（推断） | — | 接口未取证·纯命名推断 | Activity 命名 TtsFeedLanding | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-13 | 短剧我的页 | `com.dragon.read.component.shortvideo.saas.mine.ShortSeriesMineActivity` | 短剧频道 → 我的（推断） | — | 接口未取证·纯命名推断 | Activity 命名 ShortSeriesMine | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-14 | 小说视频 Feed 页 | `com.dragon.read.plugin.awemevideo.ui.NovelVideoFeedActivity` | 书城/短剧 → 视频流（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + plugin.awemevideo | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-15 | 书城视频 Feed 页 | `com.dragon.read.plugin.awemevideo.ui.MallVideoFeedActivity` | 书城 → 视频 Tab（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + plugin.awemevideo | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-16 | Pugc 主页视频页 | `com.dragon.read.component.shortvideo.impl.pugc.PugcProfileVideoActivity` | 短剧/个人主页 → 视频 | — | 接口未取证·纯命名推断 | Activity 命名 PugcProfileVideo | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-SERIES-17 | 短剧列表页 | `com.dragon.read.component.shortvideo.impl.videolist.ShortSeriesListActivity` | 短剧频道 → 列表/全部 | — | 接口未取证·纯命名推断 | Activity 命名 videolist | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## AUDIO 听书 · 音频播放（5 条）

- 域级数据来源（推断，无抓包）：音频章节/TTS 接口 + 本地播放态（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-AUDIO-01 | 听书播放页 | `com.dragon.read.component.audio.impl.ui.page.AudioPlayActivity` | 听书频道/详情 → 播放 | — | 有线索（见证据列） | strings listen=听书 + AudioPlayTabFragmentV2 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-AUDIO-02 | 听书视频播放页 | `com.dragon.read.component.audio.impl.ui.page.video.AudioPlayVideoActivity` | 听书 → 视频模式 | — | 接口未取证·纯命名推断 | Activity 命名 AudioPlayVideo + AudioPlayVideoFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AUDIO-03 | 播放设置页 | `com.dragon.read.component.audio.impl.ui.page.playsetting.AudioPlaySettingActivity` | 听书播放页 → 播放设置 | — | 有线索（见证据列） | strings audio_play_settings=播放设置 + AudioPlaySettingFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-AUDIO-04 | 听书下载管理页 | `com.dragon.read.component.audio.impl.ui.dialog.download.DownloadMgrActivity` | 听书 → 下载管理（推断） | — | 有线索（见证据列） | strings download_manager=下载管理 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-AUDIO-05 | 音频播放器调试页（非导出，仅内部 action） | `com.dragon.read.component.audio.impl.ui.debug.KmpAudioPlayerDebugActivity` | 内部调试 action KMP_AUDIO_PLAYER_DEBUG | — | 有线索（见证据列） | Manifest intent-filter action=com.dragon.read.action.KMP_AUDIO_PLAYER_DEBUG | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## COMIC 漫画（3 条）

- 域级数据来源（推断，无抓包）：漫画内容接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-COMIC-01 | 漫画详情页 | `com.dragon.read.component.comic.impl.comic.detail.ComicDetailActivity` | 漫画频道/书架漫画 | — | 有线索（见证据列） | strings comic_title=漫画 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMIC-02 | 漫画阅读页 | `com.dragon.read.component.comic.impl.comic.ui.ComicActivity` | 漫画书架/详情 | — | 有线索（见证据列） | strings comic_title=漫画 + ComicFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMIC-03 | 漫画列表页 | `com.dragon.read.component.comic.impl.comic.ui.ComicListActivity` | 漫画频道 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## GAME 游戏中心 · 小游戏（9 条）

- 域级数据来源（推断，无抓包）：游戏中心运营接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-GAME-01 | 游戏中心页 | `com.dragon.read.component.biz.impl.gamecenter.GameCenterActivity` | 我的/首页 → 游戏中心 | — | 有线索（见证据列） | strings game_center=游戏中心 + GameHomepageFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-02 | 游戏中心启动页（LAUNCHER，独立入口） | `com.dragon.read.component.biz.impl.gamecenter.shortcut.GameCenterSplashActivity` | 桌面图标/独立 Launcher | — | 有线索（见证据列） | Manifest：category LAUNCHER + Theme.GameCenterLauncher | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-03 | 游戏中心快捷方式引导配置页 | `com.dragon.read.component.biz.impl.gamecenter.shortcut.guide.ShortcutGuideConfigActivity` | 游戏中心 → 桌面快捷方式 | — | 接口未取证·纯命名推断 | Activity 命名 ShortcutGuide | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-04 | 游戏视频页 | `com.dragon.read.component.biz.impl.gamecenter.video.GameVideoActivity` | 游戏中心 → 视频 | — | 接口未取证·纯命名推断 | Activity 命名 + GameVideoFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-05 | 小游戏详情页 | `com.dragon.read.component.biz.impl.gamedetail.MiniGameDetailActivity` | 游戏中心 → 小游戏 | — | 有线索（见证据列） | strings fanqie_function_mini_game_title=小游戏 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-06 | 互动游戏页（无分页） | `com.dragon.read.component.biz.impl.interactive.game.InteractiveGameNoPagerActivity` | 互动内容/阅读 → 互动游戏 | — | 接口未取证·纯命名推断 | Activity 命名 InteractiveGame | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-07 | 互动游戏调试页 | `com.dragon.read.component.biz.impl.interactive.game.InteractiveGameDebugActivity` | 内部调试 | — | 接口未取证·纯命名推断 | Activity 命名 Debug | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-08 | 小游戏快捷方式页 | `com.dragon.read.mgl.service.shortcut.MglShortCutActivity` | 桌面快捷方式 | — | 接口未取证·纯命名推断 | Activity 命名 MglShortCut | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-GAME-09 | 冷启动游戏视频页 | `com.dragon.read.component.biz.impl.attribution.page.ColdStartGameVideoActivity` | 冷启动 → 游戏视频（推断） | — | 接口未取证·纯命名推断 | Activity 命名 + ColdStartGameVideoFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## EC 商城 · 电商（4 条）

- 域级数据来源（推断，无抓包）：电商接口 + Lynx 模板（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-EC-01 | 商城页 | `com.dragon.read.component.biz.impl.mall.activity.MallPageActivity` | 我的/首页 → 商城 | — | 有线索（见证据列） | strings shopping_mall=商城 + ShoppingMallFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-EC-02 | 电商中心页 | `com.dragon.read.component.biz.impl.ui.EcCenterActivity` | 商城 → 中心页（推断） | — | 接口未取证·纯命名推断 | Activity 命名 EcCenter | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-EC-03 | 直播页（轻量） | `com.dragon.read.component.biz.impl.live.ui.LiveLiteActivity` | 商城/首页 → 直播 | — | 有线索（见证据列） | strings live=直播 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-EC-04 | 直播 WebView 页 | `com.dragon.read.plugin.live.web.OpenLiveWebViewActivity` | 直播入口 → Web | — | 接口未取证·纯命名推断 | Activity 命名 OpenLiveWebView | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## PAY 会员 · 支付 · 福利红包（4 条）

- 域级数据来源（推断，无抓包）：支付 SDK 回调 + 服务端订单（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-PAY-01 | 冷启动红包页 | `com.dragon.read.coldstart.bigredpacket.luckycatui.RedPacketActivity` | 冷启动 → 红包（推断） | — | 有线索（见证据列） | Activity 命名 bigredpacket + strings luckycat | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-PAY-02 | 微信支付回调页（WXPayEntry） | `com.dragon.read.wxapi.WXPayEntryActivity` | 微信支付返回（外部） | — | 接口未取证·纯命名推断 | Activity 命名 wxapi.WXPayEntryActivity | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-PAY-03 | 微信登录/分享回调页（WXEntry） | `com.dragon.read.oversea.gp.wxapi.WXEntryActivity` | 微信授权返回（外部） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-PAY-04 | 云联支付结果页 | `com.dragon.read.component.biz.impl.activity.CJCloudUnionPayResultActivity` | 支付完成返回（推断） | — | 接口未取证·纯命名推断 | Activity 命名 CJCloudUnionPayResult | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## TEEN 青少年模式（7 条）

- 域级数据来源（推断，无抓包）：本地开关 + 服务端校验（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-TEEN-01 | 未成年模式主页面 | `com.dragon.read.teenmode.TeenModeMainFragmentActivity` | 开启青少年模式后进入 | — | 接口未取证·纯命名推断 | Activity 命名 + TeenModeMainFragmentActivity（同时也是 Fragment） | L1 Manifest 已声明 | 未实现 | 未验收 | Fragment | 未观察 |
| P-TEEN-02 | 未成年模式开启页 | `com.dragon.read.teenmode.TeenModeOpenActivity` | 设置 → 青少年模式 | — | 接口未取证·纯命名推断 | Activity 命名 TeenMode | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-TEEN-03 | 未成年模式验证页 | `com.dragon.read.teenmode.TeenModeVerifyActivity` | 开启/关闭需验证（推断） | — | 接口未取证·纯命名推断 | Activity 命名 TeenModeVerify | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-TEEN-04 | 未成年模式密码设置页 | `com.dragon.read.teenmode.TeenModePasswordActivity` | 开启流程 → 设密码 | — | 接口未取证·纯命名推断 | Activity 命名 TeenModePassword | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-TEEN-05 | 未成年模式密码确认页 | `com.dragon.read.teenmode.TeenModeConfirmPasswordActivity` | 设密码 → 确认 | — | 接口未取证·纯命名推断 | Activity 命名 TeenModeConfirmPassword | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-TEEN-06 | 未成年模式开启成功页 | `com.dragon.read.teenmode.TeenModeOpenSuccessActivity` | 开启完成 | — | 接口未取证·纯命名推断 | Activity 命名 TeenModeOpenSuccess | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-TEEN-07 | 未成年模式重置/找回页 | `com.dragon.read.teenmode.TeenModeResetActivity` | 忘记密码 → 重置（推断） | — | 接口未取证·纯命名推断 | Activity 命名 TeenModeReset | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## CONTAINER WebView · 动态容器 · 多 Tab（12 条）

- 域级数据来源（推断，无抓包）：H5 URL/动态化模板（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-CONTAINER-01 | 内置 WebView 页 | `com.dragon.read.hybrid.webview.WebViewActivity` | 任意 H5 链接（App 内） | — | 接口未取证·纯命名推断 | Activity 命名 + WebFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-02 | 外部浏览器 WebView 页 | `com.dragon.read.hybrid.webview.ExternalWebActivity` | 外部链接兜底 | — | 接口未取证·纯命名推断 | Activity 命名 ExternalWeb | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-03 | FQDC 动态化页面容器 | `com.dragon.read.component.biz.impl.hybrid.fqdc.page.FqdcActivity` | 运营位 → FQDC 页面 | — | 接口未取证·纯命名推断 | Activity 命名 + FqdcBookMallFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-04 | FQDC 多 Tab 页面容器 | `com.dragon.read.component.biz.impl.hybrid.fqdc.page.FqdcMultiTabActivity` | 运营位 → 多 Tab | — | 接口未取证·纯命名推断 | Activity 命名 FqdcMultiTab | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-05 | KMP 通用容器页 | `com.dragon.read.kmp.container.UgKmpContainerActivity` | KMP 业务容器（推断） | — | 接口未取证·纯命名推断 | Activity 命名 UgKmpContainer | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-06 | Polaris 多 Tab 活动页 | `com.dragon.read.polaris.tab.PolarisMultiTabActivity` | 运营活动（Polaris） | — | 接口未取证·纯命名推断 | Activity 命名 polaris.tab | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-07 | Polaris 二楼页 | `com.dragon.read.polaris.secondfloor.SecondFloorActivity` | 运营"二楼"（推断） | — | 接口未取证·纯命名推断 | Activity 命名 polaris.secondfloor | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-08 | Polaris 设置页 | `com.dragon.read.polaris.settings.PolarisSettingsActivity` | 运营活动配置（推断） | — | 接口未取证·纯命名推断 | Activity 命名 polaris.settings | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-09 | 快捷方式入口页（scheme dragon1967shortcut） | `com.dragon.read.polaris.shortcut.ShortcutActivity` | 桌面快捷方式（导出 scheme） | — | 有线索（见证据列） | Manifest intent-filter scheme=dragon1967shortcut | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-10 | 底部弹窗容器页 | `com.dragon.read.widget.BottomPopupContainerActivity` | 全局底部弹窗（推断） | — | 接口未取证·纯命名推断 | Activity 命名 BottomPopupContainer | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-11 | AnnieX 动态容器页 | `com.dragon.read.pages.bullet.AnnieXActivity` | 动态化模板承载（推断） | — | 接口未取证·纯命名推断 | 见 M5 行 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CONTAINER-12 | KMP 播放器 Demo 页 | `com.dragon.read.kmp.kmpplayer.debug.KmpPlayerDemoActivity` | 内部调试 | — | 接口未取证·纯命名推断 | Activity 命名 Demo | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## AD 广告 · 落地页（11 条）

- 域级数据来源（推断，无抓包）：广告 SDK（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-AD-01 | 开屏广告页 | `com.dragon.read.ad.openingscreenad.OpeningScreenADActivity` | 冷启动（截图 002/003/004 背景为开屏广告图） | — | 有线索（见证据列） | 截图 002/003/004 可见"免费尽情看/海量短剧"广告底图（推断） | L3 运行时已观测 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-02 | 广告落地页 | `com.dragon.read.ad.dark.ui.AdLandingActivity` | 广告点击 → 落地页 | — | 接口未取证·纯命名推断 | Activity 命名 ad.dark | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-03 | 广告落地页（新版） | `com.dragon.read.ad.dark.ui.NewAdLandingActivity` | 广告点击 → 落地页（新） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-04 | 广告表单弹窗页 | `com.dragon.read.ad.dark.ui.AdSubmitDialogActivity` | 落地页 → 表单 | — | 接口未取证·纯命名推断 | Activity 命名 AdSubmitDialog | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-05 | 广告表单弹窗页（新版） | `com.dragon.read.ad.dark.ui.NewAdSubmitDialogActivity` | 落地页 → 表单（新） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-06 | 广告下载管理页 | `com.dragon.read.ad.dark.download.webmanager.AdDownloadManagerActivity` | 广告 → 下载管理 | — | 有线索（见证据列） | strings download_manager=下载管理 + AdDownloadManagerFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-07 | 普通广告落地页 | `com.dragon.read.pages.splash.ad.NormalAdLandingActivity` | 启动广告（推断） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-08 | 激励视频/广告浏览器页 | `com.dragon.read.ad.exciting.video.AdBrowserActivity` | 激励视频 → 浏览 | — | 接口未取证·纯命名推断 | Activity 命名 ad.exciting + AdExcitingWebFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-09 | 沉浸式广告页 | `com.dragon.read.ad.immersive.ImmersiveActivity` | 广告点击 → 沉浸页 | — | 接口未取证·纯命名推断 | Activity 命名 ad.immersive | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-10 | 沉浸式广告页（NA） | `com.dragon.read.ad.immersive.ImmersiveNaActivity` | 广告点击（NA 变体） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AD-11 | 沉浸式广告 Web 页 | `com.dragon.read.ad.immersive.ImmersiveWebActivity` | 广告点击 → Web | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## CREATE 创作 · 发布（17 条）

- 域级数据来源（推断，无抓包）：创作草稿本地存储 + 发布接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-CREATE-01 | 发帖编辑器页 | `com.dragon.read.social.editor.UgcEditorActivity` | 社区 → 发帖 | — | 接口未取证·纯命名推断 | Activity 命名 + social.editor 子包 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-02 | 话题编辑器页 | `com.dragon.read.social.ugc.editor.TopicEditorActivity` | 广场 → 发话题 | — | 接口未取证·纯命名推断 | Activity 命名 + NewTopicEditorFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-03 | 视频发布页 | `com.dragon.read.social.editor.video.publish.VideoPublishEditorActivity` | 视频录制 → 发布 | — | 接口未取证·纯命名推断 | Activity 命名 + VideoPublishEditorFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-04 | 视频配乐编辑页 | `com.dragon.read.social.editor.video.editor.VideoMusicEditorActivity` | 视频编辑 → 配乐 | — | 接口未取证·纯命名推断 | Activity 命名 + VideoMusicEditorFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-05 | 书卡选择页（新版） | `com.dragon.read.social.editor.bookcard.BookCardSelectorActivityNew` | 发帖 → 插入书卡 | — | 接口未取证·纯命名推断 | Activity 命名 + AbsBookCardFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-06 | 书摘/引用选择页 | `com.dragon.read.social.editor.bookquote.BookQuoteActivity` | 发帖 → 引用书摘 | — | 有线索（见证据列） | strings book_digest=书摘 + AbsQuoteFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-07 | 视频卡片选择页 | `com.dragon.read.video.videoselect.VideoCardSelectorActivity` | 发帖 → 选视频 | — | 接口未取证·纯命名推断 | Activity 命名 + AbsVideoCardFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-08 | 图文模板编辑页 | `com.dragon.read.video.editor.template.PostPicTemplateActivity` | 发帖 → 图文模板 | — | 接口未取证·纯命名推断 | Activity 命名 PostPicTemplate | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-09 | 融合编辑器页 | `com.dragon.read.social.fusion.FusionEditorActivity` | 社区 → 融合内容编辑 | — | 接口未取证·纯命名推断 | Activity 命名 + AbsFusionFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-10 | UGC 融合编辑器页 | `com.dragon.read.social.ugc.fusion.UgcFusionEditorActivity` | 社区 → UGC 融合 | — | 接口未取证·纯命名推断 | Activity 命名 + UgcFusion 子包 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-11 | 封面编辑器页 | `com.dragon.read.social.ugc.covereditor.CoverEditorActivity` | 发帖 → 封面 | — | 接口未取证·纯命名推断 | Activity 命名 + CoverEditorFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-12 | 封面模板页 | `com.dragon.read.social.ugc.covertemplate.CoverTemplateActivity` | 封面编辑 → 模板 | — | 接口未取证·纯命名推断 | Activity 命名 + CoverTemplateFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-13 | 用户作品发布页 | `com.dragon.read.component.works.impl.publish.UserWorksPublishActivity` | 创作 → 发布作品 | — | 接口未取证·纯命名推断 | Activity 命名 + AlbumPublishFragment | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-14 | 作品图片选择页 | `com.dragon.read.component.works.impl.media.image.host.WorksImageMediaActivity` | 发布 → 选图（MediaPicker host） | — | 接口未取证·纯命名推断 | Activity 命名 WorksImageMedia | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-15 | 作品视频选择页 | `com.dragon.read.component.works.impl.media.video.host.WorksVideoPickerActivity` | 发布 → 选视频 | — | 接口未取证·纯命名推断 | Activity 命名 WorksVideoPicker | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-16 | 作品视频预览页 | `com.dragon.read.component.works.impl.media.video.host.WorksVideoPreviewActivity` | 发布 → 视频预览 | — | 接口未取证·纯命名推断 | Activity 命名 WorksVideoPreview | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-CREATE-17 | 草稿箱页 | `com.dragon.read.story.impl.editor.darft.DraftBoxActivity` | 创作 → 草稿箱 | — | 有线索（见证据列） | strings draft_box=草稿箱 + DraftBoxFragment | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## PREVIEW 图片/视频预览（3 条）

- 域级数据来源（推断，无抓包）：本地/远端媒体文件（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-PREVIEW-01 | 图片预览页 | `com.dragon.read.pages.preview.PreviewImageActivity` | 点击任意图片 | — | 接口未取证·纯命名推断 | Activity 命名 pages.preview | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-PREVIEW-02 | 图片预览页（普通版） | `com.dragon.read.pages.preview.normal.NormalPreviewImageActivity` | 点击图片（普通） | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-PREVIEW-03 | 视频预览页 | `com.dragon.read.pages.preview.video.PreviewVideoActivity` | 点击视频 | — | 接口未取证·纯命名推断 | Activity 命名 + preview.video | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## AI AI 功能（2 条）

- 域级数据来源（推断，无抓包）：AI 生成接口（推断）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-AI-01 | AI 平行世界页 | `com.dragon.read.kmp.ai.parallelworld.ParallelWorldActivity` | AI 入口 | — | 接口未取证·纯命名推断 | Activity 命名 kmp.ai.parallelworld | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |
| P-AI-02 | AI 平行世界视频预览页 | `com.dragon.read.kmp.ai.parallelworld.video_preview.ParallelWorldPreviewActivity` | AI 平行世界 → 预览 | — | 接口未取证·纯命名推断 | Activity 命名 | L1 Manifest 已声明 | 未实现 | 未验收 | Activity | 未观察 |

## §2 一级页（Fragment 承载，回应 CH-04）

> 用户停留时间最长的页面，v1 因「只收 Activity」整页缺失。载体类名为类名级证据，**未反编译确认 attach 关系**。

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-MALL-F1 | 书城首页（Tab·书城） | `NewBookMallFragment` / `BookMallChannelFragment` / `StaggeredFeedKmpTabFragment`（Fragment） | 底部 Tab「书城」 | 已观察（ui-home2.xml / ui-010 / 007 / 008）：搜索条+分类按钮 → 频道 Tab 横向列表（推荐/小说/经典/知识/听书/看剧/视频/短篇）→ 榜单卡 → KMP「爆款」双列 Feed → 书荒广场区块 → 底部 4 Tab | 有线索（截图/UI dump） | 截图 010/011/007/008 + ui-home2.xml + ui-rank-swiped.xml | L3 运行时已观测 | 未实现 | 未验收 | Fragment | 默认/加载已观察（010/011/030 返回会回顶刷新）；空/错误/无网未观察 |
| P-SERIES-F1 | 短剧 Tab（载体未定） | `VideoFeedTabFragment` / `SeriesBookMallTabFragment`（推断）／另一说独立 `ShortSeriesActivity`（Fragment 或 Activity（冲突）） | 底部 Tab「短剧」（带「免费」气泡） | 已观察（跨组 C/013）：全屏竖版视频 Feed + 右侧操作栏 + CTA；**载体（Fragment vs 独立 Activity）冲突，需 R-04** | 有线索（截图/UI dump） | 截图 013 + ui-013-tab-series.xml；冲突源：design-spec/original/pages/10-navigation-and-state.md L57/L60 | L3 运行时已观测（载体未知） | 未实现 | 未验收 | Fragment 或 Activity（冲突） | 默认已观察（013）；其余未观察 |
| P-SHELF-F1 | 书架 Tab（含未登录态） | `BookshelfTabFragmentV2` / `BookshelfTabKmpFragment` / `MultiTabShelfFragment`（Fragment） | 底部 Tab「书架」 | 已观察（跨组 C/014）：登录引导条 + 今日已读 + 空态 + 为你推荐 | 有线索（截图/UI dump） | 截图 014 + ui-014-tab-bookshelf.xml | L3 运行时已观测 | 未实现 | 未验收 | Fragment | 未登录空态已观察（014）；登录后/加载/错误/无网未观察 |
| P-MINE-F1 | 我的 Tab（含未登录态） | `FanqieMineFragmentV2` / `KmpFanqieMineFragment` / `VariantMineFragment` / `FanqieMineFunctionFragment`（Fragment） | 底部 Tab「我的」 | 已观察（跨组 C/015/016/034）：头部 + 功能宫格 + 追漫卡 + 推荐 Feed | 有线索（截图/UI dump） | 截图 015/016/034 + ui-015/016/034 | L3 运行时已观测 | 未实现 | 未验收 | Fragment | 未登录态已观察；登录后/错误/无网未观察 |

## §3 已观测二级页回填（回应 CH-01 / CH-03）

> 跨组证据（C 组截图/design-spec）明确标注「跨组」；Activity 归属若为推断会写明。

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-MALL-09 | 完整榜单页 | `com.dragon.read.pages.bullet.BulletActivity`（页面身份由参数决定） | 书城首屏榜单卡头部「完整榜单 ›」（x 837–1007, y 326–391） | 已观察（跨组 C/031 + design-spec 09）：标题卡「❮ 推荐榜 ❯」+ 分类 Tab（小说/出版/短剧/漫剧/听书/短篇）+ 左侧 11 种榜单类型栏 + 榜单列表（行：名次/封面/书名/元信息） | 接口未取证·纯命名推断 | `research/screenshots/original/031-rank-full`（sha `aa3ba39f…`，`ev_12909650108b0e61e89a4922a7669c7cb8ca357efe76487e00a03daeb2d24db0`）+ `ui-031-rank-full.xml` + design-spec/original/pages/09-rank-full.md L4 | L3 运行时已观测（跨组） | 未实现 | 未验收 | Activity（容器） | 默认已观察（031）；切换榜单类型/分类未观察 |
| P-DETAIL-F1 | 阅读器扉页（= 书籍详情信息页） | `com.dragon.read.reader.ui.ReaderActivity` 的扉页（`book_cover_view_pager`） | 首页榜单行 / 爆款卡 / 搜索空态推荐 / 频道卡 → 直接进入 | 已观察（book_detail.xml / 021 / 028）：右上「听书」、书封、书名、作者+关注、三项指标（评分/正在阅读/字数）、简介、热门书评、底部「左滑开始阅读」；无 tab_layout；单屏不滚动 | 接口未取证·纯命名推断 | `research/runtime/book_detail.xml`（mtime 15:10:39，早于本清单）+ `ui-028-detail-top.xml` + `ui-021-reader-coverpage.xml`（`ev_a5d3012f…`、`ev_c73a13a9…`）+ design-spec/original/pages/07-book-detail.md L4 | L3 运行时已观测 | 未实现 | 未验收 | Activity 内页面 | 默认已观察（021/028）；两次下滑 SHA 不变（不滚动）；错误/无网未观察 |
| P-DETAIL-F2 | 阅读器目录层·「详情」Tab | `TabBookDetailFragment` / `TabCatalogFragment` / `TabBookmarkFragment` | 阅读器菜单 → 目录弹层（详情/目录/笔记 三 Tab） | 已观察（跨组 C/024）：目录弹层三 Tab + 章节列表 + 当前章高亮 | 接口未取证·纯命名推断 | 截图 024 + ui-024-reader-catalog.xml + classes-fragment（reader.menu.caloglayout） | L3 运行时已观测 | 未实现 | 未验收 | Fragment | 默认已观察（024）；切 Tab 内容未观察 |

## §4 评论/社区自有模块 `com.dragon.community.*`（12 条，回应 CH-05/CH-15）

> v1 把这 12 个 Activity 归入「第三方 SDK」，导致**段评/书评/名场面整条评论产品线缺失**。它们是 `com.dragon.*` 同开发者域的自有 UGC 模块。

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-COMM-01 | 段评详情页 | `com.dragon.community.impl.detail.page.CSSParaCommentDetailsActivity` | 阅读器选段 → 段评/想法（R-05） | — | 接口未取证·纯命名推断 | 资源「段评」值命中 15 行（如「发段评」「段评」） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-02 | 书评列表页 | `com.dragon.community.impl.list.page.CSSBookCommentListActivity` | 扉页「更多书评」/ 阅读菜单评论 Tab（R-05） | — | 接口未取证·纯命名推断 | 资源「书评」值命中 36 行（如「全部书评・%d」） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-03 | 书评详情页 | `com.dragon.community.impl.detail.page.CSSBookCommentDetailsActivity` | 书评列表 → 单条书评（R-05） | — | 接口未取证·纯命名推断 | strings book_comment_detail=书评详情 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-04 | 名场面详情页 | `com.dragon.community.impl.detail.famousscene.CSSFamousSceneDetailsActivity` | 阅读器/扉页 → 名场面（R-05） | — | 接口未取证·纯命名推断 | 资源「名场面」命中（「距离下一个名场面还有%s章」） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-05 | 短剧评论列表页 | `com.dragon.community.impl.comment.playlet.list.page.CSSPlayletCommentListActivity` | 短剧播放页 → 评论（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 + 包名 comment.playlet | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-06 | 短剧评论详情页 | `com.dragon.community.impl.comment.playlet.detail.page.CSSPlayletCommentDetailsActivity` | 短剧评论列表 → 详情（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-07 | AI 段评发布页 | `com.dragon.community.impl.publish.ai.ParaCommentWithAIPublishActivity` | 段评 → AI 配图/配文（推断） | — | 接口未取证·纯命名推断 | strings ai_create_image_v3=AI生图；add_text_to_aigc_image | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-08 | AI 图片生成页 | `com.dragon.community.generate.AiImageActivity` | AI 生图入口（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 + strings ai_create_image_v3 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-09 | 社区媒体流页 | `com.dragon.community.media_feed_base_page.view.container.MediaFeedActivity` | 社区图文/视频流（推断） | — | 接口未取证·纯命名推断 | Manifest 声明；包名 media_feed_base_page | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-10 | 社区视频预览页 | `com.dragon.community.preview.CommunityVideoPreviewActivity` | 社区视频 → 预览（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-11 | SaaS 编辑器页 | `com.dragon.community.editor.SaaSEditorActivity`（exported=false） | 社区内容编辑（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |
| P-COMM-12 | 社区 Web 页 | `com.dragon.community.web.CommunityWebActivity` | 社区 H5（推断） | — | 接口未取证·纯命名推断 | Manifest 声明 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 未观察 |

## §5 桌面小组件（AppWidget，18 provider，回应 CH-06）

> 载体是 `AppWidgetProvider`（BroadcastReceiver），不是 Activity。19 个 `com.dragon.read.appwidget.*` 组件中 18 个 provider，另 1 个系统广播 Receiver。运行时佐证：`logcat-snapshot1.txt` L5811（15:07:15）`CONFIRM_PIN_APPWIDGET`。

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-WIDGET-01 | 红包组件「天天领福利」 | `…appwidget.redpacket.RedPacketAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_red_packet_name / red_packet_coin_count_default=+5000 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-02 | 红包样式组件 | `…appwidget.redpacketpattern.RedPacketPatternAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | 同红包文案族 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-03 | 红包样式组件（隔离进程） | `…appwidget.redpacketpattern.RedPacketPatternIsolateAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | 同上 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-04 | 福利组件「查看账户金币，更方便」 | `…appwidget.welfare.WelfareAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_welfare_name / welfare_balance=账户余额 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-05 | 福利任务组件「天天大额赚金币」 | `…appwidget.welfaretask.WelfareTaskAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_welfare_task_name / welfare_title_default | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-06 | 订单组件「订单物流早知道」 | `…appwidget.ecomorder.EcomOrderStatusAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_ecom_order_title / ecom_order_no_produces | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-07 | 榜单组件「番茄榜单」 | `…appwidget.godbook.GodBookAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_god_book_name=番茄榜单 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-08 | 多题材小说推荐组件 | `…appwidget.multigenre.MultiGenreNovelAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_multi_genre_read_recommend_* | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-09 | 多题材最近阅读组件 | `…appwidget.multigenre.MultiGenreRecentAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_multi_genre_recent_name / _miui=继续阅读 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-10 | 多题材最近阅读组件（隔离进程） | `…appwidget.multigenre.MultiGenreRecentIsolateAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | 同上 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-11 | 热书组件「随时开启 免费阅读」 | `…appwidget.hotbook.HotBookAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_hot_book_name / hot_book_landing_text_default=去阅读 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-12 | 金句组件「每日高光，精彩阅读」 | `…appwidget.quote.QuoteAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_quote_name | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-13 | 金句发布组件 | `…appwidget.quote.QuotePublishAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | 同上 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-14 | 书架组件「一键追更，更方便」 | `…appwidget.bookshelf.BookshelfAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_bookshelf_name / bookshelf_recent_read=最近阅读 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-15 | 书入口组件「一键直达好书」 | `…appwidget.bookentry.BookEntryAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_book_entry_name / book_entry_book_name | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-16 | 最近观看短剧组件 | `…appwidget.shortvideorecent.ShortVideoRecentAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_short_video_recent_name=最近观看 / short_video_recommend_name=高分短剧 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-17 | 搜索组件「随时搜索，一键直达」 | `…appwidget.search.SearchAppWidgetProvider` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_search_name / search_book_or_author_name | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |
| P-WIDGET-18 | 4×2 推荐组件（新） | `…appwidget.novelrecommend.NovelRecommendationWidgetReceiver` | 桌面添加组件（R-06） | — | 接口未取证·纯命名推断 | app_widget_novel_recommendation_4_2_label=一键直达热门内容 | L2 文案已佐证 | 未实现 | 未验收 | AppWidgetProvider(Receiver) | 未观察 |

## §6 隐藏入口（深链 / 文件 / 推送，回应 CH-07）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-ENTRY-01 | 短链入口 zlink.fqnovel.com | `…push.AppSdkActivity` | http(s)://zlink.fqnovel.com/… | — | 接口未取证·纯命名推断 | Manifest intent-filter（host=zlink.fqnovel.com）｜落点：落地页未观测（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-02 | 分享短链入口 reading.snssdk.com/z/ | `…push.AppSdkActivity` | http(s)://reading.snssdk.com/z/… | — | 接口未取证·纯命名推断 | Manifest intent-filter（pathPrefix=/z/）｜落点：落地页未观测（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-03 | 短链入口 fqnovel.ugurl.cn | `…push.AppSdkActivity` | http(s)://fqnovel.ugurl.cn/… | — | 接口未取证·纯命名推断 | Manifest intent-filter｜落点：落地页未观测（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-04 | 任意 http(s) 链接入口（BROWSABLE 全匹配） | `…push.AppSdkActivity` | 任意 http(s) 主机 | — | 接口未取证·纯命名推断 | Manifest intent-filter（host=""）｜落点：与浏览器形成候选竞争（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-05 | AppLink 总入口 dragon1967:// | `…push.AppSdkActivity` → `pages.main.MainFragmentActivity` | dragon1967://main/… | — | 接口未取证·纯命名推断 | decoded manifest + logcat L3484｜落点：**已观察**（运行时）：logcat `START u0 {dat=dragon1967://main/… cmp=…MainFragmentActivity}`（`research/runtime/logcat-snapshot1.txt` L3484，15:05:35，早于本清单） | L3 运行时已观测 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-06 | 桌面快捷方式入口 dragon1967shortcut | `polaris.shortcut.ShortcutActivity` | 桌面快捷方式 | — | 接口未取证·纯命名推断 | Manifest intent-filter｜落点：落地页未观测（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-07 | 文件打开入口（text/plain、epub、mobi） | `…push.AppSdkActivity`（预期再入本地书导入 `LocalDiskBookActivity`） | 外部文件「用番茄小说打开」 | — | 接口未取证·纯命名推断 | Manifest intent-filter（mimeType text/plain / application/epub+zip / application/x-mobipocket-ebook）｜落点：落地页未观测（R-07）；关联 P-SHELF-04 本机导入 | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |
| P-ENTRY-08 | 推送点击入口 | `com.bytedance.push.notification.PushActivity` / `…PushActionButtonActivity` | 通知栏点击 / 通知按钮 | — | 接口未取证·纯命名推断 | Manifest intent-filter（pushsdk.action / push.action.button）｜落点：落地页未观测（R-07） | L2 文案已佐证 | 未实现 | 未验收 | Activity | 入口层（无页内状态） |

## §7 首启弹窗（回应 CH-17/CH-19）

| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |
|---|---|---|---|---|---|---|---|---|---|---|---|
| P-POPUP-01 | 18+ 年龄门弹窗 | `PopDefiner$Pop$age_door_dialog`（A 组 smali 解码目录）+ 串池 String #21621 | 应用启动 / 首启流程 | 文案「本服务仅面向年满18岁的用户，请确认您已满18岁」；按钮「未满18岁 / 我已满18岁」（截图 003）；**宿主 Activity/Fragment 未知** | 接口未取证·纯命名推断 | `aapt2-strings.txt` L21624 + `research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop/PopDefiner$Pop$age_door_dialog.smali` + 截图 003 | L2 文案已佐证 | 未实现 | 未验收 | Dialog/弹窗（宿主未定） | 已观察（截图 003/004/006） |
| P-POPUP-02 | 隐私协议弹窗 | `PopDefiner$Pop$privacy_dialog` + 串池（个人信息保护指引/用户服务协议） | 应用启动 / 首启流程 | 文案「以下是个人信息保护指引：」×6 命中；「欢迎使用番茄小说，我们将通过《用户服务协议》…」；按钮「不同意 / 同意并继续」（截图 004） | 接口未取证·纯命名推断 | `aapt2-strings.txt`（个人信息保护指引/用户服务协议/同意并继续）+ PopDefiner privacy_dialog + 截图 004 | L2 文案已佐证 | 未实现 | 未验收 | Dialog/弹窗（宿主未定） | 已观察（截图 003/004/006） |
| P-POPUP-03 | 兴趣选择半屏弹窗 | 宿主未知（PopDefiner 164 键中无 interest 命名命中） | 应用启动 / 首启流程 | 文案「选择你感兴趣的类型 / 为你推荐更优质的内容」+ 5 个类型 + 「我选好了」；控件 ids：btn_close/tv_title/tv_content/recycler_view/iv_genre_name/iv_select_status/btn_confirm | 接口未取证·纯命名推断 | 截图 006 + `research/runtime/ui-interest.xml`（与 ui-home.xml 同内容） | L2 文案已佐证 | 未实现 | 未验收 | Dialog/弹窗（宿主未定） | 已观察（截图 003/004/006） |

## 附录 A：第三方/SDK Activity 400 个（v1 写 412，其中 12 个 com.dragon.community.* 已移入 §4）

按前缀分组统计（详见 `_decoded/other-activities.txt`）：

| 前缀 | 数量 | 归属 |
|---|---|---|
| com.android.ttcjpaysdk | 79 | 字节支付 SDK（收银台/支付宝、微信 H5、连连等） |
| com.minigame.merge / minigame | 59+21+20+7 | 小游戏宿主 |
| com.bytedance.bdp / tt.miniapphost / tt.miniapp | 34+29+19 | 小程序容器（字节小程序） |
| com.bytedance.android | 33 | 直播/一键登录/广告 SDK |
| com.bytedance.bdturing | 13 | 验证码/人机校验 |
| com.bytedance.ug / awemeopen / sdk | 12+10+8 | UG 分享/抖音授权 |
| ~~com.dragon.community~~ | ~~12~~ | **v2 已移出**：自有评论/社区模块，见 §4（CH-05/CH-15） |
| com.bytedance.push / notification / depths | 5+3+1 | 推送与通知落地 |
| com.zhihu.matisse / unity3d / epicgames.ue4 / huawei.hms / tencent.tauth / sina.weibo / vivo.push / xiaomi.mipush | 3/4/1/3/1+1/1/1/1 | 各 SDK |

> 说明：这些 Activity 属于 SDK 内部页面，不作为「番茄小说页面」进入需求清单，但**分享/登录/支付/推送落地**相关部分在功能地图中作为「依赖能力」标注。

## 附录 B：关键页面的 Fragment 证据（来自 `classes-fragment.json`）

| 页面 | Fragment/容器类 | 包 |
|---|---|---|
| 书城频道页 | `NewBookMallFragment`、`BookMallChannelFragment`、`StaggeredFeedKmpTabFragment`、`VideoTabFragment`、`ComicTabFragment` | component.biz.impl.bookmall.fragments 等 |
| 书架页 | `BookshelfTabFragmentV2`、`BookshelfTabKmpFragment`、`MultiTabShelfFragment` | component.biz.impl.bookshelf.tab / pages.bookshelf.tab |
| 我的页 | `FanqieMineFragmentV2`、`KmpFanqieMineFragment`、`VariantMineFragment`、`FanqieMineFunctionFragment` | component.biz.impl.mine(+functionpage) |
| 登录 | `LoginFragment`、`NewHalfLoginFragment`、`RapidLoginFragment`、`LuckycatLoginFragment` | component.biz.impl.mine |
| 书籍详情 | `NewDetailFragment`（pages.detail.fragment）；阅读器内 `TabBookDetailFragment`/`TabBookCommentFragment`/`TabSimilarBookListFragment` | pages.detail.fragment / reader.menu |
| 启动页 | `SplashFragment` | pages.splash |
| 搜索 | `EComSearchFragment`、`GameSearchFragment`、`AIBotFragment`、`EcomGeneralSearchChildFragment` | component.biz.impl.search.fragment / biz.search.aisearch |
| 分类 | `CategoryTabFragment`、`NewCategoryTabFragment`、`CategoryDetail*` | component.biz.impl.category |
| 听书 | `AudioPlayTabFragmentV2`、`AudioDetailFragment`、`AudioPlaySettingFragment`、`AudioBookDetailFragment` | component.audio.impl.ui.* |
| 短剧 | `SeriesDetailFragmentV2`、`KmpAlbumDetailFragment`、`ShortSeriesLandFragment`、`SeriesGuestProfileFragment` | component.shortvideo.impl.* |
| 社区 | `KmpCommunitySquareFragment`、`ForumSquareFragment`、`UgcPostDetailsFragment`、`ProfilePageFragment`、`ChapterCommentDetailsFragment` | social.* |
| 下载 | `DownloadedFragmentRootCpnKt`、`DownloadingFragmentRootCpnKt`、`DownloadedFragmentRootCpnV2Kt` | kmp.component.download.impl |
| 漫画 | `ComicFragment`、`ComicOverallOffShelfFragment` | component.comic.impl.comic.ui |

## 无法验证清单（逐条，v2 更新）

1. **状态证据严重不足**：`research/runtime/` 现有 67 个 UI dump 文件（33 组，含 5 个早期 720×1280 批次），但 244 个 Activity 条目中只有 8 行有画面证据（L3）；其余 L1/L2。**任何「页面已研究」的说法都不覆盖加载/空/错误/无网态**（状态列已单列，回应 CH-08）。
2. **`BookDetailActivity` 是否还有真实入口未知**：现行版本点书实测进入 `ReaderActivity` 扉页（`research/runtime/book_detail.xml` 15:10:39 早于 v1；C 组 021/028）→ 需 R-01。
3. **完整榜单页的 Activity 归属是跨组推断**：C 组 `design-spec/original/pages/09-rank-full.md` L4 记载入口 → `BulletActivity`，但未见 dumpsys/logcat 原始输出 → 需 R-02/R-03。
4. **4 个底部 Tab 载体冲突**（单 Activity + Fragment vs 短剧独立 Activity）：§2 标「冲突→R-04」，不做静态定论（CH-11）。
5. **页面中文标题**：strings 仅解出 2000/9309（REA limitation），其余来自 aapt2 定名资源或 UI dump 文案。
6. **Fragment 与 Activity 绑定**：只证明类存在，未反编译确认 `attach`；§2 为载体类名级证据。
7. **数据来源全部无抓包证据**：仅命名/领域推断与少量 URL 字符串（`sslocal://…`、`reading.snssdk.com`）（CH-22）。
8. **跳转触发条件**（登录态/未成年模式/地区/AB 实验）：静态不可见。
9. **多套实现并存**（原生/KMP/Lynx/FQDC）：线上启用哪套未知。
10. **弹窗全集未展开**：PopDefiner 164 键只登记 3 个首启弹窗（R-12 规则待主控裁决）。
11. **桌面组件桌面落点未观测**：§5 只证明声明与文案（R-06）。
12. **隐藏入口落地页**：仅 `dragon1967://` 有 logcat 实测（L3484 → MainFragmentActivity）；三条短链/文件打开/通知未实测（R-07）。
