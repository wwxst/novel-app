# 技术方案比较与裁决（options-comparison）

> **文档状态**：这是 Android 应用内部的 UI 技术选型记录，当前仍以 Kotlin + View + 自绘阅读器为正式架构。它不是 iOS / Web / Flutter 的跨平台路线决策；跨平台旧评审已归档，见 [文档索引](../docs/DOCUMENT-INDEX.md)。

- **任务**：task-6 / P3-I 技术架构选型与实现计划（子项 1、2）
- **负责人**：architect（I 组）
- **时间**：2026-11-23
- **证据范围**：只读已完成研究，不新增逆向、不驱动模拟器。引用来源：
  - A 组：`research/apk-analysis/{static-overview,design-tokens,native-and-assets,components-routing,callchains}.md`；阅读器 CSS 原文 `research/apk-analysis/reader-css/*`
  - B 组：`research/page-inventory/page-inventory.md`、`research/product-map/{feature-map,navigation-skeleton}.md`
  - C 组：`design-spec/original/visual-spec.md`、`design-spec/original/pages/01..10-*.md`、`design-spec/original/reader-spec.md`
  - G 组：`research/reverse-engineering/{data-models,storage-schema,data-flow}.md`
  - E 组（P2-E 已返回部分）：`research/reverse-engineering/reader-mechanics.md`、`design-spec/original/reader-spec.md`
  - 环境：`reports/environment-baseline.md`（工具链实测）、`implementation/android/`（冒烟工程）
- **覆盖边界**：只比较「UI 技术栈 + 阅读器渲染载体」这一个架构维度；数据库/KV/缓存的选型见 `data-schema.md`，阅读器算法见 `reader-engine-design.md`。
- **未解决项**：D（交互反馈）、F（状态机）、H（性能/兼容性）三组结论未返回，凡依赖它们的裁决在本文件 §6 标「待补」。E 组在本次产出期间返回了阅读器交互/离线的设备实测（`research/interaction-records/reader-interactions.md`、`research/reverse-engineering/reader-cache-offline.md`），已用于校正阅读器相关裁决（见 §6 与 `reader-engine-design.md`）。

> 引用约定：`[A:design-tokens.md §3]` 表示 `research/apk-analysis/design-tokens.md` 第 3 节。所有"观察"事实带来源；本文件新增的判断一律标「设计选择」并给出它依据的观察事实。
> **禁止**用「业界惯例」当理由：凡无法落到研究事实的论证，本文件一律不写。

---

## 0. 决策摘要（先给结论）

| 项 | 裁决 |
|---|---|
| UI 技术栈 | **方案 A：Kotlin + 传统 XML View 体系**（ConstraintLayout/RecyclerView/ViewPager2 + Fragment），**统一使用 View**，不引入 Compose |
| 阅读器正文载体 | **自绘 View + 自建分页引擎**（逐段 StaticLayout 测量 + 逐行拼页 + Canvas 绘制），**不用 WebView** |
| 阅读器设置/进度 | Room（结构化）+ SharedPreferences 封装（MMKV 等价 KV），见 `data-schema.md` |
| 后端 | 本地 assets JSON 的 `MockApi`（默认）+ JVM 单测里的 MockWebServer，不接入原版服务 |
| 皮肤 | App 级 LIGHT/DARK + 阅读器 7 档主题；**6 套皮肤集合只实现 `global`（= `standard`）一套** |
| 导航 | 单主 Activity + Fragment 主导航（3 个底部 tab）+ 独立 Activity 承接二级页，路由契约照 `NsAppNavigator` 的最小集缩减 |

一句话理由：**原版阅读器正文是 native 排版引擎（不是 WebView），复刻的最短可信路径是"和它同构的自绘分页"；而原版页面实测数值全部来自 View 的 dp 资源与 XML 布局，View 是该数值体系的原生表达。**

---

## 1. 候选方案定义

