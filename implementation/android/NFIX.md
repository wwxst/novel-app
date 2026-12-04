# P24 / NFIX 收尾修复记录（task-43）

- **任务**：P24「按 `tests/final-verdict-v4.md` N-01/N-03/N-04/N-05 修复 4 项 P3 细节」
- **负责人**：impl-nfix（收尾修复工程师；本记录为**开发组修复记录**，不是独立验收复测）
- **时间**：2026-11-23 22:09–22:27（Asia/Shanghai）
- **输入（已 read）**：`tests/final-verdict-v4.md`（§8 N-01…N-05、§6.3 我的图标）、`issues/OPEN-ISSUES-FINAL.md §13`（P23-N-01/02/03/04/05）、`research/screenshots/original/014-tab-bookshelf`、`015-tab-mine`、P23 复现帧 `93xx-fv5-*`（仅作**修前基线**对照，不作结论依据）。
- **被测包**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - host **8,260,129 B**，SHA-256 **`a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`**（`Get-FileHash`）
  - guest `/data/local/tmp/novel-nfix.apk` `sha256sum` 同值；安装路线 host `http.server 8015` → guest `busybox wget http://10.0.2.2:8015/app-debug.apk` → `pm install -r -t`（Success: streamed 8260129 bytes）→ **`pm clear`** → 冷启动 **COLD 267–289ms**（4 次）
- **构建/测试**：`gradle -p implementation\android --console=plain test assembleDebug` → **BUILD SUCCESSFUL**；全仓 **176 个 `TEST-*.xml` 全部可解析，937 条 testcase 记录 / 0 failed / 0 errors**（对照 P21 基线 174/919；新增 XML 2 个 = `ShelfRecommendTest` 的 debug/release 各一；本轮新增用例 7 个 × debug/release = 14 条记录）
- **设备/通道**：MuMu Android 15，Override 1080×2400 @420dpi，font_scale 1.0；adb 主机转发不可用 → `tools\mumush.cmd`（MuMuManager root shell）+ `node tools/capture.mjs`；设备锁 `acquire --owner impl-nfix --ttl 2400` → 结束 **release（`locked:false`）**
- **写作用域**：`implementation/android/**`（含 feature 代码/单测/工具/本文件）、`research/screenshots/replica/B0x-nfix-*`、`issues/OPEN-ISSUES-FINAL.md §14`；**未改动** `research/screenshots/original/**`、P23 既有 `93xx-fv5-*` 帧、`tests/`、`design-spec/`、`architecture/`。

---

## 0. 结论摘要

| # | P23 登记项 | 本轮动作 | 设备量取结果 | 判定 |
|---|---|---|---|---|
| **N-01** | 我的月亮墨迹 54×54 vs 原版 46×47 | 重写 `MineMoonGlyphView`：EVEN_ODD 双圆填充 → **描边月牙路径**（原版帧中心线拟合） | B07 月亮 ink **(866,97)-(911,143)=46×47**（原版 (867,97)-(912,143)；左缘差 1px）；汉堡 bbox 不变 | ✅ **fixed**（P3 观感级） |
| **N-04** | 书架空态橙按钮帧像素差 14px | `ShelfEmptySpec`：橙按钮宽 102→**107dp(281px)**、按钮间距 21→**16dp(42px)** | B03 橙按钮 **(554,733)-(834,827)=281×95**（原版 554–834/733–827 **逐像素**）；灰按钮仍 244–511 | ✅ **fixed** |
| **N-03** | 1.30x 下「22分类」换行两行 | 首页分类胶囊改 `WRAP_CONTENT + minimumWidth 64dp`、标签 `singleLine` | B08(1.30x) 标签 ink **单带 (89,135)**（修前 9314：两带 (75,111)+(113,162)）；**1.0x 与 P23 9302 逐值相同**（带 (89,135)、x 887–1039） | ✅ **fixed**（1.0x 几何不变） |
| **N-05** | 书架空态「为你推荐」feed 未实现 | 新增**最小真实实现**：区块标题 + 双列 6 卡（本地 mock 书库）+ 点击进详情；空态容器改可滚动 | B03 标题 ink **(480,1051)-(600,1081)**（原版 (478,1048)-(602,1078)）；书卡 x **32–528 / 550–1047**（原版 32–529/550–1047）；封面顶 1159（原版 1158）；信息区 `#F7F7F7` 1854 起（原版 1855） | ✅ **最小实现已补**（信息区高 301 vs 273，见 §4.4；**非完整复刻**） |
| — | 回归抽测 | 1.0x 首页/历史空态/详情/加书架 | 首页频道行 8 带与 P23 **逐值相同**；历史空态 bbox/带与 P23 **逐值相同**；详情帧 sha 与 P23 9320/P21 9909 **相同**；加书架 toast 帧 sha 与 P23 9323 **相同** | ✅ 无回归 |
| — | 稳定性 | `logcat -b crash` **0 行**；`-b main` 8.5k 行窗 **FATAL EXCEPTION=0 / ANR in=0 / AndroidRuntime=0** | — | ✅ |

