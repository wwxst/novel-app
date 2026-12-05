# Web 阅读器最小原型 —— 分页/排版精度评审证据

> **归档原型：不属于当前交付目标**。本目录用于验证 Web Canvas 阅读器的分页与像素对照；当前项目继续开发 Android 原生 Kotlin，不代表要继续交付 H5。保留本目录仅用于历史技术参考。

> 这是**评审证据**，不是产品代码。目的：用真实数据回答
> 「网页端能不能做到与 Android 复刻版同等的分页与排版精度」。
>
> 所有数字都由本目录下的脚本现场产出（`out/measure.json`、`out/diff.json`），
> 没有手写/估计的数值。失败与限制见 §7。

- 生成时间：2026-11-23 20:5x（Asia/Shanghai）
- 环境：Windows / Node v24.20.0 / Edge（`C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe`）/
  Python 3.14.7 + Pillow 13.0.0 + numpy 2.5.5（`pip install --user`）

---

## 0. 结论摘要（先看这个）

| 问题 | 答案 | 证据 |
|---|---|---|
| 分页逻辑能否等价移植到 JS？ | **能**。`CjkTextBreaker` + `PageComposer` 逐行翻译，宿主差异只有 `CharWidthMeasurer`（Canvas `measureText`）。同一章输出 7 页；重标定标题后页行数 `[13,14,14,14,14,14,2]`，与 Android 复刻版截图 `1/7` 一致 | §5.2、§5.5 |
| 每行字数、行距、边距能否一致？ | **能，且是逐像素一致**：非首行 15 字 / 段首行 13 字；行 pitch 实测 **138.0px**（min=max）；段间额外 **50.0px**；内容左界 63px、首行缩进 126px；14/14 个墨迹带（含章标题）顶点与 Android 参考截图**完全相同** | §5.1、§5.5 |
| 与 Android 截图的像素 diff | 按规格字面实现 **11.94%**；重标定章标题 **10.16%**；再补「两端对齐 + 基线校准」后 **4.11%**（正文区 4.38%，其中"只有一边有墨"的结构性差异仅 0.59%+0.53%） | §5.4 |
| 性能够不够？ | 遍历 1 章（≈960 字）**0.049ms（中位数）**；30 章/198 页整本重排 **1.50ms**；冷启动首章 37.7ms（另一轮观测到 452ms，见 §7） | §5.3 |
| 代价是什么 | ① 必须自己做断行/装页/绘制（约 600 行 JS，不能靠 CSS）；② 字体必须换本地等价字体，字形光栅化差异是残差主源；③ 3 个标定常量 + 1 个开关（标题块高、标题基线、正文基线；两端对齐）才能做到 4% 级 | §6、§8 |

---

## 1. 怎么跑（可复现命令）

```powershell
cd D:\Develop\Projects\novel-app\prototypes\web-reader

# 1) 装 playwright-core（PowerShell 执行策略会挡 npm.ps1，必须走 cmd /c）
cmd /c npm install playwright-core

# 2) 一键：起 http 服务器 → Edge(headless) 打开原型页 → 取回实测 JSON → 出 5 张 1080×2400 截图
node tools/capture.mjs

# 3) 与 Android 参考截图做像素 diff + 版面几何对比
python tools/diff.py

# 4) 逐行墨迹带对照表 / 行内渐进拉伸诊断
python tools/band_table.py
python tools/line_align.py
```

只想人工看页面（不跑截图）：

```powershell
node server.mjs 8123
# 浏览器打开：
#   http://127.0.0.1:8123/
#   http://127.0.0.1:8123/?titleProfile=replica&baselineShift=-6&titleShift=3   ← 与 Android 参考截图对齐的那一版
```

产物：

```
screen.png                 规格字面版（章标题 1.47em / 46 / 64）         ← 交付截图
screen-title-replica.png   章标题重标定版（1.10em / 27 / 90）
screen-nochrome.png        不画顶栏/页脚（只看正文）
screen-yellow.png          米黄主题（reader-spec 默认 theme 2）
screen-calibrated.png      重标定 + 两端对齐 + 基线校准（与 Android 最接近）
out/measure.json           全部实测数据（分页、字数、像素、性能）
out/diff.json              像素 diff + 版面几何对比 + 逐行对照表
out/diff.png               规格字面版 vs Android 的热力图
out/diff-calibrated.png    校准版 vs Android 的热力图（只剩字形边缘）
out/side-by-side.png       Android | Web 并排图
out/line-align.json        逐行左右半段最佳水平位移（justify 的证据）
```