| 方案 | 构成 | 说明 |
|---|---|---|
| **A. View** | Kotlin + XML/ViewBinding + ConstraintLayout + RecyclerView + ViewPager2 + Fragment；阅读器自绘 View；Room + SharedPreferences | 本文件推荐 |
| **B. Compose** | Kotlin + Jetpack Compose（Material3 仅取壳，主题自建）；阅读器用 Compose Canvas / `TextMeasurer` 自排 | 声明式 UI |
| **C. WebView/H5** | 正文用 WebView 加载本地 HTML + CSS 排版；其余页面仍是原生（否则无法复用实测 dp 数值） | 正文 H5 |
| **D. 混合** | View 壳 + Compose 内容页 + WebView 正文（三套栈并存） | 作为对照，用于说明"部分采用"为什么不划算 |

---

## 2. 证据前置：决定选型的 7 条事实

这 7 条是后面所有评分的唯一事实依据。

**F1 原版阅读器正文不是 WebView，是 native 排版引擎 + 私有 CSS 方言。**
`libtttext.so` / `libTTHtmlParser.so` / `libskity.so` 存在于 arm64 split，且 `assets/` 内 7 份排版 CSS 使用了非标准属性 `line-space`、`theme-color:colorN#alpha`、`font-family:Songti/Heiti/Kaiti`（别名而非字体文件），因此判定为 native 引擎消费的私有方言。[A:native-and-assets.md §2.4][A:design-tokens.md §8.1][A:static-overview.md §3.5]
→ 含义：**"把原版 CSS 直接塞进 WebView"在技术上不成立**，CSS 必须改写为 `line-height`/`color`；WebView 的核心优势（复用 CSS）被证伪一半。

**F2 排版数值是像素级的硬约束，且已实测锚定。**
字号 24dp=63px、行 pitch **138px**=2.19em（"适中"档）、段间距额外 **51–52px**、首行缩进 **126px**=2em、左右边距 **63px**=24dp、内容宽 954px、每行 15 字（段首 13 字）、内容高 2187px、章标题 1.47em/宋体。[C:reader-spec.md §2][C:reader-spec.md §2.2]
（E 组后续设备复测补齐了四档行距与 5 档页边距的实测值，见 `reader-engine-design.md §1.2`；结论不变，反而强化了"硬约束"判断。）
→ 含义：任何方案都必须能**精确控制到"每行多少字、每页多少行、行盒 pitch 多少 px"**，而不是"大致像"。

**F3 分页口径与位置恢复依赖段落级锚点，不是页码。**
进度行同时存 `chapter_id / chapter_index / page_index / paragraph_id / line_in_paragraph_offset / start_container_index / start_element_index / start_element_offset`，重排后按段落锚点重新定位再算页码；`DefaultFrameController` 有 `定位内容到: chapterId`、`有缓存，定位到第 N 页`、`精确定位到句子: … offset: …` 等日志字符串。[G:data-models.md §2.4][E:reader-mechanics.md §1.3/§2][G:data-flow.md §2.4]
→ 含义：阅读器必须有**我们自己的行/段坐标体系**，且该坐标要能被外部（DB）持久化。WebView 的行坐标由 Blink 内部持有，跨进程/跨重启不可稳定复现。（此为推断，依据是 F2 的数值精度 + F3 的坐标需求。）

**F4 底部导航是纯文字、44dp、无图标**（实测），尽管 `assets/main_bar_lottie/` 里有 5 组 tab 的 Lottie 动画资源。[C:visual-spec.md §5][A:native-and-assets.md §4.5]
→ 记录为**争点**：静态资源与实测结论冲突，复刻以 C 组实测为准（纯文字），Lottie 不复用。影响：导航栏渲染成本极低，任何 UI 栈都能做，因此该事实**不能**用来区分方案 A/B。

**F5 皮肤是 6 套集合 × 5 底色 × 5 角色槽位，靠资源名 `_dark` 后缀 + 运行时换肤，不用 `values-night`。**
`token_reader_<set>_<role>_<bgName>` 共 196 个；`global` 与 `standard` 的 5 组底色值完全相同（`#F6F6F6/#E8E3CE/#E4F0D8/#D8E4F0/#0E0E0E`）；阅读器设置面板实测 7 个色板 = 白/米黄/豆绿/淡蓝/3 档夜间。[A:design-tokens.md §3][C:reader-spec.md §4.1]
→ 含义：换肤是**运行时属性替换**（大量 View 的颜色/背景/drawable 随主题变），不是"重绘一棵树"。

