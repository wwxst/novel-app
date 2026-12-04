# Q1 产品研究独立质疑报告（B 组：页面清单 / 功能地图 / 路由骨架）

- **任务**：task-7 P6-Q1 产品研究独立质疑（对抗性审查，不参与研究、不替研究组辩护）
- **负责人**：challenger-product（独立审查，不属于研究组）
- **时间**：2026-11-23 15:44–16:10（+08:00）
- **审查对象**（只读，未做任何修改）：
  - `research/page-inventory/page-inventory.md`（244 行页面，sha256 `D4139334193FFB60…`，mtime 15:20:35）
  - `research/page-inventory/screenshot-index.md`（sha256 `BC7F98C244F52295…`）
  - `research/product-map/feature-map.md`（sha256 `A86C126EB85CCE00…`，mtime 15:19:25）
  - `research/product-map/navigation-skeleton.md`（sha256 `E3DFCC3B97CCE131…`，mtime 15:20:12）
  - `research/apk-analysis/components-routing.md`（sha256 `826E21A6700A11CC…`，mtime 15:28:39，A 组）
  - 交叉证据：`research/screenshots/index.md`、`design-spec/original/pages/*`、`research/runtime/*`、`research/apk-analysis/manifest.structured.json`、`research/page-inventory/_decoded/*`
- **复核方法**：只读脚本 `issues/_q1-recheck.mjs`（`node issues/_q1-recheck.mjs`，Node v24.20.0）逐段输出 A–I 统计；抽样固定 **seed=42**（名单见 §0.2）；未驱动模拟器（设备归阅读器组），所有设备类补证动作移交主控（见 `issues/Q1-regression-checklist.md`）。
- **覆盖边界**：只审"静态研究结论是否站得住 + 与已存在的运行时证据是否一致"。**不审**视觉数值、阅读器排版（属 Q3/阅读器组）；不审实现代码；未做真机验证，凡需设备才能定论的均标「需补证」，不以"我觉得"下结论。
- **未解决项**：3 条无法由我独立判定（见 §7）。

---

## 0. 复核方式与可复现性

### 0.1 脚本与输出段

`issues/_q1-recheck.mjs` 只读，输出 9 段：

| 段 | 内容 |
|---|---|
| A | 243 个自有 Activity 与 244 行的覆盖核对（集合差） |
| B | 证据/状态质量统计（含运行时证据行数、模板复用、状态关键词、Manifest 直证却标待验证） |
| C | feature-map「页面：」行 160 个 P-ID 与清单逐一对齐 |
| D | 隐藏入口关键词覆盖（三条 host / dragon1967 / text-plain / epub / AppWidget / 快捷方式） |
| E | seed=42 抽样 25 个自有 Activity |
| F | manifest.structured.json 事实（intent-filter 数、exported 数、AppWidget 组件、com.dragon.community） |
| G | 运行时证据时序与一致性（文件 mtime、logcat 深链/小组件行、ui-home≡ui-interest） |
| H | 青少年模式字符串（按 UTF-16LE 正确解码 aapt2 产物） |
| I | 弹窗规模（PopDefiner Pop 键数量） |

### 0.2 seed=42 抽样名单（脚本段 E 原样输出，25/25 全部收录）

1. `pages.preview.PreviewImageActivity` → P-PREVIEW-01（待动态验证｜"Activity 命名 pages.preview"）
2. `hybrid.webview.WebViewActivity` → P-CONTAINER-01
3. `social.ugc.topic.TopicDetailActivity` → P-UGC-06
4. `polaris.shortcut.ShortcutActivity` → P-CONTAINER-09（Manifest 直证却标待动态验证，见 CH-09）
5. `social.addfriend.AddFriendScanActivity` → P-UGC-24（静态已确认）
6. `plugin.live.web.OpenLiveWebViewActivity` → P-EC-04
7. `component.works.impl.publish.UserWorksPublishActivity` → P-CREATE-13
8. `component.biz.impl.bookshelf.urgemanage.UrgeUpdateManageActivity` → P-SHELF-10（静态已确认）
9. `biz.search.aisearch.impl.activity.AIBotActivity` → P-SEARCH-05（静态已确认）
10. `component.biz.impl.mine.HalfScreenBindDouyinActivity` → P-MINE-04（静态已确认）
11. `component.biz.impl.mine.mymessage.MyMessageActivity` → P-MSG-23（**证据含不存在的类，CH-14**）
12. `wxapi.WXPayEntryActivity` → P-PAY-02
13. `reader.bookmark.hotline.HotLineLandingActivity` → P-READER-08
14. `plugin.im.conversationdetail.activity.RemoveManagerActivity` → P-MSG-13
15. `component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity` → P-MINE-08
16. `component.biz.impl.mine.about.HongguoAboutActivity` → P-MINE-23
17. `component.biz.impl.bookshelf.bookgroup.BookGroupActivity` → P-SHELF-01（静态已确认）
18. `social.ugc.covertemplate.CoverTemplateActivity` → P-CREATE-12
19. `social.profile.douyin.DouyinProfileActivity` → P-UGC-16
20. `social.profile.ProfileActivity` → P-UGC-15（静态已确认）
21. `component.shortvideo.impl.profile.collectionfolder.GuestCollectionFolderDetailActivity` → P-SERIES-07
22. `component.biz.impl.mine.login.SeventyPercentScreenLoginActivity` → P-MINE-03
23. `social.profile.AchievementDetailActivity` → P-UGC-17（静态已确认）
24. `app.SafeModeActivity` → P-START-04
25. `social.comment.chapter.ChapterCommentDetailsActivity` → P-UGC-12（静态已确认）

