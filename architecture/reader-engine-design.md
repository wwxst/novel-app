# 阅读器引擎设计（reader-engine-design）

- **任务**：task-6 / P3-I（子项 6：分页测量、重排与位置保持、翻页动画、预加载与缓存衔接）
- **负责人**：architect（I 组）
- **时间**：2026-11-23
- **证据范围**：
  - `design-spec/original/reader-spec.md`（像素级实测：字号/行 pitch/段间距/缩进/边距/页容量/主题/设置面板 bounds）
  - `research/reverse-engineering/reader-mechanics.md`（分页触发、状态机、设置映射、翻页框架、锚点）
  - `research/apk-analysis/reader-css/{prefer_standard,prefer_looser,prefer_narrow,prefer_x_narrow,prefer_v649}.css` + `design-tokens.md §8`（正文规则与四档差异）
  - `research/reverse-engineering/data-models.md §2.4/§2.6`、`data-flow.md`（进度锚点、持久化时序）
  - `research/apk-analysis/native-and-assets.md §2.4`（原版为 native 排版引擎，**不可复用**）
- **覆盖边界**：只覆盖"小说正文分页阅读器"；不做听书/笔记/划线/评论/AI/自动阅读。漫画/PDF/EPUB 不在范围。
- **未解决项**：翻页动画时长与卷曲参数（**待 D**）；非 24dp 字号 × 行距交叉的 pitch（线性缩放近似，待补测）；性能预算实测（**待 H**）；页首页尾段间距处理（未实测，标设计选择）。
- **已回填**：4 档行距实测 pitch/段距、5 档页边距、字号步进、单击/滑动/边缘点击行为（E 组 2026-11-23 设备实测，见 `research/interaction-records/reader-interactions.md`）。

> 本设计的核心立场：**我们无法复用原版排版引擎（native `.so`，`[A:native-and-assets.md §2.4]`），也无法复用原版字体（`方正悠黑` 是运行时下发到 `files/font/` 的 27MB 字库，`[G:data-models.md §2.7]`），因此复刻必须"用可测几何反推排版常量"，把结果做到与实测像素一致。**

---

## 1. 输入与常量

### 1.1 实测几何（唯一验收基准，来自 `reader-spec.md §2`）

| 量 | 在 24dp 字号 / 420dpi 下的实测值 | 换算 |
|---|---|---|
| dp→px | — | `×2.625` |
| 正文字号 `fontSizePx` | 63px | 24dp |
| 行盒 pitch（"适中"档） | **138px** | 2.19 × 字号；四档见 §1.2 |
| 段间距（"适中"档，额外） | **50–52px**（C 组 51–52 / E 组复测 50） | 取 §1.2 实测表 50px，容差 ±2px |
| 首行缩进 | **126px** | 2em |
| 左右边距 | **63px** | 24dp（= 引擎 `do7/e.g(ctx,0x18)`） |
| 上下边距 | **105px** | 40dp（= 引擎 `do7/e.g(ctx,0x28)`） |
| 内容宽 `contentW` | 954px | 1080 − 2×63 |
| 内容高 `contentH` | 2190px（引擎口径）/ 2187px（UI 口径：2400−116−97） | 取 2190；差 3px 不影响页容量 |
| 每行字数（普通行） | **15** | 954/63 = 15.14 → 15 |
| 每行字数（段首行） | **13** | (954−126)/63 = 13.14 → 13 |
| 每页行数 | 15（理论）| 2190/138 = 15.87 → 15 |
| 章标题 | 1.47em / 宋体 / bold / `margin-top 46px` / 与正文间距 `64px` | `[A:design-tokens.md §8.3]` |
| 章首页实测正文行数 | 12 行（标题占位 3 行）| `[C:reader-spec.md §2.2]` |

### 1.2 排版参数（用户可调 → CSS/设置映射）