**P0/P1 = 0**（本轮未新增；4 项均为 P3 细节/内容补全）。**整体产品验收结论不变（仍不满足）**——见 §8。

---

## 1. N-01 我的页月亮图标：54×54 → 46×47（矢量自绘）

### 1.1 修前证据（P23 复刻 9327 vs 原版 015）

| 量 | 原版 015（`015-tab-mine/screen.png`） | P23 复刻 9327（修前） |
|---|---|---|
| 月亮 ink bbox | **(867,97)-(912,143) = 46×47** | (868,90)-(921,143) = **54×54** |
| 汉堡 ink bbox | (988,103)-(1027,138) = 40×36 | (986,103)-(1026,139) = 41×37 |

修前放大裁剪（`research/screenshots/replica/B0-nfix-analysis/orig-moon.png` / `rep-moon.png`）显示：复刻月亮是
**实心圆 + 右上直角缺口**的黑色斑块，顶部/右侧溢出槽外——不是月牙。

**根因（代码级）**：`MineMoonGlyphView` 用 `Path.FillType.EVEN_ODD` 把「外圆 + 偏移圆」直接相加。
EVEN_ODD 只在**两圆重叠区**形成挖空，偏移圆**伸出外圆的部分仍被填黑**；偏移圆中心偏移
`w*0.52 / h*0.40`、半径 `0.90r` 使它的外缘超出 24dp 槽（右缘越界被裁、上缘越界被裁），
因此墨迹 bbox 变成 54×54（槽内 45×45 + 越界区），并带直角裁切边。

### 1.2 修复

- 文件：`implementation/android/feature/mine/src/main/java/com/example/novelreplica/feature/mine/MineIcons.kt`
  - `MineMoonGlyphView` 改为**描边月牙**（`Paint.Style.STROKE`，`strokeWidth = 槽 × 0.0730` ≈ 4.6px，
    圆角 cap/join）：① 顶部小钩（二次贝塞尔）→ ② 上/左弧 → ③ 下/右弧。
  - 弧参数由**原版 015 帧中心线圆拟合**得出（`implementation/android/tools/moon_sim.py` 复现）：
    上/左弧圆心/半径中心线残差 <1px、下/右弧 <1.3px；仿真墨迹 bbox 与原版逐值相同
    （(867,97)-(912,143) = 46×47）。
  - `MineIconSpec` 新增 `MOON_*` 常量（描边宽、两弧圆心/半径、小钩端点/控制点、起止角）与
    纯函数 `moonInkBoundsPx(slotPx)`（与 `onDraw` 同一组参数采样路径 + 半个描边宽），
    便于 JVM 单测锁定 bbox。
  - `MOON_GLYPH_W_FRACTION` 由 45/63 更正为 **46/63**（P23-N-01 帧像素口径）。
- 坐标全部归一化到「槽 px」，**保持矢量自绘、不复制原版 drawable**。

### 1.3 修后设备量取（B07-nfix-mine，最终 APK）

```
原版 015: 月亮 ink bbox=(867, 97, 912, 143) 尺寸=(46, 47)  汉堡 ink bbox=(988, 103, 1027, 138)
修前 9327: 月亮 ink bbox=(868, 90, 921, 143) 尺寸=(54, 54)  汉堡 ink bbox=(986, 103, 1026, 139)
修后 B07 : 月亮 ink bbox=(866, 97, 911, 143) 尺寸=(46, 47)  汉堡 ink bbox=(986, 103, 1026, 139)
汉堡 3 线 y 带（修后）: [(103,108), (119,123), (134,139)]
```

