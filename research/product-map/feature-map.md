# 产品功能地图（Feature Map）· v2（含 Q1 修订）

- 任务：task-3 P1-B（静态推导）｜v2 = 回应 Q1 质疑（`issues/Q1-product-challenge.md` CH-02/03/05/06/08/10/11/12/17/19/22）
- 负责人：product-static（B 组）
- 时间：2026-11-23（v1 15:19 落盘；v2 修订见文首修订表）
- 证据范围：`research/page-inventory/page-inventory.md`（v2，同批修订）、`research/apk-analysis/inventory/*`、`research/apk-analysis/manifest.structured.json`、`research/page-inventory/_decoded/aapt2-resources.txt` + `aapt2-strings.txt`、`research/runtime/`（67 个 UI dump 文件）、`research/screenshots/original/001-009` 与 C 组 010-031、`research/runtime/logcat-snapshot1.txt`
- 覆盖边界：`静态已确认` 等二元口径已废弃，改为三级（见 §0）；仍有大量功能点为 L1/L2，**不可当验收基线**
- 未解决项：见 §23 与 `issues/Q1-response-product.md` 的 R-xx

## 修订记录（回应 Q1）

| 质疑 | 判定 | 本文件改动 |
|---|---|---|
| CH-02 页面 ID 整体错位（77 处名称不符 / 6 幻影 ID） | 接受 | **所有「页面：」行按 `page-inventory.md` v2 的 ID→名称重写**（逐个对齐）；删除 P-SET-07/08、P-PAY-05、P-TEEN-08、P-AI-03/04 五个幻影 ID；「会员中心/我的钱包/皮肤定时/权限设置/青少年阅读/AI 角色聊天」改为「未定位（R-10）」文字而非给 ID |
| CH-03 完整榜单页缺失 | 接受 | §3 增 `P-MALL-09 完整榜单页`（载体 `BulletActivity`，跨组 031）；P-READER-04 改为动态容器页 |
| CH-05 评论线缺失 | 接受 | §11 增 `P-COMM-01…12`（段评/书评/名场面/短剧评论）；书评/章评不再只凭 strings |
| CH-06 桌面组件 | 接受 | 新增 §22.3（`P-WIDGET-01…18`），并更正「androidx.glance 组件」的错误表述 |
| CH-07 隐藏入口 | 接受 | 新增 §22.2（`P-ENTRY-01…08`），`dragon1967` 落点由「推断」改为「已观察」 |
| CH-08 无状态维度 | 接受 | 新增 §0.2 状态口径 + §24 状态矩阵（8 个优先页） |
| CH-09 口径过宽 | 接受 | §0 改三级 L1/L2/L3，与 page-inventory 一致 |
| CH-10 未成年模式 | 接受 | §19 回填 24 条 `teen_mode*` 文案与规则；删除「未命中/资源名未知」 |
| CH-11 4 Tab 载体冲突 | 部分接受 | §2 标「载体冲突→R-04」，不再写「静态已确认」 |
| CH-12 主跳转链 | 接受 | §5/§6 主链改「卡片 → ReaderActivity 扉页」；`BookDetailActivity` 降级为「未观测入口」 |
| CH-17 首启弹窗资源名 | 接受 | §1 引 `PopDefiner$Pop$age_door_dialog` / `privacy_dialog` + 串池行号 |
| CH-19 首启链 | 接受 | §1 状态改「L3（旧批次 720×1280）+ 411dp 未复现 R-09」 |
| CH-22 数据来源同质 | 接受 | 各模块「数据来源」标 `接口未取证` 或 `有线索`，不再统一写「（推断）」了事 |

## 0. 标记口径（与 `page-inventory.md` v2 完全一致）

| 标记 | 含义 | 判定依据 |
|---|---|---|
| `L3 运行时已观测` | 有画面/落点证据 | `research/runtime/*.xml`、截图、logcat、C 组 design-spec（跨组会注明） |
| `L2 文案已佐证` | 有 aapt2 定名资源/串池文案 | 无画面证据 |
| `L1 Manifest 已声明` | 仅组件声明/类名 | 无文案无画面 |
| `未定位` | 有文案但找不到页面实体 | 需设备补证（R-10 等） |
| `未发现` | 在**已声明检索范围**内无证据 | 范围见 §25 |

### 0.2 功能状态口径（回应 CH-08）

每个功能点按 4 个维度标注：**入口**（有/未定位）、**页面**（L1/L2/L3）、**状态**（默认/加载/空/错误/无网，见 §24）、**交互**（未验证/部分/已验证）。v1 只写了「有页面」，v2 明确「有页面 ≠ 有状态 ≠ 有交互」。

### 0.1 读表须知

「页面：」行给出 `P-xxx 清单名`，**ID 与名称成对出现**（回应 CH-02：v1 只有 ID，且 ID 与语义整体错位）。名称取自 `page-inventory.md` v2，可直接交叉核对。

---

## 1. 启动与首次启动（Onboarding）

页面：P-START-01 启动页、P-START-02 主框架、P-START-03 权限使用说明弹窗页、P-START-04 安全模式页；弹窗：P-POPUP-01 18+ 年龄门弹窗、P-POPUP-02 隐私协议弹窗、P-POPUP-03 兴趣选择半屏弹窗

| 功能点 | 状态 | 证据 |
|---|---|---|
| Launcher 入口（activity-alias → 主框架，主题 `AppTheme.Launcher`） | L2 文案已佐证 | decoded manifest；截图 001→002 |
| 开屏广告与首启弹窗叠加 | L3 运行时已观测（旧批次） | 截图 003/004 背景为开屏广告图；`P-AD-01` |
| 首启弹窗链：系统通知权限 → 18+ 年龄门 → 隐私协议 → 兴趣选择 | L3 运行时已观测（**720×1280 旧批次**）；411dp 未复现 | 截图 002/003/004/006；C 组 411dp 会话未见首启链 → R-09 |
| 18+ 年龄门弹窗 | L2 文案已佐证（资源名已定位） | `PopDefiner$Pop$age_door_dialog`（A 组 smali）+ 串池 String #21621「本服务仅面向年满18岁的用户，请确认您已满18岁」；宿主 Activity 未知 |
| 隐私协议弹窗 | L2 文案已佐证 | `PopDefiner$Pop$privacy_dialog` + 串池「以下是个人信息保护指引：」×6、「《用户服务协议》」、「同意并继续」 |
| 兴趣选择（女生小说/男生小说/短剧影视/经典出版/真人讲书） | L3 运行时已观测 | 截图 006 + `ui-interest.xml`（34 节点；与 ui-home.xml 同内容）；宿主未知（PopDefiner 无 interest 键） |
| 权限使用说明（相机/日历/定位） | L2 文案已佐证 | strings `camera_permission_guidance_title=相机权限使用说明` 等；`P-START-03` |
| 冷启动红包 / 冷启动游戏视频 | L1 Manifest 已声明 | `P-PAY-01`、`P-GAME-09` |