> 注：任务书写的是 `inventory/activities.txt`，实际文件名是 `inventory/activitys.txt`（655 行）与 `activity-aliass.txt`；本报告按实际文件核对，建议归档时改名（P3，不计入问题数）。

### 0.3 任务书 6 项必须质疑项 → 判定（逐项留痕）

| # | 质疑项 | 判定 | 对应问题 |
|---|---|---|---|
| 1 | 页面遗漏（seed=42 抽 25 个 Activity 核对收录/分类/入口） | **收录 25/25 通过**；分类 24/25 合理；1 处名称+证据错误；但"Activity 全覆盖≠页面全覆盖" | CH-14、CH-04、CH-05、CH-06 |
| 2 | 隐藏入口（三条深链 host / 通知 / 桌面 shortcut / AppWidget / 文件打开 / Push） | **不通过**：shortcut 有覆盖；三条 host、text/plain·epub·mobi、通知、AppWidget 均未进页面清单；实测深链落点未采纳 | CH-06、CH-07 |
| 3 | 二级页面与弹窗（榜单完整页/书荒广场/评论/下载管理/消息中心/设置二级页/登录/会员支付/听书/短剧播放/AI 搜索） | **部分不通过**：书荒广场✓、下载管理✓、登录✓、听书✓、AI 搜索✓；**榜单完整页✗、评论（段评/书评/名场面）✗、会员中心✗、消息中心△、设置二级页△、短剧播放页面身份△**；弹窗体系整体缺 | CH-03、CH-05、CH-13、CH-17 |
| 4 | 异常状态（加载/空/错误）是否有证据 | **不通过**：0 行涉及状态，且清单无状态列（不是"填充无证据"，是结构缺失） | CH-08 |
| 5 | 经验冒充事实（"点击进入…"类无证据断言） | **部分不通过**：多数推断已标"推断"，但主跳转链"首页→详情→阅读器"被写成骨架且已被同项目实测否定；"单 Activity + 4 Tab"把运行时行为标成"静态已确认" | CH-12、CH-11、CH-09 |
| 6 | 交互盲区（声称已研究但无 UI dump/截图） | **不通过**：84 行"静态已确认"中仅 5 行有运行时证据；155 行证据只有"Activity 命名" | CH-09、CH-18 |

---

## 1. 总体判定

**结论：Activity 级覆盖是可靠的（243/243、0 遗漏、0 编造 Evidence ID），但把它当作「产品页面全集」不成立。** 244 行里只有 5 行带运行时证据；一级页面（书城首页/书架/我的）、核心二级页（完整榜单）、整个评论区（段评/书评/名场面）、桌面组件、弹窗体系都在清单之外或被错分；功能地图与清单之间的页面 ID 已整体错位，下游按 ID 追溯会拿错页面。

| 级别 | 数量 | 含义 |
|---|---|---|
| P0 阻断 | 3 | 会让 task-6 架构/实现组按错误页面模型开工 |
| P1 严重 | 10 | 覆盖缺口或状态过度声称，必须补证后才可当验收基线 |
| P2 一般 | 6 | 事实错误/口径不一/可低成本修正 |
| P3 建议 | 3 | 组织与措辞 |
| **合计** | **22** | 全部「待回应」 |

**通过项（不质疑，避免只挑错）：**
1. **Activity 覆盖机械核对通过**：243 个 `com.dragon.read.*` Activity 与表中 244 行 1:1，无遗漏、无重复、无非自有 Activity 混入（脚本段 A；B 组自带的 `_decoded/check-coverage.mjs`/`check-fake.mjs` 也做了同样的校验）。
2. **组件计数与导出面正确**：655 activity + 1 alias、26 个 exported（25 activity + 1 alias）、9 个带 intent-filter 的 Activity、launcher alias→`MainFragmentActivity`，与 `manifest.structured.json` 一致（脚本段 F）。
3. **Evidence ID 无伪造**：抽查 B/A 组引用的 `ev_b56c6f80…`、`ev_8c2b7536…`、`ev_ef1fdedd…`、`ev_85c439ca…`、`ev_e955daf8…`、`ev_c440ab95…` 均能在 `research/apk-analysis/*.json` 中定位；C 组 `ev_8d2f19de…`、`ev_129096501…` 可在 `research/runtime/captures.jsonl` 定位。
4. **自我披露质量高**：分辨率基线冲突（screenshot-index §0）、软键盘 0 高度、005/007 底部 Tab 文案差异、`ui-home.xml` 命名歧义、`RouterKey` 检索因内存失败等，都主动写明且给命令，符合规范 §0 的"未知"要求。
5. **导航骨架的未知声明没有编造**：完整榜单目标、会员中心/钱包/反馈落地页、Intent extra、`sslocal://` 路由表均显式标未知。

---

## 2. P0 阻断问题

### CH-01 [P0] 书籍详情页的页面身份与载体写错，且 B 组自己手里已有反证 UI dump 未使用

