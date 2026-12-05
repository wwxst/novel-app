# 番茄小说 APK 逆向研究与高保真复刻 — 最终报告

> **历史验收快照（2026-11-23）**：本文记录 P25 冻结包的最终验收结果，是当时的证据快照，不是当前实时进度，也不代表仓库 HEAD 已在本次整理中重新构建。后续开发状态请看 [PROJECT-STATUS](../docs/PROJECT-STATUS.md)，遗留问题看 [OPEN-ISSUES-FINAL](../issues/OPEN-ISSUES-FINAL.md)。

日期：2026-11-23　目标：`com.dragon.read.oversea.gp` 7.4.3.32（XAPK，332,382,470 B，SHA-256 `37BFBDAF…470A`）
方法：REA 6.7.0（CLI）静态分析 + MuMu Android 15 实机动态研究 + 多专家子 Agent + 三组独立质疑 + 独立验收。

## 1. 结论（诚实口径）

| 口径 | 结论 |
|---|---|
| 逆向研究 | **完成**：静态+动态证据齐备，结论均带 Evidence/截图/命令来源 |
| P7 轮次 P0/P1 修复 | **达标**：原 1×P0 + 5×P1 全部修复并由独立验收复测 **6/6 通过** |
| 核心链路复刻 | **高保真**：阅读器正文排版像素级一致（pitch 138px/段距/边距/页脚 14sp，changed_gt8 12.4%）；首页/扉页/榜单/书架/搜索/我的/分类可用；840 条测试全绿（P17 口径，见 [BFIX.md](implementation/android/BFIX.md) §6；P8 时为 668 次执行），**P21 口径 919 testcase / 0 failed**；冷启 242–297ms、janky 0%、PSS 109MB、FATAL/ANR=0 |
| P9 独立终验 | **6/6 组通过、34/36 点通过、0 新增缺陷、crash=0**；P8 修复项全部成立（[acceptance-final.md](tests/acceptance-final.md)）；视觉 v2：11 组中 7 组改善（阅读 12.40→9.69%、菜单 13.41→10.63%、目录 32.52→12.67%、书架 89.47→55.06%、设置 72.80→64.78%） |
| **P17 修复与复测** | **6 项落地**：错误态文案整宽不再截断、重试 loading 有 ≥400ms 可见下限、详情「关注」写本机状态可切换、简介「更多」真实弹层、搜索入口 13/8 双列设备复核、P1-07 章标题几何裁决 **fixed**（标题 ink 高 66px 同原版、正文首行 ink top 同 340px）；**840 条测试 0 失败**、crash/FATAL/ANR=0；APK **8,260,129 B** / `8C7020B9…8541`（[BFIX.md](implementation/android/BFIX.md)、[P1-07-chapter-title-verdict.md](issues/P1-07-chapter-title-verdict.md)）。**口径**：P17 交付时为开发组自验 + 设备抽验；**P20 独立复核组（fv4，对 P19 包）已复验 P17 四项**（首页错误态/关注持久化/简介更多/P1-07），阅读器错误态由 P21 以开发组设备抽验补齐（见下行）。 |
| **P21 修复与独立复核（最新；含 P19 修复 / P20 独立复核）** | **P19（task-38）** 关闭 B-03/B-06/B-07/B-10/B-11 五项（书架登录条 + 今日已读真实链路 + 4 个真实子 Tab、我的搜索条 755×99 + 轮播、详情听书胶囊 106×70 逐像素、阅读器听书球 147×147、亮度轨道 63px/滑块 77px、书架/搜索错误态整宽 + 重试 loading），903 testcase / 0 failed；**P20（task-39，独立）** 对 P19 包 `02678527…06D90` 独立装机复测 P14/P15/P17/P19 与回归逐项通过（首页 41.84%/榜单 24.59%，与 v6 差 0.01pp；书架 51.75% 为 P19 登录条导致的口径漂移并已分区域量化，判非回退），P0=0/P1=0、0 crash/ANR，五维 4 满足/高保真不满足、**整体验收仍判否**（[final-verdict-v3.md](tests/final-verdict-v3.md)）；**P21（task-40）** 关闭 B-05（ACC-012 ⑥ 1.30x 溢出/⑦ 多选底栏）、B-08（书架 header 子 Tab 间距 + 搜索/⋮ 自绘图标）、B-09（书架空态 y639–672、双胶囊 267×94），阅读器错误态可达且与首页同口径（32dp/16sp/整页、重试 loading ≥400ms），B-01 逐条计数 13/8 + 展开 14，3 条视觉细节（书架空态几何、书架 header 图标几何、我的月亮/汉堡 24dp 自绘），**B 类 20→17（P1 0/P2 10/P3 7）、A 118→121**，**919 testcase / 0 failed**，APK `AB197BD3…BF12`（[BFIX3.md](implementation/android/BFIX3.md)、[OPEN-ISSUES-FINAL §12](issues/OPEN-ISSUES-FINAL.md)）。**口径**：P21 为开发组设备抽验 + 单测，**该包 `AB197BD3` 已由 P23（task-42，独立）复测通过**（[final-verdict-v4.md](tests/final-verdict-v4.md)、[OPEN-ISSUES-FINAL §13](issues/OPEN-ISSUES-FINAL.md)）；§4 的 B 27/A 111 为 P16 旧口径，最新计数以 OPEN-ISSUES-FINAL §15.4 为准（A 121 / B 18：P1 0/P2 10/P3 8） |
| 整体产品验收 | **冻结终局判定：不达标（判否）**——P25 独立终验组（fv6）对冻结包 `a65cfc75…` 独立装机复测（[final-verdict-v5.md](tests/final-verdict-v5.md) §0/§7、[OPEN-ISSUES-FINAL §15](issues/OPEN-ISSUES-FINAL.md)）：五维中 4 项满足（系统性逆向研究/证据体系/多专家与质疑机制/全部报告与清单），"高保真复刻"为**不满足（显著部分达成）**；P0=0/P1=0、0 crash/ANR（P25 对冻结包独立终验）；整页 changed_gt8：首页 **41.84%**、完整榜单 **24.59%**、书架（有书）**51.75%**（自 P19 起口径漂移，见 [OPEN-ISSUES-FINAL §11.3](issues/OPEN-ISSUES-FINAL.md) N-01，不可与 v6 48.85% 直接比）、我的 63.09%/详情 26.16%/阅读设置 65.22%（v5 沿用）；残余 P2/P3（B 18 条 = P1 0 / P2 10 / P3 8，含新增 **P25-N-01** 夜间空态次要按钮对比度 ≈1.06:1、未修）与页面覆盖缺口（短剧域/听书播放器/评论社区/下载/账号域等 D 类 13 域）未消除。**P21/P24/P25 均未重跑整页收敛声明，不得声称其带来整页像素收敛** |
| **冻结基线** | APK `implementation/android/app/build/outputs/apk/debug/app-debug.apk`，**8,260,129 B**，SHA-256 **`a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`**（host `Get-FileHash` 与设备内 `sha256sum` 同值）；**937 testcase / 0 failed / 0 errors**（176 个 `TEST-*.xml`，P24 构建记录；P25 独立终验未重跑单测）、**P0=0 / P1=0**、0 crash/ANR（P25 独立终验）；该包自 P25 起为**冻结交付基线**，本结论仅对该 sha 成立，**后续任何改动（含文案/常量/资源/依赖）必须重新构建并重新独立验收**（[OPEN-ISSUES-FINAL §15.5](issues/OPEN-ISSUES-FINAL.md)） |