- 宽高 46×47 与原版**同值**；水平位置差 **1px**（左缘 866 vs 867），垂直 y 完全对齐（97–143）。
- 形状为**矢量近似**（原版是位图图标）：开口小钩/左端尖端的 1–2px 级观感差仍存在，属 P3 记录项，不宣称像素级同形。
- 单测：`MineIconSpecTest.moonInkBounds_matchOriginalFrame46x47` 锁定 46×47、不出槽、中心偏移。

---

## 2. N-04 书架空态橙按钮：帧像素差 14px → 定位/内边距修正

### 2.1 修前证据与根因

| 量 | 原版 014 **帧像素**（`014-tab-bookshelf/screen.png`） | P21/P23 复刻 9303（修前） |
|---|---|---|
| 浅灰按钮 | (244,733)-(511,827) = **268×95** | (244,733)-(511,827) = 268×95（已对齐） |
| 橙按钮 | **(554,733)-(834,827) = 281×95** | (567,733)-(834,827) = **268×95** |
| 两按钮间距 | **42px ≈ 16dp**（511→554） | 56px ≈ 21dp |
| 按钮行整体 | 244–834（591px，居中） | 244–834（591px，居中） |

P21 用的是**原版 UI 树**节点 `[568,733][836,828]`（268px 宽），而原版**帧像素**实绘背景是
554–834（281px）——树 bbox 与实绘背景不重合，差 14px（P23-N-04 已登记）。本轮以**帧像素**为准。

### 2.2 修复

- 文件：`implementation/android/feature/shelf/src/main/java/com/example/novelreplica/feature/shelf/ShelfContracts.kt`
  - `ShelfEmptySpec.BUTTON_GAP_DP`：21 → **16**（42px）
  - 新增 `ShelfEmptySpec.ORANGE_BUTTON_WIDTH_DP = **107**`（281px）
  - 灰按钮保持 `BUTTON_WIDTH_DP = 102`（268px）
- `ShelfFragment.buildEmptyView`：橙按钮宽改用 `ORANGE_BUTTON_WIDTH_DP`（灰按钮不变）。
- 行总宽 = 268 + 42 + 281 = **591px**，居中后左缘 244 → 灰 244–511、橙 554–834，与原版帧**逐像素**。
- 单测：`ShelfP21GeometryTest.empty state matches original 014 geometry` 更新为上述口径
  （含 `554 = 244+268+42`、`834 = +281−1` 的推导断言）。

### 2.3 修后设备量取（B03-nfix-shelf-empty，最终 APK）

```
P24 复刻 B03（修后）:
  空态文字/按钮行 y 带: [(639, 672), (733, 827), (1051, 1080)]
  橙色按钮 bbox: (554, 733, 834, 827, 21658)      # 与 014 帧 (554,733,834,827) 相同
  浅灰按钮 bbox: (244, 733, 511, 827, 21382)      # 与 014 帧 (244,733,511,827) 相同
原版 014:
  橙色按钮 bbox: (554, 733, 834, 827, 22417)
  浅灰按钮 bbox: (244, 733, 511, 827, 21346)
```

> 口径提醒：引用「按钮宽度」时必须写明**帧像素**（281px/107dp），不得再引 UI 树 268px；P23-N-04 的
> 「树/像素差 14px」在本轮**以帧为准关闭**（不是把树值改写成帧值，而是实现改成帧值）。

---

## 3. N-03 1.30x 字号下「22分类」换行 → 自适应不换行/缩放

### 3.1 修前证据与根因

- 复测口径：`shared_prefs/app_settings.xml` 写 `key_font_scale_level=4`（= `Tokens.FontScale.LEVELS[3]` = **1.30x**），
  `am force-stop` → 冷启（`FontScaleController` 用 `Configuration.fontScale` 包裹 base context，全 Fragment 生效）。
- 修前（P23 9314，1.30x）：

```
标签 ink y 带=[(40,46) 状态栏, (75,111), (113,162), ...] x=(800,1028)
```

  两条文本带 = **「22分类」被折成两行**（总 ink 高 88px）；胶囊被固定宽 64dp(168px) 压窄，
  可用文本宽仅 168−47(宫格)−10(间距)=111px，而 1.30x 下「22分类」≈127px。

**根因**：分类胶囊在 `HomeChromeLayout.buildSearchRow` 里用**固定宽 `CATEGORY_ENTRY_WIDTH_DP=64dp`**
的 `LayoutParams` 测量，标签 `TextView` 拿到 `AT_MOST 111px` → 自动折行。