URL 参数（`index.html`）：`book` `chapter` `page` `titleProfile=spec|replica` `titleFont=sans|serif`
`titleWeight` `theme=white|yellow` `gap`（段间距覆盖）`baselineShift` `titleShift` `justify=0|1` `chrome=0|1`。

---

## 2. 文件与职责

| 文件 | 对应 Android 源 | 说明 |
|---|---|---|
| `src/cjk.js` | `core/util/.../pagination/CjkTextBreaker.kt` L13–L51 | 全角判定 + 避头尾字符集 + ASCII 词判定 |
| `src/breaker.js` | 同上 L62–L167 | 断行器（`breakBlock` / `tokenize` / `BreakedLine`），逐行翻译 |
| `src/composer.js` | `core/util/.../pagination/PageComposer.kt` + `PaginationTypes.kt` | 装页器（TITLE 换页、段间距、`y + gap + pitch > H` 断页、IMAGE 独占页、取消探针） |
| `src/typography.js` | `feature/reader/.../engine/ReaderTypography.kt` + `ReaderPaginator.kt` | 排版常量表、`ReaderLayoutSpec`、章节 → 块 → 断行 → 装页 |
| `src/renderer.js` | （无对应：Android 侧是 `ReaderPageView` 自绘） | Canvas 2D 逐行 `fillText`、顶栏/页脚、像素墨迹测量 |
| `src/main.js` | （无对应） | 取数、分页、测量、把结果写进 `window.__READER__` 与 DOM |
| `server.mjs` | — | node 内置 http 静态服务器；`/mock/**` 映射到 `implementation/.../assets/mock/**`（**只读**） |
| `tools/capture.mjs` | — | playwright-core + `channel=msedge` 驱动、截图、导出 JSON |
| `tools/diff.py` | — | Pixel diff + 墨迹带几何对比 + 热力图 |
| `tools/band_table.py` / `tools/line_align.py` | — | 逐行对照表 / 行内位移诊断 |
| `tools/probe-clip.mjs` / `tools/probe-title-weight.mjs` | — | 两个标定实验的证据脚本（截图尺寸 / 标题字重） |

**移植保真度说明**（唯一的三处"附加"都不参与分页决策）：

1. `PageSlice` 多了 `lineTops[]`、`startsWithTitle` 两个**记录字段**——Android 侧行 y 由绘制层重算，
   这里让渲染器复用分页器的 y 累积结果，避免两处算术漂移。断页条件与 Android 完全相同。
2. `isActive` 取消探针用同步回调实现（Kotlin 的 `CancellationException` → `CancellationError`）。
3. 渲染层新增「两端对齐」与两个基线校准参数（默认关闭/为 0），见 §6。

`implementation/` 下的文件**一行未改**，只做了只读取数（`server.mjs` 把 mock 目录映射为 `/mock/`）。

---

## 3. 数据源（真实 mock 数据，含文件名）

| 用途 | 路径 |
|---|---|
| 书目 | `implementation/android/core/net/src/main/assets/mock/books/9000000000000000003.json`（《青崖行记》，30 章，28578 字） |
| 章节索引 | `implementation/android/core/net/src/main/assets/mock/chapters/9000000000000000003/index.json` |
| **展示章** | `implementation/android/core/net/src/main/assets/mock/chapters/9000000000000000003/9103000000000000003.json`（`第3章 岸边`，30 段，962 字） |
| 全部分页/性能 | 同目录 `910300000000000000{1..30}.json`（30 章全量） |
| Android 参考截图 | `runtime/run-20261123-192457/screen.png`（1080×2400，同一章 `第3章 岸边`，页码 `1/7`） |

> 选择该章的原因：`runtime/run-20261123-192457/screen.png` 正是这一章的第 1 页，
> 所以 Web 渲染结果可以与仓库里已有的 Android 截图做**同章同页**的像素 diff，而不是"另找一页估一估"。

参考截图的两个"非默认"事实（本次实测）：

