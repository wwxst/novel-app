# P13 最终独立复核与项目终局判断（final-verdict-v2）

- **任务**：task-32 / P13「P12 修复项最终独立复核 + 项目终局判定」（复核组独立执行，不参与开发）
- **负责人**：fv3（独立复核）
- **时间**：2026-11-23 19:39–20:00（Asia/Shanghai；设备时间 19:40–19:53）
- **被测对象**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - host：**8,259,817 B**，SHA-256 **`F221CD6120694A5C73B511A6D6DACDD25A49ADE62A60FBE5417FEE69EACEAE84`**（与任务书 `F221CD61…EAE84` 一致）
  - 安装：HTTP 路线（host `python -m http.server 8000` → guest `busybox wget http://10.0.2.2:8000/app-debug.apk` → `pm install -r -t`）；设备内 `/data/local/tmp/novel-fv3.apk` **sha256 同值**；`Success: streamed 8259817 bytes`；安装后 **`pm clear`** 再冷启动（`COLD 385ms`，复测 271/273/288ms）
- **设备/通道**：MuMu Android 15（YOK-AN10），1080×2400 @420dpi（override）、font_scale 1.0；**adb 主机转发不可用**，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner fv3 --ttl 1200`（中途续期）→ 结束 `release`
- **边界声明**：未修改任何实现代码/既有研究文档；只新增本报告、`comparison/measurements/p13-finalverify.txt`、`comparison/diff-v5/fv3-*`、`research/screenshots/replica/950–977-fv3-*`；未对原版 App 写入（TTS 引擎曾临时 disable 后已 enable）
- **自主性声明**：本报告结论全部来自本轮**自己安装、自己点击、自己截图/取数**；`FINAL-VISUAL.md` / `visual-comparison-v5.md` 只作为待核对基准，不作为结论依据

---

## 0. 结论摘要

| 项 | 本轮独立复核结果 | 判定 |
|---|---|---|
| P12-① 听书悬浮球（可见性/位置） | 菜单展开 `ReaderTtsBallView VFE...C.. 891,1875-1038,2022`（147×147px）；原版 023 `(891,1874)-(1037,2020)`，**Δ≤2px**；球底 `#715E40`、字形 `#FFF1E0` 与原版**逐像素同值** | ✅ |
| P12-① 点击播放/暂停 | 真实点击 → 播放态暂停双竖条（`pauseIcon V.ED...`，截图 956）；再点回 idle；系统 TTS（com.google.android.tts）绑定成功（logcat 实证） | ✅ |
| P12-① 无引擎提示 | 禁用 TTS 后点击球：0.15–5.0s 内**无任何提示可见**、球保持 idle；根因=`ReaderStatusOverlay` 常驻 GONE 而 `showBoundaryTip` 不恢复父层可见性 | ❌ **不成立（D-01）** |
| P12-① 显示时机 | 菜单收起/打开设置面板时球 `GFE...C..`（GONE）；展开菜单恢复 VISIBLE | ✅ |
| P12-② 我的宫格线性图标 | 5 个自绘线性图标、无灰底板（图标区底采样全 `#FFFFFF`）、无登录副标题；宫格区 changed_gt8 **34.82%→29.19%** | ✅ |
| P12-③ 亮度滑杆配色 | 轨道 `#DAD6C1`、滑块 `#EEE7D5`（63×63px）、选中胶囊/色板 `#FAF2DE`+墨描边；**品牌橙像素 0**（原版 025 亦 0） | ✅（余 P3 尺寸差） |
| P12-④ 详情热门书评版式 | 评论行纸面平铺无卡片、星标≈`#544E3E`、时长 `#938E7C`、header `#FAF2DE` 胶囊 + `#1367C8` 蓝链；评论区 **68.12%→21.72%**、整页 **43.88%→26.16%** | ✅ |
| 回归抽测（首页/阅读器/书架/我的/搜索/加书架/夜间/冷启） | 全部通过；DB `bookshelf 0→1`、`search_history=悬疑`、prefs `LIGHT↔DARK`、冷启动 COLD 288ms | ✅ |
| 崩溃/ANR | `logcat -b crash \| grep -c novelreplica`=**0**；`FATAL EXCEPTION`=**0**；`ANR in`=**0** | ✅ |
| v5 数值一致性（±2pp） | 4 组主判据 + 3 组子区域**全部精确复现**（0.00pp 差）；且 955/957/953 与开发组 901/904/905 **sha 完全相同** | ✅ |
| 新发现问题 | **P0=0，P1=0，P2=1（D-01 阅读器状态提示不可见），P3=2（滑轨/滑块尺寸、文档标注偏差）** | — |
| **P0/P1 是否清零** | **P0=0、P1=0（清零）**；P12 的 P1 听书球设备复验成立（除「无引擎提示」子项外） | ✅ |
| **P12 轮次验收** | **有条件通过**：4 项修复中 3 项完全成立、听书球 4 个子项中 3 项成立（「无引擎提示」不成立，见 D-01） | ⚠️ 部分 |
| **整体产品验收 / 完整复刻达标** | **不满足（判否）**：残余 P2/P3 + mock/范围差异 + 页面覆盖缺口 + 高保真未达标（§5） | ❌ |

