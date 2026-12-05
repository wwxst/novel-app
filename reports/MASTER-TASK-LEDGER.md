# 项目总任务台账（MASTER TASK LEDGER）

> **历史台账，已停止作为实时状态源**：本文顶部阶段表是早期 P0–P7 快照，表中的「进行中 / 未开始」不能代表当前状态；后续 P8–P25 记录也属于历史执行证据。当前状态只看 [PROJECT-STATUS](../docs/PROJECT-STATUS.md)。

> 权威实时状态见 Team Task Board（team_task_list）。本文件是给人看的汇总快照，随阶段更新。
> 状态：`未开始` / `进行中` / `已完成` / `阻塞` / `未通过`

## 阶段与分工

| 阶段 | 任务 | 负责人 | 证据 | 状态 | 备注 |
|---|---|---|---|---|---|
| P0 | 环境基线（REA/设备/APK） | lead | `reports/environment-baseline.md` | 已完成 | REA MCP 未注册，改用官方 CLI |
| P1-A | APK 静态结构：组件/路由/资源/原生库 | apk-static | `research/apk-analysis/`（5 份） | 已完成 | 656 组件/244 自有页面/深链/7 CSS |
| P1-G | 数据与本地存储 | data-storage | `research/reverse-engineering/storage-*`、`data-*` | 已完成 | Room 6 库 51 表、MMKV 设置、三层缓存 |
| P1-B | 页面清单 + 功能地图 + 导航 | product-static | `research/page-inventory/`、`research/product-map/` | 已完成（含 Q1 修订） | 244 页面、22 业务域、Q1 22 条问题已回应 |
| P2-C | 视觉规范与截图（010–045） | ui-visual | `design-spec/original/`、`research/screenshots/index.md` | 基本完成 | Q3 复核 29 项不通过，正在重采 047–069 |
| P2-D | 交互行为与反馈 | interaction | `research/interaction-records/`（3 份 + 137 帧） | 已完成 | 52 条交互；关键：详情=扉页、左滑进正文 |
| P2-E | 阅读器专项 | reader | `design-spec/original/reader-spec.md` v2 等 | 已完成 | 24dp 字号/138px pitch/14 行/7 主题/锚点 |
| P2-F | 业务状态 + 导航事实裁决 | business | `research/product-map/state-*` | 进行中 | adb 故障后改 MuMuManager sh 通道 |
| P2-H | 性能与兼容性 | 待分配 | `reports/performance-baseline.md` | 未开始 | 等设备空闲 |
| P3-I | 技术架构选型 | architect | `architecture/`（5 份） | 已完成 | Kotlin+XML View+自绘阅读器，13 模块/19 任务 |
| P4-W0 | 骨架/模型/分页逻辑/Mock/Token | impl-foundation | `implementation/android/BUILD-STATUS.md` | 已完成 | 13 模块、66 测试、APK 6.4MB |
| P4-W1A | 数据层 + 主框架 + App 集成 | impl-data-shell | `WAVE1-STATUS.md` | 已完成 | 192 测试全绿，接口冻结 |
| P4-W1B | 阅读器引擎 + UI + 设置/目录/进度 | impl-reader | `WAVE1-READER-STATUS.md` | 已完成 | 54 测试，5 种翻页、自绘分页 |
| P4-W1C | 首页 + 详情扉页 | impl-home | `WAVE1-HOME-STATUS.md` | 进行中 | |
| P4-W1D | 搜索 + 书架 + 我的 | impl-secondary | `WAVE1-SECONDARY-STATUS.md` | 进行中 | |
| P5 | 集成 + 视觉对照 + 独立验收 | 待分配 | `tests/`、`comparison/` | 未开始 | 依赖 W1C/W1D |
| P6-Q1 | 产品质疑 | challenger-product | `issues/Q1-*` | 已完成 | 22 条（P0 3），产品组已逐条回应 |
| P6-Q3 | 视觉/交互质疑 | challenger-visual | `issues/Q3-*` | 已完成 | 83 项复核，29 项不通过 |
| P6-Q2 | 技术质疑 | 待分配 | `issues/Q2-*` | 未开始 | 等实现完成后 |
| P7 | 最终报告与问题清单 | lead | `reports/`、`issues/` | 未开始 | |

