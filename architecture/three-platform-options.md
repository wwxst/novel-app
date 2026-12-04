# 三端架构候选方案（供反方质疑与独立裁决）

> **状态：已被裁决修正，保留作质疑输入。最终结论见 `reports/three-platform-review.md`（推荐方案 A：三端原生 + 共享契约）。**
> 裁决推翻的三个假设：
> ① 方案 B 首期是 **3 套 UI**（Kotlin/Dart/TS），不是本文 §1/§3 写的 2 套；
> ② 按同口径 B 是 522–1,062 人日（本文 §2 的 500–750 取的是"低于乐观下界~中位"，不能用）；
> ③ "未来可迁移"期权未定价，回收期 8–27 年、EV 边缘为负，不能作为推荐理由。
> 另：§0/§4 的 Web 原型数字已过期（冷分页现为 37.7ms，见 `prototypes/web-reader/out/measure.json` 快照 20:53:56；段距额外为 50）。

> 输入：`research/three-platform-review/phase1-facts.md`、`reports/android-expert-audit.md`、`prototypes/web-reader/`、`prototypes/flutter_reader/`
> 本文由主控汇总，只做"提出方案"，不代表最终裁决。反方 A/B 与独立验收专家见 `reports/three-platform-review.md`。

---

## 0. 事实基线（决定成本的关键数字）

| 事实 | 数值 | 来源 |
|---|---|---|
| 现有 Android main 代码 | 22,627 行 / 153 文件（C 类深度绑定 UI 占 57.4%，A 类纯逻辑 31.6%） | `reports/android-expert-audit.md` §3 |
| 现有测试 | 源码 `@Test` **429**（371 纯 JVM / 54 Robolectric / 4 instrumented）；**报告里的"714/634"与源码不符** | 同上 §4.1 |
| 单平台全量重写 | 中位 **295 人日**（区间 201–426），+测试 30–55，+像素校准 30–50 | 同上 §7.2 |
| KMP 能带走的代码 | 7,139 行，折合 **≈48 人日**；因为 57.4% 是 UI | 同上 §7.1 |
| 原版阅读器 | 自研 C++ 排版引擎 + 自绘，不是 WebView；CSS 是私有方言 | APK 线 A1–A4 |
| Flutter 原型 | 分页**达到金标**（8 页 / 94 行 / `[10,0,14,14,14,14,14,14]` / 锚点逐项一致 / pitch 138px）；但必须自带字体、自控行位置 | `prototypes/flutter_reader/README.md` §7.1 |
| Flutter Web 代价 | 17.7MB 字体（未子集化）、冷启动 3.4–10.8s、CanvasKit 默认走 gstatic CDN、文本在 canvas 里（无 DOM） | 同上 §5.6 |
| 纯 Web 原型（Edge/Canvas） | pitch 138px、13/15 字/行、段距 49–51px、冷分页 27.7ms、常规章节 0.05–0.1ms | `prototypes/web-reader/out/measure.json` |
| iOS 构建 | 三套跨端与原生都需要 macOS/Xcode；Windows 只能写代码不能验证 | 跨平台线 B 段 |

---

## 1. 方案定义

### 方案 A：三端原生（Kotlin / SwiftUI / TypeScript）

| 端 | 技术 | 说明 |
|---|---|---|
| Android | 保留现有 Kotlin View（不动） | 0 人日 |
| iOS | SwiftUI + CoreText/TextKit 自绘阅读器 | 需 Mac |
| Web | React/TS + SSR（Next 或等价）+ Canvas 阅读器 | 可公开访问、可 SEO |
| 共享 | OpenAPI 契约、数据模型（TS/Swift 双份生成）、设计 token、排版算法规范、mock 数据 | 代码共享接近 0 |

### 方案 B：Flutter 移动端 + 独立 Web（推荐候选）

| 端 | 技术 | 说明 |
|---|---|---|
| Android | 保留现有 Kotlin View（阶段一不动） | 0 人日 |
| iOS | Flutter 3.50（自绘阅读器，移植分页引擎） | 需 Mac 构建 |
| Web | React/TS + SSR + Canvas 阅读器（独立实现） | 可 SEO、可 DOM 文本 |
| 共享 | 契约/模型/token/算法规范 + **Flutter 内部** iOS↔未来 Android 共享 | 三端共享 2 套 UI |
| 后续 | 若 Flutter 版验收达标，再决定 Android 是否迁移（届时收敛为 2 套 UI） | 决策门 |

### 方案 C：Flutter 三端（含 Flutter Web）

| 端 | 技术 | 说明 |
|---|---|---|
| Android | 保留（阶段一）；后续迁 Flutter | |
| iOS | Flutter | |
| Web | **Flutter Web（CanvasKit）** | 一套 Dart 代码 |
| 共享 | 全部 UI 与逻辑 | 复用率最高 |

### 方案 D：KMP + Compose Multiplatform + 独立 Web

| 端 | 技术 | 说明 |
|---|---|---|
| Android | 重写为 Compose（或保留 View 不共享） | 与"保留现有"冲突 |
| iOS | Compose Multiplatform 1.11（Stable，需 Mac） | |
| Web | 独立 TS（CMP Web 仍是 Beta） | |
| 共享 | 7,139 行 Kotlin 逻辑 + Compose UI（若 Android 也迁） | KMP 上限 34.3% |

### 方案 E：Lynx 三端（仅作对照）