---

## 1. 设备实测：P12 四项（必做项 1）

> 操作链：`pm clear` 冷启动 → 过年龄门 `(860,1368)` → 隐私门 `(860,1520)` → 首页 → 书名 `(280,2065)` 进详情 → 左滑 `swipe 950 1200 200 1200 900` 进阅读器 → 点中心 `(540,1200)` 展开菜单。

### 1.1 听书悬浮球（VS-P1-03 / V-MENU-02）

| 观测点 | 原版 023 | P13 复刻实测 | 判定 |
|---|---|---|---|
| 可见性（菜单展开） | 有球 | `dumpsys activity top`：`ReaderTtsBallView{9162641 VFE...C.. ........ 891,1875-1038,2022}` | ✅ |
| 位置/尺寸 | bbox `(891,1874)–(1037,2020)` 147×147px | bbox `891,1875–1038,2022` 147×147px，**Δ≤2px**；`#715E40` 精确色掩码 bbox `(891,1875)-(1037,2021)` | ✅ |
| 球底色 | `#715E40`（(910,1900)=(113,94,64)） | `#715E40`（(910,1900)=(113,94,64)，**同值**） | ✅ |
| 字形/图标 | 暖白「听」`#FFF1E0` | `#FFF1E0`（(965,1948)=(255,241,224)，**同值**） | ✅ |
| 显示时机 | 022/024（无菜单）无球 | 菜单收起 `GFE...C..`（GONE）；展开设置面板 `GFE...C..`（GONE）；展开菜单 VISIBLE | ✅ |
| 点击行为 | 进入听书播放 | 真实点击 → 暂停双竖条（`pauseIcon V.ED..... 0,0-147,147`；截图 956/974）；系统 TTS 引擎绑定成功（logcat `Sucessfully bound to com.google.android.tts`） | ✅ |
| **无引擎提示** | （原版无对应场景） | 禁用 TTS 后点击球：0.15/0.3/0.4/0.8/2.3/5.0s 截屏**均无提示**、球保持 idle；多次点击后帧逐像素相同 | ❌ **D-01** |
| 与「继续阅读」橙球 | — | 听书球 y1875–2022（ReaderActivity）vs 橙球 y2126–2242（MainActivity），不同 Activity/不同区间 | ✅ 不重叠 |

- 球体区域 changed_gt8（x860–1060, y1850–2040）：before `815` **48.06%** → 复刻 955 **7.66%**（与 v5 同值；余量=球内字形/抗锯齿）。
- 交叉核对：本次 `955-fv3-reader-menu-tts-ball` 与开发组 `901-p12-reader-tts-ball` **sha256 完全相同**（`a3443e1c5f2b…`）；`956` 与 `902` 亦完全相同（`66986d88f015…`）。

### 1.2 我的宫格线性图标（V-MINE-01 / V-MINE-04）