## 2. 主框架与导航

页面：P-START-02 主框架、P-MALL-F1 书城首页（Tab·书城）、P-SERIES-F1 短剧 Tab（载体未定）、P-SHELF-F1 书架 Tab、P-MINE-F1 我的 Tab

| 功能点 | 状态 | 证据 |
|---|---|---|
| 底部 4 Tab（书城/短剧/书架/我的）文案与控件 | L3 运行时已观测 | `ui-home2.xml` `bottom_tab_bookstore/series/bookshelf/mine`；截图 007/008 |
| 4 Tab 的**载体**（单 Activity + Fragment 或短剧独立 Activity） | **冲突，未定论**（R-04） | 同一文档冲突：`design-spec/original/pages/10-navigation-and-state.md` L57（ViewPager 承载，不重建）vs L60（短剧 Tab 是独立 `ShortSeriesActivity`）；`research/runtime/` 无 dumpsys 落盘 → 需 R-04 |
| 书城顶部频道 Tab（推荐/小说/经典/知识/听书/看剧/视频/短篇，可横滑） | L3 运行时已观测 | `ui-home2.xml` `book_mall_tab` 8 个 `tab_text`；截图 008 |
| 侧边抽屉（`MainPageDrawerLayout`/`rl_left_drawer_container`） | L3 运行时已观测（容器存在，内容未展开） | `ui-home2.xml` 节点 id |
| 悬浮入口球（`root_view`/`trigger_layout`/`trigger_view`） | L3 运行时已观测（控件存在，功能未验证） | `ui-home2.xml`；截图 011/034 |
| 二级页统一 Activity 跳转栈 | L2 文案已佐证 | Manifest 243 个自有 Activity |
| 深链接/Deeplink 入口 | L3 运行时已观测（`dragon1967`） | 见 §22.2 `P-ENTRY-01…08` |

## 3. 书城 / 榜单 / 分类

页面：P-MALL-F1 书城首页、P-MALL-09 完整榜单页、P-MALL-01 分类页、P-MALL-02 分类详情、P-MALL-03 分类切换、P-MALL-04 分类切换（KMP）、P-MALL-05 短剧筛选、P-MALL-06 短剧榜单页、P-MALL-07 短剧分发榜单（KMP）、P-MALL-08 分类内搜索（KMP）

| 功能点 | 状态 | 证据 |
|---|---|---|
| 首页信息流（榜单卡 + 「爆款」KMP 双列 + 书荒广场区块 + 悬浮球） | L3 运行时已观测 | `ui-home2.xml`/`ui-rank-swiped.xml`/`ui-010`/`ui-011`；截图 007/008/009/010/011 |
| 榜单模块 Tab（推荐榜/完本榜/巅峰榜/新书榜/漫剧榜，可横滑）+「完整榜单」入口 | L3 运行时已观测 | `ui-home2.xml` `rank_tab_list`、`more_tv`；截图 009/010 |
| **完整榜单页**（标题卡 + 分类 Tab 六项 + 左侧 11 种榜单类型 + 榜单列表） | L3 运行时已观测（跨组） | `P-MALL-09`；截图 031（sha `aa3ba39f…`，`ev_12909650108b0e61e89a4922a7669c7cb8ca357efe76487e00a03daeb2d24db0`）+ `design-spec/original/pages/09-rank-full.md` L4（入口与载体 `BulletActivity`）；**载体原始 dumpsys 未留档 → R-02** |
| 榜单卡内容（名次/书名/热度/「·历史上榜」/评分） | L3 运行时已观测 | `ui-rank-swiped.xml` 文案 |
| 搜索框热词（服务端下发） | L3 运行时已观测 | `ui-home2.xml`；截图 007/008 |
| 「分类」按钮 → 分类页 | L3 运行时已观测（按钮）→ L2（目标页） | `top_right_holder` 文案「分类」；`P-MALL-01` |
| 分类大类筛选 / 组合筛选 | L2 文案已佐证 | strings `category_switch_choose_text=分类筛选`、`category_switch_filter_text=组合筛选`；`P-MALL-03/04` |
| 频道页多套实现（原生/Lynx/FQDC/KMP Feed） | L2 文案已佐证 | Fragment：`NewBookMallFragment`/`LynxBookMallFragment`/`FqdcBookMallFragment`/`StaggeredFeedKmpTabFragment` |

## 4. 搜索

页面：P-SEARCH-01 搜索页、P-SEARCH-02 商城搜索页、P-SEARCH-03 游戏搜索页、P-SEARCH-04 拍立淘/图片搜索页、P-SEARCH-05 番茄AI搜索

| 功能点 | 状态 | 证据 |
|---|---|---|
| 搜索入口页（热词/番茄热搜榜/搜索发现/搜索历史/漫剧榜） | L3 运行时已观测（跨组） | C 组 017/033（`ev_32272c3b…`、`ev_5bb94178…`）+ `ui-017`/`ui-033`；Activity 归属 `P-SEARCH-01` 为推断 |
| 搜索输入联想 | L3 运行时已观测（跨组） | 018（软键盘 0 高度，不可截取键盘态） |
| 搜索结果（Tab 栏 + 混合结果：书籍/漫剧/书评） | L3 运行时已观测（跨组） | 019（`ev_915b1c3d…`） |
| 搜索空态（「没有找到相关书籍」+ 去书城逛逛 + 24小时最热搜） | L3 运行时已观测（跨组） | 020（`ev_9dd37009…`） |
| 商城搜索 / 游戏搜索 / 图片搜索 | L2 文案已佐证 | `P-SEARCH-02/03/04` + `EComSearchFragment`/`GameSearchFragment` |
| AI 对话式搜索 | L2 文案已佐证 | strings `ai_bot_fanqie_name=番茄AI搜索`、`ai_bot_fanqie_input_hint`；`P-SEARCH-05` |

## 5. 书籍/内容详情（v2 重点修正：CH-01 / CH-12）