## 已确认事实（可被引用）

- 目标包：`com.dragon.read.oversea.gp` 7.4.3.32 (74332)，海外 GP 变体；minSdk 21 / targetSdk 35。
- 组件规模：655 Activity / 171 Service / 49 Receiver / 35 Provider / 223 权限 / 145,058 类 / 21,871 资源（REA Evidence `ev_b56c6f80...`）。
- 设备：MuMu Android 15（API 35），参考档 1080x2400@420dpi，font_scale 1.0，serial `emulator-5554`，adb root 可用。
- 首页可正常加载真实服务端内容；首次启动流程与首页/tab 结构已截图（`001`–`009`）。
- 首页推荐榜为横向分页（4 本/页，右侧窥视下一列）。底部 tab 由服务端配置驱动（观察到 分类→短剧 变化）。

## 环境限制（必须写进所有报告）

- 模拟器 ARM 转译环境，性能绝对值不代表真机。
- 未登录账号；登录/会员/支付相关能力可能无法动态验证。
- 未做网络抓包；不绕过 TLS/认证/DRM。

## 下一步（按序）

1. Wave 1 三份静态报告回收 → 建立页面/组件索引。
2. 依据静态路由表启动 Wave 2 动态分组（C/D/E/F/H），用设备锁串行访问设备。
3. 争议与缺口提交独立质疑 Agent。
4. 架构选型 → 实现 → 四轮质量检查 → 独立验收。

## 轮次摘要（P8–P21）与 APK 指纹链

> 上表「阶段与分工」是 2026-11-23 16:30 的快照（P0–P7）；P8 之后的实际状态**以下表为准**。
> 口径：时间 Asia/Shanghai（各轮记录文档首部）；「独立」= 非开发组的验收/复核方；测试数为各轮文档记录值，**计数口径随轮次演进（次执行 / 条记录），跨轮不可直接相减比较**。
> 上接 P7-R（task-25，独立复测包 8,259,753 B / `E337241E…A27B70E`）。

