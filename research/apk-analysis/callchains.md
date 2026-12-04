# callchains.md — 4 个核心入口的静态调用链

- **任务**：task-1 / P1-A APK 静态逆向研究
- **负责人**：apk-static（A 组）
- **时间**：2026-11-23
- **工具**：`tools\rea.cmd`（REA 6.7.0 + JADX headless 0.7.1，`--format json --full-output`），全部响应落盘后离线解析
- **证据范围**：
  | 文件 | REA 操作 | evidence_id |
  |---|---|---|
  | `trace-reader-activity.json` | `trace_android_references com.dragon.read.reader.ui.ReaderActivity` | `ev_e955daf8c3833ffa82c60b616c86510b12b70defacde713d7af412e124c911f2` |
  | `class-reader-activity.json` | `inspect_android_class com.dragon.read.reader.ui.ReaderActivity` | `ev_8c2b753612cf5e52e102252b17e61049de51c635b411425b94115196198f7b10` |
  | `trace-book-detail.json` | `trace_android_references com.dragon.read.reader.detail.BookDetailActivity` | `ev_85c439cad69abc09efb7ce20b7383f66de1358efdb8087fbfcde7259f1162848` |
  | `trace-search.json` | `trace_android_references com.dragon.read.component.biz.impl.FanqieSearchActivity` | `ev_ef1fdedde0e1d3df670bb4ddb1dfae29652b58e93c2eb68de79c5951521ef278` |
  | `trace-bookshelf.json` | `trace_android_references com.dragon.read.component.biz.impl.bookshelf.tab.BookshelfTabFragmentV2` | `ev_c440ab955e57aedabb323652065f5b00da923412701777804011bf0b1a38de1f` |
  | `method-navigator-depend.json` | `inspect_android_method …NsReaderDependImpl.navigatorDepend` | 见 §7 |
  | `class-search-activity.json` | `inspect_android_class …FanqieSearchActivity` | 见 §7 |
  | `android-package.json`（A 组前置） | `inspect_android_package` | `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd` |
  | `classes-dragon-read.json` | `search_android_classes "com.dragon.read"` | `ev_e237a14d0ef88d076e75d4a6ec36060439acfad1eb9ba51b38b786dae31a4446` |
- **覆盖边界**：**静态引用**（JADX using-nodes）。不包含反射、动态代理、字符串路由、Lynx 页面内跳转。APK 从未执行。
- **未解决项**：见 §8。

> 标注：**观察** / **推断** / **未知**。

---

## 0. REA 引擎与限制（先读）

**观察**（`inspect-android-package` 的 `limitations` 原文要点）：
- 静态反编译观察**不建立运行时行为**；APK 从不执行。
- 方法签名使用 provider 展示类型；DEX 原型来自冻结的 JADX 元数据；**展示名可能是别名**，overload index 仅在本引擎/本产物内有效。
- 静态引用总数按 JADX using-nodes 统计；`coverage` 有限，**不能证明存在全部动态/反射调用点**。
- class inventory 的 `coverage` 对本次查询为 `complete`（145,058 个顶层类）。

**观察到的引擎异常（需记录）**：首次并发调用 `trace/inspect` 时因宿主机 pagefile 耗尽（`os::commit_memory … error=1455 页面文件太小`）导致 JADX 桥返回不可解析输出，`ok=false`。**释放 apktool 解码占用的内存后串行重跑全部成功**。→ 后续成员复现时请**串行执行 JADX 重操作**。

---

## 1. 阅读器页面（ReaderActivity）—— 最完整的一条链

### 1.0 真实启动链（**观察，smali 逐行验证**）—— 本节比下面 1.1 的初判更准确