页面：P-DETAIL-F1 阅读器扉页（= 书籍详情信息页）、P-DETAIL-01 书籍详情页（独立 Activity，入口未观测）、P-DETAIL-02 书末页、P-DETAIL-03 听书详情页、P-DETAIL-04 短剧详情页、P-DETAIL-05 视频合集详情页、P-DETAIL-06 视频推书详情页、P-DETAIL-07 推书详情页（社区）、P-DETAIL-08 图文话题详情页（短剧）、P-DETAIL-09 图文详情页、P-DETAIL-10 作者作品页、P-DETAIL-11 相似书推荐页、P-DETAIL-12 作者公告详情页

| 功能点 | 状态 | 证据 |
|---|---|---|
| **书籍详情信息 = 阅读器扉页**（右上「听书」、书封、书名、作者+关注、三项指标、简介、热门书评、「← 左滑开始阅读」；单屏不滚动） | **L3 运行时已观测** | `research/runtime/book_detail.xml`（mtime 15:10:39，早于 v1 清单；id 链 `reader_view→frame_pager_container→reader_lib_pageview→book_cover_view_pager→book_top_area_container`；`tab_layout` 命中 0；文案含「左滑开始阅读/听书/上一章/下一章/目录/夜间/加入书架」）+ C 组 021/028（`ev_c73a13a9…`/`ev_a5d3012f…`）+ `design-spec/original/pages/07-book-detail.md` L4 |
| 独立「书籍详情 Activity」（`BookDetailActivity`）是否存在真实入口 | **未知（R-01）** | Manifest + `NewDetailFragment` 类存在；但现行版本实测点书直达扉页 → 该 Activity 可能服务旧路径/深链/其他业务线 |
| 「详情/目录/笔记」三 Tab | L3 运行时已观测（跨组） | C 组 024 `ui-024-reader-catalog.xml`（`P-DETAIL-F2`） |
| 书末页 | L2 文案已佐证 | strings `book_end_page=书末页`；`P-DETAIL-02` |
| 找相似书 | L2 文案已佐证 | strings `bookshelf_edit_action_find_similarity=找相似书`；`P-DETAIL-11` |
| 书摘 / 设定集 / 金句 | L2 文案已佐证 | strings `book_digest=书摘`、`book_detail_wiki=设定集` |
| 短剧/听书/合集/推书详情 | L1–L2 | `P-DETAIL-03…12`（各自 Activity 声明；无画面） |

## 6. 阅读器（核心）

页面：P-READER-01 阅读页、P-READER-02 简版阅读页、P-READER-03 未成年模式阅读页、P-READER-04 动态容器页、P-READER-05 弹幕容器页、P-READER-06 我的笔记、P-READER-07 笔记详情页、P-READER-08 划线热评落地页；关联 P-DETAIL-F1/F2、P-COMIC-02 漫画阅读页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 阅读页正文（默认米黄纸/字号 24/章标题/页脚 n/8696） | L3 运行时已观测（跨组） | C 组 022（`ev_248d106a…`）+ `ui-022-reader-page.xml` |
| 阅读菜单（加入书架/下载/评论/更多 + 进度/目录/夜间/设置 + 「听」悬浮钮） | L3 运行时已观测（跨组） | C 组 023（`ev_89539143…`）+ `ui-023-reader-menu.xml` |
| 目录弹层（详情/目录/笔记） | L3 运行时已观测（跨组） | C 组 024 + `ui-024` |
| 阅读设置（亮度/字号/字体/7 底色/翻页/间距） | L3 运行时已观测（跨组） | C 组 025/026 + `ui-025`/`ui-026` |
| 划线热评 / 金句 | L2 文案已佐证 | `P-READER-08`、`reader.menu.hotline`/`goldensaying` |
| 自动阅读（含看视频续时长） | L2 文案已佐证 | strings `auto_read=自动阅读`、`auto_read_inspire_dialog_*` |
| 笔记（划线笔记中心/详情） | L2 文案已佐证 | strings `fanqie_function_note_center_title=我的笔记`；`P-READER-06/07` |
| 弹幕/动态容器（Lynx/AnnieX/Bullet） | L1/L2（用途矩阵未知 → R-03） | `P-READER-04`（已观测承载完整榜单）、`P-READER-05`、`P-CONTAINER-11` |
| 简版阅读器 | L1 Manifest 已声明 | `P-READER-02` |

## 7. 书架与阅读记录

页面：P-SHELF-F1 书架 Tab、P-SHELF-01 书架分组页、P-SHELF-02 书单页、P-SHELF-03 书单详情页、P-SHELF-04 本机导入书籍页、P-SHELF-05 WiFi 传书页、P-SHELF-06 云同步管理页、P-SHELF-07 书架筛选页、P-SHELF-08 最近删除页、P-SHELF-09 连载更新提醒页、P-SHELF-10 我的催更页、P-SHELF-11 阅读历史筛选页、P-SHELF-12 已读完历史页、P-SHELF-13 阅读记录页、P-SHELF-14 视频最近观看落地页、P-SHELF-15 个人主页书架页、P-SHELF-16 下载管理页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 书架 Tab 未登录态（登录条/今日已读/空态/为你推荐） | L3 运行时已观测（跨组） | C 组 014（`ev_fe919eac…`）+ `ui-014-tab-bookshelf.xml` |
| 书架网格/列表/折叠/刷新 | L2 文案已佐证 | strings `bookshelf_fold_text=折叠书架`、`bookshelf_list_style=切换为列表` |
| 书架分组（新建/重命名/解散/移入） | L2 文案已佐证 | strings `bookshelf_group_*`；`P-SHELF-01` |
| 书架筛选 / 最近删除 / 更新提醒 / 催更 | L2 文案已佐证 | strings `bookshelf_filter`、`bs_book_recycle`、`chase_the_updates_notification`、`fanqie_function_my_urge_update_title` |
| 本地书导入 / WiFi 传书 / 云同步 | L2 文案已佐证 | `P-SHELF-04/05/06`；文件打开入口见 `P-ENTRY-07` |
| 下载管理（含听书下载） | L2 文案已佐证 | `P-SHELF-16`、`P-AUDIO-04` |
| 阅读历史 / 已读完 / 历史筛选 | L2 文案已佐证 | `P-SHELF-11/12/13` |

## 8. 听书 / 音频