- **涉及**：`research/page-inventory/page-inventory.md` L78（P-DETAIL-01）、L488（无法验证清单第 1 条）；`research/product-map/feature-map.md` L79；`research/product-map/navigation-skeleton.md` L100、L166。
- **清单原文**：P-DETAIL-01「书籍详情页」`com.dragon.read.reader.detail.BookDetailActivity`｜入口"书城任意书籍卡片/书架书目"｜结构"详情页 Fragment（NewDetailFragment 系）内嵌多个 Tab + 底栏按钮"｜静态已确认。feature-map L79「书籍详情页（详情/目录/书评多 Tab + 加入书架/开始阅读）静态已确认」。
- **证据（反证，全部先于/独立于清单）**：
  - `research/runtime/book_detail.xml`（mtime **15:10:39**，早于 page-inventory 15:20:35）根节点链为 `reader_view → frame_pager_container → frame_pager → reader_lib_pageview → book_cover_view_pager → book_top_area_container/layout_book_cover/layout_book_name/ll_author_area`，文案含「左滑开始阅读」「听书」「上一章/下一章/目录/夜间」；`tab_layout`／`book_detail_tab` 命中 0。
  - `design-spec/original/pages/07-book-detail.md` L4：「**本 App 没有独立的书籍详情 Activity**，详情信息就是阅读器的第一页，左滑进入第 1 章」；`10-navigation-and-state.md` L13 同。
  - `research/screenshots/index.md` L28（021-reader-coverpage）、L35（028-detail-top：「书籍详情页…= 阅读器扉页，单屏不滚动」）。
- **质疑理由**：① 详情页是首页/搜索/榜单的第一落地页，B 组模型（独立 Activity + 多 Tab + "加入书架/开始阅读"按钮）会让 app-shell 与 reader 的模块边界划错，并实现原版不存在的按钮与 Tab；② 结构与"开始阅读"入口两项都与同项目运行时证据冲突，却在清单里是"静态已确认"；③ 该 dump 本在 B 组自述证据范围（feature-map L6 列了 `research/runtime/ui-*.xml`）内，却被 L488「只有 4 份 UI dump」排除在外——不是证据不足，是已有证据未采纳。
- **需要补证**：R-01（用 `am start`+logcat 对 5 类入口各点一本书，确认 `BookDetailActivity` 是否存在真实入口，还是只在旧/其他业务线使用）。
- **状态**：待回应

### CH-02 [P0] 功能地图的页面 ID 与页面清单已整体错位：160 个引用中 77 处名称不符（约 69 处为实质错位）、6 处清单中不存在

- **涉及**：`research/product-map/feature-map.md` L46/L75/L89/L106/L137/L164/L182/L196/L210/L229/L242/L265/L276/L285/L295，对照 `research/page-inventory/page-inventory.md`。
- **证据**：脚本段 C。典型（`feature-map` 标签 → 清单真实页面）：
  - L46 `P-MALL-03「分类详情」` → 清单 `P-MALL-03 = 分类切换页（大类筛选）`；`P-MALL-06「短剧筛选」` → 清单 `短剧榜单页`
  - L75 `P-DETAIL-03「漫画详情」` → 清单 `听书详情页`；`P-DETAIL-08「作者作品页」` → 清单 `图文话题详情页（短剧）`
  - L89 `P-READER-05「漫画阅读」` → 清单 `弹幕容器页（透明）`
  - L106 `P-SHELF-01「书架 Tab」` → 清单 `书架分组页`；`P-SHELF-14「下载管理」` → 清单 `视频最近观看落地页`
  - L164 `P-UGC-09「章评详情」` → 清单 `话题评论详情页`；`P-UGC-10「书评详情」` → 清单 `帖子详情页`
  - L210 `P-MINE-01「我的页」` → 清单 `登录页（全屏）`（整段 MINE 引用错位 ≥2 位）
  - L229 `P-SET-07/P-SET-08`、L242 `P-PAY-05`、L276 `P-TEEN-08`、L295 `P-AI-03/P-AI-04`：**清单中不存在**（幻影 ID）
- **质疑理由**：feature-map 是"功能点→页面"的唯一索引。ID 语义整体错位意味着任何按 ID 追溯的下游动作（task-6 模块拆分、验收清单、回归）都会落到错误页面；6 个幻影 ID 还把"未定位"包装成"已有页面"（会员中心/皮肤定时/权限设置/青少年阅读/AI 搜索/AI 聊天），掩盖真实缺口。这是可机械复现的硬错误，不是措辞差异。
  - **扣除措辞差异后的更严口径**：77 处里有 8 处只是用词不同（如 `P-START-03「权限说明弹窗」` vs 清单「权限使用说明弹窗页」、`P-READER-03「青少年阅读」` vs「青少年模式阅读页」、`P-CREATE-06「书摘引用」` vs「书摘/引用选择页」），**其余约 69 处是 ID 指向了另一个页面**（错位一格以上，集中在 P-DETAIL/P-SHELF/P-SERIES/P-UGC/P-CREATE/P-MSG/P-MINE/P-GAME/P-AD）。
- **需要补证**：S-01（用同一脚本把 160 个引用重写为"ID + 清单名"双列，逐条对齐）。
- **状态**：待回应

### CH-03 [P0] 「完整榜单页」整页不在 244 条内，而运行时观测到的载体 `BulletActivity` 被登记成"阅读器内嵌弹幕页"