```text
任意业务页（书架项 / 详情页「立即阅读」/ 搜索结果 / 深链落地）
  ↓  com.dragon.read.NsCommonDepend.IMPL.appNavigator()
  ↓  → com.dragon.read.component.interfaces.NsAppNavigator （139 个抽象方法 / 84 个唯一名）
  ↓  openBookReader(...)  ← 7 个重载
  com.dragon.read.component.j.openBookReader(...)          ← NsAppNavigator 的唯一实现类
     （decoded/smali_classes9/com/dragon/read/component/j.smali，`.implements ...NsAppNavigator;`）
  ↓  new com.dragon.read.reader.utils.ReaderBundleBuilder(Context, bookId, bookName, bookCoverUrl)
  ↓  .setXxx(...) 链式 40+ 个可选参数 / .setPageRecoder(PageRecorder)
  ↓  .openReader()
  ↓  Bundle.putString("bookId", …) / putString("froze_book_name", …)
     / putString("froze_book_cover", …) / putLong("key_open_reader_start_time", …)
  ↓  启动 com.dragon.read.reader.ui.ReaderActivity
```

**evidence**：
- `inspect-android-method com.dragon.read.component.NsReaderDependImpl.navigatorDepend()` → `return ej6.x.f312487a;`
  evidence `ev_9434f56537173b7ffdbba5cd7771d70befb7a2e94dd268f9ba7d3c85ceb2af4b` [file:method-navigator-depend.json]
- `ej6/x.smali` = `public final Lej6/x; .implements Lej6/m;` + 单例 `Lej6/x;->a`（JADX 显示名 `ej6.x.f312487a` 与 smali 字段名 `a` 不同 → **印证「display names may be aliases」限制**）
- `com/dragon/read/component/j.smali` 的 `openBookReader` 方法体：`new ReaderBundleBuilder(...)` → `setPageRecoder` → `setGenreType` → `openReader()`
- `com/dragon/read/reader/utils/ReaderBundleBuilder.smali` 的 `openReader()` 方法体：`Bundle.putString("bookId")/("froze_book_name")/("froze_book_cover")`、`Bundle.putLong("key_open_reader_start_time")`、`const-string "experience"`

**阅读器启动参数全集（观察，`ReaderBundleBuilder` 的 public setter）**：
`setBookId` / `setBookName` / `setBookCoverUrl` / `setBookCoverInfo` / `setBookFilePath` / `setBookType(int)` / `setChapterId` / `setChapterIndex(int)` / `setFirstChapterId` / `setComicChapterId` / `setPageIndex(int)` / `setGenreType(int|String)` / `setFrom` / `setSource` / `setOpTag` / `setLaunchTips` / `setEnterAnim(int)` / `setWithAnimation(boolean)` / `setIgnoreProgress(Z,int)` / `setIgnoreSlideStart(Z)` / `setIsSimpleReader(Z)` / `setShowBookCover(Z)` / `setForceShowBookCover(Z)` / `setDisableBookCover(Z)` / `setEnterBookend(Z)` / `setStartTTSWhenOpen(Z)` / `setTargetParagraph(TargetTextBlock,Z,Z,Z,J)` / `setFrozeBookInfo(ReaderFrozeBookInfo)` / `setPageRecoder(PageRecorder)` / `setHasUpdate(Z)` / `setCheckBookStatus(Z)` / `setExitSkipBookshelf(Z)` / `setDisablePdfCheck(Z)` / `setForceOpenTextPdf(Z)` / `setShowReaderMenuView(Boolean)` / `setReaderMenuViewChildPanel(String)` / `setShowReturnOriginalProgress(Z,String)` / `setTransBookNameWhiteListScenes(String)` / `setExtra` / `setExtraMap` / `putSerializable` / `setBundle` / `build()` / `toSimpleString()`

> `com.dragon.reader.lib.marking.model.TargetTextBlock` 出现 → 阅读引擎的「标注定位」模型（对应划线/段评锚点）。

