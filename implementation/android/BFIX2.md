# BFIX2 — task-38 / P19「继续关闭 B 类 P2（书架/我的/阅读器控件）」修复记录

- **任务**：task-38（P19 继续关闭 B 类可修项）
- **负责人**：impl-bfix2（B 类问题修复工程师）
- **时间**：2026-11-23 20:49–21:12（Asia/Shanghai）；构建 21:01–21:04，设备抽验 21:04–21:10
- **依据（已 read）**：`issues/OPEN-ISSUES-FINAL.md`（B 类余 25 条 + §9 P17 口径）、
  `issues/ACC-010-error-state-truncated.md`、`issues/ACC-011-silent-buttons.md`、
  `issues/ACC-012-minor-details.md`、`issues/VS-visual.md`（§3 VS-P2-05/11、§4 VS-P3-10/13）、
  `tests/final-verdict-v2.md §1.3`（P13-D-02 亮度尺寸 41/63 vs 63/77）
- **写作用域（遵守）**：仅 `implementation/android/**`、`research/screenshots/replica/**`、`issues/**`；
  未改 `comparison/`、`tests/`、`design-spec/`、`architecture/`、`research/` 研究文档；
  **未复制原版素材/字体/位图**（封面仍为自写色块，图标全部 Canvas 自绘）。
- **设备**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0；adb 主机侧转发仍不可用，全程
  `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁
  `acquire --owner impl-bfix2 --ttl 2400` → 结束 `release`（`runtime/device.lock` 已释放）。
- **产物（最终 APK）**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，
  **8,260,129 B**，SHA-256 **`026785270DC4C4B4BD46856396760B278D80C477EFF5C1104127AF6B90806D90`**
  （设备内 `sha256sum /data/local/tmp/novel-bfix2.apk` 与 host 完全一致）。

---

## 0. 结论总表

| # | 项 | 修复前（证据） | 本轮结果 | 设备证据 |
|---|---|---|---|---|
| 1 | 书架：登录条 + 今日已读 + 真实子 Tab（B-06 / B-08 部分） | 登录条/今日已读**不存在**；历史/收藏/圈子 点击只 toast「未在本次复刻范围」 | 登录条（`#F3F4EC`，50dp）+ 今日已读（**真实本机阅读时长**，0→2 分钟随阅读增长）+ 4 个**真实子 Tab**：书架/历史（本机 `reading_history` 网格）/收藏（本机关注）/圈子（范围说明 D-03）；登录条点击 → **登录占位弹窗**（明示 D-05，不假按钮） | `9903`、`9904`、`9914`、`9915`、`9916`、`9917`、`9919` |
| 2 | 我的：顶部搜索条（B-10 / VS-P3-13） | 786×89px、x42/y97、**无放大镜图标**、文案恒为「经典老歌400首」 | 白胶囊 **755×99px @ x53..807 / y72..170**（原版 755×99 @ x52..806/y72..170）+ 自绘放大镜 + **热词轮播**（占位符→最近搜索词→热词，4s）+ 点击进搜索页 | `9905`、`9906`、`9907`；`bfix2-measurements.txt [2]` |
| 3 | 听书胶囊：阅读器听书球核对 + 详情「听书」胶囊校准（B-07 / VS-P2-05） | 阅读器球已 147×147（P12）；详情胶囊 142×75px、距顶 53px/距右 54px，与 028 帧不符 | 详情胶囊 → **106×70px @ (911,70)–(1016,139)**，与原版 028 **逐像素同 bbox**；阅读器球 147×147 @ (891,1875)（原版 023：891,1874，差 1px）；收起态两版均无球 | `9909`、`9911`、`9910`；`bfix2-measurements.txt [3][4]` |
| 4 | 阅读设置亮度控件尺寸（B-11 / P13-D-02） | 轨道 41px、滑块 63px（平台 SeekBar 缩放） | 自绘 `PaperBrightnessBar`：轨道 **62–63px（24dp）**、滑块 **77px**（29.3dp）→ 与原版 025 的 63px/77px 同值 | `9912`；`bfix2-measurements.txt [5]` |
| 5 | 书架/搜索错误态 + 重试反馈（B-03 / ACC-010 延伸） | 书架错误文案 `WRAP_CONTENT` 易压窄、重试无 loading；搜索错误态无最短 loading | 书架「书架加载失败，请点击重试」/搜索「网络出错，请点击重试」**整宽 + 左右 32dp + maxLines 3**；重试后 loading 至少可见 400ms（复用 P17 `LoadingFeedback`），再回落错误态 | `9921` + `9922`（s0→s1「加载中…」）；`9923` + `9924`（t0→t2「搜索中…」） |