页面：P-AUDIO-01 听书播放页、P-AUDIO-02 听书视频播放页、P-AUDIO-03 播放设置页、P-AUDIO-04 听书下载管理页、P-AUDIO-05 音频播放器调试页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 听书播放页（播放器 + 目录/详情 Tab） | L2 文案已佐证 | `P-AUDIO-01`；`AudioPlayTabFragmentV2`/`AudioBookDetailFragment`；strings `listen=听书` |
| 播放设置（音色/语速/定时） | L2 文案已佐证 | strings `audio_play_settings=播放设置`；`P-AUDIO-03` |
| 听书时长与权益（每日限时、看视频/签到/饭点/下单攒时长、会员无限听） | L2 文案已佐证 | strings `audio_tts_privilege_unlock_*`（饭点领时长/签到领时长/会员无限听…） |
| 边听边读 / 音频转文字 | L2 文案已佐证 | `AudioTextTabFragment`、`AudioAiReaderFragment` |
| 后台播放/通知（service） | L2 文案已佐证 | `services.txt`：`FMPlayService`、`AudioKeepLockJobService` |

## 9. 短剧 / 短视频 / 短故事

页面：P-SERIES-F1 短剧 Tab（载体未定）、P-SERIES-01 短剧频道页、P-SERIES-02 短剧推荐页、P-SERIES-03 短剧全屏播放页（横屏）、P-SERIES-04 赞过的视频页、P-SERIES-05 短剧创作者主页页、P-SERIES-06 短剧账号隐私设置页、P-SERIES-07 合集详情页（他人）、P-SERIES-08 用户作品页（短剧）、P-SERIES-09 视频录制页、P-SERIES-10 相关视频更多页、P-SERIES-11 短剧续看通知落地页、P-SERIES-12 短剧 TTS Feed 落地页、P-SERIES-13 短剧我的页、P-SERIES-14 小说视频 Feed 页、P-SERIES-15 书城视频 Feed 页、P-SERIES-16 Pugc 主页视频页、P-SERIES-17 短剧列表页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 短剧 Tab 播放态（全屏竖版视频 Feed + 右侧操作栏 + CTA） | L3 运行时已观测（跨组） | C 组 013（`ev_854730b0…`）+ `ui-013-tab-series.xml`；载体冲突见 §2（R-04） |
| 短剧播放页（第 1 集/返回/选集条） | L3 运行时已观测（跨组） | C 组 027（`ev_ff5a9ce4…`）；**与 `P-SERIES-01`/`P-DETAIL-04`/`P-SERIES-03` 的对应关系未定（R-11）** |
| 短剧详情/剧集/追剧 | L2 文案已佐证 | `P-DETAIL-04`；strings `cancel_to_unfollow_short_series=取消追剧` |
| 短剧榜单 / 筛选 / 横屏全屏 | L1–L2 | `P-MALL-06/07`、`P-MALL-05`、`P-SERIES-03` |
| 赞过的短剧 / 作品页 / 合集 | L2 文案已佐证 | strings `sidebar_default_item_digg_video=赞的短剧`、`produce_video=作品`；`P-SERIES-04/07/08` |
| 短故事频道（上拉下一篇） | L2 文案已佐证 | strings `short_story=短故事`、`bottom_hint=上拉查看 下一篇短故事`；`P-UGC-34` |

## 10. 漫画

页面：P-COMIC-01 漫画详情页、P-COMIC-02 漫画阅读页、P-COMIC-03 漫画列表页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 漫画频道/列表 | L1–L2 | `P-COMIC-03`；strings `comic_title=漫画`；`ComicTabFragment` |
| 漫画详情/目录 | L2 文案已佐证 | `P-COMIC-01`；strings `comic_catalog=目录` |
| 漫画阅读（自动阅读/夜间） | L2 文案已佐证 | `P-COMIC-02`；strings `comic_auto_read=自动阅读`、`comic_night=夜间` |
| 漫剧榜 | L3 运行时已观测（Tab 文案） | `ui-rank-swiped.xml` Tab「漫剧榜」；与 008 榜单卡 Tab 一致 |

## 11. 社区 / 评论 / 书荒广场 / 书圈（v2 补评论线：CH-05）

页面：P-UGC-01 书荒广场、P-UGC-02 书圈广场页、P-UGC-03 书圈称号/粉丝团页、P-UGC-04 社区话题页、P-UGC-05 UGC 话题列表页、P-UGC-06 话题详情页、P-UGC-07 话题详情页（新版）、P-UGC-08 话题详情页（KMP）、P-UGC-09 话题评论详情页、P-UGC-10 帖子详情页、P-UGC-11 社区提问详情页、P-UGC-12 章评详情页、P-UGC-13 章评详情页（新版）、P-UGC-14 作者有话说页、P-UGC-15 用户个人主页、P-UGC-16 抖音号个人主页、P-UGC-17 成就详情页、P-UGC-18 成就墙/勋章墙页、P-UGC-19 个人主页全部作品页、P-UGC-20 隐私设置页（社区）、P-UGC-21 编辑资料页（社区）、P-UGC-22 背景图结果页、P-UGC-23 添加好友页、P-UGC-24 扫码加好友页、P-UGC-25 表情管理页、P-UGC-26 AI 文本模板页、P-UGC-27 打赏/充电页、P-UGC-28 打赏动画页、P-UGC-29 运营话题页、P-UGC-30 角色档案页（AI 角色）、P-UGC-31 创作中心页（社区）、P-UGC-32 灵感帖页、P-UGC-33 社区弹窗容器页、P-UGC-34 短故事页、P-UGC-35 故事提问编辑器页；评论模块（自有 `com.dragon.community`）：P-COMM-01 段评详情页、P-COMM-02 书评列表页、P-COMM-03 书评详情页、P-COMM-04 名场面详情页、P-COMM-05 短剧评论列表页、P-COMM-06 短剧评论详情页、P-COMM-07 AI 段评发布页、P-COMM-08 AI 图片生成页、P-COMM-09 社区媒体流页、P-COMM-10 社区视频预览页、P-COMM-11 SaaS 编辑器页、P-COMM-12 社区 Web 页