### 1.1 初判（保留，已被 1.0 修正）
| 层 | 类 / 方法 | 证据 |
|---|---|---|
| L0 宿主 | 任意业务页（书架/详情/搜索/深链） | `components-routing.md` §4 |
| L1 SPI 门面 | `com.dragon.read.component.NsReaderDependImpl.navigatorDepend()` → 返回 `Lej6/m` | smali `decoded/smali_classes9/com/dragon/read/component/NsReaderDependImpl.smali`；REA `ev_e955daf8…11f2` 中 `NsReaderDependImpl` 是该 Activity 的跨模块引用方 |
| L2 导航契约 | `Lej6/m`（interface）11 个抽象方法 | smali `decoded/smali_classes16/ej6/m.smali` |
| L3 实现 | `Lej6/m` 的实现类（**未定位**，见 §8） | — |
| L4 目标页 | `com.dragon.read.reader.ui.ReaderActivity` | `ev_8c2b7536…7b10`（exported 未声明 = false，仅内部可启动） |

`Lej6/m` 的方法签名（**观察**，`smali_classes16/ej6/m.smali`）：
```text
a(Context, String, boolean)                                    // 按 bookId 打开阅读器
b(Context, PageRecorder)                                        // 续读
d/h/k(Context, PageRecorder, String)                            // 带来源埋点 / 章节指定
c/g(HotLineLandingActivity, String, PageRecorder[, Map])         // 热门划线落地
e(NsReaderActivity, Ijf7/i, Ijf7/j)                             // 注入页面提供者
f(Context, PageRecorder, boolean, int)                           // 打开参数
i(Context, String, SaaSBookInfo, PageRecorder)                   // SaaS 内容中台书
j(Context, PageRecorder, int, List, Integer, List, List, boolean, boolean, PreviewImageParams)  // 章节/页号/预加载
openUrl(Context, String, PageRecorder)                           // 按 URL/scheme 打开（深链落地）
previewLocal(Activity, PageRecorder, int, List, PreviewImageParams)  // 本地书预览
```

> **修正（重要）**：实测 `ej6/x`（`Lej6/m` 的实现）里 `a(Context,String,boolean)` 打开的是 **`NsDownloadApi.openBookDownloadManagementActivity(...)`（下载管理页）**，`i(...)` 构造 `FrozeBookInfo` 后调 `NsCommonDepend.appNavigator()`，`openUrl(...)` 也委派给 `NsAppNavigator.openUrl(...)`。
> 因此 **`Lej6/m` 是「阅读器模块的出站导航 SPI」，真正的「打开阅读器」入口是 `NsAppNavigator.openBookReader(...)`（见 §1.0）**。

### 1.2 `ReaderActivity` 自身（观察，`ev_8c2b7536…7b10`）
- 41 个字段、76 个方法、8 个内部类。
- **字段（类型保留语义，方法名全部混淆）**：
  - `com.dragon.reader.lib.ReaderClient K` — **阅读引擎客户端（独立 SDK 包 `com.dragon.reader.lib`）**
  - `com.dragon.read.reader.ui.ReaderViewLayout f252740J` — 阅读主视图
  - `com.dragon.read.ui.paragraph.c f252745f` — 段落/正文视图
  - `com.dragon.read.reader.page.b f252747h` — 翻页控制
  - `com.dragon.read.reader.audiosync.control.AudioSyncReaderController f252746g` — 听读同步
  - `com.dragon.read.reader.multiname.ReaderFrozeBookInfo L` — 多书名/冻结书籍信息
  - `com.dragon.read.openanim.TransitionRootView f252759t` — 开书动画根视图
  - `android.graphics.PointF f252762w` — 触摸点
  - `com.dragon.read.reader.extend.other.q C`、`i16.l E`、`sh6.g0 M`、`fg7.a f252752m`、`ij6.e2 f252753n`、`wm6.l2 f252754o`、`aj6.c0 f252755p`、`el6.n f252756q`、`fl6.g f252757r`、`aj6.m0 f252760u`、`dk6.i f252761v`、`dj6.h f252764y`、`wm6.t1 f252765z`（均混淆类）