**构建/测试**：`gradle -p implementation\android test assembleDebug` → **BUILD SUCCESSFUL**
（747 actionable tasks；日志 `implementation/android/_bfix2_build.log`）。
**用例**：全仓 **903 条 testcase 记录 / 0 failed / 0 errors**（基线 P17 840 → **+63**；
其中 861 条可被 XML 解析，另 2 个 `feature:shelf` XML（`ShelfContractsTest` debug+release、各 21 例）
因 P3-06 已知的测试名转义问题不可被 XML 解析，0 失败，已按记录数计入 903）。
**设备**：HTTP 安装（host `python -m http.server 8010` → guest `busybox wget` → `pm install -r -t`）
→ `pm clear` → 年龄门/隐私门 → 抽验；`logcat -b crash -d` **0 行**、`FATAL EXCEPTION`=**0**、`ANR in`=**0**。

---

## 1. 书架：登录条 + 今日已读 + 历史/收藏/圈子子 Tab（B-06、B-08 部分）

### 1.1 证据与口径

- 原版 **014**（未登录空态）：标题行「书架 历史 收藏 圈子」→ **登录条**（`#F3F4EC`，人像 +
  「登录即可永久保存书架和浏览历史」+ 橙「去登录 ›」）→ 「今日已读0分钟」浅灰胶囊 → 空态。
  见 `design-spec/original/pages/04-tab-bookshelf.md §1/§2`；像素复核见 `bfix2-measurements.txt [1]`
  （原版今日已读胶囊 `#F0F0F0` bbox `(53,333)-(321,396)` = 269×64px）。
- 原版 **053/054**（有书/下滚，实测时处于**历史子 Tab**）：标题行 4 Tab、**历史选中**、chips 行仍在，
  内容为 3 列封面网格（`research/screenshots/original/053-bookshelf-feed/`）。
- 复刻口径（显式登记，不臆造）：
  1. 复刻**没有账号体系**（范围外 D-05）→ 永远处于「未登录」：登录条在**书架子 Tab** 恒显示；
     历史/收藏/圈子（本机数据视图）不显示登录条（与 053 帧一致）。
  2. 登录条点击 → **登录占位弹窗**：标题「登录（未复刻）」+ 正文明确「原版登录需服务端账号，
     属范围外 D-05，本复刻无法真正登录；书架/历史/关注保存在本机」。**不是假按钮**。
  3. 今日已读使用**真实本机阅读时长**（见 1.2），不是写死文案。

### 1.2 今日已读：真实数据链路（新增）

| 层 | 文件 | 说明 |
|---|---|---|
| 纯逻辑 | `core/util/.../time/ReadingTimeStat.kt`（新增） | 本地自然日 key、跨日清零、日上限 24h、分钟向下取整、文案「今日已读N分钟」 |
| 存储 | `core/data/.../api/ReadingTimeRepository.kt`、`repo/DefaultReadingTimeRepository.kt`（新增） | `reading_time.xml`：`key_reading_time_day` + `key_reading_time_seconds`（KV 同步落盘） |
| 装配 | `ReplicaData.readingTimeRepository`、`ShellServices.readingTimeRepository` | 供 feature 读取 |
| 计时 | `feature/reader/.../ui/ReaderActivity.kt` | `onResume` 记起点、`onPause` 累计前台秒数（<1s 忽略；只算前台，不虚增） |
| 展示 | `feature/shelf/.../ShelfFragment.kt` | 书架子 Tab 今日已读胶囊随阅读刷新 |

设备实证（`9914-bfix2-shelf-with-book`，21:08）：**「今日已读2分钟」**；设备内
`/data/data/com.example.novelreplica/shared_prefs/reading_time.xml` =
`key_reading_time_seconds=125`、`key_reading_time_day=2026-11-23`（125s→2 分钟，与读数一致）。
`pm clear` 后首帧为 **「今日已读0分钟」**（`9903`），与原版 014 一致。