- 底色 **#F6F6F6**（全图众数）= theme 1「白」，不是 reader-spec 的默认 theme 2「米黄」#E8E3CE
  → 原型默认也用白主题才能做 diff；米黄版另存 `screen-yellow.png`。
- 顶栏/页脚次要文字实测 **#949494** = `#66000000` 40% 叠加在 #F6F6F6 上的合成值（0.4×0 + 0.6×246 = 147.6）。
- 正文/标题墨色 **#000000**。

---

## 4. 画布几何（怎么保证 1080×2400 与 1:1 像素）

- 坐标系 = **设备像素**：canvas backing store 恰好 1080×2400；CSS 尺寸 = `1080/devicePixelRatio` = 411.43×914.29。
- 页面 DPR = **2.625**（playwright `deviceScaleFactor`），CSS 视口 412×916（playwright 要求整数视口）。
- 因此 1 canvas px = 1 设备 px，`reader-spec` 里的 138px / 63px / 954px 可以直接对上，不需要换算 CSS px。
- 正文**全部**用 `ctx.fillText` 逐行绘制（无 CSS 排版）；CSS 只用于页面外壳（`margin:0`、隐藏 `pre`）。

---

## 5. 实测数据

### 5.1 规格 vs 实测（逐项偏差）

"Android 参考"列有两种来源，分开标注：
`[spec]` = `design-spec/original/reader-spec.md` §2/§7 对**原版 App** 的实测值；
`[replica]` = 本次用同一套 Python 算法对 `runtime/run-20261123-192457/screen.png`（**Android 复刻版**）重测的值。

| 指标 | Android 参考 | Web 实测（`out/measure.json`） | 偏差 |
|---|---|---|---|
| 正文字号 | 63px（24dp）`[spec]` | `fontMetrics.cjkAdvancePx = 63.000` | **0** |
| 行 pitch | 137–140，均值 138 `[spec]`；参考截图逐行 138 `[replica]` | `pixels.pitch.median = 138`，`min = max = 138`（8 个连续行带间隔） | **0** |
| 段间额外间距 | +50 `[spec §7.2]`（CSS 0.82em 推得 51.7） | `pixels.paragraphGap.extra = 50,50,50,50` | **0** |
| 左右边距 | 63px；ink 左起 65 `[spec][replica]` | `pixels.inkLeft.min = 65`（内容盒 63 + 字形侧承） | **0** |
| 内容盒宽 | 954px | `spec.contentWidthPx = 954`（1080 − 2×63） | **0** |
| 内容盒高 | 2187px（2400 − 116 − 97） | `spec.contentHeightPx = 2187` | **0** |
| 首行缩进 | 126px（ink 实测 193−65≈127）`[spec]` | `pixels.indentPx = 127`（ink 190…65） | **≤1px**（字形侧承） |
| 每行字数（非首行） | 15 字 `[spec]` | 众数 **15**（28/55 行；其余为段末短行） | **0** |
| 每行字数（段首行） | 13 字 `[spec]` | 众数 **13**（29/30 行） | **0** |
| 每页行数（满行页） | 14 行 `[spec]` | 5/7 页 = **14 行** | **0** |
| 章首页行数 | 13 行 `[replica]` | 1.47em 标题：**12 行**；1.10em 标题：**13 行** | −1 / **0** |
| 本章页数 | 7（截图 `1/7`）`[replica]` | **7** | **0** |
| 全书页数 | 原版 8696（不同书，不可比） | **198**（30 章） | — |
| 章标题 ink 高 | 67px `[spec][replica]` | 1.47em → **88px**；1.10em → **65px** | **+21** / −2 |
| 章标题 ink 宽（"第3章 岸边"） | 394px `[replica]` | 1.47em → **508px**；1.10em → **393px** | **+114** / −1 |
| 章标题 ink 顶 | 146 `[replica]` | 1.47em → 169；1.10em → 149；校准后 **146** | +23 / +3 / **0** |
| 页脚/顶栏字号 | 14sp = 36.75px `[spec]` | 36.75px（canvas 字串 `36.75px`） | 0（字形不同） |

**结论**：除章标题外，**每一项都与 Android 完全一致**；章标题是唯一需要标定的排版量（§6.1）。

