# Flutter 阅读器分页 / 排版原型（评审证据）

> **归档原型：不属于正式产品代码**。Flutter 已不再是本项目的产品实现路线；本目录只保留分页精度与 Flutter Web 的历史验证代码和证据。不要继续扩展、集成或据此重写 Android Kotlin 工程，除非用户重新明确批准。

> 目标：用**可运行、可测量**的 Flutter 最小原型回答两个问题：
>
> 1. Flutter 能否达到 Android 复刻版同等的分页 / 排版精度？
> 2. `flutter build web` 产物能否在浏览器里跑起来？
>
> 这不是产品代码；所有数字都来自本目录下可复现的测试 / 截图 / JSON 证据。

## 0. 结论先行

| 问题 | 结论 | 前提 / 代价 |
|---|---|---|
| 分页精度 | **达到金标**：8 页、94 行、`[10,0,14,14,14,14,14,14]`，每页首行字数与 8 个页首锚点与 Android 复刻版逐项一致 | 必须**自己控制行位置**：`TextPainter` 只负责断行，行 pitch 用固定 52.571dp 摆放；不能把 `TextStyle.height` / strut 的行盒直接堆起来 |
| 行 pitch | 截图实测 **138px**（中位数，= 52.571dp × 2.625），段间距 +50px | SkParagraph 会把行盒高度四舍五入到整数 dp（52.571 → **53**），直接用它排版会累计 +0.43dp/行 |
| Web 可运行 | **可以**，CanvasKit 正常渲染 8 页、字体 / 分页 / 页码 / 页脚齐全 | 必须**打包 CJK 字体**并 `FontLoader` 等待；不能依赖 CanvasKit 的自动中文回退（异步、按 unicode-range 分片，分页时会得到 7 页 / 59 行或整屏豆腐块） |
| 分页性能 | Web release 中位数 **2.0–2.1ms**（10 次中位数，桌面 headless）；`flutter test` JIT 中位数 **1.97–4.65ms**（随 JIT 预热/CPU 波动） | 只是分页计算；不含 Web 引擎启动与 17.7MB 字体加载 |
| Web 代价 | **17.7MB** 字体（未子集化）、冷启动 **3.4–10.8s**（5 次 headless 冷启动，含 Edge / CanvasKit / 字体）、CanvasKit 默认从 gstatic CDN 加载 | 生产必须做字体子集化 / woff2 / 本地 CanvasKit；本原型只证明可行性 |

一句话：**Flutter 能做到同等精度，但不是"开箱即用"——必须把 Android 复刻版的排版架构（断行 / 装页 / 固定 pitch / 字体）搬过来；默认的 Text 排版和 CanvasKit 字体回退都不够。**

---

## 1. 环境与复现

| 项 | 值 |
|---|---|
| OS | Windows 11 `10.0.26300` |
| Flutter | 3.50.1 stable，Dart 3.14.0，engine revision `4d35714800` |
| Edge | 158.0.4370.33（`C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe`） |
| Node | v24.20.0 |
| 基准设备（逻辑） | 411.4286 × 914.2857 dp，DPR 2.625（物理 1080 × 2400） |

### 1.1 命令

```powershell
# 只建 Web 平台
flutter create --platforms=web --project-name flutter_reader prototypes/flutter_reader
cd prototypes/flutter_reader

# 1) 纯 Dart 分页指标（不启动浏览器）
flutter test test/pagination_metrics_test.dart
#    → 打印 JSON + 写 build/pagination_metrics.json

# 2) Web release 构建
flutter build web --release

# 3) 起静态服务 + 截图 + 读 Web 分页明细（脚本内部自起 8799 端口服务）
node tools/capture_web.mjs
#    → screenshots/web-page-0..7.png、debug-web-page-0.png
#    → build/web_dump.json、build/web_capture_report.json

# 4) 截图像素测量（Pillow；本机 bundled python）
python tools/measure_screenshot.py screenshots/web-page-2.png --json build/measure-page-2.json

# 5) 独立参照：直接跑 Android 复刻版的 CjkTextBreaker/PageComposer JS 移植
node tools/android_reference.mjs

# 6) 三方对比
node tools/compare_metrics.mjs
```