- **涉及**：`research/page-inventory/page-inventory.md` L101（P-READER-04）、L42–L56（MALL 域）；`research/product-map/navigation-skeleton.md` L75（"完整榜单页(目标未知)"）、L164、L204。
- **证据**：
  - 运行时：`research/screenshots/index.md` L38（031-rank-full，sha `aa3ba39f…`，`ev_129096501…`）、`research/runtime/ui-031-rank-full.xml`；`design-spec/original/pages/09-rank-full.md` L4「入口…→ **`BulletActivity`**」、`10-navigation-and-state.md` L17「完整榜单 | `BulletActivity` | 独立 Activity」。
  - 清单：P-READER-04 = `com.dragon.read.pages.bullet.BulletActivity`，名称"弹幕/动态容器页（阅读内嵌）"、入口"阅读页内动态内容"、结构"全屏阅读容器 + 菜单面板"。
  - 关键词：清单全文"榜单"12 命中，无一条是书籍榜单页；MALL 域标题写"书城 · 推荐 · 榜单 · 分类"，8 行实际全是分类/短剧筛选/短剧榜单/分类内搜索。
- **质疑理由**：① 完整榜单是书城核心二级页、且任务书 criterion 3 点名要求，现为整页缺失；② 唯一能承载它的 Activity 被分配给一个从未被观测的"阅读内嵌弹幕"页，页面身份错分；③ 清单在 15:20 已写就，而榜单实测在 15:21–15:37（C 组），时序上 B 组当时不可能知道——但**交付物之间的冲突至今无人回填**，主控若直接引用会漏页。判定为 P0 是因为它是"覆盖声明 vs 实际缺页"的直接反例，不是细节瑕疵。
- **需要补证**：R-02（完整榜单载体确认 + 回填页面条目）、R-03（`BulletActivity` 用途矩阵）。
- **状态**：待回应

---

## 3. P1 严重问题

### CH-04 [P1] 三个一级 Tab 页（书城首页 / 书架 / 我的）没有页面条目，功能地图用幻影 ID 顶替

- **涉及**：`page-inventory.md` L38（P-START-02 只写"主框架（4 Tab 宿主）"）、L42–L56（无书城首页）、L107–L129（SHELF 16 行无"书架 Tab"）、L131–L170（MINE 33 行无"我的页"）；`feature-map.md` L106「P-SHELF-01 书架 Tab（Fragment，非独立 Activity）」、L210「P-MINE-01 我的页（Fragment）」。
- **证据**：C 组已有 010/014/015/016/034 截图与 UI 树（`research/screenshots/index.md` L17、L21–L23、L41）；`design-spec/original/pages/01-home-recommend.md`、`04-tab-bookshelf.md`、`05-tab-mine.md` 均成文。
- **质疑理由**：L22 把本表定位为"244 条页面条目"，且它是全项目唯一的页面基线（task-6 的输入、验收清单的对象），实际口径是"Activity 全集"。用户停留时间最长的三个一级页没有 ID → 没有验收对象、没有实现任务归属；而功能地图用 P-SHELF-01/P-MINE-01 这两个已被占用的 ID 去指代它们，等于用错误索引掩盖缺口。
- **需要补证**：R-12（制定 Fragment 页面入表规则并回填 3 个一级页）。
- **状态**：待回应

### CH-05 [P1] 段评/书评/名场面评论——12 个自有模块 Activity 被归为"第三方 SDK"，评论区因此缺页

- **涉及**：`page-inventory.md` L462（附录 A：`com.dragon.community | 12 | 社区（独立包，非 dragon.read 前缀）`）、L466（"这些 Activity 属于 SDK 内部页面，不作为「番茄小说页面」进入需求清单"）；`components-routing.md` §9 未给该前缀归属。
- **证据**：manifest 事实（脚本段 F）12 个 Activity：`impl.detail.page.CSSParaCommentDetailsActivity`（**段评详情**）、`impl.list.page.CSSBookCommentListActivity` / `impl.detail.page.CSSBookCommentDetailsActivity`（书评列表/详情）、`impl.detail.famousscene.CSSFamousSceneDetailsActivity`（名场面）、`impl.comment.playlet.*`（短剧评论）、`media_feed_base_page...MediaFeedActivity`、`editor.SaaSEditorActivity`、`generate.AiImageActivity`、`web.CommunityWebActivity`。
- **质疑理由**：`com.dragon.*` 与 `com.dragon.read.*` 是同一开发者域，这批是**自家 UGC 评论模块**，不是第三方 SDK；判定忽略了包名前缀不等于归属。后果：任务书 criterion 3 明确要求的"评论"在清单里只剩 P-UGC-09/12/13（话题评论/章评），**段评（番茄阅读器标志性交互）与书评列表整条产品线缺失**；feature-map §11 L171 只凭 strings 写"章评/书评 静态已确认"（无页面实体）。
- **需要补证**：S-04（改归属并补 12 条页面）+ R-05（实测段评/书评入口）。
- **状态**：待回应

### CH-06 [P1] 桌面小组件（AppWidget）成体系存在：19 个自有组件 / 14 个 provider，清单零条目