## 2. 关键研究结论

- 包为**海外 Google Play 变体**；656 组件（655 Activity+1 alias）/171 Service/223 权限/145,058 类/21,871 资源。
- 仅 2 个真入口：`SplashActivity`(alias) 与 `AppSdkActivity`(深链/文件中转)；26 exported、10 个带 intent-filter。
- **无独立书籍详情页**：书卡点击直达 `ReaderActivity` 的扉页，左滑进入正文（logcat 全量检索 BookDetailActivity=0 次）。
- 阅读器：原生排版引擎 + 7 份私有 CSS 方言（非 WebView）；字号 19 档（默认 24dp）、行 pitch 113/129/138/153px、段距 41–63px、页边距 20/24/28/32dp、14 行/页、首行缩进 2em、7 档主题、5 种翻页、页脚 14sp；进度必须用段落级锚点（chapter/paragraph/offset）恢复，页码不可作权威。
- 数据：业务库在 `files/0/<业务>_db_0`（Room，`reading_db_0` 51 表）；阅读设置存 MMKV；缓存三层（每书目录 + expireAt/ttl，正文 24h/段落 1h）；进度聚合有 ~21.5s 延迟与上传脏标记。
- 视觉：品牌橙 `#FA6725`、页底 `#F6F6F6`、卡 `#FFFFFF`、底部导航纯文字（选中 18sp 加粗）、7 色频道 tab、几乎无阴影；书架页白底。
- 交互：无通用长按菜单（首页长按=负反馈理由层，书架长按=多选编辑）；tab/书卡无按压态；详情=单屏不可滚动。

