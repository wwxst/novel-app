# 三端方案分析：Android / H5 / iOS（全页面）

> **历史研究，不是当前实施方案（2026-12-05）**：本文讨论过 Android / H5 / iOS 的组合路线，文中 H5 独立开发等建议已不代表当前计划。当前正式开发继续使用 Android 原生 Kotlin；Flutter 不做产品实现，iOS / Web 暂不进入当前实施范围。请以 [PROJECT-DECISIONS](../docs/PROJECT-DECISIONS.md) 为准。

- **任务**：把现有复刻 App 的**全部页面**做到 H5 与 iOS
- **时间**：2026-11-23
- **前置**：`architecture/options-comparison.md`（当时只在 Android 内部比较 View/Compose/WebView/混合；跨平台栈未入候选，本文补上）
- **口径**：本文只做分析，不改代码。所有"实测"数字来自本仓库本轮盘点（命令见 §1 注），"推断/设计选择"单独标注。

---

## 0. 结论摘要

| 项 | 结论 |
|---|---|
| 推荐路线 | **方案 B：H5 独立前端（浏览器 + iOS WKWebView 壳），Android 保持现有原生实现** |
| 为什么不是"一份代码三端" | 一份代码要么放弃 Android 已完成的像素级成果（方案 A/C），要么三端都不伦不类；**先让 H5 真正跑起来，再决定 Android 是否迁过去** |
| H5 技术栈 | Vite + TypeScript + React；样式 token 从 `core/ui/Tokens.kt` 生成 CSS 变量；**正文阅读器用 Canvas 自绘，不用 CSS 排版** |
| 阅读器 | 把 `core/util` 的 533 行纯逻辑分页引擎**逐行移植到 TS**（它本来就不依赖 Android）；测量用 Canvas `measureText` |
| iOS | WKWebView 壳 + 本地 H5 资源包；**本机（Windows）无法编译/运行/验证 iOS**，只能交付源码与工程配置，验证需 macOS 或 macOS CI |
| 工作量 | 全页面约 **31–45 人日**（含阅读器 12–18）；只做首页约 3–5 人日 |
| 最大代价 | 方案 B 是**两套 UI 双维护**；一次功能改动要改两遍，直到 Android 也切到 H5 为止 |

一句话：**H5 不是"顺手多做一个端"，它是一次前端重写；而 iOS 在这个仓库里只是"同一份 H5 换个壳"，真正的难点全在 H5 本身和阅读器。**

---

## 1. 现状盘点（可迁移 / 不可迁移）

**实测数据**（`implementation/android` 下统计，排除 `build/`）：

| 项 | 数值 | 来源 |
|---|---|---|
| Kotlin 主代码 | 22,118 行（feature 16,021 / core 4,534 / app-shell 1,460 / app 103） | `Get-ChildItem -Recurse -Include *.kt` 逐文件计数 |
| XML 布局 | 20 个 | 同上；**大部分 UI 是 Kotlin 代码里命令式搭 View，不是 XML** |
| Activity | 8 个（MainActivity + BookDetail / RankFull / Search / Reader / Settings / History / Messages） | 各模块 `AndroidManifest.xml` |
| 屏（含 4 个 tab） | 约 12 屏 | Activity 清单 + `ShellTabs` |
| 单测 | 63 个测试文件，714 个用例 | `src/test` 统计；数量取自 `reports/FINAL-REPORT.md` §5 |
| Mock 数据 | 182 个 JSON / 761 KB | `core/net/src/main/assets/mock/` |
| Mock 接口 | 8 个（书单/详情/目录/章节/榜单 tab/单榜/搜索/热词） | `core/net/api/MockApi.kt` |
| 视觉 token | 469 行常量（Tokens 146 + AppSkin 204 + ReaderTheme 119） | `core/ui/tokens/` |
| 分页纯逻辑 | 533 行（CjkTextBreaker 153 + PageComposer 115 + PaginationTypes 74 + PositionRestorer 191） | `core/util/` |
| Android 专属测量适配 | 27 行（`AndroidLineMeasurer`） + `CharWidthMeasurer` 接口 | `feature/reader/engine/` |

### 1.1 能直接迁移到 H5 的