- **涉及**：`page-inventory.md` 全文 `AppWidget`/`app_widget`/`小组件` **0 命中**；`feature-map.md` L312 仅一句"`androidx.glance.appwidget.*` Activity/Receiver + strings `app_widget_*`"；`navigation-skeleton.md` 0 命中。
- **证据**：`manifest.structured.json`（脚本段 F）`com.dragon.read.appwidget.*` 19 个组件，其中 14 个声明 `appwidget.provider` meta-data，label 覆盖：`app_widget_red_packet*`（红包）、`app_widget_god_book_name`（神书）、`app_widget_bookshelf_name`（书架）、`app_widget_book_entry_name`（书入口）、`app_widget_short_video_recent_name`（短剧最近）、`app_widget_search_name`（搜索）、`app_widget_quote_name`（金句 ×2）、`app_widget_multi_genre_*`（多题材 ×3）、`app_widget_hot_book_name`（热书）、`app_widget_novel_recommendation_4_2_label`（4×2 推荐）；另有 `com.bytedance.shoppingIconwidget.ShoppingIconWidgetProvider`。`research/runtime/logcat-snapshot1.txt` L5811（15:07:15）有 `CONFIRM_PIN_APPWIDGET` 记录；`PopDefiner` 弹窗键含 `app_widget_guide_dialog`（加桌引导）。
- **质疑理由**：① criterion 2 明确点名 AppWidget，交付物只给一句、且把自家组件写成 androidx.glance 库组件（那是库 trampoline，不是产品 widget）→ 结论方向也错；② 小组件是"桌面→搜索/书架/最近短剧/热书"的独立入口与独立页面（有自己的布局与跳转参数），复刻时是单独的验收面。
- **需要补证**：R-06。
- **状态**：待回应

### CH-07 [P1] 深链三 host、通知点击、文件打开（text/plain·epub·mobi）未进页面清单；实测深链落点被留作"未知"

- **涉及**：`page-inventory.md` 关键词 0 命中（`zlink.fqnovel.com`/`reading.snssdk.com`/`fqnovel.ugurl.cn`/`text/plain`/`epub`，脚本段 D）；`navigation-skeleton.md` L28–L32（有列表但只到"目标 Activity"，无落地页）；P-MSG-22 只覆盖 `dragon1967` 且标"待动态验证"；P-SHELF-04「本机导入书籍页」未与文件 intent 关联。
- **证据**：`research/runtime/logcat-snapshot1.txt`（mtime **15:09:01**，早于清单 15:20:35）L3484：`START u0 {dat=dragon1967://main/... cmp=com.dragon.read.oversea.gp/com.dragon.read.pages.main.MainFragmentActivity}` → 深链实测落到 `MainFragmentActivity`；`navigation-skeleton.md` L61 却写 `PUSH -->|推断| A`（推断）。
- **质疑理由**：入口是页面清单的一等公民（criterion 2）；文件打开对应"用番茄打开 TXT/EPUB"这一整条本地书导入能力，功能地图与页面清单都没落点；而深链落点已有实测记录却仍标"推断/未知"——不是缺证据，是没用已到手的证据。
- **需要补证**：R-07。
- **状态**：待回应

### CH-08 [P1] 加载 / 空 / 错误 / 重试 / 离线状态零覆盖（不是"填充无证据"，是根本没有状态列）

- **涉及**：`page-inventory.md` 244 行"结构摘要/证据"中 `加载|空态|空数据|错误|失败|重试|离线` **0 命中**（脚本段 B）；表头 10 列无"状态"列（L35 表头）。
- **证据**：同项目已有空态样本未被回填——`research/screenshots/index.md` L27（020-search-empty「没有找到相关书籍」）、L21（014-tab-bookshelf 未登录空态）、L64（空态构造方式）；`design-spec/original/pages/10-navigation-and-state.md` §3 有返回态结论。
- **质疑理由**：criterion 4 要求"判定异常状态是否有证据支撑"。真实判定是：**清单层面完全没有状态维度**，因此 244 行里任何"页面已研究"的说法都不覆盖状态；复刻时状态用例无处派生。这不是可接受的"待动态验证"，而是结构缺失。
- **需要补证**：S-05（新增状态列，五态：默认/加载/空/错误/无网+未登录）+ R-08（设备补状态截图）。
- **状态**：待回应

### CH-09 [P1] 「静态已确认」口径两组自相矛盾，且大面积过宽（84 行里只有 5 行真有运行时证据）

- **涉及**：`page-inventory.md` L26（口径 A："Manifest/资源/UI dump **直接可见**"）；`feature-map.md` L14（口径 B："Manifest + 字符串资源 + **（截图/UI dump 之一）**"）。
- **证据**：脚本段 B——84 行静态已确认中，证据列含截图/UI dump 的只有 **5 行**（P-START-01、P-START-02、P-MINE-18、P-SERIES-01、P-AD-01）；**155 行**证据列只有"Activity 命名"（无 strings/截图/dump）；另有 **4 行**证据为 Manifest/intent-filter 直证却标"待动态验证"（P-MSG-22、P-AUDIO-05、P-GAME-02、P-CONTAINER-09）——同一口径被两个方向同时违背。
- **质疑理由**：主控看到的"84/244 静态已确认"（34%）在口径 B 下只有 5 行达标；状态列是验收基线，口径不一等于没有基线。建议改为三级：`Manifest 已声明` / `+文案已佐证` / `+运行时已观测`。
- **需要补证**：S-07。
- **状态**：待回应

### CH-10 [P1] feature-map 关于青少年模式的"未命中 / 资源名未知"结论是错的（检索词选错，全量串池里就有）