| 轮次 | 时间 | 任务（task / owner） | 结果与判定 | 测试 | APK（大小 / SHA-256） |
|---|---|---|---|---|---|
| P8 | 18:16–18:30 | task-26 清理剩余 ACC P2/P3 + 设备复验（impl-final） | 6 项修复 + 设备复验通过；`implementation/android/FINAL-FIXES.md` | 668 次执行 / 128 套件 / 0 失败 | 8,259,753 B / `9A1B9485…21E7DC` |
| P9 | 18:31–18:55 | task-27 独立终验 + 视觉对照 v2（finalcheck，**独立**） | 6/6 组通过、34/36 点通过、0 新增缺陷、crash=0；`tests/acceptance-final.md` | — | 复核 P8 包 `9A1B9485…21E7DC` |
| P10 | 18:42–19:06 | task-28 视觉收敛 6 项（impl-visual2） | 顶部 `#EDF6EB`/44dp 悬浮球/搜索白底/榜单头/封面 3:4/书架 chips；`VISUAL-FIXES.md`、对照 v3 | 702 次执行 / 136 套件 / 0 失败 | 8,259,817 B / `8D61714F…4C6C` |
| P11 | 19:01–19:20 | task-29 搜索入口双列热榜（impl-search） | 热搜 13 / 漫剧 8、双列 222+8+257dp、「查看更多」真实展开；`SEARCH-FIX.md`、对照 v4 | 714 次执行 / 138 套件 / 0 失败 | 8,259,817 B / `5F04CC16…2AD1F` |
| P11-复核 | 19:13–19:2x | task-30 最终独立复核与终局判断（final-verify，**独立**） | 双列/Back/查看更多/回归全通过；五维判定「整体产品验收不满足」；`tests/final-verdict.md` | — | 复核 P11 包 `5F04CC16…2AD1F` |
| P12 | 19:21–19:40 | task-31 最后 1×P1（听书悬浮球）+ 3 条 P2 视觉（impl-final2） | 听书球 147×147px/我的宫格线性图标/亮度滑杆/详情书评；`FINAL-VISUAL.md`、对照 v5 | 768 次执行 / 0 失败 | 8,259,817 B / `F221CD61…EAE84` |
| P13 | 19:39–20:00 | task-32 P12 独立复核 + 终局判定（fv3，**独立**） | **P0=0 / P1=0**、5 组指标 0.00pp 复现、crash=0；新发现 P13-D-01（P2）；`tests/final-verdict-v2.md` | — | 复核 P12 包 `F221CD61…EAE84` |
| P14 | 19:55–20:15 | task-33 修复状态提示层 D-01（impl-status） | 父层可见性根因 + 层级置顶双修；首/末页、听书降级、加书架提示设备可见；`STATUS-OVERLAY-FIX.md` | 736 次执行 / 0 失败 | 8,259,817 B / `DCE391A9…0BDA5` |
| P15 | 20:11–20:35 | task-34 首页/榜单/书架视觉收敛（impl-p15） | 首页 46.75→**41.83%**、榜单 29.46→**24.58%**、书架 54.29→**48.85%**；`VISUAL-P15.md`、对照 v6 | 796 / 0 失败 | 8,259,817 B / `1360194A…FBEC` |
| P16 | 20:33（清单落盘 mtime） | task-35 汇总最终未完成清单（issues-final） | 四类归档：A 111 / B 27（P1 1·P2 14·P3 12）/ C 8 组 / D 13 域；`issues/OPEN-ISSUES-FINAL.md`、`FINAL-REPORT.md §4` | — | 无新包（沿用 P15） |
| P17 | 20:34–20:47 | task-36 修复 B 类高优先级可修项（impl-bfix） | 错误态文案/重试 loading/详情关注+更多/ACC-008 设备复核/P1-07 裁决 fixed/ACC-012 复测 4 条；`BFIX.md`、`issues/P1-07-chapter-title-verdict.md` | **840 条记录 / 0 failed / 0 errors** | **8,260,129 B / `8C7020B95C53A18209303CBE62C453A231C4F7BD530093F75077578457908541`** |
| P18 | 20:47– | task-37 台账与最终报告回写（docs-sync） | 本节 + `OPEN-ISSUES-FINAL.md §9`（关闭 B-01/B-12、ACC-012 复测状态、B 类 27→25 且 P1 归零）+ `FINAL-REPORT.md` 同步 | — | 无新包（P17 包为最新） |
| P19 | 20:49–21:12 | task-38 继续关闭 B 类 P2（impl-bfix2） | 关闭 B-03/B-06/B-07/B-10/B-11（书架登录条 + 今日已读真实链路 + 4 真实子 Tab、我的搜索条 755×99 + 轮播、详情听书胶囊 106×70、阅读器听书球 147×147、亮度 63/77、书架/搜索错误态）；`BFIX2.md`、`OPEN-ISSUES-FINAL.md §10` | 903 testcase / 0 failed | 8,260,129 B / `026785270DC4C4B4BD46856396760B278D80C477EFF5C1104127AF6B90806D90` |
| P20 | 21:13–21:50 | task-39 P14–P19 独立复测与终局判定 v3（fv4，**独立**） | 对 P19 包逐项设备复测通过（P14/P15/P17/P19 + 回归；P15 书架指标口径漂移已量化）；P0=0/P1=0、0 crash/ANR；首页/榜单指标与 v6 差 0.01pp，书架 51.75% 口径漂移已量化（N-01）；五维 4 满足/高保真不满足，整体验收仍判否；`tests/final-verdict-v3.md`、`OPEN-ISSUES-FINAL.md §11` | — | 复核 P19 包 `02678527…06D90`（无新包） |
| P21 | 21:31–21:52 | task-40 关闭 B 类剩余项与未复测项（impl-bfix3） | 关闭 B-05（ACC-012 ⑥⑦）/B-08/B-09；阅读器错误态可达且整页同首页口径；B-01 逐条计数 13/8 + 展开 14；3 条视觉细节（书架空态几何、书架 header 图标、我的月亮/汉堡 24dp 自绘；⋮ 点列偏高 4px 登记 P3）；B 类 20→17、A 118→121；`BFIX3.md`、`OPEN-ISSUES-FINAL.md §12` | **919 testcase / 0 failed / 0 errors** | **8,260,129 B / `AB197BD3B72E5F5A6C08421FD40A0DD171194535C9B1ADA8D34DB344E9DEBF12`** |
| P22 | 21:53– | task-41 台账与最终报告回写（docs-sync2） | 本节 P19–P21 行 + `FINAL-REPORT.md §1/§5/§3/§4` 同步；`OPEN-ISSUES-FINAL.md §12` 核对（B-05/B-08/B-09 已记录，无遗漏、未改动） | — | 无新包（P21 包为最新） |