| 观测点 | 原版 015 | P13 复刻 958 | 判定 |
|---|---|---|---|
| 图标形态 | 白卡内 5 个细线描边图标（时钟/气泡/创作者/日历勾/心形），无底板 | 同 5 个自绘线性图标（24dp 槽、1.6dp 描边、`#000000`） | ✅ |
| 灰底板 | 无 | 无（图标区底采样 5 点全 `#FFFFFF`） | ✅ |
| 登录副标题 | 无（仅「点击登录/注册」） | 已删除（V-MINE-04 消） | ✅ |
| 宫格区 changed_gt8（y380–820） | — | **34.82% → 29.19%**（收紧 y480–680：28.32%→16.52%） | ✅ |
| 整页 changed_gt8 | — | 64.20% → **63.09%**（被 mock feed 内容差主导，既有口径） | 记录 |

### 1.3 阅读设置亮度滑杆（VS-P2-16 / V-SET-03/04）

| 观测点 | 原版 025（对位采样） | P13 复刻 957 | 判定 |
|---|---|---|---|
| 亮度轨道 | `#DAD6C1`（(500,1334)=(218,214,193)） | `#DAD6C1`（(400,1256)=(218,214,193)） | ✅ 同值 |
| 亮度滑块 | `#EEE7D5`（(219,1334)=(238,231,213)） | `#EEE7D5` 63×63px bbox `(723,1216)-(785,1278)` | ✅ 同值 |
| 选中胶囊/色板 | `#FAF2DE` 无橙描边；选中色板墨描边 | `#FAF2DE` count=19804 bbox `(190,1577)-(490,1776)`；墨描边 | ✅ |
| 面板内品牌橙像素 | **0** | **0**（v2 538=6700、P11 891=8869 → 0） | ✅ |
| 控件尺寸 | 轨道厚 63px（24dp）、滑块 77px（29dp） | 轨道厚 41px（16dp）、滑块 63px（24dp） | ⚠️ **P3 残余** |
| 整页 changed_gt8 | — | 65.22%（与 v5 同值；正文内容/翻页位置不同导致，不作主判据） | 记录 |

> 报告卫生：开发组 `FINAL-VISUAL.md`/`p12-v5-visual.txt` C3 写的「原版轨道 52px≈20dp、滑块≈64px=24dp」与本次实测原版 63px/77px 不符（原件实测口径偏差，不影响「色值同值 + 橙 0」结论）。
> 交叉核对：本次 `957-fv3-reader-settings` 与开发组 `904-p12-reader-settings` **sha 完全相同**（`339be39f350c…`）。

### 1.4 详情热门书评版式（VS-P1-01 的 P2 收尾）

| 观测点 | 原版 028 | P13 复刻 953 | 判定 |
|---|---|---|---|
| 评论行 | 纸面平铺：20dp 圆头像 + 两行 14sp 正文 + 星标/时长行，无卡片 | 同结构，无卡片底 | ✅ |
| 星标色 | 星标行主色 `#534F3D`（≈`#544E3E`，Δ≤2/channel） | `#544E3E` 3330px | ✅ |
| 时长色 | `#938E7C` | `#938E7C` 3901px | ✅ |
| header | `#FAF2DE` 追更胶囊 + 蓝链「更多书评」 | `#FAF2DE` 17705px + `#1367C8` 蓝链 1236px（原版蓝链 1439px） | ✅ |
| 评论区 changed_gt8（y1180–2100） | — | **68.12% → 21.72%** | ✅ |
| 整页 changed_gt8 | — | 43.88% → **26.16%**（余量=自写 mock 评论文案/头像色） | ✅ |

> 交叉核对：本次 `953-fv3-detail-top` 与开发组 `905-p12-detail` **sha 完全相同**（`8c29ecc4e945…`）。

---

## 2. 回归抽测（必做项 2）