| 功能点 | 状态 | 证据 |
|---|---|---|
| **段评**（阅读器选段→段评详情/列表） | L2 文案已佐证（页面 L1） | `P-COMM-01`（`CSSParaCommentDetailsActivity`）；串池「段评」值命中 15 行（「发段评」「段评」）；入口实测缺失 → R-05 |
| **书评列表 / 书评详情** | L2 文案已佐证 | `P-COMM-02/03`（`CSSBookCommentListActivity`/`CSSBookCommentDetailsActivity`）；串池「书评」36 行；`book_comment_detail=书评详情` |
| **名场面** | L2 文案已佐证 | `P-COMM-04`（`CSSFamousSceneDetailsActivity`）；串池「名场面」命中（「距离下一个名场面还有%s章」） |
| 短剧评论 | L1 Manifest 已声明 | `P-COMM-05/06` |
| 书荒广场（广场 Feed + 话题聚合） | L3 运行时已观测（区块）+ L2（页面） | 截图 009 区块；strings `topic_square=书荒广场`；`P-UGC-01` |
| 书圈（可发话题/退出） | L2 文案已佐证 | strings `book_forum=书圈`、`book_forum_exit_confirm_title`；`P-UGC-02` |
| 话题/帖子/评论详情 | L2 文案已佐证 | `P-UGC-06/10/09`；strings `post_details=帖子详情`、`comment_detail=评论详情` |
| 章评 | L2 文案已佐证 | strings `chapter_comment=章评`、`chapter_comment_details=章评详情`；`P-UGC-12/13` |
| 个人主页（作品/书架/点赞/成就） | L2 文案已佐证 | `P-UGC-15/17/18/19`；strings `achievement_my_achievements=我的成就` |
| 打赏/充电 | L2 文案已佐证 | `P-UGC-27`；strings `charge_for_author=为作者充电`、`reward_rank_dialog_title=打赏排行月榜` |
| 添加好友/扫码/表情 | L2 文案已佐证 | `P-UGC-23/24/25` |

## 12. 创作 / 发布

页面：P-CREATE-01 发帖编辑器页、P-CREATE-02 话题编辑器页、P-CREATE-03 视频发布页、P-CREATE-04 视频配乐编辑页、P-CREATE-05 书卡选择页（新版）、P-CREATE-06 书摘/引用选择页、P-CREATE-07 视频卡片选择页、P-CREATE-08 图文模板编辑页、P-CREATE-09 融合编辑器页、P-CREATE-10 UGC 融合编辑器页、P-CREATE-11 封面编辑器页、P-CREATE-12 封面模板页、P-CREATE-13 用户作品发布页、P-CREATE-14 作品图片选择页、P-CREATE-15 作品视频选择页、P-CREATE-16 作品视频预览页、P-CREATE-17 草稿箱页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 图文发帖编辑器 | L2 文案已佐证 | `P-CREATE-01`；`UgcPostEditorFragment` |
| 视频拍摄/剪辑/配乐/发布 | L2 文案已佐证 | `P-CREATE-03/04`、`P-SERIES-09` |
| 封面编辑器 + 模板 | L2 文案已佐证 | `P-CREATE-11/12` |
| 书卡/书摘/书单插入 | L2 文案已佐证 | `P-CREATE-05/06`；strings `book_digest=书摘` |
| 草稿箱 | L2 文案已佐证 | strings `draft_box=草稿箱`；`P-CREATE-17` |
| 创作中心（作家） | L2 文案已佐证 | strings `creation_center=创作中心`、`fanqie_function_become_writer_title=成为作家`；`P-MINE-27`、`P-UGC-31` |
| AI 辅助创作（AI 生图/配文/模板） | L2 文案已佐证 | strings `ai_create_image_v3=AI生图`、`add_text_to_aigc_image`；`P-UGC-26`、`P-COMM-07/08` |

## 13. 消息 / IM / 推送

页面：P-MSG-01 群聊/会话详情页、P-MSG-02 创建群聊页、P-MSG-03 聊天室页、P-MSG-04 聊天室（滚动版）页、P-MSG-05 群聊聊天室页、P-MSG-06 引用消息详情页、P-MSG-07 表情详情页、P-MSG-08 邀请粉丝进群页、P-MSG-09 群成员搜索页、P-MSG-10 群管理页、P-MSG-11 管理员设置页、P-MSG-12 添加管理员页、P-MSG-13 移除管理员页、P-MSG-14 群禁言设置页、P-MSG-15 禁言成员搜索页、P-MSG-16 加群条件设置页、P-MSG-17 群公告编辑页、P-MSG-18 群公告展示页、P-MSG-19 入群欢迎语设置页、P-MSG-20 AI 假聊天室页、P-MSG-21 AI 多 Tab 会话页、P-MSG-22 推送（Push SDK）落地容器页、P-MSG-23 我的消息页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 我的消息（消息中心） | L2 文案已佐证 | `P-MSG-23`（`mymessage.MyMessageActivity`，243 中唯一）；strings `mine_message=我的消息` |
| 会话列表 / 聊天室 | L2 文案已佐证 | `P-MSG-01/03/04/05`；strings `chat_list=聊天列表` |
| 群管理（管理员/禁言/公告/欢迎语/入群条件/邀请粉丝） | L2 文案已佐证 | `P-MSG-08…19`；strings `check_publish_announcement` 等 |
| 免打扰 / 提醒 | L2 文案已佐证 | strings `action_message_donot_disturb=消息免打扰` |
| AI 助手会话（红果AI助手） | L2 文案已佐证 | strings `ai_bot_name=红果AI助手`；`P-MSG-20/21` |
| 推送点击落地 | L1 Manifest 已声明 | `P-MSG-22`、`P-ENTRY-08`；落地页未观测（R-07） |
| 推荐补全：活动/福利入口 | L2 文案已佐证 | strings `mine_activity_center_item_icon_title_text=活动中心`、`mine_invite_friend=邀请好友`（未定位独立页） |

## 14. 我的 / 账号 / 登录