- **涉及**：`feature-map.md` L280「方法/文案未在已解语言包命中「青少年模式」字样（未知资源名）」、L324「中文串未命中「青少年模式」，资源命名未知」。
- **证据**：`research/page-inventory/_decoded/aapt2-resources.txt`（UTF-16LE，B 组自列证据）中 `string/teen_mode*` 出现 **21 次**：`string/teen_mode`=未成年模式、`string/teen_mode_content`、`string/teen_mode_curfew_lock_in_one_min`=「夜间请注意休息，1分钟后将锁定」、`string/teen_mode_feature_not_available`=「当前处于未成年模式，无法使用该功能」、`string/teen_children_protect_guide`；`aapt2-strings.txt` 中「未成年模式」**17 次**、「年满18岁」1 次（脚本段 H）。`teen_mode_content` 还直接写明产品规则：开启后无法领金币/提现/开通会员、**22:00–06:00 锁**、时间锁默认 **1 小时**。
- **质疑理由**：这是"检索边界"被写成"未知"的典型：文案用词是「未成年模式」而非「青少年模式」，B 组按后者检索后判未知。后果是主控会误判该域无需研究，而实际核心规则（夜间锁/时长锁/功能禁用）已可从资源直接得出，却没进功能地图。
- **需要补证**：S-03（回填 teen_mode* 文案与规则）+ R-10（模式开关实测）。
- **状态**：待回应

### CH-11 [P1] 短剧 Tab 的载体有三种互相冲突的说法，且原始 dumpsys 未留档

- **涉及**：`feature-map.md` L37「**单 Activity + 4 个底部 Tab**：书城/短剧/书架/我的｜**静态已确认**」；`navigation-skeleton.md` L85（短剧 Tab 承载 `VideoFeedTabFragment`/`SeriesBookMallTabFragment` 等 Fragment）；`components-routing.md` L136（video tab = `VideoFeedTabFragment`）；`design-spec/original/pages/10-navigation-and-state.md` L57（"4 个 Tab 由 MainFragmentActivity 的 ViewPager 承载，切 Tab 不重建 Activity"）与 L60（"短剧 Tab 是独立 `ShortSeriesActivity`，不是 Fragment 页"）**同一文档内自相矛盾**。
- **证据**：`research/runtime/` 下无任何 dumpsys 落盘（脚本段 G；`grep ActivityRecord` 只命中 logcat 的零星记录）→ C 组 L57/L60 的 dumpsys 结论无法回溯原始输出，违反 `docs/RESEARCH-CONVENTIONS.md` §0"必须可追溯到命令原始输出"。
- **质疑理由**：这决定 app-shell 是"单 Activity + Fragment 导航"还是"短剧独立 Activity"，是 task-6 架构选型的输入；现在 P1 级结论（"单 Activity 4 Tab 静态已确认"）既不可能由静态证据得出，又与同项目实测冲突。
- **需要补证**：R-04（逐 Tab dumpsys 落盘到 `research/runtime/`）。
- **状态**：待回应

### CH-12 [P1] 导航骨架把"首页 → BookDetailActivity → 阅读器"当作主跳转链，已被实测否定却未回填

- **涉及**：`navigation-skeleton.md` L100（`HOME -->|推断 点击书籍卡片| DETAIL["BookDetailActivity"] -->|推断 开始阅读| READER`）、L166（"书籍卡片 → 详情 → 阅读页｜推断｜Activity 语义 + **行业常识链**，无运行时证据"）。
- **证据**：`research/screenshots/index.md` L28（021 从搜索空态推荐进入=阅读器扉页）、L35（028 从首页推荐榜 No.1 进入=阅读器扉页）；`10-navigation-and-state.md` L13。即实测是 `首页/搜索/榜单卡片 → ReaderActivity 扉页`，中间没有详情 Activity。
- **质疑理由**：L166 自己写了"行业常识链"——这正是 criterion 5 要抓的"经验冒充事实"：一条既无静态证据、又与后续实测矛盾的链，被画进了主骨架。它与 CH-01 同根，但独立记录以区分"页面身份错误"与"导航链错误"。
- **需要补证**：R-01，然后同步修正 L100/L166。
- **状态**：待回应

### CH-13 [P1] 结构摘要列是域级模板：244 行只用了 22 句，最高一句复用 35 行

- **涉及**：`page-inventory.md` 全表第 5 列；脚本段 B。
- **证据**：22 个不同句子覆盖 244 行；Top：`Feed/详情列表 + 编辑器 Activity（编辑 Fragment 组合）`×35、`我的页 Fragment（KMP/原生双实现）+ 功能页列表`×33、`会话列表 + 聊天室 Activity（RecyclerView + 输入区）`×23、`竖滑 Feed（ViewPager2/RecyclerView）+ 详情页`×17。极端例子：L39 `PermissionGuidanceDialogActivity`（权限说明弹窗）与 L40 `SafeModeActivity`（安全模式）的结构都写成"Activity 承载，内部为 Fragment 容器；MainFragmentActivity 是 4 个 Tab 的宿主"。
- **质疑理由**：该列对下游（页面设计/验收/工作量）信息量接近 0，但与"研究状态=静态已确认"并列，容易被读成"结构已研究"。criterion 3 担心的"只列一级页就宣称覆盖"，在结构维度上的等价物就是这种域级占位句。
- **需要补证**：S-06（结构列改为"已观察节点/已观察文案/推断/未知"三分类，禁止域模板复用）。
- **状态**：待回应

---

## 4. P2 一般问题