### 1.3 子 Tab（真实切换，非 toast）

| 子 Tab | 内容 | 数据源 | 点击行为 |
|---|---|---|---|
| 书架 | 3 列封面网格 + 筛选 chips + 多选编辑（既有） | `shelfRepository.shelf`（Room） | 继续阅读（直入正文） |
| 历史 | **本机阅读历史** 3 列网格（原版 053 历史态即网格） | `shelfRepository.getHistory(50)` + `books` 投影 | 继续阅读；长按不进入书架多选 |
| 收藏 | **本机关注**书网格（P17 的 `FollowRepository`） | `followRepository.followedBookIds()` + `books` 投影 | 进详情 |
| 圈子 | **范围说明**：原版社区需服务端数据，属范围外（D-03）；本机三个 Tab 可用 | 无（不渲染假列表/假按钮） | — |

- 选中态：选中 18sp Bold 主色、其余 16sp `#999`（原版 014 口径）；chips 行在书架/历史显示，
  收藏/圈子隐藏（原版未采集 → 不臆造），header 高度随子 Tab 自适应（`ShelfTabPolicy.headerHeightDp`）。
- 代码：`ShelfContracts.kt`（`ShelfTab` / `ShelfTabPolicy` / `ShelfTabItems` 纯函数）、
  `ShelfFragment.kt`、`ShelfUi.kt`（`ShelfPersonIconView` 自绘人像，不复制 drawable）、
  `core/data` 阅读时长仓库。
- 单测：`ShelfContractsTest` 11→**21**（子 Tab 顺序/登录条只属书架/header 高度/今日已读文案/
  登录占位文案边界/圈子范围说明/历史与收藏投影、缓存优先与未缓存占位）+ `ReadingTimeStatTest` 11 +
  `ReadingTimeRepositoryTest` 6。

### 1.4 设备证据

| 帧 | 内容 | sha256 前 16 |
|---|---|---|
| `9903-bfix2-shelf-unlogged` | 未登录空态：4 Tab（书架选中 Bold）+ 登录条 + 今日已读0分钟 + chips + 空态 | `79956a6ea269f5cd` |
| `9904-bfix2-shelf-login-placeholder` | 登录占位弹窗（D-05 边界 + 本机数据说明 + 「知道了」） | `dfa1977ef07aadea` |
| `9914-bfix2-shelf-with-book` | 有书 + 登录条 + **今日已读2分钟** | `4ff1bc84bb2dbe16` |
| `9915-bfix2-shelf-history-tab` | 历史子 Tab：本机阅读历史网格（登录条隐去，chips 保留） | `d6037a121222ce66` |
| `9916-bfix2-shelf-circle-tab` | 圈子子 Tab：范围说明（不假列表） | `235f5c95d1624ac5` |
| `9917-bfix2-shelf-favorite-empty` | 收藏子 Tab 空态（本机无关注时） | `e663cc47ddaacc87` |
| `9919-bfix2-shelf-favorite-tab` | 收藏子 Tab：本机关注书（详情「已关注」后出现） | `2f564b8c1f008e5d` |

---

## 2. 我的：顶部搜索条（B-10 / VS-P3-13）

### 2.1 原版证据

- 白胶囊 bbox **x52..806 / y72..170 = 755×99px**（015 与 055 两帧逐像素同 bbox，
  `bfix2-measurements.txt [2]`）；左内放大镜图标；右侧月亮 + 汉堡（图标区 x867..1026）。
- **热词会变化**：015「音乐热榜100首，我的歌占一半」、055「请输入书名或作者名」、
  034「四合院」（= 最近一次搜索关键词）→ 原版为「占位符 + 热词/历史词轮播」；
  轮播周期**未采集** → 复刻取 4s（显式登记为推断）。

### 2.2 改动

- `feature/mine/MineContracts.kt`：新增 `MineSearchBarSpec`（755×99 几何、20dp 页边距、
  3.4dp 上内边距、30dp 图标槽、16dp 放大镜、4s 轮播、占位符/兜底热词、`hints()`/`nextIndex()` 纯函数）。