| 回归项 | 操作 → 观测 | 证据 |
|---|---|---|
| 首页进入/返回 | 冷启动首页（浅色）；从搜索入口连续 Back 回首页；首页 951/977 正常 | `951-fv3-home`、`977-fv3-home-final`，focus=`shell.MainActivity` |
| 阅读器进入/返回 | 书名→`BookDetailActivity`→左滑→`ReaderActivity`→单击展开菜单→Back 回扉页→Back 回首页 | `953/954/955`；focus 实测 |
| 书架 | 底栏「书架」→ 空态「书架暂无书籍」+ chips（全部/阅读/听书/短剧 + 筛选\|编辑）；加入书架后「山海旧闻 / 已读 4%」 | `959`、`964` |
| 我的 / 设置 | 底栏「我的」→ 5 线性图标宫格 + 设置 → 字体/夜间/清理/关于 | `958`、`969` |
| 搜索 | 入口双列 13+8 + 两列查看更多；热词「悬疑」→ 4 本结果（山海旧闻/北境列车/雾中灯塔/旧巷回声）；DB `search_history=悬疑` | `965`、`967` |
| 加入书架 | 阅读菜单「加入书架」→ 按钮变「已在书架」；DB `bookshelf 0→1`（book_id `9000000000000000001`） | `962`；DB 实证 |
| 夜间全局 | 设置切夜间：当页变深色、我的页深色；prefs `key_skin_mode=DARK`；切回 `LIGHT` | `970`、`971`；prefs 实证 |
| 冷启动 | `am force-stop` + `am start -W` → `LaunchState: COLD / TotalTime 288ms`；夜间态跨冷启动保持 | `972` |
| 崩溃/ANR | `logcat -b crash \| grep -c novelreplica`=**0**；`FATAL EXCEPTION`=**0**；`ANR in`=**0** | `p13-finalverify.txt §F9` |
| 收尾状态 | App 回首页（浅色）、prefs `LIGHT`、分辨率/density/font_scale 未改 | `977` |

**回归结论：P12 修复未破坏既有链路（首页/阅读/书架/我的/搜索/加书架/夜间/冷启全部通过，0 崩溃/ANR）。**

---

## 3. 对照一致性核对（必做项 3，±2pp）

| # | 对照对 | v5 文档 | P13 独立复测 | Δ | 判定 |
|---|---|---|---|---|---|
| 1 | 023 ↔ `955`（整页） | 10.04% | **10.04%** | 0.00pp | ✅ |
| 1a | └ 球体区 | 7.66% | **7.66%** | 0.00pp | ✅ |
| 2 | 015 ↔ `958`（整页） | 63.09% | **63.09%** | 0.00pp | ✅ |
| 2a | └ 宫格区 | 29.19% | **29.19%** | 0.00pp | ✅ |
| 3 | 025 ↔ `957`（整页） | 65.22% | **65.22%** | 0.00pp | ✅ |
| 3a | └ 品牌橙像素 | 0 | **0** | — | ✅ |
| 4 | 028 ↔ `953`（整页） | 26.16% | **26.16%** | 0.00pp | ✅ |
| 4a | └ 评论区 | 21.72% | **21.72%** | 0.00pp | ✅ |
| 5 | 017 ↔ `965`（搜索回归页） | 18.76%（v4） | **18.76%** | 0.00pp | ✅ |

- 三份开发组主对照帧可**逐字节复现**：`901`↔`955`、`904`↔`957`、`905`↔`953` **sha256 完全相同**；`903`↔`958` 仅差状态栏时钟（changed_gt8 0.02%）；`804`↔`965` changed_gt8 0.94%（P11 口径 0.93%）。
- 结论：**v5 的 4 组主指标与 3 组子区域指标均非伪造、可独立复现**（不仅 ±2pp 内，而是数值级完全一致）。

---

## 4. 新发现问题（必做项 3 之外）