**F6 原版 UI 是混合栈，但实测覆盖范围内的页面数值来自 View 资源。**
一方面：145,058 类 / 7,625 个 layout XML / 655 Activity / 452 自有 Fragment / `MainFragmentActivity` + `ViewPager` 主容器；阅读器 `ReaderOverScrollView → FramePager → reader_lib_pageview` 层级与 `overScroll` 参数在 XML 里。[A:static-overview.md §5][A:native-and-assets.md §4.8][A:static-overview.md §1][Env:environment-baseline.md §4][E:reader-mechanics.md §5]
另一方面：首页爆款 feed 卡是 KMP Compose 实现，C 组只能用像素反推 ±1sp，无 XML 可读。[B:page-inventory.md「MALL 域默认结构」][C:visual-spec.md §9]
→ 含义：**"原版是纯 View 体系"这个说法不准确**；准确说法是"宿主/阅读器/二级页是 View，部分 feed 卡是 Compose/KMP"。这削弱了"必须用 View 才能还原"的强论证，但没有反转它（见 §4 维度 3）。

**F7 阅读器的设置矩阵是"离散档位 + 连续缩放"两代并存，且都已枚举出来。**
字号 19 档硬编码数组 `13,15,17,18,19,20,21,22,23,24,25,26,27,28,29,32,36,40,44`（dp）；行距 4 档 `{-1,0,1,2} ↔ line-space {0.35,0.5,0.68,1.0}em`；页边距 5 档；翻页 5 模式（仿真/覆盖/平移/上下/无动画）；v6.4.9 起 `--spacing-scale`/`--margin-scale` 连续变量。[C:reader-spec.md §4.2/§4.3/§4.4][A:design-tokens.md §8.5]
→ 含义：阅读器 UI 是**参数面板 + 立即重排**，重排频率不低，但重排代价由我们自己控制。

---

## 3. 评分矩阵

评分 1–5（5 最好）。每格后面是**该分数的证据锚点**；无证据的格标 `待补`，不猜。

| 维度 | A. View | B. Compose | C. WebView(正文) | D. 混合 |
|---|---|---|---|---|
| 1. 开发成本（越低分越高，5=最省） | **4**：7,625 个 layout XML 已解码，C 组 dp 数值可直接映射到 `res/values/dimens.xml` + `layout/*.xml`；`ConstraintLayout` 能一对一直译 bounds 表（如首页 30+ 条 bounds）[A:native-and-assets.md §4.8][C:visual-spec.md §7][C:pages/01-home-recommend.md §2] | **3**：首页/榜单/我的在 C 组只有像素反推值（±1sp），Compose 仍需手算 dp，省下的布局工作量被"反推误差"吃掉 [C:visual-spec.md §9] | **2**：正文 CSS 需从私有方言改写为 WebView 可用的标准 CSS，7 份文件 × 全选择器（`.chapterTitle/.poemBody/.globalSpeaker/…`）[A:design-tokens.md §8.3]，且分页/锚点另要 JS 桥 | **1**：三套栈 = 三套验收口径、三套构建依赖、三套调试手段；同一页面可能出现两种渲染路径 |
| 2. 运行性能 | **4**：阅读器自绘页码缓存可用 Bitmap/LRU 控制；切页为 `drawBitmap` 级操作。**绝对指标待 H 组实测**，本评分只基于"可控性"（可控制=可优化） | **3**：Compose 重组粒度受 `CompositionLocal` 影响，F5 的运行时换肤会触发大范围重组（推断，依据 Compose 语义 + F5 的全树颜色替换需求）；首帧预算**待补** | **2**：正文 WebView 实例化 + HTML 解析 + 布局异步，首屏不确定；分页需要 JS 注入后回读，**延迟待补** | **2**：混合栈冷启动需初始化三套运行时 |
| 3. 视觉还原度（对实测数值的保真） | **5**：`lineHeight` 直接由 `TextPaint.setLineSpacing(extra,1f)` 控制到像素；`letterSpacing`（API21+）可做 CJK 补白；`Canvas.clipRect` 可复现"按行断页"；皮肤走 `ColorStateList`/`drawable` 替换，与 F5 的 `_dark` 命名体系同构 | **3**：Compose `Text` 的 `LineHeightStyle`/`TextAlign.Justify` 对 CJK 两端对齐与逐字补白控制弱，最终仍需 `Canvas.drawText` 自排 → 等于在 Compose 里手写 View 的活，另加互操作成本（推断，依据 F2 的"每行 15 字"精度要求） | **2**：`line-height` 是字体度量相关值，能否稳定复现 2.19em→138px **未验证**；首行缩进/章标题 46px/64px 绝对间距、段间距 0.82em 可近似但行盒基线偏移不可控（推断，依据 F2） | **2**：视页面而定，正文仍受 C 的限制 |
| 4. 阅读器可控性（分页/锚点/重排/翻页） | **5**：分页由我们实现 → 可直接产出 `(paragraph, line, charOffset)` 锚点写入 DB（满足 F3）；5 种翻页模式可逐一实现；重排后按锚点定位 | **3**：可用 `TextMeasurer` 测量，但行信息 API 只到 `TextLayoutResult.lineCount/getLineTop`，且测量必须在组合/协程上下文执行；锚点可行但工具链更绕 | **1**：行坐标在 Blink 内部，跨重启不稳定（推断）；翻页动画（仿真卷曲）无法在 WebView 内实现，只能做静态替换/平移；F3 的锚点精度无法保证 | **1**：正文若走 WebView，同 C |
| 5. 维护性 | **4**：模块边界可严格用 Gradle 模块 + internal 控制；单元测试（分页引擎）可纯 JVM 跑；View 的 UI 测试用 Espresso 成熟。缺点是 XML 冗长 | **4**：代码更短，但主题/皮肤需要大量 `CompositionLocal`+`Modifier` 约定；两套 UI 组件需要纪律约束 | **2**：HTML+CSS+JS 桥是一份"影子前端"，与原生模块的测试/约束不统一 | **1**：三份框架知识 |
| 6. 风险（5=风险最低） | **4**：主要风险集中在阅读器算法（见 §5 风险 1），其余为常规 Android 开发；**待补**：H 组性能与 360dp/暗色兼容结论 [C:visual-spec.md §9][A:design-tokens.md §10] | **3**：Compose 版本/编译器与 AGP 8.7.3 + Kotlin 2.0.21 的匹配需要验证（当前冒烟工程未引入 Compose）[Env:environment-baseline.md §4.1] | **2**：合规/安全风险低，但"做不到"的风险高（F2/F3 都是硬需求） | **1** |
| **合计（满分 30）** | **26** | **19** | **11** | **8** |