- **方法名**：`<clinit>`、`<init>`、`A1()…Z1()`、`a2()…` 全为混淆名 → **阅读器本体方法名不可读**。

### 1.3 引用关系（观察，`ev_e955daf8…11f2`，count/total = **663**）
- 自有类引用方 **186** 个（去重后 186）。
- 按 top-class 计数前几名：`reader.ui.ReaderActivity`(12)、`reader.ui.ReaderViewLayout`(8)、`reader.moduleconfig.TemporaryReaderLifecycleListener`(7)、`reader.note.NoteCardHelper`(6)、`reader.page.b`(6)、`reader.utils.ChapterOriginalContentHelper`(6)、`kmp.reader.search.KmpReaderSearchPlatformDependImpl`(5)、`reader.bookend.e3`(5)。
- 跨模块引用方极少：`component.NsReaderDependImpl`(2)、`component.biz.impl.service.UIServiceImpl`(2)、`polaris.tab.MultiTabPolarisFragment`(2)、`social.pagehelper.reader.dispatcher.CommunityReaderDispatcher`(1)。

**推断**：阅读器模块边界清晰——几乎全部引用发生在 `com.dragon.read.reader.*` 内部，宿主只能通过 `NsReaderDependImpl` / `UIServiceImpl` 进入。

### 1.4 阅读器运行时门面（观察，smali）
`com.dragon.read.reader.ReaderLogicHelper`（`decoded/smali_classes16/…/ReaderLogicHelper.smali`）：
- 构造：`<init>(ReaderActivity, com.dragon.reader.lib.ReaderClient, String)`
- 关键方法：`g(ReaderActivity)`、`a(NsReaderActivity, String, IDragonPage, int, boolean)`、`b(String)→InspireExtraModel`、`e(long, Activity, String)`、`f(long, Activity)`、`j(long, Activity)`（static）、`h(String, boolean)`、`i(String)`、`d()`。
- `com.dragon.reader.lib.parserlevel.model.page.IDragonPage` 出现 → **阅读引擎有独立的 `parserlevel`（解析层级）模型**。

**推断**：`ReaderLogicHelper` 是「阅读器一屏/一本」的业务协调器，负责章节解析结果（`IDragonPage`）、激励（`InspireExtraModel`）、进度上报。

### 1.5 关联组件（观察）
`decoded/smali_classes16/com/dragon/read/reader/` 下**具名类仅 7 个**：`ComicParams`、`DecryptKey`(+`$Source`)、`ReaderEnv`、`ReaderImageImpl`、`ReaderLogicHelper`(+$a/$b/$c/$1)、`ReaderLogImpl`、`ReadingRecordHelper`(+内部)；其余 ~400 个是 `a`…`z6` 单/双字母混淆类；子包 46 个（`ad/ai/aibook/audiosync/bookcover/bookend/bookmark/…/ui/util/utils`）。

> `DecryptKey` + `DecryptKey$Source` = **内容解密密钥模型（仅识别，未使用/未绕过）**。

---

## 2. 书架（BookshelfTabFragmentV2）

### 2.1 链（观察 + 推断）
| 层 | 类 | 证据 |
|---|---|---|
| L0 | `pages.main.MainFragmentActivity`（主容器直接实例化书架 Fragment） | `ev_c440ab95…de1f` 中出现该引用；smali `smali_classes15/com/dragon/read/pages/main/MainFragmentActivity.smali` 含 `Lcom/dragon/read/component/biz/impl/bookshelf/tab/BookshelfTabKmpFragment;`、`MultiTabShelfFragment;`、`Lcom/dragon/read/pages/bookshelf/tab/AbsShelfTabFragment;` |
| L1 | `component.biz.impl.bookshelf.tab.BookshelfTabFragmentV2`（另有 `BookshelfTabKmpFragment` 新版） | 目标类 |
| L2 子 tab | `bookshelf.tab.MultiTabShelfFragment`、`bookshelf.minetab.BookshelfCollectMineTabFragment`、`bookshelf.minetab.BookshelfLikeTabFragment`、`history.fragment.MineHistoryBookshelfFragment` | `ev_c440ab95…de1f` |
| L3 业务层 | `y24.a1/b1/c1/c2/c3/d2/e2/f2/g2`（15+ 混淆类）、`a04.a`、`u64.b` | 同上 |