页面：P-MINE-F1 我的 Tab、P-MINE-01 登录页（全屏）、P-MINE-02 半屏登录页、P-MINE-03 70% 屏登录页、P-MINE-04 半屏抖音授权绑定页、P-MINE-05 扫码登录确认页、P-MINE-06 账号与安全页、P-MINE-07 头条账号入口页、P-MINE-08 抖音账号入口页、P-MINE-09 绑定手机号页、P-MINE-10/11 换绑手机-验证原/新号码页、P-MINE-12/13 换绑手机（V2）、P-MINE-14 手机区号选择页、P-MINE-15 编辑个人资料页、P-MINE-16 单项资料修改页、P-MINE-17 更换个人背景图页、P-MINE-18 兴趣偏好页、P-MINE-19 我的点赞页、P-MINE-20 我的点赞（KMP）、P-MINE-21 空间清理页、P-MINE-22 关于番茄页、P-MINE-23 关于红果页、P-MINE-24 权限设置页、P-MINE-25 界面缩放选择页、P-MINE-26 大字号缩放预览页、P-MINE-27 创作中心页、P-MINE-28 创作中心扫码授权页、P-MINE-29 账号申诉页、P-MINE-30 红果入口页、P-MINE-31 抖音同步页（KMP）、P-MINE-32 皮肤定时切换页、P-MINE-33 抖音授权回调入口页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 我的 Tab 未登录态（头部/功能宫格/追漫卡/推荐 Feed） | L3 运行时已观测（跨组） | C 组 015/016/034（`ev_c06908d2…`）+ `ui-015/016/034` |
| 我的功能入口（`fanqie_function_*_title` 全系列 + `sidebar_default_item_*`） | L2 文案已佐证 | 见 `page-inventory` §0/§7；入口→页面绑定为推断 |
| 登录（手机号/抖音/头条/微信；全屏与半屏多套） | L2 文案已佐证 | `P-MINE-01/02/03`、`P-PAY-03`；strings `login=登录` |
| 账号与安全 / 绑定手机 / 换绑（V1+V2）/ 区号 | L2 文案已佐证 | `P-MINE-06`…`P-MINE-14`；strings `mine_account_and_safe=账号与安全` |
| 兴趣偏好 | L3 运行时已观测（组件）/ L2（页面） | `P-MINE-18`；截图 006 同款组件（`tv_title`/`recycler_view`/`iv_genre_name`/`btn_confirm`） |
| 我的点赞 / 赞过的视频 / 赞过的短剧 | L2 文案已佐证 | `P-MINE-19/20`、`P-SERIES-04`；strings `fanqie_function_mine_like_title`、`fanqie_function_video_like_title` |
| 金币/钱包/提现/签到 | L2 文案已佐证（页面未定位） | strings `gold_coin=金币`、`mine_withdraw=提现`、`fanqie_function_wallet_title=我的钱包` → **未定位独立 Activity（R-10）** |
| 会员中心 | L2 文案已佐证（页面未定位） | strings `fanqie_function_vip_center_title=会员中心` → **未定位（R-10）**（v1 用幻影 ID P-PAY-05，已删） |
| 皮肤定时 / 权限设置 / 界面缩放 / 大字号 | L1–L2 | `P-MINE-24/25/26/32`（v1 在 §15 用了幻影 P-SET-07/08，已改为真实 ID） |
| 关于番茄/红果 / 空间清理 / 账号申诉 / 反馈与帮助 / 番茄指南 | L1–L2 | `P-MINE-21/22/23/29`；strings `fanqie_function_feedback_title`、`fanqie_function_user_guide_title`（后者未定位页） |

## 15. 设置

页面：P-SET-01 设置页（原生）、P-SET-02 设置页（KMP）、P-SET-03 设置根页（KMP）、P-SET-04 默认倍速设置页、P-SET-05 推送通知设置页、P-SET-06 应用内推送页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 设置主页（原生 + KMP 根页多套实现） | L2 文案已佐证 | `P-SET-01/02/03`；strings `setting=设置` |
| 通知/推送设置、应用内推送 | L2 文案已佐证 | `P-SET-05/06` |
| 默认播放倍速、皮肤定时 | L2 文案已佐证 | `P-SET-04`、`P-MINE-32`；strings `before_lock_speed_tips=上滑锁定倍速` |
| 阅读偏好 / 阅读设置 | L2 文案已佐证 | strings `reading_preferences=阅读偏好`、`reader_settings=阅读设置`（页面未定位） |

## 16. 会员 / 福利 / 支付

页面：P-PAY-01 冷启动红包页、P-PAY-02 微信支付回调页、P-PAY-03 微信登录/分享回调页、P-PAY-04 云联支付结果页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 支付回调（微信/云联/抖音） | L1 Manifest 已声明 | `P-PAY-02/03/04`；第三方 `com.android.ttcjpaysdk` 79 个 Activity |
| 会员权益（免广告/无限听/无限自动阅读） | L2 文案已佐证 | strings `buy_vip_tip=成为会员无广告畅读`、`audio_tts_privilege_unlock_open_vip=开通会员不限时畅听` |
| 免广告时长（兑换/看视频解锁） | L2 文案已佐证 | strings `cash_exchange_adfree_*`、`banner_no_ad_title` |
| 金币体系（签到/开宝箱/饭点/活动） | L2 文案已佐证 | strings `kmp_audio_inspire_sign=签到`、`audio_tts_open_box_2_get_time=开宝箱领时长` |
| 会员中心页面 | **未定位（R-10）** | 只有 `fanqie_function_vip_center_title=会员中心` 文案（v1 幻影 ID 已删） |

## 17. 商城 / 电商 / 直播

页面：P-EC-01 商城页、P-EC-02 电商中心页、P-EC-03 直播页（轻量）、P-EC-04 直播 WebView 页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 商城页（含订单/优惠券入口） | L2 文案已佐证 | `P-EC-01`；strings `shopping_mall=商城`、`fanqie_function_my_order_title=我的订单` |
| 电商动态页（Lynx/FQDC） | L2 文案已佐证 | `P-EC-02`、`P-CONTAINER-03/04`；strings `POLARIS_LYNX_SHOPPING_URL`（`sslocal://webcast_lynxview?...`） |
| 直播 / 直播 Web | L1–L2 | `P-EC-03/04`；strings `live=直播` |
| 购物车 | **未发现** | 资源检索「购物车」0 命中（可能由 H5 承载） |

## 18. 游戏中心 / 小游戏

页面：P-GAME-01 游戏中心页、P-GAME-02 游戏中心启动页（LAUNCHER）、P-GAME-03 游戏中心快捷方式引导配置页、P-GAME-04 游戏视频页、P-GAME-05 小游戏详情页、P-GAME-06 互动游戏页（无分页）、P-GAME-07 互动游戏调试页、P-GAME-08 小游戏快捷方式页、P-GAME-09 冷启动游戏视频页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 游戏中心（独立 LAUNCHER 图标 + 启动页） | L1 Manifest 已声明 | `P-GAME-02`（category LAUNCHER，`Theme.GameCenterLauncher`）；strings `game_center=游戏中心` |
| 小游戏容器 | L2 文案已佐证 | `P-GAME-05`；第三方 `com.minigame.*` 59+ Activity |
| 互动游戏 / 游戏视频 | L1–L2 | `P-GAME-04/06` |

## 19. 未成年模式（v2 重写：CH-10）

页面：P-TEEN-01 未成年模式主页面、P-TEEN-02 未成年模式开启页、P-TEEN-03 未成年模式验证页、P-TEEN-04 未成年模式密码设置页、P-TEEN-05 未成年模式密码确认页、P-TEEN-06 未成年模式开启成功页、P-TEEN-07 未成年模式重置/找回页；关联 P-READER-03 未成年模式阅读页

> **更正**：v1 写「资源名未知」是检索词选错——App 内用词是「**未成年模式**」（不是「青少年模式」）。全量串池（`aapt2-strings.txt`）「未成年模式」命中 **17** 次；`aapt2-resources.txt` 中 `string/teen_mode*` **24** 条（reviewer 统计 21 条 `string/teen_mode` 前缀，本次按 `teen_mode*`+`teen_children*` 计 24）。