- `feature/mine/MineUi.kt`：新增 `MineSearchGlyphView`（Canvas 画圆环 + 手柄，不复制原版 drawable）。
- `feature/mine/MineFragment.kt`：搜索条改为「白胶囊 + 放大镜 + 文案」，固定 287.6×37.7dp、
  左 20dp、上 3.4dp；`onViewCreated` 拉本机搜索热词/历史 → 文案池，`onResume` 起 4s 轮播
  （文案池到位后重启轮播，修复首版 onResume 早于数据返回导致不轮播的问题）；点击仍走
  `ShellServices.navigator.openSearch(from="mine")`（真实路由）。
- 单测：`MineContractsTest` 9→13（几何 px 换算、轮播池顺序/去重/上限、下标循环、空池兜底）。

### 2.3 设备证据

| 帧 | 内容 | sha256 前 16 |
|---|---|---|
| `9905-bfix2-mine-searchbar` | 白胶囊 **755×99 @ x53..807/y72..170**（原版 x52..806，1px 取整差）+ 放大镜 + 占位符 | `774b9ef889b1f4d4` |
| `9906-bfix2-mine-hotword-rotated` | 约 5s 后自动换成热词「山海」（轮播生效，帧 sha 与 9905 不同） | `c00e7e628c776024` |
| `9907-bfix2-mine-search-click` | 点搜索条 → 进入搜索页（真实路由，非装饰） | `23997655ec2ba6b1` |

---

## 3. 听书胶囊：阅读器听书球核对 + 详情「听书」胶囊校准（B-07 / VS-P2-05）

### 3.1 阅读器听书球（原版 022/023 对照，无代码改动）

- 原版 023（菜单展开）：球填充 `#715E40` bbox **(891,1874)-(1037,2020) = 147×147**，
  字形 `#FFF1E0` bbox (935,1917)-(998,1981)；原版 022（菜单收起）同区域**无球**。
- 复刻 9911：球 bbox **(891,1875)-(1037,2021) = 147×147**（与原版差 1px，属渲染取整），
  字形 bbox (936,1921)-(993,1982)（字宽 58 vs 64、字高 62 vs 65，**记录为 3px 级字形差**，
  非位置/尺寸缺陷）；复刻 9910（收起）球填充像素 **0**。
- 结论：阅读器听书球「位置/尺寸/可见性」与原版 022/023 对齐；P12 已实现，本轮为**独立设备复核**，
  无代码改动。详情页入口的「听书胶囊」见 3.2。

### 3.2 详情「听书」胶囊（本轮校准；B-07 收口）

- 原版 028 帧精确色掩码：`#FAF2DE` bbox **(911,70)-(1016,139) = 106×70px = 40.4×26.7dp**，
  距顶 70px（26.7dp）、距右 63px（24dp）。
- 复刻旧值（P13 `953`）：bbox (885,53)-(1026,127) = 142×75px（WRAP_CONTENT + 14/5dp 内边距 +
  top/end 20dp）→ 宽 36px、位置偏上 17px/偏左 16px。
- 改动：`feature/detail/model/DetailListenPillSpec.kt`（新增，尺寸/边距纯函数）+
  `DetailScreenView.kt`（固定 106×70px、`Gravity.TOP|END`、top 26.7dp / end 24dp、圆角=高/2）。
- 设备：`9909-bfix2-detail-listen-pill` bbox **911,70-1016,139 = 106×70**，与原版 **完全一致**。
- **口径更正（报告卫生）**：`WAVE2-STATUS.md`「未做项」写「原版 028 为 45dp 高（y40–159）」，
  与 028 帧实测不符（y40–159 区间无对应像素带）；本轮以可复现色掩码测量为准并在此登记
  （同 P13-D-03「原件实测口径偏差」类问题，非产品缺陷）。
- 单测：`DetailListenPillSpecTest`（4 例：106/70/70/63px、多密度换算、圆角=高/2、字号未漂移）。

---

## 4. 阅读设置亮度控件尺寸（B-11 / P13-D-02）

### 4.1 根因

旧实现用平台 `SeekBar` + `LayerDrawable`/`GradientDrawable`：spec 写 20dp 轨道/24dp 滑块，
设备实测渲染为**轨道 41px / 滑块 63px**（`tests/final-verdict-v2.md §1.3`）。平台 SeekBar 会按
drawable intrinsic 尺寸与 thumb 高度再次缩放 progressDrawable，spec 值无法精确落位。