| 参数 | 取值 | 来源 |
|---|---|---|
| 字号 `fontSizeDp` | 19 档 `13,15,17,18,19,20,21,22,23,24,25,26,27,28,29,32,36,40,44` | `[C:reader-spec.md §4.3]` |
| 行距档 `lineSpacingMode` | `-1/0/1/2` 四档。**在 24dp 下实测行 pitch = 113/129/138/153 px**（对应"小/较小/适中/大"） | **实测**：`research/interaction-records/reader-interactions.md §4`（E 组 2026-11-23 设备实测）；CSS 声明见 `[C:reader-spec.md §4.2]` |
| 段距（额外） | `-1/0/1/2` → **实测 41/49/50/63 px**（24dp 下） | 同上（实测）。**注意：与 CSS `p{margin:0.41em 0}` 推导值（37.8/37.8/51.7/51.7）不符**，见 §2.5 |
| 页边距档 `pageMarginMode` | 0..4（小/适中/较大/大/智能匹配）→ **实测正文左右 ink 边距 20 / 24 / 28 / 32 dp**（55/65/75/86 px）；智能匹配=提示后自适应，复刻等同"适中" | **实测**：`reader-interactions.md §4`；原版键名与档位定义见 `[E:reader-mechanics.md §3.2]` |
| 字号步进 | A+ / A− 每次 **±1 dp**（实测 24→25→26→27），取值必须落在 19 档数组内 | **实测**：`reader-interactions.md §4`；数组见 `[C:reader-spec.md §4.3]` |
| 对齐 | 两端对齐，末行左对齐 | `[A:design-tokens.md §8.3]` `.body{text-align:justify}` |
| 标点挤压 | **不做**（原版 `InlinePunctuationCompressType` 默认 `kDisable`） | `[E:reader-mechanics.md §1.2]` |

### 1.3 主题（7 档，颜色表照抄实测）

`themeId 1..7` 与 `[C:reader-spec.md §4.1]` 一一对应：底 `#F6F6F6/#E8E3CE/#E4F0D8/#D8E4F0/#0E0E0E/#1A1A1A/#262626`；正文 `#000/#141000/#000/#000/#B7B7B7/#808080/#8C8C8C`；高亮 `#FA6725/#CC8114/#65992E/#3D85CC/#99FA6725/…`（`[A:design-tokens.md §3]`）。
**主题只改颜色与控件色调，不触发重排**（`themeId` 不进 `layoutFingerprint`）。

---

## 2. 分页算法

### 2.1 方案比较（为什么不用"整章一个 StaticLayout 再切页"）

| 方案 | 做法 | 问题 | 结论 |
|---|---|---|---|
| S1 整章长 Layout 切页 | `StaticLayout` 一次排全章，按 `contentH` 切 | 页边界会落在行中间（`contentH` 不是 pitch 整数倍）→ 需"切点吸附"；章标题/段间距/图片 break 规则无法表达；无法给出"每页首行是第几段第几行"的锚点（只能反查 `getLineForVertical`，可行但更绕） | 不选 |
| S2 逐段测量 + 逐行装页 | 每段单独测量得到行列表，再按行高把行装进页 | 行信息天然带 `(paragraph, lineInPara, charStart/End)`，**直接满足锚点需求** `[G:data-models.md §2.4]`；断页严格按行（与实测"按行断页"一致 `[E:reader-mechanics.md §1.2]`） | **采用** |
| S3 逐字测量手写全流程 | 完全自己算断行 + 断页 | 中英混排、emoji、超长英文单词、组合字符的边界处理成本高 | 不选（作为 S2 的断行内核局部使用） |

**采用 S2**，并把它拆成三个可独立测试的组件：

```
ChapterContent ──▶ TextBreaker (纯 Kotlin, 断行)  ──▶ PageComposer (纯 Kotlin, 装箱)
                          ▲
                          │ 依赖
                   LineMeasurer (Android, 字宽查询)
```

| 组件 | 职责 | 依赖 | 可测性 |
|---|---|---|---|
| `LineMeasurer`（接口） | 给定字符/字符串返回宽度（px）、字体度量 | Android `Paint` | androidTest |
| `CjkTextBreaker` | 按"中文按字、西文按词、禁则"断行，产出 `BreakedLine(charStart,charEnd,width)` | `LineMeasurer` | **JVM 单测**（假 measurer：CJK=1em、latin=0.5em） |
| `PageComposer` | 把段落行列表装箱成页（含段间距、章标题块、图片 break），产出 `PageSlice` | 无 | **JVM 单测** |

### 2.2 断行（`CjkTextBreaker`）

规则（依据 CSS `.body{text-indent:2em; text-align:justify; font-size:1em}` 与实测每行字数 `[C:reader-spec.md §2]`）：