> 说明：维度 2 的分数只表达"可优化空间"，不代表绝对性能；H 组返回后须用实测数据重打分（见 §6）。

---

## 4. 逐维度裁决记录（为什么，不是"哪个分高"）

### 4.1 维度 1（开发成本）：View 胜在"数值已有现成表达"
C 组把每个页面的 bounds 实测成了 dp 表（首页 30+ 行、阅读器 20+ 行），而这些数值的**原始表达就是 Android 的 dp/sp 资源体系**——`visual-spec.md` 的 `space.page.h=12dp`、`space.page.h2=16dp`、`corner_radius=8dp` 与 `design-tokens.md §4/§6` 的资源名（`corner_radius`、`fqbase_dp_*`）是同构的。用 View 时，"规范 → dimens.xml → layout"是一一映射；用 Compose 时同样要做一遍换算，但换完还要重新验证（C 组的 Compose 页面只能给"±1sp 反推"值，[C:visual-spec.md §9]）。

### 4.2 维度 3+4（视觉还原 + 阅读器可控性）：这是决定性维度
两条事实把可选项强制收敛：

1. **正文必须能算出"每页 15 行 × 每行 15 字"这类精确边界**（F2），并把它变成可持久化的锚点（F3）。
2. **原版靠 native 引擎 + 私有 CSS 做到这一点**（F1），复刻没有这条引擎，只有两条路：
   - 自己实现分页 + 自己画 → View 的 `Canvas`/`TextPaint`/`StaticLayout` 是同一套 Android 文本栈，**语义最近**；
   - 交给 WebView → 把"精确行盒"这件事交给一个不可控的排版实现，且锚点无法落地（推断，依据 F2/F3）。
3. Compose 的 `Text` 在"两端对齐 + 逐字补白 + 固定行 pitch"上不占优，最终仍要落到 `Canvas`（推断）。既然都要自绘，就选**没有互操作额外成本**的那个栈。