### CH-14 [P2] P-MSG-23 引用了不存在的"第二实现"

- **涉及**：`page-inventory.md` L215：名称「我的消息页（**另一实现包**）」、证据「Activity 命名（**与 `biz.impl.mine.MyMessageActivity` 并存**）」。
- **证据**：`inventory/activitys.txt` 全量 243 个自有 Activity 中 `MyMessage` 只有 1 条：`com.dragon.read.component.biz.impl.mine.mymessage.MyMessageActivity`；`components-routing.md` L200 同样只有 1 条；`decoded/smali_classes11/.../mine/mymessage/` 下只有这一个类。
- **质疑理由**：名称与证据都建立在不存在的第二个类上 → 无证据断言（编造方向是"多写了一个 Activity"，比漏写更危险，会误导模块拆分）。seed=42 抽样第 11 号正好命中该行。
- **需要补证**：S-02（改名「我的消息」并删除"并存"表述）。
- **状态**：待回应

### CH-15 [P2] 附录 A 的"412 第三方 Activity"统计口径混入了自有业务模块

- **涉及**：`page-inventory.md` L462、L466；`components-routing.md` L32–L38（§1.1 分类表未给 `com.dragon.community` 归属位）。
- **证据**：脚本段 F：`com.dragon.community.*` = 12 个自有模块 Activity，被计入"第三方 412"；A 组分档（自有 244 / 字节 148 / 小程序 148 / 支付 79 / 其它 37）相加正好 656，说明这 12 个被塞进了"其它 37"。
- **质疑理由**：导致"第三方 412"这一被反复引用的数字失真，A/B 两组对同一批组件的归属也不一致；与 CH-05 同源但属于统计口径问题，需在附录里拆开。
- **需要补证**：S-04（同一动作可一并修正）。
- **状态**：待回应

### CH-16 [P2] components-routing 的 intent-filter 数量与 manifest 不符（10 vs 9；B 组的 9 是对的）

- **涉及**：`components-routing.md` L41「只有 **10** 个 Activity 带 `<intent-filter>`」；`page-inventory.md` L19「有 intent-filter 的 Activity **9**（其中导出 8）」。
- **证据**：脚本段 F 直接统计 `manifest.structured.json`：655 activity 中带 `intentFilters` 的是 **9** 个（`MainFragmentActivity`、`AppSdkActivity`(8 个 filter)、`tencent.tauth.AuthActivity`、`polaris.shortcut.ShortcutActivity`、`GameCenterSplashActivity`、`KmpAudioPlayerDebugActivity`、`DataUnionActivity`、`bytedance.push.notification.PushActivity`、`PushActionButtonActivity`）。
- **质疑理由**：两份交付物对同一事实给出不同数字，且 §2 表格本身只列 24 行（含 3 合 1 的联盟占位）——下游引用时会以错误的 10 去核对。A 组文档，但属于本次跨组事实核对范围。
- **需要补证**：S-08。
- **状态**：待回应

### CH-17 [P2] 18+ 年龄门 / 隐私弹窗被判"资源名未知"，其实 PopDefiner 与全量串池都有

- **涉及**：`page-inventory/screenshot-index.md` L27、L28、L55（"文案未出现在已解出的 strings 采样中（未知资源名）"、"弹窗所属 Activity 未知"）；`feature-map.md` L26（"静态已确认（链顺序观察）/ 弹窗实现类未知"）。
- **证据**：① `decoded/smali_classes16/com/dragon/read/pop/PopDefiner$Pop$age_door_dialog.smali` 存在（脚本段 I 的 164 个弹窗键之一）；② `_decoded/aapt2-strings.txt` L21624「本服务仅面向年满18岁的用户，请确认您已满18岁」；③ 同文件 `res/drawable*` 有 `app_widget_guide*` 等一致命名体系。
- **质疑理由**：结论本身来自"REA 采样只有前 2000 条字符串"这一限制（B 组在 README L30 已记录该限制），但全量 `aapt2 dump` 就在证据范围内 → 应判"未检索"而非"未知"；这会让主控安排重复取证。
- **需要补证**：S-11（用 aapt2 全量串池 + PopDefiner 键补齐首启弹窗清单，与 R-09 合并）。
- **状态**：待回应

### CH-18 [P2] 「只有 4 份 UI dump」与实际不符：漏记 `book_detail.xml`，且 `ui-home.xml` 与 `ui-interest.xml` 是同一份

- **涉及**：`page-inventory.md` L488（"只有 4 份 UI dump（ui-home.xml=兴趣选择弹窗、ui-home2.xml=书城首页、ui-interest.xml、ui-rank-swiped.xml）"）。
- **证据**：脚本段 G：`research/runtime/` 实有 5 份（另含 `book_detail.xml`，mtime 15:10:39），且 `ui-home.xml` 与 `ui-interest.xml` 的 SHA256 完全相同（`0C4AA2A3…`）→ 真正不同的只有 3 份 + 1 份详情页 dump。B 组自己在 `screenshot-index.md` L42–43 已发现 `ui-home.xml` 命名歧义。
- **质疑理由**：覆盖率声明失真；被漏记的那份恰好能证伪 P-DETAIL-01（CH-01），说明"证据盘点"步骤本身有遗漏。
- **需要补证**：S-09。
- **状态**：待回应

### CH-19 [P2] 首启弹窗链标"静态已确认"，但证据来自 720×1280 的非基线批次，且当前 411dp 会话未复现