### 4.2 改法

- `ReaderSettingsControlSpec.kt`：`SLIDER_TRACK_HEIGHT_DP=24`（63px）、
  `SLIDER_THUMB_SIZE_DP=29.3f`（77px）；新增 `trackHeightPx`/`thumbSizePx`/`thumbCenterX`/`progressAt`
  纯几何函数（滑块完整可见、触点往返、越界 clamp）。
- 新增 `feature/reader/ui/PaperBrightnessBar.kt`：自绘轨道（圆角胶囊，整条 `#DAD6C1`）+ 滑块
  （`#EEE7D5` 圆），触摸按 x 映射 0..100 亮度；`ReaderSettingsPanel` 用它替换 `SeekBar`
  （旧 `applyPaperSliderStyle` 及无用 import 删除）。
- 单测：`ReaderSettingsControlSpecTest` 6→8（63/77px @2.625、滑块圆心/触点往返、越界、零行程）。

### 4.3 设备实证（`9912-bfix2-reader-brightness`）

| 量 | 原版 025 | 复刻 9912 | 判定 |
|---|---|---|---|
| 轨道厚度（竖切 `#DAD6C1`） | **63px**（y1306–1368） | **62px 纯色 + 抗锯齿边 = 63px 设计值**（y1217–1278） | 对齐 |
| 滑块直径（最宽行 `#EEE7D5`） | **77px**（P13 实测） | **77px**（x751–827；竖切 78px 含 AA） | 对齐 |
| 色值/无橙 | `#DAD6C1`/`#EEE7D5`，品牌橙 0 | 同值 | 对齐（P12 已达标） |

> 说明：原版 025 帧滑块位置靠左（≈12%）是**设备亮度状态**差异，非控件缺陷；复刻默认亮度 100
> （滑块在右），本轮只对齐尺寸/色值，不伪造亮度状态。

---

## 5. 书架/搜索错误态与重试反馈一致性（B-03 / ACC-010 延伸）

### 5.1 改动

| 页面 | 旧问题 | 本轮改动 |
|---|---|---|
| 书架 | 错误文案 `WRAP_CONTENT` 无安全边距、`maxLines` 缺省；重试无最短 loading | `ShelfFragment.buildErrorView()`：整宽 + 左右 32dp + `maxLines=3` + END；文案「书架加载失败，请点击重试」；重试按钮品牌橙/白字；`retryActiveTab()` 走 loading → 失败时 `delay(LoadingFeedback.remainingVisibleMs)` 再回落错误态 |
| 搜索 | 错误态 `WRAP_CONTENT`；入口加载/搜索失败 loading 一闪而过 | `SearchActivity.renderError()`：整宽 + 32dp 安全边距 + `maxLines=3`；`loadEntry()`/`submitSearch()` 失败分支先保证 loading 可见 ≥400ms（`LoadingFeedback`）；`renderLoading()` 记录 `loadingShownAtMs` |

- **mock 故障注入（显式登记）**：书架数据源是本地 Room，正常不会失败；为验收错误态/重试反馈，
  沿用项目既有 `app_settings.key_mock_scenario=error` 约定（`MockScenario.ERROR`）→ 书架展示错误态。
  代码路径 `ShelfFragment.mockErrorEnabled()` 已注释说明「验收故障注入」；配置文件见
  `implementation/android/tools/_app_settings_error.xml`。
- 复用 P17 的 `core/util/.../feedback/LoadingFeedback.kt`（未改语义，`MIN_VISIBLE_MS=400`）。

### 5.2 设备证据（同一 shell 连拍，避免 host 往返错过 400ms 窗口）