1. **字符宽度**：CJK 全宽字符（含中文标点、全角符号）= `1.0 × fontSizePx`；ASCII 可见字符 = `LineMeasurer.measure(char)`；组合/emoji = `measure`。
2. **首行**：可用宽 = `contentW − 2×fontSizePx`（缩进 2em）；后续行 = `contentW`。
3. **断行**：累加宽度，超过可用宽则在本行已放字符处分行（不是硬切 em 宽度）；这样在 24dp 时自然得到 15/13 字，与实测一致。
4. **禁则（避头尾）**：行首禁止 `，。、；：？！）】》」』%‰`；行尾禁止 `（【《「『`。命中时把前一字符挪到下一行（悬挂挤压**不做**，与原版默认关闭标点压缩一致 `[E:reader-mechanics.md §1.2]`）。
5. **西文词不拆**：连续 ASCII 视为一个"词"，词宽 > 可用宽时才按字符硬拆（罕见）。
6. 不做孤行/寡行控制（原版是否做**未验证** `[E:reader-mechanics.md §6.1]`）→ 记录为容许差异。

### 2.3 装页（`PageComposer`）

```
输入：blocks（含 title / paragraph / quote / image）+ 排版参数 + contentW/contentH
输出：List<PageSlice>，PageSlice = 页顶字符锚点(blockIndex, charOffsetInBlock) + lines[]
```

行高模型（查表 + 线性缩放，依据 E 组实测，见 §2.5）：

```
linePitch  = round(pitchTable24[mode] * fontSizeDp / 24.0)   // 24dp 表: -1→113, 0→129, 1→138, 2→153
paraGap    = round(gapTable24[mode]   * fontSizeDp / 24.0)   // 24dp 表: -1→41,  0→49,  1→50,  2→63
titleHeight= 46px + round(1.47 * fontSizePx) + 64px          // 原版绝对值 46/64px，不随字号缩放
```

装页规则：

1. 章标题**独占当前页顶部**，且**每章第一页必从标题起**（`[E:reader-mechanics.md §1.2]` 观察"章标题独占新页"）。
2. 页内 y 游标从 0 开始；每放一行 `y += linePitch`；跨段时先 `y += paraGap`（**页首第一条段不加段间距**，等价 CSS margin collapse；此处**未实测**，标为设计选择，若 C/E 组后续证明页首有间距，改一个布尔常量）。
3. 当 `y + linePitch > contentH` → 换页（**严格按行断页**；段落可跨页）。
4. `image` 块：`break-before:always` / `break-after:always`（`[E:reader-mechanics.md §1.2]` CSS 证据）→ 图片永远独占一页；图片高度按"页高 − 图注行高"等比缩放，超页高则整体缩小。
5. `quote` 块沿用正文行高，仅字体族与颜色不同（`Kaiti`/`text 70%`）。

页容量自检（24dp/"适中"档）：`linePitch = 138`（实测值，见 §2.5 查表）→ `contentH 2190 / 138 = 15.87 → 15 行`，与理论 15 行一致；章首页 = 标题块(46+92.6+64≈203px) + 其余空间 ≈ 13 行理论值，实测 12 行（另有段间距损耗）→ **页容量断言用"章首页 11–13 行、满页 15 行"区间**，不硬编码单个数字。

### 2.4 页码口径（与视觉差异的取舍）

原版底栏显示 `1/8696`（全书页序/全书总页数）`[E:reader-mechanics.md §4.2]`，这需要**全书预分页**（566 章 × 每章 15 页 ≈ 8500 页的测量），成本与收益不成比例；而且原版**自身提供**"显示章节页数 / 章内已读百分比 / 章首页数 / 本章字数"等可选口径 `[C:reader-spec.md §4.5]`。

**裁决**：默认 `key_reader_progress_type = 0` → 底栏显示 `章内页 / 章内页数`（如 `3/15`）；提供 `2 = 百分比`（如 `21%`）。**不实现全书页序**。
- 好处：分页只在"当前章 + 预取章"范围发生（延迟可控），与缓存策略天然对齐；
- 代价：底栏文案与截图 `1/8696` 不同 → 记为**视觉差异项**（在验收报告"与原版差异清单"中登记，理由=原版支持的另一种进度样式）；
- 若主控要求全书页序：需要新增 `book_page_index` 后台预分页任务（复杂度 XL，见 `implementation-plan.md` 未排入 P0）。