> `tools/capture_web.mjs` 会自己起 `tools/serve.mjs`（127.0.0.1:8799），避免后台服务被回收。
> 单独起服务：`node tools/serve.mjs 8799`。
>
> 依赖说明：
> - `capture_web.mjs` 通过相对路径复用 `prototypes/web-reader/node_modules/playwright-core`（本机已安装的 1.65.x）；若该目录不存在，在 `prototypes/web-reader` 下 `npm install playwright-core` 即可（或改 import 路径）。
> - 截图测量脚本需要 Pillow；本机使用 DSH bundled Python（`C:\Users\ww\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe`，Pillow 12.3.0），普通 `python` 若无 Pillow 请先安装。
> - `assets/fonts/NotoSansSC-VF.ttf` 是 Web 渲染必需的 17.7MB 资源；删掉它 Web 会退回 CanvasKit 自动回退（见 §5.3）。

### 1.2 关于 Edge headless（失败记录）

任务给的 Edge CLI 命令本机**不能**得到预期视口：

```powershell
& $edge --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2.625 `
  --window-size=411,914 --screenshot="...\edge.png" "http://127.0.0.1:8799/?page=0"
```

实测（截图内 debug 叠加层，见 `screenshots/edge-cli-wrong-viewport-7pages.png`）：

- 截图文件尺寸 `1079×2399`（不是 1080×2400，原因见 §5.1）；
- **Flutter 逻辑视口 `483.0 × 916.2`**（应为 411×914）——`--window-size` 不是 headless 的 CSS 视口；
- `--virtual-time-budget=20000` 会在中文字体回退完成前截图，分页是字体未就绪的 `7 页 / 59 行`；
- 截图里正文越过右边距被裁切。

因此按任务允许的兜底方案，正式截图改用 **playwright-core + `channel=msedge`**：
`viewport 411×914 @ DPR 2.625`，等 `document.title` 里的分页 JSON 出现后再截图（说明数据已就绪）。
截图仍是 `1079×2399`（CSS 整数视口 × 2.625 的舍入，见 §5.1）。

---

## 2. 基准场景与 fixture

### 2.1 排版常量（全部来自 `design-spec/original/reader-spec.md` v2 与 `ReaderTypography.kt`）

| 指标 | px @2.625 | dp | 备注 |
|---|---:|---:|---|
| 视口 | 1080 × 2400 | 411.4286 × 914.2857 | DPR 2.625 |
| 左右边距 | 63 | 24 | 内容宽 954px / 363.4286dp |
| 顶栏 / 底栏 | 116 / 97 | 44.19 / 36.95 | 内容盒 954 × 2187px = 363.43 × 833.14dp |
| 正文字号 | 63 | 24 | |
| 行 pitch | **138** | **52.5714** | 2.190476em |
| 段间额外间距 | **50** | **19.0476** | 适中档 |
| 首行缩进 | 126 | 48 | 2em；引言块按 Android 复刻版**不缩进** |
| 章标题字号 | 69.3 | 26.4 | 1.10em（重标定值） |
| 标题上间距 | 27 | 10.2857 | |
| 标题→正文 | 90 | 34.2857 | 标题块合计 186.3px / 70.9714dp |
| 页脚 / 顶栏文字 | — | 14sp | `font_scale=1.0` |

> `ReaderTypography.kt` 把标题字号 `round(69.3)=69`，标题块 186px；本原型用 186.3px。差值 0.3px（0.114dp）不影响本 fixture 的任何装页边界（见 `build/android_reference.json` 与 `build/pagination_metrics.json` 对比）。

### 2.2 Fixture

- 复制自 `implementation/android/core/net/src/main/assets/mock/chapters/9000000000000000001/9101000000000000001.json`
- 复制件：`assets/fixtures/chapter_9101000000000000001.json`
- 与原文件 **逐字节相同**，SHA-256 `8B33C328E0A3BAC423F3809E7F359EC6C7C9FB60916E11816954D6650FB8CF1B`
- 实测：34 个 block = **32 段 + 1 引言 + 1 图片**；正文 **1046** 个 UTF-16 字符（**943 汉字 + 103 标点**，标点只有 `，` 和 `。`），唯一字符 380 个。
  - ⚠️ 题面写"1030 字"。用「全部字符 1046 / 汉字 943 / 非标点 943」都复算不出 1030；本报告以文件实测为准。`1030` 可能来自不同版本 fixture 或不同计数口径，未找到可复现算法。

---

## 3. 实现（Flutter 端做了什么）

### 3.1 断行：`TextPainter` 逐段测量

- `TextPainter(maxWidth: 363.4286dp, textDirection: ltr)`
- `TextStyle(fontSize: 24dp, height: 138/63 = 2.190476)` + `StrutStyle(forceStrutHeight: true)`（**只用于断行测量**，不用于最终摆行）
- 首行缩进用 **1 个 48dp 的 `WidgetSpan` 占位**，而不是两个 `U+3000`：
  - 不依赖字体是否包含全角空格；
  - 实测 test 字体与 Noto 下都得到段首行 13 字、后续行 15 字。
- 行边界用 `TextPainter.getLineBoundary` 逐行取 `charStart/charEnd`，并校验 `sum(charCount) == block.text.length`。
- 引言块 `firstLineIndent = 0`（与 `ReaderPaginator.kt` 的 Quote 分支一致）。

### 3.2 装页：照搬 `PageComposer.kt` 规则

- 章标题块只占 `titleBlockHeight`，不带行；
- 页首第一条段不加段间距（margin collapse）；
- 跨段加 19.0476dp；每行加 52.5714dp；放不下换页，段落可跨页；
- 图片块 `break-before/after: always` → 独占一页、0 行；
- 输出每页 `topBlockIndex + topCharOffset` 锚点、`usedHeightDp`。

### 3.3 绘制：固定 pitch 摆行 + Android 基线公式

- 每行单独 `TextPainter`（自然行高，不设 `height`/strut），按
  `y = contentTop + line.topDp + (linePitchDp - painter.height) / 2`
  放置；
- 这与 Android 复刻版 `ReaderPageRenderer.drawBodyLine` 的
  `baseline = top + (pitch - (descent-ascent))/2 - ascent` 等价（把自然行高盒在 pitch 盒里垂直居中）；
- 因此**行 pitch 精确为 52.5714dp**，不随 SkParagraph 的 53dp 行盒漂移；
- 页眉 / 章标题 / 页脚 / 图片占位都由 `CustomPainter` 绘制。

### 3.4 Web 字体：打包 Noto Sans SC + `FontLoader`

- 字体：`assets/fonts/NotoSansSC-VF.ttf`，**17,773,244 B**，SHA-256 `763146584CF0710223441356B4395E279021B0806C196614377A7A0174AE074A`，OFL 1.1（本机 `C:\Windows\Fonts\NotoSansSC-VF.ttf`）。
- 启动时：
  ```dart
  final loader = FontLoader('NotoSansSC')
    ..addFont(rootBundle.load('assets/fonts/NotoSansSC-VF.ttf'));
  await loader.load();
  ```
  之后才分页。实测 `FontLoader` 73–170ms（首次冷加载与缓存命中差异）。
- **为什么必须这样做**：CanvasKit 不使用 Windows 系统字体；它的自动回退是去 `fonts.gstatic.com` 按 unicode-range 下载 Noto Sans SC 的 woff2 子集（一次约 30+ 个文件，每个 17–42KB），并且是异步的。分页早于字体会得到完全不同的结果（见 §6.1）。

---

## 4. 结果

### 4.1 金标逐项对比

金标（题面）：`8 页 / 94 行 / [10,0,14,14,14,14,14,14]`，页 1 为图片独占页。

| 指标 | 金标 | `flutter test`（FlutterTest 方块字体） | Web release（Noto Sans SC） | Android 参照* |
|---|---|---|---:|---:|
| 页数 | 8 | **8** | **8** | 8 |
| 正文行数 | 94 | **94** | **94** | 94 |
| 每页行数 | `[10,0,14,14,14,14,14,14]` | **`[10,0,14,14,14,14,14,14]`** | **`[10,0,14,14,14,14,14,14]`** | 同左 |
| 每页首行字数 | 题面未给 | `[13,0,13,4,8,5,15,13]` | `[13,0,13,4,8,5,15,13]` | 同左 |
| 行 pitch（布局） | 138px / 52.571dp | 52.571dp（绘制时显式摆放） | 52.571dp | — |
| 截图实测行 pitch | 138px | —（不渲染） | **138px**（7 个文本页中位数均为 138；均值 138.0–140.2，个别 141/154 来自标点与行带检测抖动） | — |
| 段间距实测 | +50px | 19.0476dp | 187–188px 行带差（=138+50） | — |
| 分页耗时 | — | 1.97ms（最终 10 次中位数；三次测量为 4.10 / 4.65 / 1.97ms） | 2.10ms（10 次中位数，release） | — |

\* Android 参照 = `tools/android_reference.mjs` 直接复用 `prototypes/web-reader/src/breaker.js`（`CjkTextBreaker.kt` 的 JS 移植）+ 按 `PageComposer.kt` 规则装页。它独立复算出与金标完全相同的页数/行数，并给出逐行字数与锚点；**不是**题面给定值，用于补足"每页首行字数/每行字数"没有独立金标的空缺。

### 4.2 每页首字符锚点（三方一致）

| 页（0 基） | 类型 | blockIndex（JSON blocks 下标） | charOffset |
|---:|---|---:|---:|
| 0 | 章标题页 | null（合成标题块） | 0 |
| 1 | 图片页 | 4 | 0 |
| 2 | 正文 | 5 | 0 |
| 3 | 正文 | 9 | **28** |
| 4 | 正文 | 14 | **28** |
| 5 | 正文 | 19 | **28** |
| 6 | 正文 | 24 | **13** |
| 7 | 正文 | 29 | 0 |

`flutter_test`、Web dump、Android 参照三者锚点数组完全相同；第 3/4/5 页从段内第 28 字起、第 6 页从第 24 段第 13 字起，是跨页断段的结果。

### 4.3 每行字符数

94 行的逐行字数全部输出在：

- `build/pagination_metrics.json` → `pagination.blocks[].lineCharCounts`
- `build/web_dump.json` → `blockCharCounts`
- `build/android_reference.json` → `blockCharCounts`

三方**逐块、逐行完全相同**（`compare_metrics.mjs` 会打印 `testVsWebBlockCharSequenceDiffs: []`）。几个关键样本（验证避头 / 避尾）：

| block | 文本长度 | 每行字数 | 说明 |
|---:|---:|---|---|
| 0 | 26 | `[13,13]` | 普通段：段首 13 + 15 上限 |
| 1 | 16 | `[14,2]` | 引言无缩进；`。` 不能行首，`路` 被带到下一行 |
| 12 | 34 | `[13,14,7]` | 第 28 字是 `，`，避头后第二行 14 字 |
| 13 | 29 | `[12,15,2]` | 第 13 字是 `，`，首行 12 字 |
| 26 | 35 | `[12,15,8]` | 同上 |
| 29 | 29 | `[13,14,2]` | 末字 `。` 避头 |

### 4.4 截图像素实测（page 2，第一个满行页）

测量工具：`tools/measure_screenshot.py`（背景色众数 `#E8E3CE`，luma 差 > 40，逐行 ink 带）。