| 功能点 | 状态 | 资源与文案证据（`aapt2-resources.txt`，UTF-16LE 解码） |
|---|---|---|
| 模式名称与入口 | L2 文案已佐证 | `string/teen_mode=未成年模式`、`string/teen_mode_channel=未成年模式`、`string/teen_mode_go_bookmall=去书城` |
| **产品规则（核心）** | L2 文案已佐证 | `string/teen_mode_content`：「在未成年模式中，我们精选了一批适合未成年阅读的内容呈现在首页。但此模式下**无法进行领取金币、提现、开通会员等操作**，且**晚上22时至次日6时，无法使用APP**，需由监护人输入密码，才能使用。」 |
| 夜间宵禁 | L2 文案已佐证 | `string/teen_mode_curfew_lock_in_one_min=夜间请注意休息，1分钟后将锁定`、`string/teen_mode_unlock_when_curfew=夜间后将自动锁定，解锁后可继续阅读` |
| 使用时长上限 | L2 文案已佐证 | `string/teen_mode_timeout_lock_in_one_min=今日已达使用时长上限，1分钟后将锁定`、`string/teen_mode_unlock_when_timeout`。**具体时长数值未见于 `teen_mode*` 文案 → 未知**（reviewer 提「默认 1 小时」在本次检索范围内无直接字符串证据） |
| 独立四位密码 | L2 文案已佐证 | `string/teen_mode_usage_content`：「开启未成年模式，需要先设置独立四位密码…如果忘记密码，可选择申诉重置」；`string/teen_mode_pw_content`、`string/teen_agreement_guide=请先勾选同意后再开启` |
| 功能禁用提示 | L2 文案已佐证 | `string/teen_mode_feature_not_available=当前处于未成年模式，无法使用该功能` |
| 关闭/验证 | L2 文案已佐证 | 串池：「已开启未成年模式」「关闭未成年模式」「确认密码后即可关闭未成年模式」 |
| 密码重置流程（申诉） | L2 文案已佐证 | `teen_mode_reset_title=未成年模式重置密码流程`、`teen_mode_reset_content1/2`（需手持身份证照片）、`teen_mode_reset_password` |
| 儿童信息保护 | L2 文案已佐证 | `string/teen_children_protect_guide=儿童个人信息保护指引`、`string/teen_read_and_open_hint=已阅读并同意 儿童个人信息保护指引` |
| 模式下的阅读页 | L1 Manifest 已声明 | `P-READER-03`、`P-TEEN-01` |
| 开关实测 | **待设备（R-10 相邻项）** | 未做；入口可能在「设置 → 未成年模式」 |

## 20. 广告

页面：P-AD-01 开屏广告页、P-AD-02/03 广告落地页（新旧）、P-AD-04/05 广告表单弹窗页（新旧）、P-AD-06 广告下载管理页、P-AD-07 普通广告落地页、P-AD-08 激励视频/广告浏览器页、P-AD-09/10/11 沉浸式广告页（含 NA/Web）

| 功能点 | 状态 | 证据 |
|---|---|---|
| 开屏广告 | L3 运行时已观测 | `P-AD-01`；截图 003/004 背景 |
| 激励视频（免广告/听书时长） | L2 文案已佐证 | strings `chapter_middle_inspires_entrance=看视频免%1d分钟广告`、`audio_tts_inspire_*` |
| 落地页 / 表单 / 沉浸式 | L1 Manifest 已声明 | `P-AD-02…11` |

## 21. AI

页面：P-AI-01 AI 平行世界页、P-AI-02 AI 平行世界视频预览页；关联 P-SEARCH-05 番茄AI搜索、P-MSG-20/21 AI 会话、P-COMM-07/08 AI 段评与生图、P-UGC-30 角色档案

| 功能点 | 状态 | 证据 |
|---|---|---|
| AI 平行世界（视频/图片生成） | L1 Manifest 已声明 | `P-AI-01/02` |
| AI 生图 / 生视频 / 配文 / 造梦 | L2 文案已佐证 | strings `ai_create_image_v3=AI生图`、`ai_create_dream=AI造梦`、`aigc_video=视频` |
| AI 搜索 | L2 文案已佐证 | strings `ai_bot_fanqie_name=番茄AI搜索`；`P-SEARCH-05` |
| AI 角色聊天 | L1–L2 | `P-MSG-20/21`、`P-UGC-30`（v1 幻影 P-AI-04 已删） |

## 22. 容器 / 隐藏入口 / 桌面组件

### 22.1 动态化容器与 WebView
页面：P-CONTAINER-01 内置 WebView 页、P-CONTAINER-02 外部浏览器 WebView 页、P-CONTAINER-03 FQDC 动态化页面容器、P-CONTAINER-04 FQDC 多 Tab 页面容器、P-CONTAINER-05 KMP 通用容器页、P-CONTAINER-06 Polaris 多 Tab 活动页、P-CONTAINER-07 Polaris 二楼页、P-CONTAINER-08 Polaris 设置页、P-CONTAINER-09 快捷方式入口页、P-CONTAINER-10 底部弹窗容器页、P-CONTAINER-11 AnnieX 动态容器页、P-CONTAINER-12 KMP 播放器 Demo 页

| 功能点 | 状态 | 证据 |
|---|---|---|
| 内置 WebView（分享/回调桥） | L2 文案已佐证 | `P-CONTAINER-01/02`、`WebFragment` |
| FQDC/Polaris/Lynx 动态页（多 Tab/二楼/运营） | L2 文案已佐证 | `P-CONTAINER-03/04/06/07/08`；strings `sslocal://polaris/lynx?...`、`sslocal://lynxview?sur=...` |
| 内部 `sslocal://` 路由表 | **未取得** | 只在资源中见 URL 模板；路由实现未反编译（JADX 内存失败 + 混淆） |

### 22.2 隐藏入口（回应 CH-07）
页面：P-ENTRY-01 短链入口 zlink.fqnovel.com、P-ENTRY-02 分享短链入口 reading.snssdk.com/z/、P-ENTRY-03 短链入口 fqnovel.ugurl.cn、P-ENTRY-04 任意 http(s) 链接入口（BROWSABLE 全匹配）、P-ENTRY-05 AppLink 总入口 dragon1967://、P-ENTRY-06 桌面快捷方式入口 dragon1967shortcut、P-ENTRY-07 文件打开入口（text/plain、epub、mobi）、P-ENTRY-08 推送点击入口