1. **分页引擎**（533 行）：`CjkTextBreaker` / `PageComposer` / `PositionRestorer` 只依赖 `CharWidthMeasurer` 接口，注释里写明"纯逻辑，可在 JVM 单测中用假测量器"。**这套东西可以 1:1 翻译成 TS，连测试一起搬。**
2. **视觉 token**：`Tokens.kt` 是 dp/sp/颜色常量表，生成 `:root{--space-16:16px; …}` 即可；实测口径（行距 138px、边距 63px、页脚 14sp）本来就是 px 值。
3. **Mock 数据与契约**：182 个 JSON 静态文件可直接进 `public/mock/`；`MockApi` 的 8 个方法就是前端 service 层；`MockDtos.kt` 113 行转 TS interface。
4. **业务规则**：书卡、频道、榜单、书架排序/过滤、进度锚点结构 —— 都在 Kotlin 里，但语义与平台无关，可照抄。

### 1.2 不能迁移、必须重写的

1. **全部页面构建代码**：现状是 Kotlin 里 `LinearLayout/TextView/RecyclerView` 命令式搭 UI，没有 XML 可翻译；H5 必须用 DOM/组件重写。这是 22k 行里的绝大多数。
2. **阅读器绘制**：`ReaderPageView`（45）+ `ReaderPagerView`（472）+ `ReaderPageRenderer`（263）是 `Canvas/StaticLayout` 绘制；H5 要另写 Canvas 渲染器（但断行与装页算法可复用）。
3. **主题/皮肤机制**：`AppSkin` 是进程级静态变量 + Activity `recreate()`；H5 用 CSS 变量 + React 状态即可，机制不同、工作量不大但不可照搬。
4. **测试**：714 个 JVM/Robolectric 用例对 H5 无效；H5 需要 Vitest（逻辑）+ Playwright（页面/截图）。

**结论**：迁移的"可复用资产"约 3,000–4,000 行等价逻辑（引擎 + token + 契约 + 规则），剩下 18,000 行 UI 是纯重写。**这不是"加一端"，是"再写一个前端"。**

---

## 2. 关键约束（先摆出来，它们决定方案选择）

| 约束 | 事实 | 对方案的影响 |
|---|---|---|
| **C1 iOS 无法在本机验证** | 主机是 Windows，无 macOS/Xcode；`D:\Develop\tools` 只有 android-sdk/gradle-8.9/jdk-21 | iOS 只能交源码 + 工程配置；要么用户有 Mac，要么上 macOS CI（GitHub Actions 免费额度可跑 build） |
| **C2 验收口径是像素级** | 基准 1080×2400@420dpi = 411.4dp×914.3dp（`reports/environment-baseline.md` §3） | H5 必须能用同一尺寸截图对照：viewport 411×914 CSS px、deviceScaleFactor 2.625 |
| **C3 现有 Android 成果已验收** | 714 测试全绿、阅读器 changed_gt8 9.69%、FATAL/ANR=0（`reports/FINAL-REPORT.md`） | 任何"推倒重来"的方案都要先回答：这些成果值不值得保 |
| **C4 全页面 = 现有复刻覆盖的 12 屏** | 原版 243 个 Activity，复刻 8 个（`FINAL-REPORT.md` §4 已列功能缺口） | 若不先钉死范围，"全部页面"会把短剧/听书/评论/账号也算进来，工作量翻倍且无验收基线 |
| **C5 字体不可控** | Android 用系统宋体/黑体/楷体；H5 只能用系统字体栈或自带 woff2 | 正文像素对照必然有差异，需定阈值（见 §7） |

---

## 3. 候选方案与评分

| 方案 | 构成 | 一句话 |
|---|---|---|
| **A. H5 唯一 UI** | H5 全页面；Android = WebView 壳；iOS = WKWebView 壳 | 三端真正同源，但 Android 现有像素成果作废 |
| **B. H5 独立 + Android 原生 + iOS 壳** | H5 一套（浏览器/iOS 复用）；Android 保持 Kotlin View | 推荐：先拿到 H5 与 iOS，Android 不受伤 |
| **C. Flutter** | Dart 一套 → Android APK + iOS + Flutter Web(H5) | "一份代码三端"唯一真实选项；需重写 Android，且 H5 是 Canvas 渲染 |
| **D. KMP 业务层 + 各端原生 UI** | 共享 Kotlin 数据/分页逻辑；Android View、iOS SwiftUI、H5 另写 | 解决"逻辑复写"，不解决"页面复写" |

评分 1–5（5 最好）：

| 维度 | A | B | C | D |
|---|---|---|---|---|
| 1. 三端一致性（改一次三端生效） | **5** | 2 | **5** | 2 |
| 2. 迁移成本（保住现有成果） | 2 | **4** | 1 | 3 |
| 3. 与 Android 实测口径的视觉还原 | **4** | **4** | 3 | **5** |
| 4. 阅读器可控性（分页/锚点/翻页） | **4** | **4** | 4 | **5** |
| 5. iOS 落地可行性 | 3 | 3 | 2 | 1 |
| 6. 长期维护成本（越低分越高） | **5** | 2 | 4 | 2 |
| 7. 性能上限 | 2 | **4** | 4 | **5** |
| 8. 风险（5=最低） | 3 | **4** | 2 | 3 |
| **合计（40）** | **28** | **28** | **25** | **26** |