### 2.5 行距映射：**用实测表，不用单一 em 公式**（本设计最关键的取舍，已按 E 组实测修订）

**事实演变**（必须记录，避免下次又走回公式）：
1. C 组静态阶段用拟合公式 `pitch = fontSizePx × (自然行高em + lineSpaceEm)`，在"适中"档拟合出 `自然行高em = 1.50`（138/63 = 2.19 = 1.50+0.68）`[C:reader-spec.md §2.1]`。
2. E 组设备实测四档后，这个"单一常数"模型**被证伪**：24dp 下实测 pitch = **113 / 129 / 138 / 153 px**。反解各档的"自然行高系数"得 **1.451 / 1.548 / 1.510 / 1.429**，并非常数；段距额外值实测 **41 / 49 / 50 / 63 px**，也不等于 CSS `2×0.41em = 51.7px` 的推导值。`[E:reader-interactions.md §4]`
   → 结论：原版引擎的"行距档 → pitch"映射**不是简单的线性 em 叠加**（很可能含按档位取整/字高补偿，具体规则在 native 引擎内，**不可验证**）。**复刻不得再拿一条公式去拟合四档。**

**采用模型：查表 + 线性缩放 + 行盒内居中**

```
// 1) 24dp(=63px @420dpi) 基准查表，来自 E 组实测
pitchTable24 = { -1: 113, 0: 129, 1: 138, 2: 153 }      // px
gapTable24   = { -1:  41, 0:  49, 1:  50, 2:  63 }      // px（段间额外）

// 2) 其他字号：按字号线性缩放（近似规则，待 T13 用 2–3 个字号实测校验后修正）
pitch = round(pitchTable24[mode] * fontSizeDp / 24.0)
gap   = round(gapTable24[mode]   * fontSizeDp / 24.0)

// 3) 字形在行盒内垂直居中（必须，因为复刻用系统字体，度量与原版字库不同）
baseline_y = lineTop + (pitch − (descent − ascent)) / 2 − ascent   // ascent 为负
```

- 为什么仍要"行盒居中"：原版渲染字体是从服务端下载到 `files/font/` 的"方正悠黑"（约 27MB，`[G:data-models.md §2.7]`），**复刻既拿不到也不应复用**；系统 `sans-serif` 的 ascent/descent 与之不同，若直接按字体度量排，行距会漂移。居中后 pitch 只由查表决定，与字体无关。
- 档位与 UI 的对应：`reader_lib_key_line_spacing_mode` = `-1/0/1/2` ↔ UI "小/较小/适中/大"（实测选中"适中"时 MMKV=1 `[E:reader-interactions.md §4]`）。

副作用与容许差异（写进验收报告）：
1. **字形本身不同**：字宽（CJK 1em）一致、字形不同。这是**版权/资产限制导致的不可消除差异**，不做伪造、不替换成近似商业字体。
2. 行内基线相对位置可能 ±2px；验收以 **行 pitch、每行字数、每页行数、首行 y** 为准。
3. 非 24dp 字号的 pitch 靠线性缩放近似，**存在 ±2px 风险**；T13 的验收要求至少覆盖 3 个字号（如 20/24/32dp）与 4 档行距的交叉实测（16 组里抽 6 组）。
4. 取整：pitch 固定为整数像素，避免 15 行累积误差（原版引擎取整规则**未知** `[E:reader-mechanics.md §6.1]`）。

---

## 3. 关键流程

### 3.1 入口链与打开阅读器

**实测入口链**（E 组 2026-11-23 设备实测，修正了此前"点书直达阅读器"的初判）`[E:reader-interactions.md §1]`：

```
书城/书架/搜索 → 点书 → BookDetailActivity（书籍详情页）
   → 「开始阅读/免费阅读」→ ReaderActivity 书封页（封面大图/书名/作者/评分/简介/热门书评 + 「← 左滑开始阅读」）
   → 左滑 → ReaderActivity 正文
阅读历史 → 点书 → ReaderActivity 正文（直接恢复到上次位置，无书封页）
```

对应实现：`openDetail(bookId)`（→ `BookDetailActivity`，属 `:feature:detail`）与 `openReader(params)`（`showCover=true` 时先出书封页）；历史/继续阅读传 `showCover=false`。