字节自家跨端，但官方明确 `text-align` 不支持 justify、`getTextInfo` 无坐标且 Web 不支持；Web 运行时 0.26.9。**不满足阅读器核心需求。**

### 方案 F：React Native + react-native-web（仅作对照）

RN 官方目标只有 Android/iOS；RNW 0.21.4 文档无 `onTextLayout`，Web 端拿不到行级度量。**不满足 Web 阅读器需求。**

---

## 2. 成本对照（人日，中位；假设一名熟悉本仓库的工程师）

| 方案 | iOS | Web | Android | 首期合计 | 远期（Android 迁移后） | UI 套数 |
|---|---:|---:|---:|---:|---:|---:|
| A 三端原生 | 250–375 | 250–375 | 0 | **500–750** | 500–750 | 3 |
| B Flutter 移动 + 独立 Web | 250–375 | 250–375 | 0 | **500–750** | +250–375（迁移）→ 2 套 | 2→2 |
| C Flutter 三端（Web=CanvasKit） | 250–375（含 Web） | 0 | 0 | **250–375** | +250–375（迁移） | 1→1 |
| D KMP + CMP + 独立 Web | 300–450 | 250–375 | 0（保留）或 +300（迁移） | **550–825** | — | 2–3 |
| E Lynx | 250–350 | 200–300 | 0 | 450–650 | — | 1 |（不满足 justify，见 §1）
| F RN | 250–375 | 不可行 | 0 | — | — | — |

> 成本口径沿用 `reports/android-expert-audit.md` §7.2 的 LOC/人日折算（A 150、B 80、C 60 行/人日），只按"要交付的端"计，不含发布/合规/真机性能调优。

---

## 3. 各方案的硬伤（先自己写出来，等反方补刀）

| 方案 | 已知硬伤 |
|---|---|
| A | 三套 UI 永久维护；功能改动 ×3；iOS 需要 Mac 且无法本地验证；三端交互细节容易漂移 |
| B | 两套 UI（Android 原生 + Flutter iOS）；Flutter 只服务 iOS 端时，"跨平台"价值被浪费；Flutter 应用体积/启动比原生略差；Web 独立实现仍需一套阅读器 |
| C | Web 端是 Canvas 应用：**无 DOM 文本 ⇒ SEO 差、文本不可选、读屏器不可访问**；17.7MB 字体（子集化后可降）、3.4–10.8s 冷启动、CanvasKit CDN 依赖；桌面端体验是"App 模拟器"而非网页 |
| D | KMP 只省 48 人日；要享受共享必须重写 Android 为 Compose，与"保留现有"冲突；CMP Web Beta |
| E | 不满足 justify / 无行坐标；Web 运行时 0.x；把阅读器交给它等于放弃像素级 |
| F | Web 端无行级度量；阅读器无法分页 |

---

## 4. 原型证据摘要（决定 B/C 的关键）

**Flutter 原型（`prototypes/flutter_reader/`）**
- 分页：8 页 / 94 行 / `[10,0,14,14,14,14,14,14]`，与 Android 复刻版及独立 JS 复算逐块逐行一致；8 个页首锚点一致。
- 截图：pitch 138px（均值 138.22）、段距 187–188px（额外 49–50）、页脚 2338–2365、内容盒 954×2187；首行 ink 比原版低 2–3px、标题低 4px（字体垂直度量差异，不影响分页）。
- 前提：用 `TextPainter` 只拿断行信息，**行位置自己按 52.571dp 固定摆放**；`TextStyle.height` 会被 SkParagraph 取整（52.571→53dp），直接用会每行多 0.43dp。
- Web：CanvasKit 可渲染，但必须自带字体（17.7MB），冷启动 3.4–10.8s，产物 58.7MB。

**纯 Web 原型（`prototypes/web-reader/`）**
- 同一 fixture 类章节：pitch 138、每行 13/15 字、段距额外 49–51、冷分页 27.7ms、稳定后 0.05–0.1ms/章。
- 字体用系统 Microsoft YaHei（Windows），行带与 Android 截图可逐项对照。

---

## 5. 主控的倾向（待反方与验收挑战）

**倾向方案 B**，理由：
1. iOS 必须有一个"完整 App"（用户明确不预设 H5 套壳），Flutter 原型证明阅读器精度可达金标，且未来可承接 Android 迁移；
2. Web 要"完整、可公开访问、考虑桌面端"，Flutter Web 的 canvas/SEO/冷启动代价与这一目标冲突（C 的硬伤），独立 Web 更合适；
3. 三端共享契约/模型/token/算法规范，符合"尽可能共享业务逻辑与设计规范"，但不强求 UI 同源（用户已明确"代码复用率不是第一目标"）。

**需要反方重点攻击的点**：
- 方案 B 在"iOS 只有 Flutter"时，是否等价于"为了未来可能的迁移，现在付 Flutter 的运行时代价"？如果 Android 永不迁移，B 相对 A 的优势是否就不成立？
- 方案 C 的 Web 硬伤是否真的不可接受？如果产品是 App 导向、SEO 不重要，C 用一半成本覆盖 iOS+Web 是否更划算？
- 500–750 人日的估算是否高估？是否有"只做既有 12 屏、不做原版 243 个页面"的裁剪空间？
- Flutter 的 17.7MB 字体、冷启动、应用体积，在 iOS 上是否同样成立（iOS 可用系统字体，是否有替代）？