### 5.2 每行字符数 / 每页行数 / 每章页数

`out/measure.json` → `charCounts`（本章 30 段、85 行全量统计）：

- 段首行：13 字 × 29 行、12 字 × 1 行（末段）；`min 12 / max 13 / mode 13`。
- 非段首行：`mode 15`（28 行），其余为段末短行 2–14 字（27 行）；**满行行宽 945px ≤ 954px**，
  16 字（1008px）放不下的结论与 reader-spec 一致。
- 每页行数：校准/重标定版 `[13,14,14,14,14,14,2]`；规格字面版（1.47em 标题）`[12,14,14,14,14,14,3]`
  （`measure.json → chapterPage.linesPerPageHistogram = {12:1, 14:5, 3:1}`）。

### 5.3 分页耗时（10 次中位数；实际是 10 批 × 50 次再除回，见 §7.4）

`out/measure.json` → `perf`：

| 指标 | 值 |
|---|---|
| 每章中位数（30 章中位数） | **0.049 ms** |
| 30 章各自中位数的最小 / 最大 | 0.042 ms / 0.055 ms |
| 单章（第 1 章 979 字，7 页） | 0.055 ms（10 次批测样本 0.050–0.102） |
| 整本重排（30 章 / 198 页）一次 | **1.50 ms** |
| 冷启动首章（含 JS JIT + 字体首次实例化） | 37.7 ms（另一轮观测 452.5 ms，见 §7.4） |
| 冷字形缓存（换全新 measurer，JIT 已热） | 0.2 / 0.3 ms per chapter（417 个不同字符） |
| 吞吐 | ≈ **20 000 字/ms**（纯断行+装页，不含绘制） |

对照：Android 复刻版没有同等口径的耗时数据（未在设备上采样），因此本项**只报 Web 侧绝对值**，
不做"谁快"的结论。

### 5.4 截图与像素 diff

diff 口径：`max(|ΔR|,|ΔG|,|ΔB|) > 8` 记 changed（即 changed_gt8），全图 1080×2400 = 2 592 000 px。

| 变体 | 总 changed>8 | 顶栏 (0–116) | 标题区 (116–319) | 正文 (319–2303) | 页脚 (2303–2400) | 最佳整体平移后 |
|---|---|---|---|---|---|---|
| `screen.png`（规格字面：1.47em，无 justify/无校准） | **11.94%** | 2.94% | 10.69% | **13.07%** | 2.24% | dy=−23 → 4.81% |
| `screen-title-replica.png`（标题 1.10em） | 10.16% | 2.94% | 3.78% | 11.62% | 2.24% | dy=−6 → 4.38% |
| `screen-nochrome.png`（同上，不画顶栏页脚） | 10.10% | 1.76% | 3.78% | 11.62% | 2.22% | dy=−6 → 4.38% |
| `screen-calibrated.png`（1.10em + justify + 正文基线 −6 / 标题 +3） | **4.11%** | 2.94% | 2.95% | **4.38%** | 2.24% | dy=0, dx=0 → 4.38% |

"主要差异区域"（按 100px 行带热点排序，`diff.json → hotRowRanges`）：

- 规格字面版：热点全在**正文行带**（例如 y 1732–1812 行内 changed 峰值 **57.9%**、y 804–884 峰值 47.0%），
  因为标题块 203px 把整页正文下推 23px，每行都错位 → 属于**版面错位**，不是字形问题（dy=−23 后降到 4.8% 可证）。
- 校准版：热点仍是正文行带但峰值降到 **40.5%**，且热区收窄到每行上方 ~58px 的墨迹带（行间空白全白），
  即差异只剩**字形轮廓**：`inkDisagreement`（正文区）显示
  「两边都有墨」6.81%、「只有 Android 有墨」0.59%、「只有 Web 有墨」0.53%，
  墨迹并集内 changed 占 **37.4%** → 结构性差异 ≈1.1% 区域面积，其余是抗锯齿/字重灰度差。

热力图见 `out/diff.png`（规格式，字块整体红）与 `out/diff-calibrated.png`（只剩笔画描边红）。

### 5.5 逐行墨迹带对照（决定性证据）

`out/diff.json → bandTable`（Android 参考截图 vs `screen-calibrated.png`，同一套 Python 行带检测）：