**因此方案 C（WebView 正文）被排除，且不是"成本高"，是"满足不了硬需求"。** 这条也顺带解释了任务里"阅读器有 7 份 CSS"为什么**不能**推出 "WebView 更合适"：那 7 份 CSS 是 native 方言（`line-space`、`theme-color:colorN#alpha`），不是浏览器可用的 CSS（F1）。

### 4.3 维度 3（皮肤）：F5 支持"运行时属性替换"
F5 的换肤模式（资源名 `_dark` + 运行时换肤，非 `values-night`）在 View 里对应"换 `ColorStateList`/背景 drawable/主题属性"，改变的是少量属性而非视图树；Compose 的等价做法是换 `CompositionLocal` 并依赖重组让下游全部重读——在全屏阅读器这种"整页只有一个自绘 View"的场景，Compose 的这项优势也用不上（阅读器本来就不走 Compose 的重组）。

**反向证据（必须记录）**：F6 证明原版首页 feed 卡确实用 Compose/KMP 实现，且 Compose 在列表滚动性能上通常更省心（推断）。**这条不足以反转结论**，因为：(a) 复刻范围里首页只有一种卡片形态（爆款 feed），(b) C 组没有 Compose 版的 token 数值（`design-tokens.md §10` 明确"Compose 页面令牌未提取"），复刻无论如何都要重建，用 View 可以直接复用已实测的 dp 体系。

### 4.4 关于"混合方案 D"为什么不选
D 的唯一诱惑是"首页用 Compose 更快、阅读器用 View 更准"。但代价：
- 三套 UI 栈意味着**验收脚本、截图对比工具、主题系统**都要写两遍（View 主题 + Compose 主题 + 正文绘制参数）；
- Gradle 多模块下，Compose 会把 `androidx.compose.*` 依赖扩散到 feature-home，之后每个 feature 都要决定"用哪套"；
- 本项目是**像素级复刻验收**（任务 4 的测量口径），两套栈的 1dp 舍入行为不完全一致（推断），会制造无意义的验收争议。

**裁决：不做混合。全工程 View 一套栈。**

---

## 5. 最终选择、理由与"明确放弃的东西"

### 5.1 最终选择
**Kotlin + XML View 体系（方案 A）；阅读器 = 自绘 View + 自建分页引擎；不引入 Compose；正文不用 WebView。**

补充：`minSdk` 从冒烟工程的 23 提到 **26**（原版是 21）[A:static-overview.md §1]，理由是 CJK 两端对齐/字形回退在 API 26+ 有稳定实现，且需要 `TextPaint.setLetterSpacing` 等文本 API 做逐字补白；**待 H 组兼容性结论**（§6）。

### 5.2 理由（按证据强度排序）
1. **阅读器的硬需求只有 View+自绘能满足**（F1/F2/F3 → §4.2）。这是唯一能"一票否决"其它方案的维度。
2. **视觉数值体系已经是 View 的原生表达**（F2/F6 → §4.1）。这是效率维度，但不是决定性维度。
3. **皮肤体系与 View 的换肤机制同构**（F5 → §4.3）。
4. **Compose 的收益（声明式、代码短）在"像素级复刻 + 一套自绘阅读器"面前不成立**（§4.2/§4.3）。

### 5.3 明确放弃的东西（"不做什么"的架构侧）