### 3.2 修复

- 文件：`implementation/android/app-shell/src/main/java/com/example/novelreplica/shell/ui/HomeChromeLayout.kt`
  - 分类胶囊布局改为 `WRAP_CONTENT` + **`minimumWidth = 64dp`**（最小宽设在**胶囊 View 自身**；
    注意：写在 `LayoutParams.apply { }` 里会被 Kotlin 解析到外层 `HomeChromeLayout.minimumWidth`，
    编译通过但语义错误——实现中已踩到并修正，代码里留了注释）；
  - 标签 `isSingleLine = true`、`maxLines = 1`（双保险，即使极端字号也不折行）；
  - 新增纯函数 `HomeChromeLayout.categoryEntryPillWidthPx(density, labelWidthPx)`
    = `max(64dp, 18dp + 4dp + 标签实测宽)`，供 JVM 单测锁定策略。
- 单测：`P15ChromeGeometryTest.category entry widens instead of wrapping at 1_30x`
  （1.0x → 168px 不变；1.30x → 加宽且 ≥ 标签所需宽度）。

### 3.3 修后设备量取（B02 1.0x / B08 1.30x，最终 APK）

```
P23 复刻 9302（1.0x 基线）: 标签 ink y 带=[(40,46), (89,135)] x=(887,1039)
P24 复刻 B02（1.0x）      : 标签 ink y 带=[(40,46), (89,135)] x=(887,1039)   # 逐值相同
P23 复刻 9314（1.30x 修前）: 标签 ink y 带=[(40,46), (75,111), (113,162), (196,199)] x=(800,1028)
P24 复刻 B08（1.30x 修后）: 标签 ink y 带=[(40,46), (89,135), (196,199)]      x=(800,1046)
```

- 1.30x：**只剩单条文本带 (89,135)（高 47px）** → 不换行；胶囊按内容加宽（ink 右缘 1028→1046），
  文字完整、无裁切。
- 1.0x：标签带与 x 范围与 P23 基线**逐值相同**（887–1039），说明原版 1.0x 几何未被破坏；
  白色胶囊 bbox (820,63)-(1047,162) 前后一致（右边距仍 33px ≈ 原版 [880,63][1048,162]）。
- **口径限制（引用必带）**：原版 1.30x 行为**未采集**（P23-N-03 已登记），因此本项验收标准是
  「不换行/不裁切 + 1.0x 几何不变」，**不声称**与原版 1.30x 逐像素一致。

---

## 4. N-05 书架空态「为你推荐」区块：最小真实实现（本地 mock 推荐书列表）

### 4.1 原版证据（014 帧量取，未复制素材）

| 元素 | 原版 014 帧量取 |
|---|---|
| 区块标题 | 「为你推荐」ink **(478,1048)-(602,1078)**，12sp 灰 `#999` |
| 两侧短线 | 各 **49×3px** 浅灰 `#EBEBEB`，x 406–454 / 625–673（线-文间距 23–24px） |
| 按钮行底 → 标题 | 827 → 1048（标题行顶 ≈1037，间距 **80dp**） |
| feed 双列 | 书卡 x **32–529 / 550–1047**（页边 32px≈12dp、列间距 21px≈8dp） |
| 封面 | 首行 y1158–1855 = **498×697px（高宽比 1.40）** |
| 信息区 | `#F7F7F7`（帧实测 247/247/247），y1855–2127（**273px**） |
| 卡内 | 「爆款」`#F64623` 角标、左下「9.6分」16sp Bold 白、书名 14sp、「简介」12sp `#949494` 两行、底部「巅峰榜No.5」角标（**巅峰榜=绿 `#2E8067`、No.5=橙 `#FA6725`**，浅色底） |
| 行为 | 页面可滚动；卡点击进详情 |

### 4.2 实现（新增 2 个文件 + 1 处 Fragment 改造）