**A 与 B 同分不是巧合**：它们只差"Android 是否也换成 WebView"。这个差异只有两个变量——**你要不要保住 Android 的像素级验收成果（B 要，A 不要）**，以及**你愿不愿意长期维护两套 UI（A 不用，B 要）**。评分表给不出答案，得你拍板（§9）。

**为什么 C（Flutter）排第三**：
- 优点真实：一份代码三端、iOS/H5 都有官方目标；
- 但代价也真实：22k 行 Kotlin UI **全部重写**；Flutter Web 的正文仍然是它自己的文字引擎 + Canvas，**和 Android 原版排版口径仍然对不上**（`options-comparison.md` §4.2 的 F2 约束在 Flutter 里同样存在，只是从"做不到"变成"要自己写"）；且本机无 Flutter SDK，iOS 仍需 Mac。
- 若你的目标是"长期三端同源、能接受视觉从像素级降到近似"，C 是合理选择；若目标是"复刻原版"，C 不比 B 省。

**为什么 D（KMP）不单独成方案**：它能共享的恰好是本仓库**已经**写成纯逻辑的那 533 行（`core/util`）和 8 个 mock 接口；这些移植到 TS 也就 3–4 天。为了共享 3 天的工作量，引入 KMP 工具链 + iOS 互操作 + 两套 UI，投入产出不成立。

---

## 4. 推荐路线：B，分期交付

**核心判断**：先让 H5 真的能用、能看、能验收；iOS 只是"H5 + 一个壳"。Android 暂不动，等 H5 成型后再决定是否合并（那时决策有真实数据，而不是纸面推演）。

| 阶段 | 内容 | 产出 | 估算 |
|---|---|---|---|
| **P0 骨架** | Vite+TS+React、路由、CSS token 生成、mock 数据层、411×914 视口与截图基线（Playwright） | 能跑的空壳 + 视觉基座 | 2–3 人日 |
| **P1 首页** | 书城 tab：搜索行、频道 tab、爆款 feed 瀑布流、榜单预览、悬浮球 | H5 首页可对照 Android 首页截图 | 5–7 人日 |
| **P2 其余浏览页** | 分类 / 书架 / 我的 / 详情扉页 / 搜索 / 榜单全览 / 设置 / 历史 / 消息 | 除阅读器外全页面可用 | 7–10 人日 |
| **P3 阅读器** | 移植分页引擎（TS）、Canvas 正文渲染、翻页（覆盖/平移/无动画）、菜单/目录/设置面板、进度与锚点 | 与 Android 同构的阅读体验 | 12–18 人日 |
| **P4 iOS 壳 + 验收** | WKWebView 壳、离线资源包、安全区/状态栏/手势；H5 三端验收报告 | iOS 可交付源码 + H5 验收结论 | 5–7 人日 |
| | | **合计** | **31–45 人日** |

> 估算假设：1 名熟悉该代码库的前端工程师；不含设计返工、不含翻译/i18n、不含真实后端对接。
> 若只要"首页 H5 + iOS 壳"（上一轮你选的另一选项）：P0 + P1 + 一个精简 P4 ≈ 8–11 人日。

---

## 5. H5 技术细节（决定成败的 6 件事）

### 5.1 布局单位：411 × 914 CSS px 的"固定设计宽度"

- 基准屏是 411.4dp × 914.3dp（`environment-baseline.md` §3），Android 上 1dp 就是 1 物理像素 / 2.625。
- **做法**：设计稿按 411×914 CSS px 写死（1 CSS px = 1dp），外层用 `transform: scale(min(vw/411, vh/914))` 适配真机，或直接 `viewport width=411`。
- **好处**：所有实测值（边距 16/24/63、行距 138、页脚 14）原样进 CSS，不需要二次换算，截图 diff 与 Android 同尺寸可比。
- **代价**：不是真响应式（平板/横屏会缩放留边）。若要响应式，就得为每个断点重算数值——**那是另一份工作量，且没法与 Android 像素对照**。建议先固定宽度，响应式后置。

### 5.2 阅读器正文：Canvas 自绘，不要 CSS 排版