| 放弃项 | 依据 | 风险与对冲 |
|---|---|---|
| Jetpack Compose（整包不用） | §4.2–§4.4 | 首页 feed 卡需要手写 View 瀑布流；对冲：只做一种卡片形态，`feature-home` 内用 `StaggeredGridLayoutManager` |
| WebView 承载正文 | F1/F2/F3 | 无对冲；若未来要"更省事"，可做一个只读的 `WebViewReaderFallback` 实验分支，**不进主线** |
| 原版 6 套皮肤集合全量 | `global` 与 `standard` 底色值完全相同（F5）；其余 4 套在 UI 上如何命名/呈现**未知**（`design-tokens.md §10` 未解决项 3） | 只实现 `global` 一套 + 7 档阅读主题（实测确认的 7 个色板）；若后续动态验证证明 6 套都暴露在 UI，则扩展为数据驱动的 `SkinSet`（接口已在 `core-ui` 预留，见 ARCHITECTURE.md §4） |
| Lottie 动画（tab 图标等） | F4 实测底部 tab 纯文字；Lottie 只在 assets 里存在，未观测到使用 | 动画一律用 `ViewPropertyAnimator`/`ValueAnimator` 手写，不引入 Lottie 运行时 |
| `values-night` 资源体系 | 原版不用它（F5） | 复刻同样不用，皮肤走运行时；风险：系统深色切换无法自动适配 → 用 `AppCompatDelegate.setDefaultNightMode` 驱动我们自己的皮肤状态机 |
| Lynx / FQDC / Polaris 动态容器 / 小程序 / 小游戏运行时 | 均为原版动态化与第三方能力（[A:static-overview.md §5]，`page-inventory.md` 附录 A 412 个 SDK Activity），复刻范围外 | 无 |
| 路由框架（Navigation Component / 第三方 Router） | 原版路由是 `NsAppNavigator`（139 抽象方法/84 唯一名）+ 大量独立 Activity [A:static-overview.md §3.8]；复刻只需缩减版契约 | 手写 `ReplicaNavigator` 接口 + Activity 显式跳转，**不引入 Navigation 图的 XML 资产**（理由：我们的路由有 40+ 参数 Bundle 语义，与 Navigation 的 safe-args 不匹配） |

---

## 6. 待 D/F/H 补充的裁决（不阻塞本轮产出）

| 待补项 | 依赖组 | 影响 | 当前默认裁决 |
|---|---|---|---|
| 翻页动画时长/插值/卷曲参数 | **D（交互）** | 阅读器 `PageTurnAnimator` 的具体参数 | 先用"覆盖=250ms、平移=300ms、无动画=0"的**占位常量**集中在 `ReaderAnimConfig`，D 组返回后只改常量。**注**：手势阈值与点击行为已由 E 组设备实测回填（单击=toggle 菜单、滑动翻页、无左中右三分区），不再待 D |
| 设置变更生效时机（立即/退出时）、阅读器内返回栈与"回顶刷新"行为 | **D/F** | `ReaderViewModel` 的状态机 | 采用"立即生效 + 立即重排 + 立即持久化"，与实测"设置面板只显示当前值"一致 [C:reader-spec.md §4] |
| 启动/页面切换的重组与首帧预算、360dp 与暗色兼容 | **H** | 是否必须为低端机降级（如关闭预加载） | 默认全量能力；把可降级开关集中在 `PerfConfig` |
| 阅读器内存占用上限、章节预取窗口大小 | **H** | `ReaderCache` 的窗口（当前 ±1 章） | 当前 ±1 章 + 页位图 LRU 8 张 |
| 原版"全书页序"口径是否必须 | **F**（业务状态） | 见 §7 反悔条件 | 采用原版**自身支持**的"章内页/章内页数"样式（`key_reader_progress_type` 提供该选项 [C:reader-spec.md §4.5]） |

---

## 7. 反悔条件（出现这些证据就应推翻本裁决）

1. **H 组实测证明 View 自绘阅读器的翻页帧率/内存不可接受**（例如低于 45fps 且无法通过位图缓存解决）→ 需要重新评估"Compose 自绘"（因为那时问题在绘制栈本身）。
2. **动态验证证明原版正文其实是 WebView 渲染**（与 F1 矛盾）→ 方案 C 重新进入比较。
3. **C 组的"底部 tab 纯文字"或"背景无阴影"等实测被 Q3 质疑推翻**（`issues/Q3-visual-challenge.md`）→ 影响的是视觉参数，不影响栈选择。
4. **范围从"像素级复刻"改为"产品原型"** → Compose 的开发成本优势会反转结论。

---

## 8. 未解决项

1. D/F/H 三组未返回，§6 的 5 项仍为默认裁决。
2. `issues/Q1/…`、`Q3/…`（质疑组）可能推翻 C 组实测数值；本文件引用的数值以 `visual-spec.md`/`reader-spec.md` 当前版本为准，被推翻后需要同步修订 `core-ui` 的 token 初值。
3. 原版 Compose 页面（首页 feed、榜单、我的）的真实 token 无法从资源层取得（`design-tokens.md §10`），复刻按 C 组像素值实现，属于"近似还原"，需在验收报告里显式列出差异。