| 指标 | 原版实测（reader-spec §7.1） | 本原型 Web 截图 | 偏差 |
|---|---:|---:|---:|
| 满行页首行 ink top | **154 / 155 px** | **157 px** | **+2 ~ +3px（+0.8 ~ 1.1dp）** |
| 行 pitch | 137–140（均值 138） | **138**（样本 `[138,138,138,138,138,139,138,139,138]`，均值 138.22） | **0** |
| 段间距（行带起点差） | +51 ~ +52 | **187–188**（=138+49~50） | ≈0 |
| 左边距（续行 ink） | 65 | **66** | +1px |
| 左边距（段首压痕） | 193 | **190**（首行 190，续行 66） | -3px |
| 右边距（ink 最右） | 1012–1015 | **1004** | -8 ~ -11px（末字侧承/行内容不同；内容盒仍是 954px） |
| 页脚 ink | 2339–2367 | **2338–2365** | -1 ~ -2px |
| 章标题 ink（page 0） | 147–213 | **151–216** | +4 / +3px |
| 内容盒 | 954 × 2187px | 954 × 2187px | 0 |

结论：**行 pitch / 段间距 / 页脚 / 左右边距与 Android 复刻版同量级**；首行整体低 2–3px（0.8–1.1dp），章标题低 4px，属于字体垂直度量与基线公式的差异，不影响分页。