### 2.2 统计（观察，`ev_c440ab95…de1f`，count = **52**）
全部 52 个节点的 24 个具名/34 个混淆分布：`BookshelfTabFragmentV2` 的 7 个内部类（`.b/.c/.d/.e/.f/.g/.g.a`）+ 6 个具名兄弟类 + `MainFragmentActivity` + 15+ 个 `y24.*` 混淆类。

### 2.3 数据/布局线索（观察，apktool）
- `pages.bookshelf` 包内仅 `BooklistTitleBar`、`BookUnit`、`BSBookUpdateEvent$AddToBookshelf`、`BSBookUpdateEvent$RemoveFromBookshelf`、`TitleEllipsisMiddle`、`CenterAlignImageSpan`、`PopupMenuItem` 具名，**其余 `a`…`t` 全混淆**。
- `component.biz.impl.bookshelf.booklayout` 含 `BookShelfRecyclerView`、`BsListScene`（+ 大量 `a0/a1/…`）。
- 书架角标/圆角令牌：`bookshelf_item_label_height=14dip`、`bookshelf_item_label_radius=2dip`、`bg_bookshelf_add_item_radius=2dip`（见 `design-tokens.md` §4/§7）。
- 书架 tab 图标动画：`assets/main_bar_lottie/bookshelf{,_dark}.json`。
- 书架引导动画：`assets/bookshelf_drag_guide.json`、`assets/bookshelf_order_guide/{refresh,second}.json`、`assets/reader_guide.json`。

**推断**：书架是一个 RecyclerView（`BookShelfRecyclerView`）驱动的多 tab 页，支持拖拽排序与分组，UI 主体被 R8 混淆。

---

## 3. 搜索（FanqieSearchActivity）

### 3.1 链（观察 + 推断）
| 层 | 类 | 证据 |
|---|---|---|
| L0 入口 | `component.biz.impl.a2 / b1 / b2 / c2 / d2`、`component.biz.impl.help.n0`（混淆协调类） | `ev_ef1fdedd…f278` |
| L1 | `component.biz.impl.FanqieSearchActivity`（目标） | 目标类 |
| L2 UI/回调 | `FanqieSearchActivity.a` … `.q`（17 个内部类） | 同上 |
| L3 工具 | `base.ui.util.KeyBoardUtils`（软键盘显隐） | 同上 |
| 关联页 | `component.biz.impl.categorysearch.CategorySearchKMPActivity`、`biz.search.aisearch.impl.activity.AIBotActivity` | manifest |

### 3.2 统计（观察，`ev_ef1fdedd…f278`，count = **55**）
17 个 `FanqieSearchActivity` 内部类 + 若干混淆发起类 + `KeyBoardUtils` + `FanqieSearchActivity$…ViewTreeObserver…` 等。

**推断**：搜索页是单 Activity 多内部类的「胖 Activity」实现（17 个内部类），没有独立搜索 SDK 边界；入口来自书城/书架顶栏的搜索框。

**推断**：与「AI 搜索」并存——`biz.search.aisearch.impl.activity.AIBotActivity` + `assets/composeResources/com.dragon.read.biz.search.aisearch.impl.generated.resources/files/{imloading,imloading_dark}.json` + `assets/css_search_ai_answer_backup.css` / `css_search_ai_think_backup.css`（AI 回答与「深度思考」的排版 CSS）。

---

## 4. 书籍详情（BookDetailActivity）—— **静态引用不足的案例**