| # | 类别 | 内容 | 级别 | 证据 |
|---|---|---|---|---|
| **D-01** | 功能反馈/文案 | **阅读器状态提示层常驻 GONE，所有「边界提示 / 降级提示 / 操作反馈」均不渲染**：`ReaderStatusOverlay` init `visibility=GONE`；`showBoundaryTip()` 只设 `tipView` 可见，从不恢复父层；`ReaderActivity` 无 `statusOverlay.visibility=VISIBLE` 调用。影响：首/末页「已到第一页/最后一页」、听书无引擎/缺语音包降级提示、加书架提示、护眼/背景图/自动阅读反馈、缓存进度、评论入口关闭提示等全部静默。**与 P12 文档「无引擎时控制器弹明确降级提示」声明不符**（代码调用了被隐藏的 tip）。 | **P2** | `r3/r4/r5` sha 完全相同（`75ae924f0419`）；`dumpsys activity top`：`ReaderStatusOverlay{... G.E......}`；代码 `ReaderStatusOverlay.kt:38,145-157`、`ReaderActivity.kt:234`；临时禁用 TTS 点击听书球 6 个时间点截屏 0 变化 |
| D-02 | 视觉细节（P3） | 阅读设置亮度控件尺寸偏小：轨道厚 41px（原版 63px=24dp）、滑块 63px（原版 77px≈29dp）；色值/无橙已达标 | P3 | `957` vs `025` 精确色掩码/竖切测量（§1.3） |
| D-03 | 报告卫生（非产品） | 开发组 C3 的「原版轨道 52px/滑块 64px」标注与实测原版 63px/77px 不符；`968` 帧原误标「设置页」实为原版 App 阅读器（已更正 label/path，作原版听书球对照保留） | 过程项 | `p13-finalverify.txt §D2`、`968-fv3-original-app-tts-ball/evidence.json` |

---

## 5. 终局判定：按目标五维逐项

> 目标拆解：**系统性逆向研究 + 证据体系 + 多专家/质疑机制 + 高保真复刻 + 全部报告/对照/问题清单**。

### 5.1 系统性逆向研究 — **满足**
静态（`research/apk-analysis/`：656 组件/655 Activity/244 自有页面/145,058 类/21,871 资源）、动态（`research/screenshots/original/` 105 目录、11 份页面规格 + `reader-spec.md` v2）、数据与行为（Room 6 库/51 表、MMKV、三层缓存、阅读器 19 档字号/14 行 per page）、页面地图（`page-inventory` 244 页）四层齐全，且持续驱动实现。

### 5.2 证据体系 — **满足**
原版 105 目录 + 复刻 329+ 目录（本轮新增 `950–977-fv3-*` 共 20+ 帧，含 sha256/尺寸/时间/通道溯源）；`comparison/measurements/` 20 份（含本轮 `p13-finalverify.txt`）；`comparison/diff/…-v5/` 差异图；`issues/` 46+ 份问题带 ID/级别/证据/复现。本轮进一步验证「开发组主对照帧可逐字节复现」。

### 5.3 多专家/质疑机制 — **满足**
Q1/Q2/Q3 三组独立质疑（22/31/83 项）→ 回应与逐项修复（`FIXES-Q2`、`Q3-response-*`）；J 组验收 → P9 终验 → P10/P11/P12 实现 → **P13 独立复核（本报告）**；本轮独立复现 v5 全部指标并**新发现 D-01**，说明质疑/复核链条仍在真实运转。

### 5.4 高保真复刻 — **不满足（显著部分达成）**
**已达成（设备像素证据）**：阅读器正文/菜单/目录/设置结构、章标题 67px、胶囊进度条、目录三 Tab；听书球（P1 已清零）；我的线性图标；阅读设置纸色控件（橙 0）；详情热门书评平铺版式；搜索入口双列 13+8（18.76%）；首页顶部色 `#EDF6EB`、三页悬浮球、详情封面 3:4、书架 chips。
**未达成（判否依据）**：
1. 其余 6 组同分辨率 `changed_gt8` 仍高：首页 **46.75%**、详情（修复后）**26.16%**、我的 **63.09%**、书架未登录 **42.94%**、书架有书 **54.29%**、完整榜单 **29.46%**（多数为 mock 内容/素材差，按既有口径不计缺陷，但也说明非像素级复刻）。
2. 残余 P2/P3：**D-01 状态提示不可见**（新）、榜单头手绘近似（V-RANK-01/02）、搜索顶部热词条内容/引导气泡、D-02 亮度控件尺寸、搜索右列素材差。
3. mock/范围差异：12 本 mock 书与自绘封面色块、剧名/评论/热词均为本地 mock，不接原服务、不复制原素材（合规约束，非缺陷，但决定「完整复刻」不成立）。
4. 页面覆盖缺口：短剧域/听书播放器/评论列表页/下载管理/账号会员/分类真实服务端结构（既定范围裁剪）。