```
 i  topA  topW  dTop   LA   LW    RA   RW  dR  hA  hW
 0   146   146     0   65   66   394  393  -1  67  65   ← 章标题
 1   340   340     0  190  190  1013 1013   0  60  59
 2   478   478     0   65   65   966  966   0  60  59
 3   666   666     0  191  191  1012 1013   1  60  59
 4   804   804     0   66   66   1011 1012   1  60  59
 5   942   942     0   66   66   336  336   0  59  58
 6  1130  1130     0  190  190  1012 1013   1  60  59
 7  1268  1268     0   65   65  1006 1006   0  60  59
 8  1406  1406     0   72   72   651  651   0  59  58
 9  1594  1594     0  192  192  1013 1013   0  60  59
10  1732  1732     0   66   66  1010 1011   1  60  59
11  1870  1870     0   66   66   210  210   0  59  58
12  2058  2058     0  192  192  1012 1013   1  60  59
13  2196  2196     0   65   65   966  966   0  60  59
```

- **14/14 个墨迹带顶边完全一致（dTop = 0）**：分页边界、行距、段间距、页内起始位置全部等价。
- **左墨迹边界完全一致（dLeft = 0/−1）**：边距与首行缩进等价。
- **右墨迹边界 −1…+1**：两端对齐补上后，行尾也不再系统性偏窄（未对齐时是 −7…−8px，见 §6.2）。
- 行带高度 59–60 vs 60：字形墨迹高度的字体差异，与排版无关。

---

## 6. 四个已定位的偏差来源（每条都有证据 + 修法）

### 6.1 章标题 `1.47em` 在真实排版里不成立（必须重标定）

- reader-spec §2 写「章标题 ink 高 67px = 1.47em = 92.6px」——这两句互相矛盾：92.6px 的宋体/黑体，
  ink 高不可能是 67px。实测复刻：`1.47em`（93px）渲染出的 ink 高 **88px**、宽 **508px**；
  参考截图（复刻版）是 **67px / 394px**。
- 反推：`69px / 63px = 1.10em`，与 `ReaderTypography.kt` L43–L49 的重标定值一致，且渲染后
  ink 宽 393（参考 394）、ink 高 65（参考 67）、章首页行数 13（参考 13）、全书页数 197 vs 198。
- 后果：用 1.47em 时标题块 203px（vs 186px），**章首页少一行（12 vs 13）**，整页正文下移 23px，
  正文区 changed 从 4.38% 涨到 13.07%。
- 建议：`design-spec` 的 `1.47em` 应改标为「CSS 字面值」，复刻实现按 **1.10em + 上间距 27px + 标题→正文 90px**。

### 6.2 原版正文是**两端对齐**的（Web 默认左对齐会造成行尾系统性偏窄）

- 诊断脚本 `tools/line_align.py`：对每条正文行分别求「左半段 / 右半段」的最佳水平位移。
  - 15 字满行（8 行）：左半段 dx≈+1~2，右半段 dx≈**+6~7** → 行内被**渐进拉伸**；
  - 段末短行（5 行）：左右半段 dx 都是 **0**。
  → 这是 CSS `text-align:justify` 的行为（`design-tokens` §8.3 `.body{text-align:justify}`），
  Android 引擎把 954−945 = 9px 余量摊到字间。
- Web 原型加上 justify（按行内字数均摊余量，逐字 `fillText`）后：8 条满行的右墨迹边界从 −7…−8px 收到 0…+1px，
  正文区 changed 从 12.66% 降到 4.38%。
- 这就是 `screen.png`（未开 justify）与 `screen-calibrated.png` 的差距来源之一。

### 6.3 行盒内基线位置差 6px（半行距法 vs Android 引擎）

- Web 用 CSS 式半行距：`baseline = boxTop + (pitch − (ascent+descent))/2 + ascent`。
  本机字体（Noto Sans SC）ascent 73 / descent 18 → 基线偏移 96.5px（`fontMetrics.bodyLineBox`）。