### 4.5 截图

| 文件 | 内容 |
|---|---|
| `screenshots/web-page-0.png` | 章首页（标题 + 10 行 + 页脚 1/8） |
| `screenshots/web-page-1.png` | 图片独占页（0 行 + 占位图 + 2/8） |
| `screenshots/web-page-2.png` | 满行页（14 行 + 3/8） |
| `screenshots/web-page-3.png` | 跨段续页（首行 4 字 + 4/8） |
| `screenshots/web-page-4..7.png` | 其余页 |
| `screenshots/debug-web-page-0.png` | debug 叠加层：页数 / 行数 / 每页行数 / 分页中位数 / 字体加载 / 首帧 / DPR |
| `screenshots/font-fallback-tofu.png` | 反例：CanvasKit 自动回退未就绪，12s 后仍是豆腐块 |
| `screenshots/edge-cli-wrong-viewport-7pages.png` | 反例：Edge CLI 视口 483×916.2、7 页/59 行 |

![第 1 页（章首）](screenshots/web-page-0.png)
![第 3 页（满行页）](screenshots/web-page-2.png)

---

## 5. 偏差与坑（按严重程度）

### 5.1 截图不是 1080×2400，而是 1079×2399

- 目标 CSS 视口 = 411.4286 × 914.2857；Chromium 的窗口 / `viewport` 只接受整数 CSS px。
- 取 411 × 914 时：`411 × 2.625 = 1078.875 → 1079`，`914 × 2.625 = 2399.25 → 2399`。
- 页面按 **1:1** 绘制（不再 FittedBox 缩放），所以每个 dp 仍然精确等于 2.625 物理 px；被裁掉的是右侧 0.43dp、底部 0.29dp 的**空白边距**，正文内容盒（954 × 2187px）完整。
- 若强行 `FittedBox(fit: fill)` 填满 411×914，会把 52.571dp 的行 pitch 压成 137.86px，反而污染测量；故没有这样做。