```
ReaderActivity.onCreate(intent.params: ReaderLaunchParams)
 ├─ 读 ReaderSettingsStore（StateFlow 快照）
 ├─ 计算 layoutFingerprint
 ├─ 若 showCover=true → 渲染书封页（DetailCoverView + 左滑手势），等待左滑
 ├─ 进度解析（data-schema.md §3.4）：
 │    DB reading_progress → SP key_last_chapter_id_list → 书架首本
 ├─ ChapterRepository.getChapter(bookId, chapterId)   // 内存 → 文件(TTL24h) → MockApi
 ├─ Paginator.paginate(chapter, params)  →  Result<List<PageSlice>>  (Default 调度器, 可取消)
 └─ 计算初始页：指纹相同→page_index；否则→锚点定位 → ReaderPageView.render(page)
```

### 3.2 重排（设置变化 / 屏幕旋转 / 系统字号变化）

```
onSettingChanged(setting)
 ├─ 立即更新 UI 控件（滑杆/色板即时反馈，不等重排）
 ├─ fingerprint 变化 → 取消进行中的分页 Job
 ├─ 记录当前锚点 anchor = (paragraphIndex, charOffsetInParagraph, lineInParagraphOffset)
 ├─ 重新 paginate(当前章, 新参数)
 ├─ targetPage = anchorToPage(anchor)          // 见 §4
 └─ ReaderPageView.setPage(targetPage, 保持滚动/无动画)
```

防抖：连续拖字号滑杆时 `debounce(120ms)` 再重排（**设计选择**；原版行为未实测）。
**先渲染旧页还是先转圈**：重排 < 60ms 时直接渲染新页（无 loading），> 60ms 才显示骨架 —— 阈值待 H 组实测调整。

### 3.3 章节切换与书末

| 事件 | 行为 |
|---|---|
| 翻到本章最后一页再翻 | 加载下一章 → 从第 1 页开始（原版 `loadData=true, interceptTurnPage` `[E:reader-mechanics.md §2]`） |
| 本章第 1 页再往前翻 | 加载上一章 → 显示**上一章最后一页**（需要上一章已分页；否则先分页再跳末页） |
| 全书最后一页 | 显示原版式提示 `已到最后一页` `[E:reader-mechanics.md §5]`，**不实现 `BookEndActivity`**（书末页不在范围，见 ARCHITECTURE §2.2） |
| 目录点击 | 跳章 → 只加载并分页目标章（**不预分页全书**；目录项"读到 X%"来自 `chapter_progress`） |

### 3.4 退出与进度
`onStop`/切章 → `ProgressRepository.flush()`；`AppLifecycle.onStop` 再兜底一次。详见 `data-schema.md §3.5`。

### 3.5 错误态与离线（依据 E 组缓存/离线研究）

| 情况 | 原版证据 | 复刻行为 |
|---|---|---|
| 章节未缓存 + MockApi 失败 | 阅读器有 `error_layout`（`CommonErrorView`），属性 `enableRefreshWhenNetworkBetter="false"` → **网络恢复不自动刷新，必须手动点重试**；文案 `网络出错，请点击重试` `[E:reader-cache-offline.md §3]` | 显示错误视图 + 手动"重试"按钮；不自动轮询、不自动刷新 |
| 章节已缓存且未过期（<24h） | 本地负载命中 → 正常渲染，与在线无差别（推断）`[E:reader-cache-offline.md §4]` | 直接渲染，不调用 MockApi |
| 缓存已过期（>24h） | 视为过期需联网重拉；离线则走错误路径 `[E:reader-cache-offline.md §4.3]` | 同错误路径（本复刻无离线配额概念） |
| 离线配额（时长/章节数） | 原版有"离线阅读权益已到期/离线时长已用完"等文案 `[E:reader-cache-offline.md §2]` | **不复刻**（无服务端权益体系），登记为差异 |
| 章节流中断的推广卡 | 原版离线时可能插入"免费好书，尽在番茄"推广卡 `[E:reader-cache-offline.md §2]` | **不复刻**（广告类内容不在范围） |
| 设置改动导致重排 | 原版页数会变（实测行距切换后全书页数 8694→9727）`[E:reader-cache-offline.md §5]` | 复刻重排当前章，位置按 §4 锚点保持；全书页数概念不存在（§2.4 口径） |

---

## 4. 重排后的位置保持算法（验收重点）