### 4.1 结果（观察，`ev_85c439ca…2848`，count = **9**）
| 引用方 | 说明 |
|---|---|
| `com.dragon.read.pages.detail.CopyBookNamePopupWindow` | 复制书名弹窗（详情页内组件） |
| `com.dragon.read.pages.detail.fragment.d0` | 详情页 Fragment 内类（混淆） |
| `com.dragon.read.pages.detail.fragment.m1` | 同上 |
| `com.dragon.read.reader.detail.BookDetailActivity.a` / `.b` | 自身内部类 |
| `lj6.a` | `constructor(BookDetailActivity)` + `onClose()` — 回调，**非启动器** |
| `lj6.b` | `constructor(String, Ref$ObjectRef, Z, String, String, BookDetailActivity)` + `invoke(Object,Object)` — lambda，**非启动器** |
| `p96.y` | 混淆类 |
| `zi6.o` | 混淆类 |

### 4.2 结论
- **观察**：全 APK 中直接引用 `BookDetailActivity` 类的 using-node 只有 9 个，且其中 4 个是自身/回调。
- **推断**：书籍详情页**通过统一路由（字符串类名 / Lynx URL / 反射）启动**，DEX 中没有静态 `startActivity` 直接引用，因此**静态调用链无法完整还原**。
- **未知**：路由 key、参数名（bookId 等）、以及从书架/搜索/书城进入时的具体封装类。
- 相关具名类（`pages.detail`）：`BookDetailHelper`（+a…h 内部类）、`BookDetailModel`、`BookDetailTopView`、`CopyBookNamePopupWindow`（+`$Item`）—— 说明详情页主体逻辑在 `BookDetailHelper`/`BookDetailModel`。
- 页面依赖的资产：`assets/reader_guide.json`（导读）、`assets/abstract_title`（简介）等文案见 `strings.xml`。

---

## 5. 深链落地链（补充，非 REA，manifest 观察）

```text
外部 http/https 链接（任意 host）/ dragon1967:// / epub|mobi|txt 文件
   → AppSdkActivity (exported=true, singleTask, noHistory=true, portrait)
   → 解析 URL / 文件 → 应用内路由
   → MainFragmentActivity（主容器，tab 定位）  或  ReaderActivity / BookDetailActivity
```
**证据**：`manifest.structured.json` 中 `AppSdkActivity` 的 8 个 intent-filter（详见 `components-routing.md` §3.1）。
**推断**：`AppSdkActivity` 是纯中转；`noHistory=true` 保证不在回退栈留下自己。
**未知**：URL → 页面的映射规则（在混淆类中）。

---

## 6. 模块依赖拓扑（由 4 条链归纳，推断）

```text
宿主容器层  MainFragmentActivity ─┬─ BookMallFragment / BookshelfTabFragmentV2 / KmpCategoryFragment / VideoFeedTabFragment / (mine via NsMineApi)
                                  │
业务组件层  component.biz.impl.*    ├─ FanqieSearchActivity（搜索）
                                  ├─ bookshelf.*（书架）
                                  └─ *Depend / *Service（SPI 注册）
                                  │
阅读器模块  com.dragon.read.reader.*  ←─ 仅通过 NsReaderDependImpl 暴露
                                  │        (navigatorDepend → Lej6/m)
阅读引擎 SDK com.dragon.reader.lib.*   ←─ ReaderClient / IDragonPage（独立 SDK 包，名字未混淆）
                                  │
Native 层   libtttext / libTTHtmlParser / libskity（排版）、libdragon_crypt（内容加密）
```

**观察依据**：`com.dragon.reader.lib` 与 `com.dragon.read` 是两个并列的包族；`ReaderActivity.K` 字段类型是 `com.dragon.reader.lib.ReaderClient`；`IO` 边界由 `Lej6/m`、`Lej6/*` 这类接口（`ej6` 包）承载。

---

## 7. 附：本轮 REA 操作的产物与 evidence