### 5.2 SkParagraph 把行盒高度取整到整数 dp（52.571 → 53）

`flutter test` 对 `TextStyle.height` 的实测（`test/line_height_probe_test.dart`）：

| height 乘数 | 期望行高 | `LineMetrics.height` |
|---:|---:|---:|
| 2.0 | 48.0 | 48.0 |
| 2.1 | 50.4 | **50.0** |
| 2.19 | 52.56 | **53.0** |
| 2.190476 | 52.5714 | **53.0** |
| 2.2 | 52.8 | **53.0** |
| 2.5 | 60.0 | 60.0 |

因此：

- **不能用** "一个 `Text`/`TextPainter` 排完整段，再按 `TextPainter.height` 堆段" 来做分页——每行会多 0.43dp，14 行累计 +6dp，某些内容会改变换页；
- 本原型的做法是：`TextPainter` 只输出行文本与字符范围，**行的 y 由 52.571dp 的整数倍 + 段间距算出**，绘制时再按自然行高居中。这是达到 138px 的关键。

### 5.3 CanvasKit 自动中文回退不可用于分页

实测两条失败路径：

1. **分页早于字体**：初始版本不等字体就分页 → `7 页 / 59 行`，`linesPerPage=[9,0,14,14,14,14,14,10]`（见早期 debug 截图与 `screenshots/edge-cli-wrong-viewport-7pages.png`）。
2. **宽度探测通过、字形仍是豆腐**：用整章 380 个唯一字符拼成一行，宽度在 114ms 就达到 `N×24dp`（豆腐字形也是 1em），但截图里大量 `⊠`（见 `screenshots/font-fallback-tofu.png`）；CanvasKit 仍按 unicode-range 异步下载 Noto 子集（resource timing 记录 30+ 个 `fonts.gstatic.com/s/notosanssc/...woff2`，每个 17–42KB）。