## 3. 交付物索引

- 研究：`research/apk-analysis/`（5 份）、`research/page-inventory/`（244 页）、`research/product-map/`（功能地图/导航/状态机）、`research/interaction-records/`（交互矩阵/手势/反馈）、`research/reverse-engineering/`（存储/数据模型/阅读器/缓存）、`research/screenshots/`（原版 46 张 + 复刻 120+ 组）
- 规格：`design-spec/original/visual-spec.md` + 11 份页面规格 + `reader-spec.md` v2
- 架构：`architecture/`（方案对比/架构/数据 Schema/阅读器引擎/实现计划）
- 实现：`implementation/android/`（13 模块 Kotlin + XML View + 自绘分页阅读器；**919 testcase**，P21 口径，见 [BFIX3.md](implementation/android/BFIX3.md) §7）
- 质量：`tests/smoke-report.md`、`tests/acceptance-report.md`、`tests/acceptance-recheck.md`
- 对照：`comparison/visual-comparison.md`（11 组像素对照 + diff/overlay）
- 质疑与问题：`issues/Q1-*`（22 条）、`Q2-*`（31 条）、`Q3-*`（83 项复核）、`ACC-001..012`、`ACC-new-001..005`、`VS-visual.md`（40 条）
- 性能：`reports/performance-baseline.md`；环境与计划：`reports/environment-baseline.md`、`phase1-research-plan.md`

## 4. 未完成 / 已知问题（必须阅读 · 完整清单见 [issues/OPEN-ISSUES-FINAL.md](issues/OPEN-ISSUES-FINAL.md)）

> P16 汇总口径：**A 已修复/已复测通过 111 条**（仅保留索引）｜**B 未修复且可修 27 条**（P1 1 / P2 14 / P3 12）｜**C 不可修（素材/版权/环境限制）8 组**｜**D 范围外未实现 13 域**。**最新口径（P25 冻结，§15.4）**：A **121** / B **18**（P1 0 / P2 10 / P3 8）/ C 8 组 / D 13 域，见 [OPEN-ISSUES-FINAL §15](issues/OPEN-ISSUES-FINAL.md) 与 §1 表「冻结基线」行；下表条目为 P16 快照，未逐条回补。