### APK 指纹链（按轮次顺序，可逐跳核对）

```
P7-R  E337241E2E72743938D78DA93D6B5804B898D9CA27AAF21BA37C6C389A27B70E  8,259,753 B
P8    9A1B94857EB419F4EDBABD5B9FF63C6329ECC46727A73B815F3B3C2FC921E7DC  8,259,753 B  ← P9 独立复核此包
P10   8D61714F584EDD553D4E02EA22E0DC053EE4171D89D09117A9FF32EC349A4C6C  8,259,817 B
P11   5F04CC1640E86A168FCACCF92CDB9CF819379513629F630FEF21246519D2AD1F  8,259,817 B  ← P11 独立复核此包
P12   F221CD6120694A5C73B511A6D6DACDD25A49ADE62A60FBE5417FEE69EACEAE84  8,259,817 B  ← P13 独立复核此包
P14   DCE391A93A8D6FC5D02C2FB21404EB7751798ADCF1B2F7AA20DF572300A0BDA5  8,259,817 B
P15   1360194A885BC4D008D9D7E94FC2916A78BC25F5CC7EB0292A643C0BFB60FBEC  8,259,817 B
P17   8C7020B95C53A18209303CBE62C453A231C4F7BD530093F75077578457908541  8,260,129 B
P19   026785270DC4C4B4BD46856396760B278D80C477EFF5C1104127AF6B90806D90  8,260,129 B  ← P20 独立复核此包
P21   AB197BD3B72E5F5A6C08421FD40A0DD171194535C9B1ADA8D34DB344E9DEBF12  8,260,129 B  ← 当前最新（P22 回写时 host Get-FileHash 与 BFIX3 §0/§7、设备内 sha256sum 同值）
```

> 说明：P9/P11-复核/P13/P20 为独立复核轮、P16/P18/P22 为汇总/回写轮，均不产新包；P17/P19/P21 包大小均为 8,260,129 B（P17 较 P15 +312 B 为新增 `LoadingFeedback`/关注仓库/简介弹层与用例所致，P19/P21 为新增代码与用例、大小未变）。**P14/P15/P17/P19 的改动已由 P20（fv4）对 P19 包 `02678527` 独立设备复测通过；P21 包 `AB197BD3` 仍为开发组设备抽验 + 单测，尚无独立验收组复测** —— 这是当前交付口径的唯一未闭环点（P21 的 B 类 20→17、A 118→121 为自验口径，见 `OPEN-ISSUES-FINAL.md §12`）。<br>（注：本段为 P22 时段快照；其中「P21 包尚无独立验收组复测 / 唯一未闭环点」已由 P23、P25 闭环，**以下节为准**。）