⇒ 唯一确定性方案是**自带字体**。本原型打包 Noto Sans SC VF（17.7MB）+ `FontLoader`，分页与绘制使用同一 family。

### 5.4 字体差异必须分开报告

| | `flutter test` | Web release |
|---|---|---|
| 实际字体 | FlutterTest 方块字体（每个字 1em） | 打包 Noto Sans SC VF（OFL） |
| 是否真机中文字体 | 否 | 是（Noto Sans SC，非 Android 原版"方正悠黑"） |
| 行宽 | 13 字 / 15 字（312dp / 360dp） | 13 字 / 15 字 |
| 94 行分页 | 是 | 是 |
| 逐行字数 | 与 Web / Android 参照 **完全相同** | 同左 |
| 能验证字形渲染 | 否 | 是 |

**结论**：本 fixture 是纯 CJK + 全角标点，CJK advance 在 test 字体和 Noto 下都恰好 1em，所以**字体差异没有改变分页**；`1`（标题）等拉丁/数字字符在两种字体下宽度不同（test 1em vs Noto 约 0.5em），但标题不参与断行，故不影响。若正文含拉丁词、数字、混排，必须用真实字体重新测。

### 5.5 基线 / 边距的像素级偏差

- 首行 ink top +2~3px、章标题 +4px：来自 Noto 的 ascent/descent 与 Android 系统字体不同，以及"自然行高居中"的取整；分页不受影响。
- 右边 ink 1004 vs 原版 1012–1015：末字侧承与行内容不同；内容盒宽度仍为 954px。
- 顶栏/页脚是原型自绘的最小 chrome：顶栏显示**章名**（fixture 没有书名），页脚只画 `n/8`，没有时间/电量；这些不是排版结论的一部分。

### 5.6 Web 冷启动 / 体积

| 指标 | 实测 | 说明 |
|---|---:|---|
| 应用内首帧（`main()` → post-frame） | **211–255ms** | 含 fixture 读取 9–104ms、`FontLoader` 73–170ms、10 次分页 |
| 应用内分页 | **2.0–2.1ms**（10 次中位数） | release Web，33 个 `TextPainter`，桌面 headless |
| 浏览器冷启动 → 分页数据就绪 | **3.4s / 4.4s / 6.5s / 7.3s / 10.8s**（5 次） | `page.goto(domcontentloaded)` → `document.title` 出现分页 JSON；含 Edge 启动、CanvasKit wasm、17.7MB 字体 |
| 同浏览器后续页 reload | **299–466ms** | 资源已缓存 |
| Web 构建产物 | 58.7MB（40 个文件） | 含 CanvasKit 各渲染器 + 17.7MB 字体；实际运行只下载其中一个 wasm |
| 字体资源 | **17,773,244 B** | 未子集化；生产必须 `pyftsubset` / woff2，或换更小的中文字体 |

