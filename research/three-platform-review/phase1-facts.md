# 第一阶段：独立研究证据摘要（评审用）

> 用途：反方质疑、方案 rebuttal、独立验收的共同事实底座。
> 规则：本文件只收"有证据的观察"；推断必须标注；无法证实的进入"未知"。

---

## A. APK 逆向（原版真实实现）

| # | 结论 | 证据 | 置信 |
|---|---|---|---|
| A1 | 阅读器正文是**自研 C++ 排版引擎 + 自绘 ViewGroup**，不是 WebView | `ReaderActivity.smali` 内 WebView/ComposeView/Lynx 命中 0；`ReaderFramePager` 继承 `ViewGroup`；`TTEpubChapter.nativeDistributePage(JFIZFF)Z`、`nativeDrawPage(JIZ)[B` | 高 |
| A2 | native 层：`libTTHtmlParser.so` 1,625,368 B + `libtttext.so` 592,648 B，Java 侧 196 个 native 方法 | `TTEpubLayoutManager.smali:17-26`（loadLibrary）；`apk-entries.csv` 第 21889/22026 行 | 高 |
| A3 | assets 里的阅读器 CSS 是**喂给 native 引擎的私有方言**（`line-space` 121 处、`theme-color:colorN#alpha`），不是浏览器 CSS | `reader-css/prefer_standard_v581.css:11,177`；`libTTHtmlParser.so` 符号含 `line-space:%fpx;paragraph-space:%fpx;`、`text-indent:2em;text-align:justify;` | 高 |
| A4 | 排版 CSS 可被**服务端整包替换**，本地只是兜底 | `reader/services/z.smali:291-398` 写 `key_cache_css`/`key_prefer_css`；开关开时 `downloadAppCss()` | 高 |
| A5 | 跨端层是 **KMP + Compose Multiplatform**（`com/dragon/read/kmp` 约 26,115 个类），以 `ComposeView.setContent` 嵌进原生页，覆盖详情/我的/社区/搜索榜单等 | `smali_classes14/.../LoginRetainDialogFragment.smali:267,360`；`assets/composeResources` 21 个文件 | 高 |
| A6 | 同一页面**多套实现并存**：详情页 = XML 壳 + ComposeView；FQDC 按 `sceneList` 在 KMP 与 Lynx 间二选一；书架有 `BookshelfTabFragmentV2` 与 `BookshelfTabKmpFragment` | `BookDetailActivity.smali:707-712,1422-1483`；`FqdcActivity.smali:375-405`；`components-routing.md:133` | 高 |
| A7 | Lynx/Bullet 是**动态运营页**宿主（仅 2 个离线模板 + 3 个 Gecko 包），不是书城/阅读主体 | `assets/offline/*/template.js`（311,663 / 279,730 B）；`BulletActivity.smali:29 LynxCardView` | 高 |
| A8 | WebView 只做外部 H5 容器 | `WebViewActivity.smali:27` 持有 `android.webkit.WebView`；`strings.xml:2683` drweb 页面 | 高 |
| A9 | 书城首页是经典 Fragment + cell holder（KMP 只做 feed 状态层）；榜单无独立 Activity（`BooksRankListHolder`） | `BaseBookMallFragment.smali:2,53-57`；`SeriesMallFragment.smali:77`；`BooksRankListHolder.smali` | 高 |
| A10 | 原版 iOS/Web 架构在本 APK 内**没有任何证据**；只能外部确认 `fanqienovel.com` 在线（/reader/<id>、/page/<id>）与 App Store 版存在，技术栈未知 | `strings.xml:727`；`web_fetch https://fanqienovel.com/` HTTP 200；App Store id1468454200 | 高 |

**对三端的硬含义**：正文排版在三端都必须重写；原版唯一可跨端共享的 UI 证据是 KMP+Compose（但阅读器正文不在其中）；Lynx 没有可复用于 Web/iOS 的运行时证据。CSS 可远程替换 ⇒ 复刻需要"远程 CSS + 本地兜底"的排版资源管线。

---

## B. 跨平台能力（官方文档，含版本）

**结论矩阵（针对高保真阅读排版）**

| 端 | Flutter | React Native | Lynx | KMP + Compose MP | 纯原生 |
|---|---|---|---|---|---|
| Android | 可行（LineMetrics + getBoxesForRange 可自绘补白） | 有条件（只有行级 onTextLayout） | 有条件（不支持 justify，无逐字坐标） | 可行（TextLayoutResult 是 common API） | 可行 |
| iOS | 有条件（需 macOS） | 有条件（需 macOS） | 有条件（需 macOS，且排版弱） | 有条件（需 macOS） | 有条件（需 macOS） |
| Web | 有条件（只剩 CanvasKit/skwasm，CJK 补白需自绘） | **不可行**（RNW 无 onTextLayout） | 有条件（web-core 0.26.9，非稳定版） | 有条件（Web 基于 Kotlin/Wasm，Beta） | 可行（DOM 可取行/字矩形，补白要手写） |