- **新增** `feature/shelf/.../ShelfRecommend.kt`（纯逻辑，JVM 可测）
  - `ShelfRecommendCard`（bookId/书名/简介/评分文案/榜单角标/封面色/爆款标记）
  - `ShelfRecommendSpec`：标题文案/字号、短线 19×1dp、线-文间距 9dp、区块上间距 80dp、
    标题→feed 26dp、页边 12dp、列间距 8dp、封面比 1.40、信息区 `#F7F7F7`、圆角 8dp、
    最多 6 卡、角标双色、名次 mock 表
  - `ShelfRecommendPolicy.cards(books, limit)`：mock 书库 → 卡片；评分 `"9.6"→"9.6分"`；
    名次 `rankLabel(index)` 确定性轮转（前两位 5/2 取自原版可见卡，其余**推断**）
- **新增** `feature/shelf/.../ShelfRecommendView.kt`（UI）
  - `ShelfRecommendView`：标题行（短线 + 灰字）+ 双列 feed（每行 2 卡，末行补占位保持列宽）
  - `ShelfRecommendCardView`：封面（1.40 色块占位 + 底部渐变 + 书名首二字）、「爆款」角标、
    评分白字、书名 14sp 单行、简介 12sp 两行、榜单双色角标（绿/橙 Spannable）
  - `RecommendCoverView`：`color_dominate` 主色块占位（**不复制原版封面素材**，C-01）
- **改造** `ShelfFragment.kt`
  - 空态容器改为 `ScrollView`（内容最小高度=视口 → 历史/收藏/圈子空态**仍居中**，行为不变）；
  - 「为你推荐」区块接在空态列下方（`topMargin = 空态列实测高 + 80dp`，字体缩放下自适应）；
  - **仅**在 `书架` 子 Tab 空态且非多选时显示；书库数据来自
    `ShellServices.data.bookRepository.getBookList(ListKind.RECOMMEND)`（本机 mock 12 本，取前 6 本=3 行）；
  - 点卡 → `ShellServices.navigator.openDetail(bookId, from = "shelf_recommend")`（真实路由）；
  - 滚动容器关闭可见滚动条（原版 014 无深色滚动条；首版帧曾出现 11px 滚动条，已修）；
  - 视图重建后复用已加载卡片（`recommendCards` 缓存），`onDestroyView` 取消加载协程。
- **单测**：`ShelfRecommendTest`（5 例：mock 映射不编造内容 / 空书库不造条目 / 评分文案 /
  名次不重复且前两位与原版一致 / 全部几何常量与 498×697 推导）；`ShelfContractsTest` 更新按钮口径。

### 4.3 修后设备量取（B03-nfix-shelf-empty，最终 APK）

```
原版 014:
  空态文字/按钮行 y 带: [(639, 673), (733, 827), (1048, 1077)]
  「为你推荐」文字 ink bbox(thr235): (478, 1048, 602, 1078)
  「为你推荐」文字+两侧短线 bbox(thr250): (406, 1047, 673, 1078)
  y=1300 书卡列 runs: [(32, 529), ...]
  书卡顶=1158 信息区(#F7F7F7)起=1855 首行卡底=2127 卡高=970 信息区高=273
P23 复刻 9303（修前）:
  「为你推荐」文字 ink bbox(thr235): None            # 区块不存在
  y=1300 书卡列 runs: []
修后 B03:
  空态文字/按钮行 y 带: [(639, 672), (733, 827), (1051, 1080)]   # 新增 (1051,1080)=为你推荐
  「为你推荐」文字 ink bbox(thr235): (480, 1051, 600, 1081)
  「为你推荐」文字+两侧短线 bbox(thr250): (404, 1050, 675, 1081)
  y=1300 书卡列 runs: [(32, 528), (550, 1047)]
  书卡顶=1159 信息区(#F7F7F7)起=1854 首行卡底=2154 卡高=996 信息区高=301
  滚动条区 x1069-1079 深色像素: 0
```

| 量 | 原版 014 | 复刻 B03 | 差 |
|---|---|---|---|
| 标题 ink | (478,1048)-(602,1078) | **(480,1051)-(600,1081)** | x ≤2px / y +3px |
| 标题+短线 bbox | (406,1047)-(673,1078) | (404,1050)-(675,1081) | ≤2px / +3px |
| 书卡列 | 32–529 / 550–1047 | **32–528 / 550–1047** | ≤1px |
| 书卡顶 | 1158 | **1159** | +1px |
| 信息区起 | 1855 | **1854** | −1px |
| 卡底 | 2127 | 2154 | **+27px** |
| 信息区高 | 273 | 301 | **+28px（≈11dp）** |
| 封面 | 498×697（1.40） | 498×696（1.40，按宽反推） | ≤1px |