- 理由（继承 `options-comparison.md` §4.2 的 F2/F3）：CSS 的行高是字体度量派生值，`line-height:138px` 不等于"每行 15 字"；两端对齐、首行缩进 2em、段间距 51px、逐字补白在浏览器里都不可精确控制；且锚点（段/行/字符偏移）无法从 DOM 可靠回读。
- **做法**：把 Android 的 `ReaderPaginator` 逻辑移成 TS，测量换成 Canvas 2D `measureText`（实现 `CharWidthMeasurer` 的等价物），绘制用 `fillText` 逐行画，`PageComposer` 决定每页装哪些行。
- **收益**：分页、页码、锚点、换行点与 Android **同算法**，像素差只剩字体渲染；翻页动画可用 canvas 双缓冲做覆盖/平移。
- **代价**：正文不可选中、不可被系统搜索/朗读抓取（除非叠加一层透明文本层，可后补）；仿真卷曲翻页成本高，先做 4 种。

### 5.3 分页引擎移植量

| 文件 | 行数 | 移植难度 |
|---|---|---|
| `CjkTextBreaker.kt` | 153 | 低（纯字符串/宽度判断） |
| `PageComposer.kt` | 115 | 低（纯列表装页） |
| `PaginationTypes.kt` | 74 | 低（数据结构） |
| `PositionRestorer.kt` | 191 | 中（锚点换算，需按 1-based 下标核对） |
| **合计** | **533** | 约 3–4 天（含 Vitest 测试搬移） |

### 5.4 Token → CSS 变量

- `Tokens.kt`（146）/`AppSkin.kt`（204）/`ReaderTheme.kt`（119）→ 一个生成脚本输出 `tokens.css`（`:root{--brand:#FA6725; --page-bg:#F6F6F6; …}`）与 `tokens.ts`（TS 常量）。
- 深色/7 档阅读主题用 `[data-skin=dark]` 覆盖变量，替代 Android 的 `AppSkin.setDark` + `recreate()`。
- 颜色值以 `design-spec/original/visual-spec.md` 为准，脚本只做搬运，不改数值。

### 5.5 数据层

- `public/mock/` 放 182 个 JSON（761 KB），`services/mockApi.ts` 实现 8 个方法（fetch + 解析 + 场景开关 normal/empty/error/slow，与 `MockScenario` 对齐）。
- 类型：`MockDtos.kt` 113 行 → 手写 20 余个 interface（或 `json-schema` 生成），**接口字段名保持与 JSON 一致**，方便后续换真实后端。
- 离线：Service Worker 缓存 mock + 章节；iOS 壳用本地资源包（`WKURLSchemeHandler` 或 file URL），不依赖网络。

### 5.6 字体

- Android 阅读器用系统宋体/黑体/楷体（`ReaderFonts.kt`）；H5 无法保证同字形。
- 建议：正文默认 `serif` 栈（`"Songti SC","SimSun","Noto Serif CJK SC",serif`），并**自带一份 Noto Serif CJK 子集 woff2**（只含 mock 正文用字，约 100–200 KB）以保证跨端一致；字体族切换（宋/黑/楷）作为设置项，仅在装了对应字体的设备上生效。
- 截图验收必须固定渲染环境（Playwright Chromium + 同一份 woff2），否则 diff 无意义。

---

## 6. iOS 交付路径（本机限制下的最优解）

| 项 | 内容 |
|---|---|
| 形态 | Swift + `WKWebView` 壳，加载本地 H5 资源包（`novel-app.app/Resources/web/`） |
| 可交付物（Windows 上能做） | Swift 源码、`Info.plist`、资源包、`project.yml`（xcodegen 配置，Mac 上一条命令生成 `.xcodeproj`） |
| Windows 上**不能**做 | 编译、真机/模拟器运行、截图、签 IPA |
| 验证方式 | ① 有 Mac：Xcode 16 打开工程，模拟器跑一遍；② 无 Mac：GitHub Actions `macos-14` runner + `xcodebuild`（仅编译，不需签名），产物为未签名 `.app` |
| 签名/上架 | 需 Apple Developer 账号 + Mac，**不在本轮范围**（与 `FINAL-REPORT.md` §6 的合规口径一致） |
| 壳要处理的事 | 安全区、状态栏样式、`WKWebView` 滚动回弹、前进/后退手势、外部链接、离线包更新（可选）、内存警告 |

**风险**：iOS 的"能跑"在本机无法证明，只能靠代码审查 + CI 编译。若你要的是"我现在就能在 iPhone 上看到"，必须提供 Mac 或 macOS CI；否则请接受"代码交付、未验证"这个结论。

---