## P23–P25 轮次（2026-11-23 21:57–22:40）与 APK 指纹链续

> 接上节；P22 之后 P23 为独立复测轮、P24 为修复轮（产新包）、P25 为独立终验轮（不产新包）。上节末段「P21 包 `AB197BD3` 尚无独立验收组复测 / 唯一未闭环点」**已由 P23（对 `AB197BD3`）与 P25（对 `a65cfc75`）闭环**，以本节为准。

| 轮次 | 时间 | 任务（task / owner） | 结果与判定 | 测试 | APK（大小 / SHA-256） |
|---|---|---|---|---|---|
| P23 | 21:57–22:06 | task-42 P21 交付包独立复测与终局判定 v4（fv5，**独立**） | P21 五项关闭 + 三条视觉细节**独立复测全部通过**（附量取更正 P23-N-01/02/04；B-08/B-09/B-05/B-01/B-03 阅读器分支升级「独立复核通过/补证」）；P0=0/P1=0、0 crash/ANR；整体验收仍判否；`tests/final-verdict-v4.md`、`OPEN-ISSUES-FINAL.md §13` | — | 复核 P21 包 `AB197BD3…BF12`（无新包） |
| P24 | 22:09–22:27 | task-43 修复 P23 登记 4 项 P3（impl-nfix） | 月亮描边月牙 46×47、书架空态橙按钮帧像素 281×95（554–834）、1.30x「22分类」单行且 1.0x 不变、书架空态「为你推荐」最小实现（非完整复刻，V-SHELF-04 仍开放）；`implementation/android/NFIX.md`、`OPEN-ISSUES-FINAL.md §14` | **937 testcase / 0 failed / 0 errors**（176 XML；新增 `ShelfRecommendTest` debug/release 2 个 XML） | **8,260,129 B / `a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`** |
| P25 | 22:28–22:40 | task-44 冻结包独立终验与终局判定 v5（fv6，**独立**） | 对 `a65cfc75` 独立装机（`pm clear` + COLD 280ms）：P24 四项**全部独立终验通过**（橙按钮 554–834 与原版帧逐像素、月亮 46×47、1.30x 单行、详情帧与 P24 B05 逐字节相同）；全链路回归通过；P0=0/P1=0、0 crash/ANR；**新增 P25-N-01（P3，未修，夜间空态按钮对比度 ≈1.06:1）与 P25-N-02（观察，夜间作用域仅外壳页）**；整体验收仍判否；`tests/final-verdict-v5.md`、`OPEN-ISSUES-FINAL.md §15` | —（独立终验未重跑单测；937 条沿用 P24 记录作参考） | 复核冻结包 `a65cfc75…6D995A`（无新包） |

### 指纹链续（…→ `AB197BD3` → `a65cfc75`）

```
P21   AB197BD3B72E5F5A6C08421FD40A0DD171194535C9B1ADA8D34DB344E9DEBF12  8,260,129 B  ← P23 独立复测此包
P24   a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a  8,260,129 B  ← P25 独立终验此包（冻结交付基线）
```

### 冻结声明（P25 后）

- **项目冻结**：冻结交付基线 = **`a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`（8,260,129 B）**；P25 独立终验确认 **P0=0 / P1=0、937 testcase 记录 0 failed（P24 构建记录）、0 crash/ANR**，但**整体产品验收仍不满足（判否）**：残余 P2/P3（B 18 = P1 0/P2 10/P3 8，含 P25-N-01）、high-fidelity 整页指标未收敛、C 类 mock/素材差异、D 类 13 域覆盖缺口未消除。
- **后续任何改动**（含文案/常量/资源/依赖的「小改动」）都**必须重新构建并重新独立验收**，本冻结结论随即失效；不得以「改动很小」沿用本终验。口径与证据见 `tests/final-verdict-v5.md` §7 与 `issues/OPEN-ISSUES-FINAL.md` §15.5–§15.6。