### 5.5 全部报告/对照/问题清单 — **满足**
`reports/FINAL-REPORT.md`、`MASTER-TASK-LEDGER`、环境/性能基线；对照 v1–v5 + 20 份 measurements + 5 组 diff 产物；问题清单 46+ 份（含 Q1/Q2/Q3、ACC 系列、ACC-final-001、VS-visual）；实现记录逐轮可追溯（含 P12 `FINAL-VISUAL.md`）。本轮新增本报告与 `p13-finalverify.txt`。

---

## 6. 整体产品验收：**不满足（判否）**

| 类别 | 具体项 |
|---|---|
| **P0/P1** | **P0=0、P1=0（清零）**（P12 听书球 P1 设备复验成立；无新 P0/P1） |
| **P2（剩余）** | D-01 阅读器状态提示不可见（新，P2）；V-RANK-01/02 榜单头纹理；搜索顶部热词条/引导气泡；首页/书架 mock 内容差主导的整页指标 |
| **P3（剩余）** | D-02 亮度轨道/滑块尺寸；搜索右列素材差；详情 mock 评论内容 |
| **页面覆盖缺口** | 短剧、听书播放器、评论/社区、下载管理、账号/会员支付、分类真实服务端结构、搜索筛选二级面板（既定范围裁剪） |
| **内容/mock** | 本地 mock 书/封面/剧名/评论/热词/榜单数据；不接原服务、不复制原版素材 |

**因此**：
- **P13 结论**：P12 四项修复的设备复验 = 3 项完全成立 + 听书球 4 子项中 3 项成立（「无引擎提示」因 D-01 不成立）；v5 指标可独立复现（0.00pp 差）；无回归、无崩溃/ANR；**P0/P1 清零**。
- **整体产品验收/完整复刻**：**不满足**；**不可对外宣布「整体产品验收通过」**。可对外口径为：「P12 的听书悬浮球、我的线性图标、阅读设置纸色控件、详情书评版式已在设备上独立复验（changed_gt8 与文档 0.00pp 差、不崩溃/不 ANR、P0/P1 清零）；但阅读器状态提示层缺陷（D-01）导致听书无引擎等降级提示不可见，且仍有残余 P2/P3 与页面覆盖/mock 范围差异，整体产品验收尚未达标。」

---

## 7. 设备收尾 / 复现命令

**收尾**：App 回首页 `shell.MainActivity`（浅色），prefs `key_skin_mode=LIGHT`，DB `bookshelf=1`、`search_history=悬疑`；TTS 引擎已恢复（`pm enable --user 0 com.google.android.tts`，不在 disabled 列表）；分辨率/density/font_scale 未改；设备锁 `release`。

```powershell
$MM='D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe'
# 安装（本轮实际使用）
python -m http.server 8000 --directory implementation\android\app\build\outputs\apk\debug
& $MM sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-fv3.apk http://10.0.2.2:8000/app-debug.apk; sha256sum /data/local/tmp/novel-fv3.apk; pm install -r -t /data/local/tmp/novel-fv3.apk; pm clear com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"
# 截图
node tools\capture.mjs research\screenshots\replica\955-fv3-reader-menu-tts-ball "P13 阅读菜单 + 听书球"
# 视觉对照（PIL/numpy 用 DSH 运行时 python）
& 'C:\Users\ww\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe' tools\imgdiff.py diff research\screenshots\original\023-reader-menu\screen.png research\screenshots\replica\955-fv3-reader-menu-tts-ball\screen.png comparison\diff-v5\fv3-023-vs-955
# 听书球层级/可见性 + 状态提示层
& $MM sh -v 0 -c "dumpsys activity top | grep -E 'ReaderTtsBallView|ReaderStatusOverlay'"
# 无引擎提示复现（D-01）
& $MM sh -v 0 -c "pm disable-user --user 0 com.google.android.tts"   # 测后务必 pm enable
# 崩溃/ANR
& $MM sh -v 0 -c "logcat -d -b crash | grep -c novelreplica; logcat -d | grep -c 'FATAL EXCEPTION'; logcat -d | grep -c 'ANR in'"
```