```
输入：anchor = (chapterId, paragraphIndex, charOffsetInParagraph, lineInParagraphOffset?,
                charOffsetInChapter, 旧 pageIndex, 旧 layoutFingerprint)
输出：新排版下的 targetPageIndex + 页内高亮（可选）

1) 若 旧fingerprint == 新fingerprint 且 旧pageIndex 有效：
     candidate = pageIndexOf(anchor 所在行)
     若 candidate == 旧pageIndex → 直接返回（快路径，无定位开销）
     否则仍以 candidate 为准（数据漂移保护）

2) 段落定位：
     if paragraphIndex < blocks.size → block = blocks[paragraphIndex]
     else → 用 charOffsetInChapter 在"章节全文"中定位到字符 → 反查 block + block 内偏移
     else → 章首（与引擎"无缓存定位失败跳转章首"一致 [E:reader-mechanics.md §2]）

3) 段内行定位：
     line = lineOfChar(block, charOffsetInParagraph)    // 用当前排版的行首字符区间查表
     if 找不到 → line = clamp(lineInParagraphOffset, 0, 段末行)
     （lineInParagraphOffset 只是**兜底**，主锚点是字符偏移：字符偏移在重排后仍然成立，
       行偏移在重排后含义已变）

4) 计算全局行号 → 查 pageOfLine[globalLineIndex] → 返回页号
```

**不变式（写成单元测试）**：
- 对任意 `(paragraphIndex, charOffsetInParagraph)`，在任意两组排版参数下，重排后目标页必须**包含**该字符；
- 章内字符偏移 `charOffsetInChapter` 在重排前后保持指向同一字符；
- 反复"改字号→改回"应回到同一页（幂等）。

**边界**：`charOffsetInChapter` 是跨段落兜底，但当章节内容被 mock 数据更新（`chapters` upsert）时可能越界 → 回退章首并在 debug 日志记录。

---

## 5. 翻页动画（5 模式）

UI 已实测 5 个选项与顺序：`仿真 / 覆盖 / 平移 / 上下 / 无动画`（默认 2=覆盖）`[C:reader-spec.md §4.4]`。

| mode | 实现 | 说明 |
|---|---|---|
| 2 覆盖（默认） | 新页 Bitmap 从右向左平移入屏，叠在旧页上；旧页不动 | 最简单的双 Bitmap 合成 |
| 1 仿真 | 双 Bitmap + 折角裁剪：用 `Canvas.clipPath` 裁出折线区域，折角处画渐变阴影；`Paint` 反锯齿 | **参数待 D**（卷曲半径/阴影强度/时长）。首版可用"覆盖 + 折角阴影"近似，控件与参数集中在 `CurlPageAnimator` |
| 3 平移 | 两页同速平移，旧页移出、新页移入 | |
| 4 上下 | 垂直方向同 mode 2/3 的位移合成；连续滚动模式下用 `overScroll` 边界（复刻不做原版 `leftOverScroll=164dip/…` 的过滚动参数 `[E:reader-mechanics.md §5]`，简化为 `EdgeEffect`） | |
| 5 无动画 | 直接切页 | |

**渲染策略**：每页在分页后异步渲染成 `Bitmap`（尺寸=内容区），动画只操作 Bitmap，不在动画帧里做文本绘制。位图缓存见 §6。

**手势与点击（已由 E 组设备实测，推翻"左中右三分区"假设）** `[E:reader-interactions.md §2]`：

| 操作 | 原版实测行为 | 复刻实现 |
|---|---|---|
| 单击正文任意处 | **呼出/收起菜单**（顶部导航 + 底部面板），(540,1200) 两次稳定开/关 | 单击 = toggle 菜单 |
| 水平滑动 | 上一页/下一页；**控件为 `HorizontalAndVerticalScrollView` + `frame_pager`，滑动阈值很短（实测 180ms 内滑 750px 即翻页）** | 滑动翻页，阈值参考 `velocityX > 0.6px/ms` 或位移 > 内容宽 × 0.18 |
| 点击左/右边缘 | 原版只有 `view_left_tip/view_right_tip/view_top_tip/view_bottom_tip` 四个 **1px 边缘提示区**，**点击左右区域并不翻页**（实测未触发） | **不实现"左中右三分区点击"**；边缘区仅用于提示/将来扩展 |
| 垂直滑动 | 在"上下"翻页模式下滚动 | 上下模式下滚动翻页 |
| 长按 | 正文长按选词/划线本次未实测（`key_highlight_enabled=0`） | 不做选词/划线（范围外） |