关键事实：
- Flutter 3.50.1（2026-11-20，Dart 3.14.0）；官方支持 Android 24–37 / iOS 15–27 / Safari 15.6+；Web 只有 CanvasKit、Skwasm，HTML 渲染器已移除。`TextPainter.computeLineMetrics`、`Paragraph.getBoxesForRange`、`TextStyle.height = fontSize*height`、`StrutStyle.forceStrutHeight` 均为公共 API。但 `TextAlign.justify` 只保证"软换行行拉伸"，**官方未定义 CJK 逐字补白**。
- RN 0.88.1，官方目标只有 Android/iOS；Windows 上 iOS 必须有 Mac；`onTextLayout` 只到行级；`textAlign:'justify'` 仅 Android API 26+；RNW 0.21.4 文档无 onTextLayout。
- Lynx 已 Apache-2.0 开源、三端原生渲染（Android 5+/iOS 10+）；但 `text-align` **明确不支持 justify**；`getTextInfo` 实验性、Web 不支持、无坐标。
- Compose MP 1.11.1：Android/iOS/Desktop Stable，Web（Kotlin/Wasm）Beta；iOS 需 macOS + Xcode；`TextLayoutResult` 提供完整行级/逐字几何，`TextAlign.Justify` 语义与 Flutter 同类。
- 纯原生：Android `Layout.getLineTop/getPrimaryHorizontal` + `LineBreaker.JUSTIFICATION_MODE_INTER_CHARACTER`（API 29）；Web `Range.getClientRects`，CSS `text-justify` 在 W3C 仍 at-risk。

**Windows 主机可行性**：Android 与 Web 可构建；iOS 一律需 macOS（Flutter/RN/KMP/Xcode 官方均写明）。Web 产物本地起服务 + Edge headless 截图已验证可行。

---

## C. 阅读器基准（SCENE-R1）

**场景锁定**：1080×2400@420dpi、正文 24dp=63px、行距适中 pitch 138px/段距 50px、边距 63px、首行缩进 126px、内容盒 954×2187（x63–1017、y116–2303）、主题 2、font_scale=1.0、翻页覆盖。

**Fixture**：`core/net/src/main/assets/mock/chapters/9000000000000000001/9101000000000000001.json`（第1章 雨落，32 段 + 1 引言 + 1 图片，段落 1030 字，段长 21–39 字，全仓唯一含 image 块）。
**派生 D1**：同章 32 段拼成 1030 字单段（mock 无长段，最长 39 字）。

**金标页表（按仓库源码复算，非 JVM 实跑，置信中）**：
- fixture：8 页，行数 `[10,0,14,14,14,14,14,14]`，正文 94 行（p1 图片独占页，p2–p7 各 14 行）。
- D1：5 页 `[14,15,15,15,11]`。
- 与复刻页脚"1/8"、531b 首屏 10 行交叉一致。

**已裁决的数值冲突**：
- C1 章标题：CSS 1.47em/46/64 与实现 1.10em/27/90 冲突，**以像素为准取后者**（原版 022 标题带 h67/正文首行 339；531b 145–212/340；旧复刻 282 为 165–255/357）。
- C2 每页行数：≤1 个段距的页 15 行，≥2 个段距的页 14 行（14×138+5×50=2182，余 5px）。断言必须用金标页表。
- C3 章首页 10 行（图片早断），11–13 区间断言不成立。
- C4 段距：原版 52–54，复刻 49–52；建议 52±2。
- C5 内容盒 2187（非 2190）。
- C6 正文单位是 **dp** 不是 sp（页脚才是 sp）。
- C7 每行字数名义 13/15，实际 12–15（避头尾）。

**可测量指标（M1–M12）**：行 pitch 138±2；段距 52±2；标题 ink top 147±3/高 67±2；正文首行 339±3；左墨迹 63–70、右 1012–1017；每行字数 ≤15 且满行≥13；每页行数与金标精确相等；分页 ≤60ms/2000 字（fixture ≤31ms）；首帧 ≤300ms；翻页 ≥55fps、janky ≤1%；阅读器内存增量 ≤40MB；锚点 24→28→24 往返 100% 幂等。

**6 个跨栈难点**：字体度量（原版方正悠黑 27MB 不可得，pitch 必须查表 + 行盒居中）、断行（CJK 避头尾，12–15 字浮动）、两端对齐（自行均摊并留 0.5px 防二次换行）、锚点（页号随 fingerprint 失效，必须段/字符锚点）、重排（可取消、幂等；全书页数本身会漂移 8694/9727/8176）、翻页动画（原版参数未实测，只能验"帧时间 + 5 模式"）。

**性能数据限制**：仓库所有毫秒/帧数来自 MuMu ARM 转译模拟器，不代表真机（`tests/final-verdict.md:249`）。

---

## D. 现有 Android 代码审计

> 待补（独立审计进行中）。