---

## 8. 证据索引

| 用途 | 路径 / sha256 前 12 |
|---|---|
| 本轮指标原文（全部 imgdiff/色值/几何/DB/prefs/logcat 原文） | `comparison/measurements/p13-finalverify.txt` |
| 差异图（023/015/025/028/017 对照） | `comparison/diff-v5/fv3-023-vs-955/`、`fv3-015-vs-958/`、`fv3-025-vs-957/`、`fv3-028-vs-953/`、`fv3-017-vs-965/`（diff / diff-x4 / overlay-50） |
| 听书球（idle / 点击播放态） | `955`（`a3443e1c5f2b`）、`956`（`66986d88f015`） |
| 我的 / 阅读设置 / 详情 | `958`（`235000017797`）、`957`（`339be39f350c`）、`953`（`8c29ecc4e945`） |
| 设置 / 夜间 / 冷启动 | `969`（`d709217080cf`）、`970`（`d36579ec7e84`）、`971`（`44fe212025bf`）、`972`（`04b3d21b06d0`） |
| 书架空/有书 | `959`（`57c2fbea1c2b`）、`964`（`c8327020c41d`） |
| 搜索入口 / 结果 | `965`（`3c3a22730bd2`）、`967`（`4085cc7260c9`） |
| 阅读器正文 / 加书架后 | `954`（`fd7bf1781875`）、`962`（`11abe72dfb05`） |
| D-01 边界提示不可见（点击前/后同 sha） | `975`/`976`（均 `75ae924f0419`） |
| 原版 App 听书球基线（意外取证，已更正 label） | `968-fv3-original-app-tts-ball`（`4060524123d3`） |
| 复核基线文档 | `implementation/android/FINAL-VISUAL.md`、`comparison/visual-comparison-v5.md`、`tests/final-verdict.md`（P11）、`issues/ACC-final-001-remaining-gaps.md` |

---

## 9. 复核限制

1. adb host 转发不可用，动态证据全部经 MuMuManager root shell；`uiautomator dump` 不可用（`libnativeloader.so` 缺失），坐标为截图像素测量（已标注测量点）。
2. 单设备（MuMu ARM 转译）、单分辨率（1080×2400@420dpi）、font_scale 1.0；性能绝对值不代表真机。
3. 未登录真实账号、未接原服务、未做网络抓包；账号/会员/支付域不可验证。
4. 「无引擎提示」需临时禁用系统 TTS 引擎构造场景（已恢复）；原版 App 无同类场景，故该项只对复刻声明做验证。
5. `visual-comparison-v5.md` 只重跑 4 组 P12 项，其余页面沿用 v3/v4 指标（文档已声明）；本报告引用时已注明「未重跑」。
6. 边界提示 D-01 的 UI 不可见分支以设备 + `dumpsys` + 代码三证；其 UI 测试覆盖缺失（现有单测只测 `tipView` 文案/状态，未断言父层可见性）。

---

**终局一句话**：P12 的听书悬浮球（P1）、我的线性图标、阅读设置纸色控件、详情书评版式已在设备上独立复验成立（v5 主判据 0.00pp 差、开发组主对照帧可逐字节复现、0 崩溃/ANR、**P0/P1 清零**），但「无引擎降级提示」因阅读器状态提示层缺陷（D-01，P2）不可见，加之残余 P2/P3 与页面覆盖/mock 范围差异，**整体产品验收/完整复刻仍不满足**；不可宣布「整体产品验收通过」。