**书封页（ReaderActivity 的封面态）**：`← 左滑开始阅读` 提示 → 左滑后进入正文 `[E:reader-interactions.md §1.2]`；复刻在 `MODE_COVER` 态实现同一手势与提示条。
**边界**：首页再往前/末页再往后触发原版提示文案 `已到第一页` / `已到最后一页` `[E:reader-mechanics.md §5]`。
**动画参数**：时长/插值/卷曲半径**仍待 D**（E 组只确认了"选中态"，未做 screenrecord 抽帧 `[E:reader-interactions.md §7]`）。当前占位：`TURN_DURATION_MS = {cover:250, slide:300, curl:350}`，集中在 `ReaderAnimConfig`。

---

## 6. 预加载与缓存衔接

### 6.1 三级缓存

```
① 内存：当前章 PageSlice 列表 + 前/后各 1 章预分页结果 + 页 Bitmap LRU(5)
② 文件：章节正文（TTL 24h，data-schema.md §5）+ 目录（TTL 24h）
③ 后端：MockApi（assets JSON）
```

| 触发 | 预取动作 |
|---|---|
| 进入某章并分页完成 | 若用户已翻到 `page >= 总页数−1`，后台预取下一章正文 + 预分页 |
| 向前翻到第 1 页 | 预取上一章正文 + 预分页（为了拿到"上一章最后一页"） |
| 页 Bitmap | 当前页 ±2 预渲染（主线程只 blit） |
| 内存压力 | `onTrimMemory` 清 Bitmap LRU（保留 PageSlice） |

### 6.2 分页缓存的失效
`Paginator` 以 `(chapterId, layoutFingerprint)` 为 cache key（LruCache size=4 章）。设置一变 → 整个 cache 自然失效（key 变化），无需手动清理。

### 6.3 线程
分页与 Bitmap 渲染在 `Dispatchers.Default`，串行化（`Mutex`）；`ReaderPageView` 只在主线程 `onDraw`。分页 Job 在新请求到来时 `cancel()`（配合 `ensureActive()` 在装页循环里检查）。

---

## 7. 阅读器 UI 组成（结构由实测给定，给实现者参考）

| 层 | 组件 | 实测关键值 |
|---|---|---|
| 正文 | `ReaderPageView`（自绘） | 内容区 `[63,105]–[1017,2295]`（左右 24dp、上下 40dp） |
| 顶栏 | `ReaderTopBar`：返回（13×26px）+ 书名（14sp，`32DA` 次要色） | 高 44.2dp，**无背景色**（纸色透出）`[C:reader-spec.md §1]` |
| 底栏 | `ReaderBottomBar`：页码 14sp 左（24dp 边距）+ 时间/电量 右 | 高 37dp `[C:reader-spec.md §1]` |
| 菜单层 | 顶部条：返回 / 加入书架 / ~~下载·听书~~ / ~~UGC 开关~~ / 更多（实测 5 项 `[E:reader-interactions.md §3]`）+ 底部面板（进度条 57.9dp + 三格 46.5dp） | `[C:reader-spec.md §3]`；**复刻保留 返回/加入书架/更多 三项**，删除项登记为差异 |
| 听书悬浮球 | 原版菜单态显示 56dp `listen` 悬浮球（`[C:reader-spec.md §3]`） | **不复刻**（听书范围外）→ 差异 1 项 |
| 目录弹层 | 头部（书封 43.8×65.9dp）+ 详情/目录/笔记 tab + 列表项 74.7dp | `[C:reader-spec.md §5]`；**"笔记"tab 不做**（范围外）→ 只留 详情/目录 两个 tab，记录差异 |
| 设置面板 | 亮度、护眼、字号（A−/值/A+ 胶囊 82.7×31.6dp）、字体、颜色（7 色板 32dp）、背景（**不做**）、翻页（5 格）、其他 | `[C:reader-spec.md §4]` |
| 间距面板 | 行段间距（小/较小/适中/大，**不做"自定义"**）+ 页面边距（5 档） | `[C:reader-spec.md §4.2]` |