> 冷启动数字是 **headless + localhost + 桌面 CPU**，不是手机；Edge/CanvasKit 的网络与编译是主要部分，分页本身不是瓶颈。
> CanvasKit 默认从 `www.gstatic.com/flutter-canvaskit/...` 加载 wasm（resource timing 实测）；如果产品要求离线 / 内网，需要 `flutter build web --no-web-resources-cdn` 并自托管 CanvasKit（本原型未测该变体）。

---

## 6. 未验证 / 限制（如实记录）

1. **没有在 Android 设备上测帧时间**：任务要求不动模拟器（用户正在使用），因此没有 Android 真机/模拟器上的首帧、翻页帧率、分页耗时；本报告只有 `flutter test`（JIT）和桌面 headless Web。
2. **只测了一个排版档**：24dp / 适中行距 / 24dp 边距 / 米黄主题。`ReaderTypography.kt` 的 4 档行距（113/129/138/153px）、5 档页边距、19 档字号、重新分页/位置恢复都未测。
3. **只有一章**：未验证跨章、目录跳转、进度锚点恢复、改字号后的位置保持。
4. **图片页是占位符**：没有加载真实 `shanhai-01.svg`；只验证了"图片块 break-always → 0 行独占页"。
5. **顶栏不是最终 chrome**：没有书名、时间、电量、返回箭头；页脚只画页码。
6. **引言样式未差异化**：Android 复刻版给 Quote 不同字体/颜色；本原型只做了"不缩进 + 同样字号/行高"。
7. **字体 17.7MB 不可直接上生产**：未做子集化、woff2、分片加载；未评估字体许可证分发（Noto 为 OFL，可分发，但体积/解析成本是真实代价）。
8. **没有测页面交互动画**：翻页（仿真/覆盖/平移/上下）、菜单、选词、书签、夜间主题、自动阅读均不在本原型范围；点击左右半屏翻页只是最小交互。
9. **截图尺寸 1079×2399**：见 §5.1；不是 1080×2400。若评审强制要求 1080×2400，需要接受 1px 空白/裁切或用 CDP `Page.captureScreenshot` 的 float clip 另做（本原型未做）。
10. **Web 渲染器**：只测了默认 CanvasKit；未测 `--wasm` / skwasm / HTML（Flutter 3.50 已无 HTML renderer）。
11. **测试字体**：`flutter test` 用的是 FlutterTest 方块字体，不是 Noto；虽然本 fixture 分页一致，但不能把 test 的行宽/字形当作真机结果。
12. **fixture 字数不一致**：题面"1030 字"与文件实测 1046 字符 / 943 汉字不一致（见 §2.2）。

---

## 7. 最终判断

### 7.1 分页精度：够用，但有条件

**能达到**：8 页 / 94 行 / `[10,0,14,14,14,14,14,14]` / 每页首行字数 / 8 个页首锚点 / 138px 行 pitch / +50px 段间距 / 页脚位置，与 Android 复刻版（含其 `CjkTextBreaker` + `PageComposer` 的独立 JS 复算）逐项一致。

**条件**：

1. 用 `TextPainter` 做断行，但**自己按固定 pitch 摆行**；不要依赖 `TextStyle.height` / strut 的行盒高度（会被 SkParagraph 取整到 53dp）。
2. 用**显式打包的 CJK 字体** + `FontLoader`，并在字体就绪后再分页；不要依赖 CanvasKit 自动回退。
3. 行基线按 Android 的"行盒居中"公式放，而不是 `TextPainter.paint` 的默认顶部。
4. 图片块 / 章标题块 / 页首 margin collapse 等装页规则必须与 `PageComposer` 一致。