| 场景 | 观测 | 帧 |
|---|---|---|
| 书架错误态 | 「书架加载失败，请点击重试」完整整宽 + 橙底白字「重试」 | `9921-bfix2-shelf-error`（`417aada7d88b3354`） |
| 书架重试 | s0=错误态 → **s1=「加载中…」** → s3 回落错误态（帧 sha 两两不同：`0cb7e60b`/`3e8303ed`/`7a0cb1ea`） | `9922-bfix2-shelf-retry-frames/s0..s3.png` + `frames.json` |
| 搜索错误态（mock error 冷启动） | 「网络出错，请点击重试」完整整宽 + 橙底白字「重试」 | `9923-bfix2-search-error`（`f68cd5746c1b04a5`） |
| 搜索重试 | t0=错误态 → **t2=「搜索中…」** → t3 回落错误态（`9c8151951436`/`9424a930d255`） | `9924-bfix2-search-retry-frames/t0..t3.png` |
| 收尾 | 恢复 `normal` 场景并重启 → 书架有书/登录条/今日已读正常 | `9925-bfix2-restore-shelf-normal`（`e378682bac9bb2d0`） |

> 帧级 timing 方法局限同 P17：`screencap` 单帧耗时随负载波动，本轮的「至少 1–2 帧可见」是
> 保守证据；「≥400ms」由 `LoadingFeedback` 单测（6 例）兜底，不宣称毫秒级实测。

---

## 6. 构建 / 测试 / 产物

```
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug
→ BUILD SUCCESSFUL（747 actionable tasks）
```

- **APK**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，
  **8,260,129 B**，SHA-256 **`026785270DC4C4B4BD46856396760B278D80C477EFF5C1104127AF6B90806D90`**
  （最终包；首装中间包 `84B3BA25…0518` 仅差「我的热词轮播启动时机」一处修复，最终抽验全部在最终包上重跑）。
- **用例**：**903 条 testcase 记录 / 0 failed / 0 errors**（P17 基线 840 → **+63**）：
  - 新增类：`ReadingTimeStatTest` 11、`ReadingTimeRepositoryTest` 6×2=12、`DetailListenPillSpecTest` 4×2=8；
  - 扩充类：`ShelfContractsTest` 11→21（×2 = +20）、`MineContractsTest` 9→13（×2 = +8）、
    `ReaderSettingsControlSpecTest` 6→8（×2 = +4）；
  - 可解析 861 条（168 个 `TEST-*.xml`，debug+release+JVM）；另 2 个 `feature:shelf` XML
    （`ShelfContractsTest` debug+release，各 21 例）因 P3-06 已知名称转义问题不可被 XML 解析，
    0 失败，按记录计入 903。
  - 模块记录：`app` 5、`app-shell` 54、`core` 279、`feature` 565（debug+release 合并，0 失败）。
- 构建日志：`implementation/android/_bfix2_build.log`。

## 7. 设备安装与抽验

| 项 | 实测 |
|---|---|
| 安装路线 | host `python -m http.server 8010 --directory .../apk/debug` → guest `busybox wget http://10.0.2.2:8010/app-debug.apk` → `pm install -r -t`（Success） |
| 包一致性 | 设备 `sha256sum /data/local/tmp/novel-bfix2.apk` = host `02678527…6d90`（8,260,129 B） |
| 初态 | `pm clear` → 冷启动 → `9900` 年龄门 → `9901` 隐私门 → `9902` 首页 |
| 抽验顺序 | 书架未登录（9903）→ 登录占位（9904）→ 我的搜索条/轮播/点击（9905–9907）→ 详情（9908/9909）→ 阅读器球收起/展开（9910/9911）→ 亮度（9912）→ 加入书架（9913）→ 书架有书+今日已读2分钟（9914）→ 历史/圈子/收藏（9915–9919）→ mock error 场景（9920–9924）→ 恢复 normal（9925） |
| 崩溃/ANR | `logcat -b crash -d` |=**0 行**；`FATAL EXCEPTION`=**0**；`ANR in`=**0** |
| 关键持久化 | `reading_time.xml` seconds=125/day=2026-11-23；`book_follow.xml` key_followed_book_ids=9000000000000000001；`reading_history` 1 行；前台 `MainActivity` |
| 结束状态 | 恢复 `normal` 场景、App 回书架（有书）；`1080x2400@420`、`font_scale 1.0` 未改；设备锁已 release |
| 测量工具 | `implementation/android/tools/measure_bfix2.py` → `implementation/android/bfix2-measurements.txt`（可复现） |

## 8. 未做 / 局限（如实登记）

1. **登录仍是范围外（D-05）**：本轮只做「登录条视觉 + 登录占位弹窗」，未实现任何账号/同步能力；
   弹窗文案明确写「无法真正登录」，不冒充可用登录。