## 7. 验收与测试

| 层 | 手段 | 说明 |
|---|---|---|
| 逻辑 | Vitest：移植后的分页引擎、书架排序、搜索过滤 | 直接搬 Android 的用例语义（约 200–300 个断言） |
| 页面 | Playwright：411×914、DPR 2.625、固定字体；对比 Android 截图与设计稿 | 阈值建议：结构（行数/元素位置）严格；像素 changed_gt8 ≤ 12%（与 Android 现状 9.69% 同口径） |
| 交互 | Playwright 点击/滚动脚本 | 覆盖 tab 切换、搜索、翻页、设置 |
| 兼容 | 真实浏览器（Chrome/Safari）+ iOS 壳 | Safari 的 Canvas 字体渲染与 Chromium 有差异，需单独记录 |
| Android 回归 | 现有 714 用例 + 截图 | 方案 B 下 Android 不动，回归成本为 0；若选 A 则全部重写 |

**必须接受的差异**（写进验收报告，不要粉饰）：
1. 正文换行点/行距与 Android 可能有 ±0–2px、偶发 ±1 字差异（字体度量不同）；
2. 滚动惯性、长按菜单、边缘回弹等系统级交互不可复刻；
3. iOS Safari 的 `measureText` 与 Chromium 存在亚像素差异，需以 Chromium 为准做对照、Safari 单独记录。

---

## 8. 风险清单

| # | 风险 | 影响 | 缓解 |
|---|---|---|---|
| R1 | **两套 UI 双维护**（方案 B） | 每个功能改动两遍，长期成本最高 | 明确"Android 冻结期"；或尽早决策合并到 A |
| R2 | 阅读器 H5 像素不达标 | 核心卖点打折 | Canvas 自绘 + 同算法分页 + 固定字体；先做 4 种翻页，仿真后置 |
| R3 | iOS 无法验证 | 交付但不可用风险 | Mac/CI 编译验证；预留 2 人日修复 |
| R4 | "全页面"范围蔓延 | 工作量翻倍 | 钉死 = 现有 12 屏；短剧/听书/评论/账号不在本轮（与 `FINAL-REPORT.md` §4 缺口一致） |
| R5 | 714 个 Android 测试无法覆盖 H5 | 质量回退无人发现 | 建 Playwright 截图基线 + Vitest 覆盖核心算法 |
| R6 | 字体版权 | 合规 | 只用 Noto/思源（OFL）子集，不打包宋体/黑体商业字体 |
| R7 | H5 首屏性能 | 体验差 | 路由懒加载、mock 数据预取、阅读器 Worker 分页 |

---

## 9. 需要拍板的 3 个决策点

1. **Android 要不要也切 H5？**
   - 保原生（方案 B）：现有像素成果与 714 测试不废，代价是双维护。
   - 切 H5（方案 A）：三端同源、长期最省，代价是 Android 端重写并接受 WebView 性能。
2. **H5 的部署形态**：纯静态站（浏览器可访问）/ 同时做离线 PWA / 只作为 iOS 内嵌资源（不对外）？
3. **iOS 怎么验证**：你有 Mac 吗？没有的话，是否接受"GitHub Actions macOS 编译 + 代码审查"这种"未运行验证"的交付？

**在这 3 个问题有答案之前，不建议开工**——它们分别决定 P3 的深度、P0 的构建配置、P4 是否存在。

---

## 10. 附：可复用资产清单（文件级）

| 资产 | 路径 | 迁移方式 |
|---|---|---|
| 分页引擎 | `core/util/pagination/{CjkTextBreaker,PageComposer,PaginationTypes}.kt`、`core/util/progress/PositionRestorer.kt` | 逐行译 TS + 搬测试 |
| 排版规格 | `feature/reader/engine/ReaderTypography.kt`（198） | 译 TS 常量 |
| 视觉 token | `core/ui/tokens/{Tokens,AppSkin,ReaderTheme}.kt` | 脚本生成 CSS/TS |
| Mock 数据 | `core/net/src/main/assets/mock/*.json`（182 个） | 复制到 `public/mock/` |
| Mock 契约 | `core/net/api/MockApi.kt`、`core/net/mock/MockDtos.kt` | 译 TS interface + service |
| 业务规则 | `feature/{home,shelf,search,mine,detail}` 中的纯函数/枚举 | 按需译 TS |
| 页面规格 | `design-spec/original/pages/*.md`、`visual-spec.md` | 作为 H5 实现与验收依据 |
| 截图基线 | `research/screenshots/`、`comparison/diff*/` | 作为 Playwright 对照基准 |