### 7.2 Web 可行性：可以跑，但不能直接上线

- CanvasKit 正常渲染 8 页、中文、页码、页脚；截图与像素测量证明行 pitch 138px。
- 代价是 17.7MB 字体、秒级冷启动、CanvasKit CDN 依赖、1079×2399 的视口舍入。
- 如果产品要上 Web：必须做字体子集化/压缩、CanvasKit 自托管、首屏 loading 与缓存策略；如果只是评审验证，本原型已足够。

### 7.3 对"Flutter 能不能达到同等精度"的答案

**能，但不是"Flutter 默认排版"能**。Android 复刻版的精度来自它自己的一套排版引擎（逐字宽测量、避头尾、固定 pitch 装页、行盒居中）；Flutter 的 `TextPainter` 能提供**同样的断行信息和字形宽度**，所以把这套引擎搬过来可以 1:1 复现分页。反过来，如果直接用 `Text`/`RichText`/`TextPainter.height` 堆页面，会同时踩中 **行高取整** 和 **字体回退** 两个坑，结果不可控。

---

## 8. 证据文件索引

| 文件 | 内容 |
|---|---|
| `lib/reader/typography.dart` | 全部排版常量（px/dp/em 三套口径） |
| `lib/reader/paginator.dart` | `TextPainter` 断行 + 装页 + 锚点 + 行盒 probe |
| `lib/reader/page_painter.dart` | 逐行绘制 + 标题 + 页脚 + 图片占位 |
| `lib/main.dart` | Web 入口、`FontLoader`、10 次分页计时、`?debug=1` / `?dump=1` |
| `test/pagination_metrics_test.dart` | 纯 Dart 指标 JSON（不依赖浏览器） |
| `test/line_height_probe_test.dart` | SkParagraph 行高取整证据（48/50/53/60） |
| `tools/capture_web.mjs` | 自起服务 + Playwright(msedge) 8 页截图 + `document.title` dump |
| `tools/serve.mjs` | 静态服务器（wasm MIME） |
| `tools/measure_screenshot.py` | 截图 ink 带 / pitch / 边距 / 页脚测量 |
| `tools/android_reference.mjs` | Android 复刻版断行/装页的独立 JS 复算 |
| `tools/diagnose_web.mjs` / `probe_glyphs.mjs` / `read_web_dump.mjs` | 调查视口 / CanvasKit 字体回退 / 读取 dump 的诊断脚本（非主流程） |
| `tools/compare_metrics.mjs` | 金标 / test / Web / Android 参照四方对比 |
| `evidence/pagination_metrics.json` | test 的完整 94 行指标（含每行字符数） |
| `evidence/web_dump.json` | Web 端页数/行数/每页首行/锚点/计时 |
| `evidence/android_reference.json` | Android 参照的逐行字数/锚点/usedHeight |
| `evidence/gold_compare.json` / `.txt` | 四方对比原始结果 |
| `evidence/web_capture_report.json` | 8 页截图的数据就绪耗时、截图尺寸 |
| `evidence/measure-page-*.json` | 每页截图像素测量 |
| `screenshots/*` | 8 页视觉证据 + 两个失败反例 |

---

## 9. 复现清单（最短路径）

```powershell
cd prototypes/flutter_reader

flutter test test/pagination_metrics_test.dart          # 生成 evidence 同源的 test JSON
flutter build web --release                            # 约 11s（本机）
node tools/capture_web.mjs                             # 约 40s，生成 8 页截图 + web_dump
node tools/android_reference.mjs                       # 生成 Android 参照
node tools/compare_metrics.mjs                         # 打印/写入四方对比

# 可选：像素测量
python tools/measure_screenshot.py screenshots/web-page-2.png --json build/measure-page-2.json
```

> `build/` 会被 `flutter clean` 清掉；`evidence/` 是本报告留存的同一份 JSON 副本。