2. **圈子仍是范围外（D-03）**：子 Tab 只给范围说明，不渲染假社区列表。
3. **书架登录条位置 vs 014**：014 帧标题行下无 chips 行，复刻按 P15 决策保留 chips 行，
   因此登录条/今日已读整体比 014 下移约 136px（结构差异，非本轮新增缺陷；登录条自身 131px=50dp 与
   原版 130px 对齐）。本轮不声称「014 逐像素对齐」。
4. **收藏未缓存书**：`books` 表无缓存时显示「书籍未缓存（id 后 4 位）」色块占位，不编造书名
   （与 C-01「不复制原版素材/内容」一致）。
5. **今日已读口径**：按本机自然日累计前台阅读秒数、分钟向下取整（<60s 显示 0 分钟）；
   原版跨日行为未采集 → 已按「当日累计」最小语义实现，见 `ReadingTimeStat` KDoc（推断标注）。
6. **我的搜索条轮播周期 4s 为推断**（原版周期未采集）；热词来自复刻自写 mock 热词 + 本机搜索历史，
   非原版运营文案；月亮/汉堡仍为字符图标（原版为线性图标）——属 B-08 未收敛部分，本轮未改。
7. **B-08 仅部分收敛**：子 Tab 选中态/真实切换已完成；「搜索图标 + ⋮ 未对齐」与「头部下移 42px」
   未做 → B-08 **不关闭**（§10 如实登记）。
8. **错误态用 mock 注入验证**：书架本地数据源正常不失败，错误态/重试用 `key_mock_scenario=error`
   注入验收；不代表产品数据源会真实发生该错误。
9. **听书球字形 3px 级差异**（字宽 58 vs 64、字高 62 vs 65）已记录，未追（球体 bbox 147×147 与位置一致）。
10. **未覆盖项**：ACC-012 ⑥（1.30x 字号溢出）/⑦（书架多选态底部 Tab）维持「未复测」；
    B-02/B-04/B-05/B-09/B-12…B-20 状态不变。

## 9. 关闭条目映射（供 `issues/OPEN-ISSUES-FINAL.md §10` 引用）

| 条目 | 级别 | 本轮判定 | 关键证据 |
|---|---|---|---|
| B-03 ACC-010（剩余：书架/搜索错误态） | P2 | **关闭（fixed）**：P17 修首页/阅读器；P19 补书架/搜索一致性 + 重试反馈 | `9921`/`9922`/`9923`/`9924`；`ShelfFragment`/`SearchActivity`；`LoadingFeedback` 复用 |
| B-06 VS-P2-11（书架未登录） | P2 | **关闭（fixed）**：登录条 + 今日已读（真实本机统计） | `9903`/`9914`；`reading_time.xml` 125s→2 分钟 |
| B-07 VS-P2-05（详情听书胶囊） | P2 | **关闭（fixed）**：106×70px 与 028 逐像素同 bbox；阅读器听书球独立复核通过 | `9909`/`9911`；`bfix2-measurements.txt [3][4]` |
| B-10 VS-P3-13（我的搜索条） | P3 | **关闭（fixed）**：755×99 位置对齐 + 放大镜 + 热词轮播 + 点击真实路由 | `9905`/`9906`/`9907`；`bfix2-measurements.txt [2]` |
| B-11 P13-D-02（亮度控件尺寸） | P3 | **关闭（fixed）**：轨道 63px / 滑块 77px 与原版同值 | `9912`；`bfix2-measurements.txt [5]` |
| B-08 VS-P3-10（书架 header） | P3 | **不关闭（部分收敛）**：子 Tab 选中态/真实切换已完成；搜索图标+⋮ 对齐/头部下移 42px 未做 | §1、§8-7 |

## 10. 复现命令

```
# 构建 + 测试
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug

# 设备安装（adb 转发故障期，root shell 通道）
Start-Process python -ArgumentList '-m','http.server','8010','--directory','<repo>/implementation/android/app/build/outputs/apk/debug'
MuMuManager sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-bfix2.apk http://10.0.2.2:8010/app-debug.apk; pm install -r -t /data/local/tmp/novel-bfix2.apk"

# 像素复核
python implementation/android/tools/measure_bfix2.py > implementation/android/bfix2-measurements.txt
```