| 文件 | 大小 | 关键结论 |
|---|---|---|
| `payload-trace-reader.json` | 86 KB | 663 个引用节点；自有 186 |
| `payload-class-reader.json` | 12.9 KB | 41 fields / 76 methods / 8 inner；方法名全混淆 |
| `payload-trace-detail.json` | 1.8 KB | 仅 9 个引用节点 → 路由启动 |
| `payload-trace-search.json` | 11.3 KB | 55 个节点；17 个内部类 |
| `payload-trace-bookshelf.json` | 9.0 KB | 52 个节点；MainFragmentActivity 直接挂载 |
| `method-navigator-depend.json` | 见文件 | `navigatorDepend` 反编译 |
| `class-search-activity.json` | 见文件 | `FanqieSearchActivity` 成员表 |

（`payload-*.json` 由 `_gen-rea-payload.mjs` 从 REA UTF-16 信封解出为 UTF-8 JSON，便于后续复用。）

---

## 7.5 全局路由表：`com.dragon.read.component.interfaces.NsAppNavigator`（**本次最有复用价值的发现**）

**观察**：接口含 **139 个抽象方法 / 84 个唯一方法名**（大量同名重载），唯一实现类 `com.dragon.read.component.j`
（`decoded/smali_classes9/com/dragon/read/component/j.smali`），通过 `com.dragon.read.NsCommonDepend.IMPL.appNavigator()` 全局获取。
**推断**：这是全 App 的「页面跳转统一入口」——**重建时把这张表当作路由设计蓝本即可**，无需再逐页考古。

| 业务域 | 方法（唯一名） | 重载数 |
|---|---|---|
| **阅读器** | `openBookReader` | 7 |
| 简版/本地预览 | `preview`、`previewLocal`、`previewForResult`、`previewForCommentDialog` | 4+ |
| **书籍详情** | `openRealBookDetail`（3）、`openRecBookDetailActivity`（帖子推荐的书的详情） | 4 |
| **书架** | `openBookshelf`、`openBooklistActivity`（2）、`openUgcBookListActivity`、`openSimilarityActivity`、`openFilterPageActivity`、`openUrgeUpdateManage`、`openVideoCollLandingActivity` | 8 |
| **搜索** | `openBookSearchActivity`（6）、`openSearchResult`（3） | 9 |
| 书城/主容器 | `openBookMall`（2）、`openMainPage`、`openMainTabPage`、`openShortVideoTab`、`openShortSeriesTab`、`openSeriesMall`、`openSeriesPostTab`、`openVideoMallTab`、`openPolaris` | 10 |
| 听书 | `openAudio`（4）、`launchAudio`（8）、`openAudioDetail`（2） | 14 |
| 短剧/视频 | `openShortSeriesActivity`、`openVideoDetail`、`openVideoRecord`、`openPicTextDetail`、`openGameVideoActivity`、`tryPrepareVideo` | 6 |
| 漫画 | `openComicTabActivity`、`startComicDetailPager` | 2 |
| 古籍 | `openAncientBook`（2） | 2 |
| 章末/目录/笔记 | `openBookEndActivity`（2）、`openNewCatalogDetail`、`openNoteCenter`、`openNoteCenterActivity` | 5 |
| **URL / 深链** | `openUrl`（6）、`openUrlIgnoreSlideStart`、`openExternalWebActivity` | 8 |
| 登录/账号 | `openLoginActivity`、`openLoginActivityForResult`、`openLoginActivityResult`、`openNewHalfLoginActivity`、`openNewHalfLoginForResult`、`openRecallLoginActivity`、`openBindMobile`、`openBindMobileTypeDouyin`、`openBindMobileTypePhone`、`openAccountAndSafe` | 10 |
| 我的/设置 | `openSetting`、`openPreferenceActivity`、`openPreferenceActivitydebug`、`openAppFontScaleActivity`、`openNewAboutActivity`、`openFeedbackAndHelp`、`openFeedbackFromPraiseDialog`、`openDiggContentActivity`、`openDiskCleanActivity`、`openProfileView`、`openFansRankPage` | 11 |
| 本地书 | `openLoadDiskBookActivity`、`openLoadWifiBookActivity`、`openLocalBookSyncActivity` | 3 |
| 社区 | `openForumSquare`、`openCoverEditorActivity`、`openCoverTemplateActivity`、`openPostAIImageEditor`、`openRobotChatActivity`、`openSeriesGuestProfile` | 6 |
| 其它 | `openRecordActivity`、`openTeenModeLauncher`、`openOpeningScreenAdActivity`、`openMiniGameDetailActivity`、`openInteractiveGame`、`openVipPayPage`、`openShortStoryActivity`、`openBookEndActivity`、`overrideNoAnim`、`overridePendingTransition`、`overridePendingSlideTransition` | 10+ |