### 4.4 交互与状态（设备实测）

| 场景 | 观测 | 帧 |
|---|---|---|
| 空态首屏 | 空态文字/按钮几何不变 + 「为你推荐」标题 + 首行双卡 | `B03` |
| 向下滚动 | 第二行卡完整可见、无滚动条、可滚动（内容 3 行 = 6 卡） | `B04` |
| 点推荐卡 | `topResumedActivity=…feature.detail.BookDetailActivity`，帧 sha 与 P23 9320/P21 9909 **相同** | `B05`（`750a73ec…`；详情 `78f0dfec…`） |
| 书架有书 | 网格显示 1 本、**推荐区块隐藏**（标题区 ink 像素 0） | `B10` |
| 历史空态 | 文字/按钮 bbox 与 P23 9304 **逐值相同**（居中口径未被 ScrollView 改坏） | `B06` |

### 4.5 已知差异与推断声明（引用必带）

1. **信息区比原版高 28px（≈11dp）**：卡内为「封面 1.40 + 12dp 内边距 + 书名 14sp 单行 + 简介 12sp 两行 +
   榜单角标」，最小实现未逐像素压缩信息区；卡底 2154 vs 2127，第二行因此下移 ~27px。**不声称**卡片逐像素还原。
2. **榜单名次**：原版只有两张可见卡的 `No.5` / `No.2` 有像素证据；其余位次为**自写 mock（推断）**，
   按确定性轮转保证同屏不重复。
3. **角标浅色底**：原版为浅青绿→浅橙渐变；最小实现用纯色 `#E6F6F1`，渐变**未还原**（推断项）。
4. **「爆款」角标**：原版 014 两张可见卡均有，本实现全部卡片显示（推断：以可见证据为准）。
5. **封面**：`color_dominate` 色块占位，不复制原版封面素材（C-01 既定约束）。
6. **范围**：无分页/加载更多/曝光埋点/负反馈/服务端推荐排序；推荐书单只来自本机 mock 12 本（取 6 本）。
   因此 **V-SHELF-04 状态为「最小实现已补，非完整复刻」**，不得借此宣称「书架空态已完整复刻」。
7. **行为变化**：书架空态页由「固定不可滚动」变为**可滚动**（原版 014 本身可滚动）。

---

## 5. 回归与稳定性（最终 APK 设备实测）

| 回归项 | 观测 | 证据 |
|---|---|---|
| 1.0x 首页 | 频道行 8 带 `(33,123)/(170,249)/(296,375)/(422,500)/(549,627)/(674,751)/(800,879)/(926,1004)` 与 P23 9302 **逐值相同**；`22分类` ink x 887–1039 同值 | `B02` |
| 书架 header / 空态 | 子 Tab ink y 77–122、搜索/⋮ bbox、空态文字 y639–672、按钮 733–827、灰按钮 244–511 均与 P23 一致（仅橙按钮按 §2 修正） | `B03` |
| 历史空态 | 文字/按钮 bbox `(290,1188)-(834,1376)`、y 带 `[(1188,1221),(1282,1376)]` 与 P23 9304 **逐值相同** | `B06` |
| 详情页 | 帧 sha `78f0dfec…` 与 P23 9320 / P21 9909 **相同**（推荐卡点击进入） | `B05` |
| 加书架 | 阅读器菜单→加入书架 toast 帧 sha `0d54b640…` 与 P23 9323 **相同** | `B0-nfix-analysis/add-shelf-toast/` |
| 我的页 | 汉堡 bbox (986,103)-(1026,139) 不变；月亮按 §1 修正 | `B07` |
| 冷启动 | COLD 267 / 270 / 278 / 289 ms | 设备输出 |
| 崩溃/ANR | `logcat -b crash` **0 行**；`-b main` 8.5k 行窗 `FATAL EXCEPTION`=**0**、`ANR in`=**0**、`AndroidRuntime`=**0** | 设备输出 |
| 收尾状态 | prefs 仅 `key_boot_gate_done=true`（mock=normal 默认）；**系统 font_scale=1.0**；1080×2400@420 未改；前台 `MainActivity`；guest 临时文件已清理；设备锁 **release（locked:false）** | 设备输出 |

---

## 6. 改动文件与测试