- **P0/P1**：**P0=0、P1=0**（[final-verdict-v2.md](tests/final-verdict-v2.md) §0/§6，P13 独立复核；**P20 独立复测对 P19 包再次确认 P0=0/P1=0**，见 [final-verdict-v3.md](tests/final-verdict-v3.md) §7/§10）；P13-D-01 状态提示层已由 P14 修复（[STATUS-OVERLAY-FIX.md](implementation/android/STATUS-OVERLAY-FIX.md)），P15 零回归。**注意**：P14/P15/P17/P19 的修复已由 P20 独立复测组（fv4）对 P19 包 `02678527` 设备复验通过，**P21 包 `AB197BD3` 已由 P23 独立复测通过，P24 四项已由 P25 独立终验通过**（冻结基线 `a65cfc75`，见 [OPEN-ISSUES-FINAL §13/§15](issues/OPEN-ISSUES-FINAL.md)）。
- **剩余视觉差异（未修复，如实登记；changed_gt8 独立复核最新值）**：首页 **41.84%**、完整榜单 **24.59%**、书架（有书）**51.75%**（P20 独立复测，[final-verdict-v3.md](tests/final-verdict-v3.md) §3；书架较 v6 48.85% 的 +2.90pp 为 P19 登录条/今日已读导致的口径漂移、非回退，见 OPEN-ISSUES-FINAL §11.3 N-01）；我的 **63.09%**、详情 **26.16%**、阅读设置 **65.22%**、搜索入口 **18.76%**、书架未登录 **42.94%**、阅读器菜单 **10.04%**、阅读器正文 **9.69%**（v5，P15/P20/P21 均未重跑该组）。**P21 亦未重跑指标**（只动局部几何：书架 header/空态、我的顶部图标、榜单卡 tab 行）。子区域最高：首页爆款 feed **70.88%**、榜单标题装饰 **58.99%**、书架网格 **50.68%**；主因为版权封面/正文/评论 mock、原版自有字体与云纹纹理、书架仅 1 本 mock 书。
- **未修复且可修（P16 快照 B 类 27 条；最新 17 条（P1 0/P2 10/P3 7）见 OPEN-ISSUES-FINAL §12.3，下列多条已在 P17–P21 关闭，仅作历史索引，逐条证据见 §3）**：ACC-008 热榜 10/13 条 · 漫剧榜 6/8 条 · 单列 vs 原版双列；ACC-010 错误态文案截断/重试无 loading；ACC-011 扉页「关注/更多」静默；ACC-012 页脚口径/占位说明文字/橙水滴伪影/书卡命中区/1.30x 溢出/多选底栏未复测；VS-P2-11 书架未登录登录条、VS-P2-05 听书胶囊尺寸、VS-P3-10 书架 header 子 Tab/图标、VS-P3-11 空态位置、VS-P3-13 我的搜索条；P13-D-02 亮度轨道/滑块尺寸（41/63px vs 63/77px）；Q2 技术 P1-07 章标题 46px 未裁决 + 16 条 P2/P3（页码口径、空章 1/0、PerfConfig/onTrimMemory、异常统一文案、minSdk 26、测试覆盖等）。**上述各项状态以 §12.1–§12.3 为准**。
- **不可修（C 类，8 组）**：版权素材（封面/正文/评论/热词/榜单数据，决定首页/我的/书架/详情/搜索的整页指标）、原版自有字体与云纹位图纹理、设备 adb 主机转发故障与 ARM 转译性能（androidTest 仅编译未执行）、未登录账号/未接原服务、书架第二屏内容量；另有 7 条 VS 视觉项「未复测无法判定」（OPEN-ISSUES-FINAL §4 C-08，**不计已修也不计未修**）。
- **范围外未实现（D 类，13 域）**：短剧域、听书播放器、评论/社区（段评/书评列表/书荒广场）、下载管理、账号/登录/会员/支付、搜索扩展（AI/图片/商城搜索 + 二级筛选）、分类真实服务端结构、我的追漫/推荐 feed/创作中心/预约/点赞、桌面组件、深链/通知/文件导入、启动广告/兴趣选择/未成年模式、阅读历史独立页部分能力；原版 243 自有 Activity vs 复刻 15 个 Activity。
- **验收口径**：整体产品验收/完整复刻仍**不满足**（冻结终验：[final-verdict-v5.md](tests/final-verdict-v5.md) §0/§7、[OPEN-ISSUES-FINAL §15.6](issues/OPEN-ISSUES-FINAL.md)；另见 [final-verdict-v3.md](tests/final-verdict-v3.md) §9/§10、[final-verdict-v2.md](tests/final-verdict-v2.md) §6、[acceptance-final.md](tests/acceptance-final.md) §0），不得对外宣布「整体产品验收通过」。
- **P25 冻结终验新增登记（未修/观察，不得写成已修复）**：**P25-N-01（P3，未修，open）**——夜间模式下空态次要按钮「从本机导入」底色仍 `#F2F2F2(242)`、文字变 `#E8E8E8(232)`，深色像素仅 9，**对比度 ≈1.06:1**、几乎不可读（深色 F91 书架空态 / F78 收藏空态；浅色 F63 同按钮文字 `#000` 正常）；影响面推断为书架/历史/收藏/圈子空态复用同一组件，**本轮未修复**。**P25-N-02（观察）**——夜间作用域仅外壳页（首页/书架/我的/设置深色 `#121212/#1E1E1E`），详情 `F70` 与阅读器 `F71` 仍为米黄纸面 `#E8E3CE`（阅读器另有自身夜间开关）；原版夜间详情/阅读器未采集，**不判缺陷**，引用「夜间全局」须限定为外壳页。证据：[OPEN-ISSUES-FINAL §15.3](issues/OPEN-ISSUES-FINAL.md)；冻结基线 `a65cfc75` 的后续改动须重新验收（§15.5）。