面板底色 = 当前纸色（本 App 最显著差异化视觉 `[C:visual-spec.md §8.7]`），控件底 `#DAD6C1`（实测 `[C:reader-spec.md §4.1]`，作为 `Tokens` 的 `reader.control.bg` 派生规则：`themeBg` 压深一档，逐主题取值**待 C 补测**）。

---

## 8. 测试策略

| 层 | 用例 | 断言 |
|---|---|---|
| JVM（`core/util` + `feature/reader` 纯逻辑） | `CjkTextBreaker` | 24dp/420dpi 假测度下：普通行 15 字、段首行 13 字；禁则生效（行首无逗号） |
| JVM | `PageComposer` | 15 行/页；段间距按档位表（24dp：41/49/50/63）；标题页容量 11–13 行；anchor→page 幂等 |
| JVM | 位置保持 | §4 三条不变式 |
| androidTest | 真实 `LineMeasurer` | 24dp 下四档行距 pitch = **113/129/138/153 ±2**、段距额外 = **41/49/50/63 ±2**、普通行 15 字、段首行 13 字、满页 15 行（`[E:reader-interactions.md §4]` 实测为基准） |
| androidTest | 页边距 5 档 | 正文左右 ink 边距 = **20/24/28/32 dp ±1**（智能匹配按适中处理） |
| androidTest | 渲染 | 截图与 `research/screenshots/original/022-reader-page/screen.png` 比对（字体不同 → 只比几何：行带位置/首行 y/缩进 x，不比字形） |
| androidTest | 进度恢复 | 24dp→28dp→24dp 后页码/锚点回到原页；杀进程重启后恢复同一位置 |

**验收口径**：几何指标用像素测量脚本（复用 C 组 `_reader_pixels.py` 思路），字形差异单列为"不可消除差异"。

---

## 9. 性能预算（待 H 组校准）

| 指标 | 目标 | 测量点 |
|---|---|---|
| 一章（2000 字 / 约 13 页）分页耗时 | ≤ 60ms（中端） | `Paginator.paginate` 前后打点 |
| 页 Bitmap 渲染 | ≤ 8ms/页 | 预渲染任务打点 |
| 翻页动画帧率 | ≥ 55fps（覆盖/平移） | `Choreographer` 采样 |
| 进入阅读器首帧（已缓存） | ≤ 300ms | Activity onCreate → 首帧 |
| 内存增量（阅读器常驻） | ≤ 40MB（PageSlice + 5 Bitmap + 章节文本） | `Debug.MemoryInfo` |

以上为**设计预算**，H 组返回后用实测替换（`PerfConfig` 集中管理：Bitmap 缓存数量、预取章数、是否预渲染、重排 loading 阈值）。

---

## 10. 未解决项（已按 E 组实测更新）

**已回填（不再待补）**：
- 4 档行距实测 pitch 与段距：113/129/138/153 与 41/49/50/63（`[E:reader-interactions.md §4]`）；
- 5 档页边距实测：20/24/28/32 dp（同上）；
- 字号步进：±1 dp；单击/滑动/边缘点击的真实行为（同上 §2）。

**仍待补**：
1. **待 D**：翻页动画时长/插值/卷曲半径/阴影（E 组只确认选中态，未抽帧 `[E:reader-interactions.md §7]`）；其它页面的交互反馈（Toast/按压态）。
2. **待补测**：非 24dp 字号 × 4 档行距的交叉 pitch（当前用线性缩放近似，误差可能 ±2px）；页首/页尾是否计段间距；控件底 `#DAD6C1` 在其余 6 个主题下的取值。
3. **待 H**：分页/渲染/内存实测，决定是否降级（关闭预渲染、缩小 Bitmap 缓存）。
4. **未验证**：原版孤行/寡行处理；末行是否两端对齐；原版引擎行距映射为非线性（本次实测已证伪线性模型），其内部规则在 native 引擎内**不可验证**。
5. **分歧记录**：E 组建议把 `themeId` 纳入排版缓存签名 `[E:reader-cache-offline.md §6.2]`；本设计**不纳入** `layoutFingerprint`，依据是 7 档主题实测只改底色/字色、行距字号不变（`[C:reader-spec.md §4.1]`），且实测"换主题不重排"。若后续发现主题伴随排版变化，需同步修改 `data-schema.md §3.3`。
6. 仿真翻页视觉精度低于原版（原版为引擎级卷曲），首版按"折角近似"交付，需主控确认接受。