- **涉及**：`feature-map.md` L24–L28（"首启弹窗链：系统通知权限 → 18+ 年龄门 → 隐私协议同意｜静态已确认（链顺序观察）"）；`screenshot-index.md` L12–L19（001–007 为 720×1280）、L49–L50（005 底部 Tab 为"分类"，007/008/009 为"短剧"→ 可能不是同一 build/实验组）。
- **证据**：C 组 411dp 会话（15:21–15:37）全程未出现首启链；`captures.jsonl` 010 起即为已 onboarded 首页。
- **质疑理由**：把"运行时顺序"标成"静态已确认"，且证据批次的分辨率/可能 build 与当前基线不一致；首启链是复刻第一屏必须还原的内容，不能用来源不明的旧截图定稿。
- **需要补证**：R-09（`pm clear` 后 411dp 基线冷启重建）。
- **状态**：待回应

---

## 5. P3 建议

### CH-20 [P3] 006 截图"归属页面 ID = P-MINE-18"易被误读为同一页面
- **涉及**：`screenshot-index.md` L30（"P-MINE-18（兴趣偏好页）使用的类型选择组件（非同一页面，弹窗静态入口未定位）"）与 `page-inventory.md` L155（P-MINE-18 证据"截图 006 同风格类型选择"）。
- **质疑理由**：索引表列名是"归属页面ID"，两处措辞叠加会让下游误读为"兴趣偏好页已实测"；建议改为"关联页面（组件同款，页面未验证）"。
- **状态**：待回应

### CH-21 [P3] 域标题与内容不符（MALL 域标题写"推荐 · 榜单"，8 条里没有推荐流/书籍榜单）
- **涉及**：`page-inventory.md` L42（`## MALL 书城 · 推荐 · 榜单 · 分类（8 条）`）与 L49–L56 实际行内容。
- **质疑理由**：与 CH-03 同源，但属文档组织问题：标题暗示三类页已覆盖，实际两类缺页。
- **状态**：待回应

### CH-22 [P3] 数据来源列 100% 标"（推断）"但没有任何检索边界/命中率，无法判断推断强弱
- **涉及**：`page-inventory.md` L45、L74、L94、L110 等每域一句"服务端 … 接口（推断）"；脚本段 B：244/244 含"推断"。
- **质疑理由**：全列同质标注等于没有标注；建议至少区分"有 strings/接口名线索可佐证"与"纯语义猜测"。
- **状态**：待回应

---

## 6. 与本次审查的边界说明（不构成问题的部分）

1. **时序不公**：page-inventory 落盘 15:20:35，C 组首张新截图 15:21 之后、design-spec 15:43。因此 CH-03/CH-04/CH-05 中"已有运行时证据未采纳"的指控**只对 15:10 的 `book_detail.xml`、15:09 的 `logcat-snapshot1.txt`、15:04–15:06 的 4 份 UI dump 成立**（这些确实先于清单）；对 010–034/design-spec 的证据，我的指控是"交付物之间已冲突且无人回填"，不是"B 组该知道却没写"。
2. **静态研究本身的合理边界**：路由表在混淆类中、Intent extra 检索因 JADX 内存失败、`sslocal://` 路由表未提取——这些已显式声明为未知，我不视为问题（见通过项 4、5）。
3. 未审：视觉数值与 Q3 相关项、阅读器排版规格、数据层；不重复 Q3 的抽样核色工作。

---

## 7. 我无法独立判定的 3 项（需设备或需原作者澄清）

| # | 项 | 为什么我判不了 | 归属 |
|---|---|---|---|
| U-1 | `BookDetailActivity` 是否在**任何**现行入口（短剧/听书/漫剧/旧路径/深链）真实可达 | 需要真机点验 + logcat；设备被阅读器组占用 | R-01 |
| U-2 | 4 个 Tab 的真实载体（同一 ActivityRecord 还是短剧独立 Activity） | 需要 dumpsys 原始输出；现存证据两说且无留档 | R-04 |
| U-3 | `BulletActivity` 是"通用动态容器"还是"榜单专用" | 需多次触发不同入口比对其参数；静态只能证明它是 Lynx/Bullet 容器宿主 | R-03 |

---

## 8. 给主控的处置建议（按顺序）

1. **在 task-6 架构开工前先冻结 CH-01/CH-02/CH-03**：详情页载体、页面 ID 对齐、完整榜单页，三者直接决定 app-shell 与 reader 边界。
2. 把 CH-09 的状态口径统一为三级（Manifest 已声明 / +文案佐证 / +运行时观测），并同步改 244 行的状态列——否则 84 行"静态已确认"无法当验收基线。
3. CH-04/CH-05/CH-06/CH-07/CH-08 属于"覆盖缺口"，建议在页面清单 v2 里一次补齐（Fragment 一级页、评论区 12 页、AppWidget 19 组件、深链/通知/文件入口、状态列），再由 C 组用已有截图回填。
4. P2 的 6 条是低成本文档修正（S-01~S-11 在 `Q1-regression-checklist.md`），可在同一轮里批量改。
5. 设备类补证全部排进 `Q1-regression-checklist.md` 的 R-01~R-12，按"先 R-01/R-02/R-04（影响架构）后其余"排序；每项都要求把 dumpsys/logcat 原始输出落盘到 `research/runtime/`，避免再次出现"有结论无留痕"。