| 功能点 | 状态 | 证据 |
|---|---|---|
| 三条短链 + 任意 http(s) → `push.AppSdkActivity` | L2 文案已佐证（Manifest 声明） | decoded manifest intent-filter；落地页未观测 → R-07 |
| `dragon1967://` → `MainFragmentActivity` | **L3 运行时已观测** | `research/runtime/logcat-snapshot1.txt` L3484：`START u0 {dat=dragon1967://main/... cmp=.../com.dragon.read.pages.main.MainFragmentActivity}`（15:05:35，早于 v1 清单） |
| `dragon1967shortcut` → `polaris.shortcut.ShortcutActivity` | L2 文案已佐证 | decoded manifest |
| 文件打开（TXT/EPUB/MOBI）→ 本地书导入 | L2 文案已佐证/落地未观测 | `P-ENTRY-07`；关联 `P-SHELF-04` 本机导入书籍页 |
| 推送点击 → PushActivity / PushActionButtonActivity | L2 文案已佐证 | `P-ENTRY-08`、`P-MSG-22` |

### 22.3 桌面小组件（AppWidget，回应 CH-06）
页面：P-WIDGET-01 红包组件、P-WIDGET-02 红包样式组件、P-WIDGET-03 红包样式组件（隔离进程）、P-WIDGET-04 福利组件、P-WIDGET-05 福利任务组件、P-WIDGET-06 订单组件、P-WIDGET-07 榜单组件（番茄榜单）、P-WIDGET-08 多题材小说推荐组件、P-WIDGET-09 多题材最近阅读组件、P-WIDGET-10 多题材最近阅读组件（隔离进程）、P-WIDGET-11 热书组件、P-WIDGET-12 金句组件、P-WIDGET-13 金句发布组件、P-WIDGET-14 书架组件、P-WIDGET-15 书入口组件、P-WIDGET-16 最近观看短剧组件、P-WIDGET-17 搜索组件、P-WIDGET-18 4×2 推荐组件

| 功能点 | 状态 | 证据 |
|---|---|---|
| 19 个自家 AppWidget 组件（18 provider + 1 系统广播 Receiver），14 个声明 `appwidget.provider` | L2 文案已佐证 | `manifest.structured.json`（`_q1-recheck.mjs` 段 F：`com.dragon.read.appwidget.*`=19，含 provider meta-data=14） |
| 组件文案（红包/福利/订单/榜单/书架/热书/金句/短剧/搜索/多题材/4×2） | L2 文案已佐证 | `app_widget_*` 87 条字符串（如 `app_widget_god_book_name=番茄榜单`、`app_widget_bookshelf_name=一键追更，更方便`、`app_widget_search_name=随时搜索，一键直达`） |
| 加桌引导 / 添加结果 | L2 文案已佐证 | strings `app_widget_guide_btn_text=立即去桌面添加`、`app_widget_pin_success_hint_v2=组件已成功添加至桌面`；PopDefiner 键 `app_widget_guide_dialog` |
| 运行时加组件动作 | L3 运行时已观测（动作级） | `logcat-snapshot1.txt` L5811（15:07:15）`CONFIRM_PIN_APPWIDGET` |
| 组件点击落点 | **未知（R-06）** | 未实测；每个组件的跳转参数未取证 |
| 更正 v1 表述 | — | v1 把自家组件写成「`androidx.glance.appwidget.*` Activity/Receiver」——那是**库 trampoline**，不是产品 widget；实际 provider 类全在 `com.dragon.read.appwidget.*` |

## 23. 未解决项（与 page-inventory「无法验证清单」一致）

1. 状态维度（加载/空/错误/无网）只有搜索空态、书架未登录、我的未登录有证据 → 见 §24。
2. `BookDetailActivity` 入口未知（R-01）；`BulletActivity` 归属为跨组推断（R-02/R-03）。
3. 4 Tab 载体冲突（R-04）；短剧播放页与 `P-SERIES-01/03` 对应关系未定（R-11）。
4. 段评/书评入口未实测（R-05）；桌面组件落点未实测（R-06）；深链/文件/通知落地未实测（R-07）。
5. 未定位页面：会员中心、我的钱包、反馈与帮助、番茄指南、我的预约、看过的人、阅读偏好页（R-10）。
6. `teen_mode` 使用时长上限的具体数值未知（文案只说「今日已达使用时长上限」）。

## 24. 状态矩阵（8 个优先页；回应 CH-08）

| 页面 | 默认 | 加载中 | 空 | 错误 | 无网 | 证据 |
|---|---|---|---|---|---|---|
| P-MALL-F1 书城首页 | 已观测（010/011） | 未观测 | 未观测 | 未观测 | 未观测 | C 组 010/011 |
| P-SEARCH-01 搜索页 | 已观测（017/019） | 未观测 | **已观测**（020「没有找到相关书籍」） | 未观测 | 未观测 | C 组 017/019/020 |
| P-SHELF-F1 书架 Tab | 未登录态已观测（014） | 未观测 | **未登录空态已观测**（014） | 未观测 | 未观测 | C 组 014 |
| P-MINE-F1 我的 Tab | 未登录态已观测（015/016/034） | 未观测 | 未观测 | 未观测 | 未观测 | C 组 015/016/034 |
| P-MALL-09 完整榜单页 | 已观测（031） | 未观测 | 未观测 | 未观测 | 未观测 | C 组 031 |
| P-DETAIL-F1 阅读器扉页 | 已观测（021/028） | 未观测 | 未观测 | 未观测 | 未观测 | book_detail.xml / 021 / 028 |
| P-READER-01 阅读页 | 已观测（022/023） | 未观测 | 未观测 | 未观测 | 未观测 | C 组 022/023 |
| P-MSG-23 我的消息页 | 未观测 | 未观测 | 未观测 | 未观测 | 未观测 | 无证据 |

> 空白即缺口。R-08 负责系统性补齐 5 态；本表只登记已有证据，不推断。

## 25. 检索范围与 `未发现` 的边界

- 已检索：655 Activity 全清单 + 12 个 `com.dragon.community.*`；decoded manifest；`aapt2 dump resources`（11.6 万行）与 `aapt2 dump strings`（28378 条）；REA `search-android-classes "Fragment"`（890 命中/452 自有 Fragment）；`research/runtime/` 67 个 UI dump + logcat；PopDefiner 164 键；`app_widget_*` 87 条。
- 未检索：DEX 方法体（除 A 组已解码的 smali 目录）；接口/URL 清单（只有资源内 URL 模板）；Lynx/H5 页面内部；服务端配置与 AB。
- 因此 `未发现`（如购物车）**只表示上述范围内无证据**。