**关键签名（观察）**：
```text
openBookReader(Context, String, String, String, PageRecorder)
openBookReader(Context, String, String, String, PageRecorder, int, ItemDataModel)
openBookReader(Context, String, String, String, PageRecorder, String)
openBookReader(Context, String, String, String, PageRecorder, String, ShortStoryReaderParams)
openBookReader(Context, String, String, String, Map, PageRecorder)
openBookshelf(Context, PageRecorder, boolean)
openBookSearchActivity(Context, int, PageRecorder)
openBookSearchActivity(String)                       // 只有 URL/关键词
openSearchResult(Context, PageRecorder, int, String, String, String)
openSearchResult(Context, String, PageRecorder)
openRealBookDetail(Context, String, PageRecorder)    // bookId
openRealBookDetail(Context, String, PageRecorder, String, boolean, String)
openRealBookDetail(Context, String, String, PageRecorder, String, boolean, String, FrozeBookInfo, Map)
openRecBookDetailActivity(Context, UgcPostData, PageRecorder)
openUrl(Context, String, PageRecorder)
openUrl(Context, String, PageRecorder, Map, boolean, boolean, Bundle)
```

**对 `components-routing.md` §5/§6/§7 的修正**：搜索与书籍详情**并不是「无路由」**，而是统一走 `NsAppNavigator.openBookSearchActivity` / `openBookSearchActivity(String)` 与 `openRealBookDetail`。之所以静态 xref 少，是因为**调用方调的是接口方法**（`invoke-interface NsAppNavigator`），JADX 的 class-level using-node 不会把「接口方法调用」算成对目标 Activity 类的引用。

---

## 8. 无法验证清单

| 项 | 原因 | 建议验证方式 |
|---|---|---|
| ~~`Lej6/m` 的实现类~~ | **已解决**：`ej6/x`（`decoded/smali_classes16/ej6/x.smali`），单例 `Lej6/x;->a` | — |
| `NsAppNavigator` 实现类 `component.j` 内部的 Intent extras 键名全表 | 只读了 `openBookReader` 一路；`openRealBookDetail`/`openBookSearchActivity` 的 Bundle key 未逐条提取 | 读 `component/j.smali` 对应方法体（约 5 分钟/条） |
| `ReaderActivity` 的其余 Intent 参数名 | 方法名全混淆，且键名为混淆字符串常量 | 动态拦截 `startActivity` + 打印 extras |
| 书籍详情的启动封装 | 静态引用只有 9 个，判定为字符串路由 | 动态 hook `Activity.startActivity` + `Class.forName` |
| 书架 → 阅读器的实际点击路径 | 书架 UI 主体混淆 | 动态点击 + 日志/堆栈 |
| 搜索 → 详情的跳转参数 | 搜索内部类混淆 | 动态抓取 |
| Lynx/WebView 内的路由 | 页面逻辑在 `assets/offline/*/template.js` 与远端 Gecko 包 | 需抓包 + Lynx 调试（B 组） |
| 反射/动态代理产生的调用 | JADX provider 明确声明不覆盖 | 动态 hook |