## 5. 运行方式

```
# 构建（Gradle 8.9 / AGP 8.7.3 / Kotlin 2.0.21 / SDK 35）
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
# 安装（adb 故障时）：宿主 python -m http.server → guest busybox wget → pm install -r -t
```
P13 独立复核：P0=0/P1=0、指标可复现（五组 0.00pp 差、复刻帧 sha 与开发组完全一致）、crash=0；发现 P2 D-01（状态提示层恒 GONE）。
P14 修复 D-01：提示层父级可见性根因修复（首/末页、听书降级、加书架提示实测可见，面板之上显示，3.2s 自动消失），新增 9 用例；**P0/P1 清零保持**。
P15 收敛：首页 46.75→41.83%、完整榜单 29.46→24.58%、书架 54.29→48.85%（px 证据见 VISUAL-P15.md）；796 测试 0 失败；零回归（阅读菜单帧同 sha）。
APK：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，**8,260,129 B**，SHA-256 **`a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`**（**P24 产出、P25 冻结的交付基线；P25 独立终验此包**，host `Get-FileHash` 与 `tests/final-verdict-v5.md §1`、设备内 `/data/local/tmp/novel-fv6.apk` `sha256sum` 实测同值；P24 口径 **937 testcase / 0 failed / 0 errors**（176 个 `TEST-*.xml`）、crash/ANR=0；P23 独立复测的 P21 包为 `AB197BD3…BF12`（P21 口径 919 testcase / 0 failed）；P19 `02678527…06D90`（P20 独立复核包）；P17 `8C7020B9…8541`；P15 `1360194A…FBEC`；P14 `DCE391A9…0BDA5`；P12 `F221CD61…EAE84`；P11 `5F04CC16…2AD1F`；P10 `8D61714F…4C6C`；P9 终验包 `9A1B9485…6E7DC`）。
P10 修复：首页顶部 `#EDF6EB` 渐变、44dp 悬浮球（根因：onMeasure 跳过子 View）、搜索页白底、完整榜单渐变头+桂冠、详情封面 3:4、书架 chips；对照 v3 见 `comparison/visual-comparison-v3.md`。
P17 修复（task-36，2026-11-23 20:34–20:47，[BFIX.md](implementation/android/BFIX.md)）：①**错误态文案不再截断**——首页「网络出错，请点击重试」由 3 字宽裁切改为整宽 MATCH_PARENT + maxLines=3（左右 32dp 安全边距），阅读器错误列 MATCH_PARENT + 48dp，重试按钮统一品牌橙底白字（7 主题可读）；②**重试加载反馈**——新增 `LoadingFeedback.MIN_VISIBLE_MS=400` 可见下限，设备实测首页 loading ≥2 帧、阅读器 ≥4 帧（旧为 1–2 帧闪没）；③**详情扉页**「+ 关注」写 `book_follow` 本机状态并切换「已关注」（重进保持），简介「更多」打开真实弹层（完整简介 + 范围差异说明，不冒充原版页面）；④**ACC-008 复核**：搜索入口设备实测 13/8 双列 + 「查看更多」真实展开（左列 13→14），「10/6/单列」为 P16 清单沿用 P11 前证据的口径滞后；⑤**P1-07 章标题几何裁决 fixed**（标题 ink 高 66px 同原版、ink top 差 −1px、正文首行 ink top 同 340px；46px 实为 CSS 上间距），见 [P1-07-chapter-title-verdict.md](issues/P1-07-chapter-title-verdict.md)；⑥ACC-012 复测 4 条（②正文占位说明已修、③橙水滴未复现、⑤书卡命中区通过、①页脚口径维持既定差异），⑥⑦仍**未复测**且按未修登记（**P21 已复测并关闭**，见下段）。构建 840 条测试 0 失败、`logcat -b crash` 空、FATAL/ANR=0。**P17 仅开发组自验 + 设备抽验，仍无独立验收组复核最新包**（P20 已对 P17 四项中的首页错误态/关注/简介更多/P1-07 独立复核通过，阅读器错误态由 P21 补齐并经 P20 之后自验；见 [final-verdict-v3.md](tests/final-verdict-v3.md) §4）；B-01/B-12 的关闭记录见 [OPEN-ISSUES-FINAL.md](issues/OPEN-ISSUES-FINAL.md) §9「P17 修订记录」（该节口径下 B 类有效 25 条、P1 归零；本文 §4 表未逐条改写，以 §12 为准）。
P19 修复（task-38，2026-11-23 20:49–21:12，[BFIX2.md](implementation/android/BFIX2.md)）：关闭 B-03/B-06/B-07/B-10/B-11 五项——书架登录条 131px + 今日已读（真实本机阅读时长链路）+ 4 个真实子 Tab；我的搜索条 755×99 + 自绘放大镜 + 热词轮播 + 真实路由；详情听书胶囊 106×70 与 028 逐像素同 bbox、阅读器听书球 147×147；亮度轨道 63px/滑块 77px（原版 025 同值）；书架/搜索错误态整宽 + 重试 loading ≥400ms。903 testcase / 0 failed、crash/ANR=0；APK 8,260,129 B / `02678527…06D90`（host 与设备 sha256 同值）。
P20 独立复核（task-39，2026-11-23 21:13–21:50，[final-verdict-v3.md](tests/final-verdict-v3.md)，**独立**）：对 P19 包 `02678527` 独立装机 + `pm clear` 复测 P14/P15/P17/P19 与回归逐项通过（首页 41.84%/榜单 24.59%，与 v6 差 0.01pp；书架 51.75% 为 P19 登录条导致的口径漂移，已按区域量化、判非回退；亮度 63/77、听书胶囊 106×70、我的搜索条 755×99 独立量取一致）；P0=0/P1=0、0 crash/ANR；五维 4 满足 / **高保真复刻不满足**；**整体产品验收仍判否**；新增 N-01/N-02 口径项与 N-03 环境观察。**这是 P13 之后首次对最新包给出独立设备依据**。
P21 修复（task-40，2026-11-23 21:31–21:52，[BFIX3.md](implementation/android/BFIX3.md)）：关闭 B-05（ACC-012 ⑥ 1.30x 溢出/⑦ 多选底栏）、B-08（书架 header 子 Tab 间距 + 搜索/⋮ 自绘图标；子 Tab ink y77–122 vs 原版 78–122）、B-09（书架空态文字 y639–672、双胶囊 267×94 @733–827）；阅读器错误态经 `key_mock_scenario` 可达、整页且与首页同口径（32dp/16sp、重试 loading ≥400ms）；B-01 逐条像素计数 13/8 + 展开 13→14；3 条视觉细节（书架空态几何、书架 header 图标、我的月亮/汉堡 24dp 自绘；⋮ 点列偏高 4px 登记为 P3 未追）；**B 类 20→17（P1 0/P2 10/P3 7）、A 118→121**；**919 testcase / 0 failed / 0 errors**、crash/ANR=0；APK 8,260,129 B / `AB197BD3…BF12`。**本轮为开发组设备抽验 + 单测，`AB197BD3` 其后由 P23 独立复测通过**；视觉指标未重跑（§4 仍为 P15 v6 值/P20 独立复核值，P21 未量），**不得声称 P21 带来整页像素收敛**。
P23 独立复测（task-42，2026-11-23 21:57–22:06，[final-verdict-v4.md](tests/final-verdict-v4.md)，**独立**）：fv5 对 P21 包 `AB197BD3` 独立装机 + `pm clear` 复测——P21 五项关闭与三条视觉细节全部通过（书架空态文字 y639–672/按钮行 733–827、橙按钮 567–834 vs 原版帧 554–834 登记 P23-N-04；月亮 54×54 vs 46×47 登记 P23-N-01；1.30x 榜单 6 tab 含「漫剧榜」可达性成立、表述更正为需从 tab 区横滑），B-08/B-09/B-05/B-01/B-03 阅读器分支复测强度升级为「独立复核通过/补证」；P0=0/P1=0、0 crash/ANR；**整体产品验收仍判否**（[OPEN-ISSUES-FINAL §13](issues/OPEN-ISSUES-FINAL.md)）。
P24 修复（task-43，2026-11-23 22:09–22:27，[NFIX.md](implementation/android/NFIX.md)）：修复 P23 登记的 4 项 P3——月亮改描边月牙（墨迹 54×54→46×47）、书架空态橙按钮按原版帧 281×95（`554–834`，替代树值 268px）、1.30x「22分类」不换行且 1.0x 几何不变、书架空态「为你推荐」最小实现（标题 + 双列 6 卡 + 点卡进详情）；构建 **937 testcase / 0 failed / 0 errors**（176 个 `TEST-*.xml`）、crash/ANR=0；APK 8,260,129 B / `a65cfc75…6D995A`。**P24 为开发组设备抽验 + 单测，不是独立验收**。
P25 冻结包独立终验（task-44，2026-11-23 22:28–22:40，[final-verdict-v5.md](tests/final-verdict-v5.md)，**独立**）：fv6 对 `a65cfc75` 独立装机（`pm clear` + COLD 280ms）复测——P24 四项全部成立（F63 橙按钮 (554,733)-(834,827) 与原版 014 逐像素、F66 月亮 46×47、F80 1.30x 单行且 1.0x 与 P23 9302 逐值相同、F65 点推荐卡 → `BookDetailActivity` 且帧 sha 与 P24 B05 逐字节相同）、全链路回归通过、P0=0/P1=0、0 crash/ANR（`logcat -b crash` 0 行、FATAL/ANR=0）；新登记 **P25-N-01（P3，未修）** 夜间空态次要按钮对比度 ≈1.06:1 与 **P25-N-02（观察）** 夜间作用域仅外壳页；**整体产品验收仍判否**；该包自本轮起为**冻结交付基线**，后续改动须重新验收（[OPEN-ISSUES-FINAL §15](issues/OPEN-ISSUES-FINAL.md)）。

## 6. 合规声明

未绕过 DRM/签名/认证/付费墙，未提取第三方密钥或令牌；未复制原版受版权保护的正文与品牌素材（复刻正文/评论/分类均为自写 mock）；未冒用真实账号与支付服务。