- 参考截图（无章标题的满行页推算）：首行 ink 顶距内容盒顶 **38px**；Web 是 **44px** → 差 6px。
- 校准 `baselineShift = −6` 后，墨迹带顶点 14/14 全部 dTop = 0。
- 这是"引擎常量差"，不是逻辑错：Android 侧 `ReaderPageView` 的行盒内边距是另一套公式。
  结论：跨端复刻必须把「行盒内基线偏移」作为可标定参数暴露出来。

### 6.4 主题与参考截图不一致（做 diff 前必须对齐）

- 参考截图底色众数 **#F6F6F6**（theme 1 白），reader-spec 默认是 theme 2 米黄 #E8E3CE。
- 首次 diff 时未对齐主题 → **100%** changed（每像素都差 ~15）。改为白主题后才有可比性。
- 教训：跨端像素 diff 必须先对齐「主题 + 字体 + 字号 + 是否 justify」四个前提，否则数字无意义。

---

## 7. 失败与限制（如实记录）

### 7.1 工具链踩坑（都已解决，记录以便复现）

| 现象 | 原因 | 处理 |
|---|---|---|
| `npm` 直接跑报执行策略错误 | PowerShell 禁止 `npm.ps1` | 一律 `cmd /c npm ...` |
| `browser.newContext: viewport.width: expected integer, got float 411.42857` | playwright 视口必须整数 | 视口 412×916，画布 411.43×914.29 |
| `page.screenshot` 得到 **1079×2399**（试了 4 种 clip 尺寸都一样） | Chromium 在 dsf=2.625 下对小数 CSS 裁切向下取整（见 `tools/probe-clip.mjs` 输出） | 改用 `canvas.toDataURL('image/png')` 导出 canvas 的 1:1 像素（canvas backing 恰好 1080×2400）；同时保留 `out/page-screenshot-*.png`（1082×2402 浏览器合成图）作旁证 |
| 页面 404 / 数据加载不到 | 服务器只匹配 `url === '/'`，带 query 的 `/?perf=0` 走静态解析失败 | 先 `new URL(req.url).pathname` 再路由 |
| `measure.json` 里 `perf.chapters[].pages` 字段消失 | 变量 `pages` 存的是 `paginateChapter()` 的返回对象，取了 `.length`（undefined → JSON 丢弃） | 改 `pages.pageCount` |
| 单次分页计时全是 0 / 0.05 / 0.1 | Chromium `performance.now()` 在非 crossOriginIsolated 页面粗化到 ~50µs，而单次分页只有 ~50µs | 改「10 批 × 50 次批均值再取中位数」，等效分辨率 1µs |
| `import PIL` / `import numpy` 失败 | 仓库 python 无 Pillow/numpy | `python -m pip install --user pillow numpy`（已装：Pillow 13.0.0 / numpy 2.5.5） |

**Playwright 路径成功**，因此没有走任务里写的 Edge CLI 兜底
（`--headless=new --screenshot=... --dump-dom`）。该兜底路径未验证——这是本次的**未覆盖项**。

### 7.2 测量精度限制

- 行带/边界按「luma 与背景差 > 90 + 每行 ≥3 墨迹像素」判定，亚像素抗锯齿不参与，故 pitch 可能出现
  ±1px 抖动（本页实测 min=max=138，满行页出现 140/138 混排）。
- `changed_gt8` 对"字形光栅化差异"极其敏感：同一排版下不同字体的边缘像素几乎必然 >8。
  因此**不能用 changed 百分比单独判断"排版对不对"**，必须同时看 §5.5 的行带几何。
- 一个 `bestShiftInBody` 的 dy 是最小化 changed 的**整数**平移，不代表真实布局偏移量（真实偏移由行带顶点给出）。

### 7.3 未能验证 / 本次未覆盖

| 项 | 原因 |
|---|---|
| Android 复刻版的**耗时**数据 | 未在模拟器/设备上采样（本次禁止启动 App），故性能只报 Web 绝对值，不做横向对比 |
| 真实字体（方正悠黑 / Noto Sans CJK 原字形） | 设备字体文件不在仓库；Web 用 `Noto Sans SC`（Windows 自带）+ `Microsoft YaHei` 兜底，字形差异是残差主源 |
| 其它 3 档行距 / 5 档边距 / 19 档字号 | 本次只跑默认档（24dp、适中行距、适中边距），参数化已就绪但未逐档实测 |
| iOS / Safari / Firefox | 只测 Edge(Chromium)；`measureText` 的 `fontBoundingBox*` 在 Safari 上行为不同，需另测 |
| 超长西文词硬拆、标点挤压 | mock 文本全中文，未构造覆盖用例 |
| 夜间主题 5/6/7 | reader-spec 本身标注"待设备验证"，本次未碰 |
| Edge CLI `--screenshot` 兜底路径 | 未使用（Playwright 成功） |
| 冷启动 37.7ms vs 452.5ms 的复现 | 两轮差异大（字体首次实例化时序），未做归因实验，只如实记录区间 |