| 文件 | 变更 |
|---|---|
| `feature/mine/.../MineIcons.kt` | 月亮改为描边月牙路径 + `MOON_*` 常量 + `moonInkBoundsPx()`；`MOON_GLYPH_W_FRACTION` 46/63 |
| `feature/mine/src/test/.../MineIconSpecTest.kt` | 更新 46/63 断言；新增 `moonInkBounds_matchOriginalFrame46x47` |
| `feature/shelf/.../ShelfContracts.kt` | `ORANGE_BUTTON_WIDTH_DP=107`、`BUTTON_GAP_DP=16`；KDoc 口径更正（帧像素 vs UI 树） |
| `feature/shelf/.../ShelfFragment.kt` | 空态容器 ScrollView + 推荐区块接线/定位/加载/绑定；橙按钮宽 |
| `feature/shelf/.../ShelfRecommend.kt`（**新增**） | 推荐卡片模型 / 几何常量 / mock 映射策略 |
| `feature/shelf/.../ShelfRecommendView.kt`（**新增**） | 区块标题 + 双列 feed + 卡片 + 色块封面 |
| `feature/shelf/src/test/.../ShelfContractsTest.kt` | 空态按钮几何断言改为帧像素口径 |
| `feature/shelf/src/test/.../ShelfRecommendTest.kt`（**新增**） | 5 例：映射/空数据/评分/名次/几何常量 |
| `app-shell/.../HomeChromeLayout.kt` | 分类胶囊 WRAP_CONTENT + minimumWidth 64dp、标签单行、`categoryEntryPillWidthPx()` |
| `app-shell/src/test/.../P15ChromeGeometryTest.kt` | 新增 1.30x 不换行/自适应加宽断言 |
| `tools/moon_sim.py`（**新增**） | 月亮描边路径仿真（拟合同口径，输出对比图） |
| `tools/measure_nfix.py`（**新增**） | 本轮全部量取脚本 |
| `tools/_app_settings_font130.xml`（**新增**） | 1.30x 复测用 prefs 注入文件 |
| `NFIX.md` / `nfix-measurements.txt`（**新增**） | 本记录 / 原始量输出 |

- 构建：`test assembleDebug` → **BUILD SUCCESSFUL**；**176 XML / 937 testcase / 0 failed / 0 errors**。
- 本轮新增用例 7 个（`ShelfRecommendTest` 5 + `MineIconSpecTest` 1 + `P15ChromeGeometryTest` 1），debug/release 各一套 → 14 条记录。

---

## 7. 证据索引（`research/screenshots/replica/`，均为最终 APK 设备帧）

| 用途 | 帧目录 | sha256 |
|---|---|---|
| 年龄确认门（pm clear 后冷启） | `B00-nfix-launch-gate` | `071cda9cb013e37ec9600dba8d03361748d3489d75e23db12170e20178bb9a53` |
| 个人信息保护指引 | `B01-nfix-privacy-gate` | `64a90ceb65644df91e13b4c079d50df3083ba6db9edc852292cc48e61da8ecb9` |
| 1.0x 首页（N-03 基线不变） | `B02-nfix-home-normal` | `39b557fb898a06b4b22653d9ae57cc48ff74367a8274a065f1c73ff53bb0ab48` |
| **书架空态 + 为你推荐（N-04/N-05）** | `B03-nfix-shelf-empty` | `aab89050c0257bde5edc69c9f0e854daee19ab14ab884ecca31b518e18388f8b` |
| 推荐 feed 下滚（3 行 6 卡） | `B04-nfix-shelf-feed-scrolled` | `2cd320ba4f8b88ae9f2ea2c3dc72883e2415bb37517776b354f79df82c7cd3fc` |
| 推荐卡 → 详情（真实路由） | `B05-nfix-shelf-recommend-detail` | `750a73ec7131175ee3bafc6e6e49475c621b3a62a9084bfa1785f6608f8d52ed` |
| 历史空态（居中回归） | `B06-nfix-shelf-history-empty` | `b19c0a6571acc825bc8ef582aefec2fe16c0b7388bdd6c5d047e854343309fb8` |
| **我的页月亮（N-01）** | `B07-nfix-mine` | `354733676ed557eb636f7b0bb95cb50bf14299a23fe5e81264cfc6482433c966` |
| **1.30x 首页（N-03）** | `B08-nfix-home-font130` | `c5cfb3ff11751246bb9d4461e0819ff3a26ce0fc7f81102aace7619cfe01d492` |
| 收尾：pm clear 后 1.0x 首页 | `B09-nfix-final-home` | `e6065b69b3539cdf26aa31e76bd031d5fec4ec27069518320f9e8eeeedf2779f` |
| 书架有书 → 推荐隐藏 | `B10-nfix-shelf-with-book` | `8f72dc8d8134af6a9665aaf6b823ee50f633ca43c8c57243196d2f2ecd0977b6` |
| 分析工作区（非正式帧）：月亮修前/修后/原版裁剪、`moon-sim.png`、原版卡信息/角标裁剪、**详情帧 `78f0dfec…`（=P23 9320/P21 9909）**、**加书架 toast `0d54b640…`（=P23 9323）** | `B0-nfix-analysis/` | 见目录内文件 |
| 全部原始量 | `implementation/android/nfix-measurements.txt` | — |