### 7.4 冷启动数字的不确定性

`coldFirstPaginationMs` 同一份代码两轮分别是 **37.7ms** 与 **452.5ms**。
差异发生在页面首次 `paginateChapter` 调用内的字体实例化/JIT 时机，本原型未做隔离实验。
稳态数字在多轮里一致（0.0465–0.049ms/章），可信。

---

## 8. 结论：Web 端够不够用、代价是什么

**够用，前提是把排版逻辑搬到 JS 自己做，并且接受"字体不是同一个"这一条不可消除的残差。**

1. **分页精度：等价。**
   逐行墨迹带 14/14 顶点相同、左右边界相同、pitch 恒为 138、段间距恒为 50、
   每行 15/13 字、满行页 14 行、本章 7 页——与 Android 复刻版一致。
   唯一需要标定的是章标题块（1.10em/27/90）与行盒基线（−6px），二者都是常量，不是算法改动。
2. **像素级一致性：可达 4.1%（全图）/ 4.4%（正文区）。**
   其中结构性差异（一边有墨、另一边没有）只占正文区 1.1%，
   剩余是字形边缘抗锯齿差异——换字体可减小但不可能归零（跨平台字体栈不同）。
3. **性能：完全不是瓶颈。**
   单章 0.049ms、整本 30 章 1.50ms、冷启动 tens of ms 级；
   即使每翻一页重排整章也远超 60fps 预算，可以放心在 `requestAnimationFrame` 里做。
4. **代价：**
   - **必须自绘**：约 600 行 JS 承担断行、避头尾、装页、行盒几何、两端对齐、页脚/顶栏；
     CSS 只能用于外壳。用 CSS 多列/`column-fill` 无法复现"按行断页 + 段间距参与累计"的语义。
   - **必须自备标定表**：标题块高、标题基线、正文基线（3 个常量）+ 两端对齐开关 + 段间距/行距档位表，都要按设备实测；
     这些值不能从 CSS 的 `em` 直接推（§6.1 就是反例）。
   - **字体不可移植**：跨端只能做到"同字号同 advance（CJK 恰好 1em）+ 同几何"，字形本身不可一致；
     这也是残余 4% 的来源。
   - **测量器要按字形缓存**：417 个不同字符、每章 960 字，缓存后 0.049ms/章；
     不缓存则受 `measureText` 支配（冷字形缓存 0.2–0.3ms/章，仍可接受）。
5. **给 Android/Web 双端的建议**：把「分页参数（contentWidth/Height、linePitch、paragraphGap、
   firstLineIndent、titleBlockHeight）+ 行盒基线偏移 + justify 开关」定义成同一份可序列化配置，
   两端各自实现绘制；本原型的 `layoutSpec()` 就是这份配置的 Web 版形态。

---

## 9. 本次新增/修改的文件（全部在 `prototypes/web-reader/` 内）

```
index.html  server.mjs  package.json  package-lock.json  README.md  .gitignore
src/{cjk,breaker,composer,typography,renderer,main}.js
tools/{capture.mjs,diff.py,band_table.py,line_align.py,probe-clip.mjs,probe-title-weight.mjs}
screen.png  screen-title-replica.png  screen-nochrome.png  screen-yellow.png  screen-calibrated.png
out/{measure.json,diff.json,diff.png,diff-calibrated.png,side-by-side.png,line-align.json,
     capture.log,diff-log.txt,band-table.txt,line-align.txt,page-screenshot-*.png,title-weight/*,crop-android-*.png}
```

`implementation/` 下**未写入任何文件**：本次所有新建文件都在 `prototypes/web-reader/` 内；mock 数据与 Android 参考截图只通过 HTTP 只读读取。