> 分析工作区里的 `B0-nfix-analysis/detail-preview` 与 `add-shelf-toast` 是**最终 APK** 采集的回归帧，
> 其余为原版/复刻裁剪图与仿真图，不当作独立验收帧使用。

---

## 8. 复现命令（本轮实际使用）

```powershell
# 设备锁
node tools/device-lock.mjs acquire --owner impl-nfix --ttl 2400   # 结束 release

# HTTP 装包（pm clear 后冷启动）
Start-Process python -ArgumentList '-m','http.server','8015','--bind','0.0.0.0','--directory','implementation/android/app/build/outputs/apk/debug'
.\tools\mumush.cmd "busybox wget -q -O /data/local/tmp/novel-nfix.apk http://10.0.2.2:8015/app-debug.apk; sha256sum /data/local/tmp/novel-nfix.apk; pm install -r -t /data/local/tmp/novel-nfix.apk; pm clear com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"

# 帧采集（宿主单帧）
node tools\capture.mjs research\screenshots\replica\B03-nfix-shelf-empty "NFIX shelf empty"
node tools\capture.mjs research\screenshots\replica\B07-nfix-mine "NFIX mine moon"

# 1.30x（key_font_scale_level=4）
node tools\push.mjs implementation\android\tools\_app_settings_font130.xml /data/local/tmp/app_settings_f130.xml
.\tools\mumush.cmd "cp /data/local/tmp/app_settings_f130.xml /data/data/com.example.novelreplica/shared_prefs/app_settings.xml; chown 10062:10062 ...; chmod 660 ...; am force-stop com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"

# 量取
python implementation\android\tools\measure_nfix.py > implementation\android\nfix-measurements.txt
python implementation\android\tools\measure_bfix3.py mine  research\screenshots\replica\B07-nfix-mine\screen.png
python implementation\android\tools\measure_bfix3.py shelf research\screenshots\replica\B03-nfix-shelf-empty\screen.png
python implementation\android\tools\moon_sim.py

# 构建/测试
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug
```

---

## 9. 诚实限制（引用本记录时必带）

1. **复测强度**：本轮是**开发组设备抽验 + 单元测试**，**不是独立验收组复测**；「独立复核」的最新记录仍是
   P23 对 P21 包的复测（`tests/final-verdict-v4.md`）与 P20（`tests/final-verdict-v3.md`）。
2. **N-01**：月亮为矢量近似（原版是位图），宽高 46×47 同值、水平差 1px；开口小钩/尖端 1–2px 观感差未消除。
3. **N-03**：原版 1.30x 行为未采集，只验证「不换行/不裁切 + 1.0x 不变」，不宣称与原版一致。
4. **N-04**：以**帧像素**为准（281px/107dp）；UI 树 268px 口径在本文档内不再使用。
5. **N-05**：最小实现（6 卡、信息区 +28px、名次/角标底/封面均为 mock/推断）；分页、埋点、负反馈、
   真实推荐排序未做；**不得**据此宣称书架空态完整复刻或 V-SHELF-04 关闭。
6. **未覆盖**：原版 1.30x 帧对照、推荐 feed 的点击统计、多分辨率/多设备、真机性能。
7. **整体产品验收**：本次 4 项均为 P3 细节/内容补全，**不改变**「整体产品验收不满足」的结论
   （残余 P2/P3、mock/范围差异、D 类页面覆盖缺口仍在，见 `tests/final-verdict-v4.md §10`）。
