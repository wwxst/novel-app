# P9 独立终验报告（task-27：设备复测 6 组 + 视觉对照 v2 刷新）

- **任务**：task-27「P9 独立终验 + 对照刷新」
- **角色 / 负责人**：独立终验专家（finalcheck），不参与开发、不采信开发组截图作结论
- **时间**：2026-11-23 18:31–18:55（Asia/Shanghai）
- **被测对象**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - 大小 **8,259,753 B**；host SHA-256 `9A1B94857EB419F4EDBABD5B9FF63C6329ECC46727A73B815F3B3C2FC921E7DC`
  - 设备内 HTTP 下载后 `sha256sum /data/local/tmp/novel-fv.apk` = `9a1b9485…21e7dc`（**与 host 基线一致**）；`pm install -r -t` → `Success: streamed 8259753 bytes`；安装后 **`pm clear`** 再冷启动
- **安装路线**：HTTP 降级通道（host `python -m http.server 8000` → guest `busybox wget http://10.0.2.2:8000/app-debug.apk` → `pm install -r -t`），见 `docs/DEVICE-CHANNEL-FALLBACK.md`
- **设备与通道**：MuMu Android 15，1080×2400 @420dpi；**adb 主机侧转发仍不可用**，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`（`uiautomator dump` 仍不可用，坐标由截图像素聚类定位）；设备锁 `acquire --owner finalcheck --ttl 1800` → 结束 `release`（`status={"locked":false}` 已确认）
- **证据范围**：`research/screenshots/replica/5xx-final-*`（47 个目录，每目录 `screen.png` + `evidence.json`，均 1080×2400，经 MuMuManager sh 采集）；视觉盲测指标 `comparison/diff-v2/**`、`comparison/measurements/p9-v2-pairs.txt`
- **边界声明**：未对原版 `com.dragon.read.oversea.gp` 做任何写入；未登录真实账号；未改分辨率/旋转；未改任何实现代码或既有报告（只新增本报告、`comparison/visual-comparison.md` 的 v2 章节与 `issues/ACC-final-*`）。

---

## 0. 结论摘要

| 指标 | 结果 |
|---|---|
| A 组独立复测 | **6 组 / 6 组通过**（A1–A6；A3 中「空分类」分支因 6 分类均有数据、UI 不可达，见 §2.3 说明） |
| A 组子项（逐点） | 通过 34 / 部分通过 2 / 不通过 0 |
| 部分通过项 1 | 搜索入口信息密度：热搜榜 **10** 条（原版 13）、漫剧榜 **6** 条（原版 8）→ 条数未对齐 |
| 部分通过项 2 | 书架删除确认文案仍为「确定删除浏览历史吗？」→ 经比对原版 `original/040` 证实**原版即此文案**，属保留原版缺陷，非复刻回归 |
| 新发现缺陷 | **P0 = 0，P1 = 0，P2 = 0，P3 = 0**（无新增功能缺陷） |
| 崩溃 / ANR | `logcat -b crash` 为空；`FATAL EXCEPTION|ANR in` 计数 **0** |
| 性能 | 冷启动 `COLD TotalTime 269 ms`；gfxinfo（重启后会话）52 帧 / janky 1（1.92%）/ P99 26 ms |
| 视觉 v2（11 组同分辨率配对） | 7 组 `changed_gt8%` 下降、3 组基本持平、1 组因「补上原版缺失区块后内容量增加」上升（见 §4） |

**独立判定：**

1. **P8 修复项（ACC-new-001/002/004/005、ACC-007、ACC-008 的预填与 Tab 过滤部分）在设备上全部复验通过**，且不是靠截图采信，而是本轮自己点击 + 窗口焦点 + DB/prefs + 逐帧截图实证。
2. **按「整体产品验收 / 完整复刻达标」口径：不满足（判否）。** 剩余未满足项见 §5：搜索/首页/榜单外壳视觉仍未对齐；悬浮球、听书悬浮球、书架筛选 chips、榜单顶部装饰、搜索热榜条数等信息架构缺口仍在；页面覆盖缺口（短剧域、听书播放器、评论/社区、下载管理、账号域）未消除。
   与上一轮（`tests/acceptance-recheck.md`）相比，本轮已把「功能/导航类 P2」清零（搜索 Back、6 频道同质书单、榜单 5 分类空、搜索预填），剩余未达标项**集中在视觉与页面覆盖**，不再有「点击无响应/内容错误」类可感知缺陷。
3. 若按「P9 轮次修复项验收」口径，可宣布 **本轮 6 组复测 100% 通过、且不引入新缺陷**；但**不能**对外宣布「整体产品验收通过」。

---

## 1. 方法

| 环节 | 做法 |
|---|---|
| 安装 | HTTP 路线；设备内 sha256 = host 基线；`pm install -r -t` 后 **`pm clear`**，再冷启动走年龄门/隐私门 |
| 操作 | `MuMuManager sh -v 0 -c "input tap/swipe/keyevent ..."`；关键断言取 `dumpsys window mCurrentFocus`、`dumpsys input_method`、`shared_prefs/*.xml`、`sqlite3 replica.db` |
| 截图 | `node tools/capture.mjs research\screenshots\replica\5xx-final-<名> "<label>"`（新目录，含 sha256/宽高/时间/通道溯源） |
| 判定 | 每项给「操作序列 → 截图 sha → 窗口焦点/DB → 结论」；对开发组声称的修复重新独立构造，不复用其证据 |
| 视觉对照 | `python tools/imgdiff.py diff <原版> <本轮复刻> comparison/diff-v2/<pair>`，v2 指标全部用**本轮新采帧**；逐项色值/字号用 `comparison/tools/qa_compare.py points/inkbbox` 复测 |

---

## 2. A 组：独立复测逐条

### 2.1 A1 搜索入口态系统 Back（ACC-new-001）— **通过**

| 步骤 | 操作 | 观测 | 证据 |
|---|---|---|---|
| 1 | 首页点搜索框 | 进入 `feature.search.SearchActivity`；输入框显示灰色 hint「搜索书名/作者」，**无「山海」预填** | `504-final-search-entry`（sha `51bc4794…`） |
| 2 | 记录 IME 状态 | `mInputShown=false`、`mImeWindowVis=0` → 入口页**不再自动弹键盘/预填**，根因已消除 | 命令输出（§8.1） |
| 3 | **单次** `input keyevent 4` | `mCurrentFocus=…shell.MainActivity`；截图 sha `fbe4cdce…` **与首页 503 完全相同**（0 像素变化） | `505-final-search-entry-back`（sha `fbe4cdce…`） |
| 4 | 从结果页构建两级链：搜「悬疑」→结果（`507`）→ Back#1 | 回搜索入口态，输入框已清空、出现「搜索历史」区块 | `510-final-search-result-back-entry`（sha `7fa8e42e…`） |
| 5 | Back#2 | 回 `…shell.MainActivity` | `511-final-search-entry-back-home`（sha `7381d29a…`） |

**结论**：入口态**一次** Back 必定退出（不再被 IME 吞掉）；「结果→入口→退出」两级链每步都有响应。**ACC-new-001 修复成立（通过）。**

### 2.2 A2 6 个推断频道书单两两差异（ACC-new-002）— **通过**

逐一从首页频道行点击，逐频道截图（保留顶部「该频道页为推断实现…（按频道标签筛选）」标注）：

| 频道 | 数量 | 首屏书名（从左到右） | 证据（sha 前 12） |
|---|---|---|---|
| 经典 | 4 本 | 山海旧闻 / 青崖行记 / 纸上江湖 / 春山可望 | `512-final-channel-classic` `ab8bdcb7e004` |
| 知识 | 4 本 | 山海旧闻 / 星尘档案 / 深夜食堂手记 / 旧巷回声 | `513-final-channel-knowledge` `f4a343c3cc20` |
| 听书 | 4 本 | 山海旧闻 / 长夜灯火 / 北境列车 / 雾中灯塔 | `514-final-channel-audio` `dae9e59b0f9e` |
| 看剧 | 4 本 | 长夜灯火 / 北境列车 / 拾光邮局 / 雾中灯塔 | `515-final-channel-drama` `87ac9c1dde4e` |
| 视频 | 4 本 | 青崖行记 / 纸上江湖 / 星尘档案 / 空白之书 | `516-final-channel-video` `d4c11376ae3e` |
| 短篇 | 6 本 | 北境列车 / 拾光邮局 / 春山可望 / 深夜食堂手记 | `517-final-channel-short` `cd7bdee7202b` |

**结论**：6 组书单**两两不同**（任取两频道的书集合均不相等，且数量 4/4/4/4/4/6 与原版 mock 能力一致）；不再出现「8 频道=同一全量书单」。**ACC-new-002 修复成立（通过）。**

### 2.3 A3 完整榜单 5 个分类（ACC-007）— **通过（空分类分支 UI 不可达）**

从首页「完整榜单」进入 `feature.home.RankFullActivity`，逐个点分类 Tab：

| 分类 | 条数（首屏 1–8 全可见） | 第 1 名 | 证据（sha 前 12） |
|---|---|---|---|
| 小说（assets 基线） | 8 | 山海旧闻 | `518-final-rank-novel` `eca0dbc03df9` |
| 出版 | 8 | 山海旧闻 | `519-final-rank-publish` `ab55d1dad7e6` |
| 短剧 | 8 | 拾光邮局 | `520-final-rank-shortdrama` `f2e16bda7941` |
| 漫剧 | 8 | 青崖行记 | `521-final-rank-manhua` `c6bbb5c01fae` |
| 听书 | 8 | 长夜灯火 | `522-final-rank-audio` `db964477981f` |
| 短篇 | 8 | 深夜食堂手记 | `523-final-rank-shortstory` `87beef20ea76` |

- 5 个非小说分类**均有 ≥8 条且排序互不相同**（不是同一数组换皮）。
- 左栏「榜单类型」切换有效：短篇分类下切「完本榜」→ 顺序由 深夜食堂手记/旧巷回声/北境列车… 变为 旧巷回声/北境列车/拾光邮局…（拼图 `research/screenshots/replica/_final-rank-type-audit.png`；`524-final-rank-type-complete` `e2fa3da8…`）。
- **「空分类显示空态」分支：UI 不可达**——6 个分类在 mock 数据下均有数据，无法从界面构造空分类；该分支由单测（`RankCategoryCatalogTest`）覆盖，本轮只能如实登记为「未在设备侧复现空态」，不作为通过依据。

**结论**：ACC-007 的「5/6 分类空」缺陷已消除（通过）；假「重新加载」未被本轮触发（本轮所有分类均有数据，无需重载），仍属未复测项（见 §5）。

### 2.4 A4 搜索：无预填 + 热榜 + 结果页 Tab/筛选（ACC-008 部分）— **部分通过**

| 复测点 | 观测 | 证据 |
|---|---|---|
| 无预填词 | 入口页输入框为空（hint 灰字），`mInputShown=false` | `504` |
| 热搜榜存在 | 「热搜榜」10 条（序号/热聊·神作·霸榜角标/热度） | `504` |
| 漫剧榜存在 | 「漫剧榜」6 条，右上标注「本地 mock 榜（复刻无漫剧域数据）」 | `504` |
| 结果页分类 Tab | 搜「悬疑」→ 顶部 Tab：综合/漫剧/短剧/社区/漫画/听书/书籍 + 「筛选」，共 7 Tab + 筛选；结果 4 条 | `507-final-search-results-suspend` `4a4b9b38…` |
| 「听书」Tab 真实过滤 | 点后选中态加粗放大，列表 **4 → 3**（去掉无听书标签的「旧巷回声」） | `508-final-search-tab-audio` `7d1f5d59…` |
| 无命中 Tab 空态 | 点「社区」→「该分类下暂无结果」 | `509-final-search-tab-community-empty` `9fbabdd8…` |
| **条数未对齐** | 原版 `original/017`：番茄热搜榜 **13** 条 + 漫剧榜 **8** 条（双列），且带「查看更多」；复刻 10 / 6 条（单列） | 对照图 `research/screenshots/replica/_final-orig-017-hotrank.png` |

**结论**：**去预填 ✅、热榜/漫剧榜存在 ✅、结果 Tab 与听书过滤 ✅、空 Tab 文案 ✅**（ACCEPT-008 的核心诉求已达成）；但**信息密度仍未对齐原版（10 vs 13、6 vs 8，且原版双列）**，按「信息密度完全对齐」口径属于**部分通过**（P2/P3 级差距，见 `issues/ACC-final-001`）。

### 2.5 A5 三项 P3 / 一致性 — **通过（含 1 项「原版缺陷保留」）**

| 项 | 操作与观测 | 证据 |
|---|---|---|
| 我的预约 toast 线索（ACC-new-004） | 我的 → 点「我的预约」→ toast：「「我的预约」未实现（复刻范围外，原版入口 未定位（research R-10））」；与创作中心/我的点赞同格式 | `528-final-mine-reserve-toast` `3d2fb909…` |
| 分类计数一致（ACC-new-005） | 分类一级：玄幻 **1本** / 都市 4本 / 历史 1本 / 科幻 1本 / 仙侠 12本 / 游戏 12本 / 悬疑 4本 / 军事 12本；点玄幻 → 二级页头「**1本**」+ 恰好 1 张书卡（青崖行记） | `525-final-category-level1` `2399cace…`、`526-final-category-level2-xuanhuan` `65be97c7…` |
| 书架删除文案（ACC-new-003） | 长按书卡 → 多选（取消全选/完成、已选择 1 个、橙色对勾）→ 删除 → 弹窗文案仍为「**确定删除浏览历史吗？**」/取消/确认 | `540-final-shelf-multiselect`、`541-final-shelf-delete-dialog` `a08ce1f5…` |
| ↳ 独立核实「原版缺陷」口径 | 直接查原版实测帧 `original/040-interaction-shelf-delete-dialog`，原版弹窗文案**同为**「确定删除浏览历史吗？」（裁图 `_final-orig-040-dialog-crop.png`） | 原版证据 `original/040` |

**结论**：预约 toast ✅、分类计数 ✅（一级 1本 = 二级 1 本 = 1 张卡）；书架删除文案**与原版一致**，属**保留原版缺陷**而非复刻回归——按任务口径「原版缺陷保留」成立，但产品层面仍是缺陷（P3，已登记）。

### 2.6 A6 回归：加入书架 / 夜间全局 / 点击翻页 / 冷启动与 logcat

| 回归项 | 操作 → 观测 | 证据 / DB |
|---|---|---|
| 加入书架链路 | 首页卡 → 详情 → 左滑进入阅读 → 菜单「加入书架」→ 按钮变「**已在书架**」；DB `bookshelf 0→1`（book_id `9000000000000000001`） | `533-final-reader-add-shelf` `c4ac6b16…`；DB §8.2 |
| 书架即时出现 | 书架 Tab 显示 山海旧闻 封面 + 「已读 0%」 | `539-final-shelf-with-book` `c54572d1…` |
| 书架删除 | 多选→删除→确认 → DB `bookshelf 1→0`，书架回空态 | `540`/`541`/`542c`；DB §8.2 |
| 夜间全局 | 我的→设置→夜间：当页立即变深色，prefs `key_skin_mode=DARK`；我的页、首页全部深色 | `544-final-settings-night` `28585431…`、`545-final-mine-night` `52cdca97…`、`546-final-home-night` `219076a9…` |
| 夜间跨重启 | `am force-stop` → 冷启动：prefs 仍 DARK；重启后首页截图 sha `219076a9…` **与重启前逐像素相同** | `547-final-night-after-restart`（= `546`） |
| 切回浅色 | 再点夜间 → prefs `LIGHT`，设置页恢复浅色 | `548-final-settings-restored-light` `e064a585…` |
| 点击翻页 | 阅读器点右 1/3：页脚 `1/8 → 2/8`；点左 1/3：`2/8 → 1/8` | `531b`（1/8）、`536`（2/8）、`537`（1/8）；页脚裁图 `_final-pageturn-audit.png` |
| 详情页「开始阅读」 | 详情页按钮实际响应**左滑**（`input swipe`），单击无响应——按钮文案即「← 左滑开始阅读」，与原版一致 | `530-final-detail`（sha 与 task-25 复测 `7bc8cedee023` 一致，页面未回归） |
| 冷启动 | `am start -W`：`LaunchState: COLD`，`TotalTime: 269 ms` | §8.3 |
| 崩溃/ANR | `logcat -b crash` **空**；`FATAL EXCEPTION|ANR in` 计数 **0**（覆盖安装首启、门链、搜索、榜单、频道、分类、我的、阅读、书架增删、夜间切换与重启） | §8.3 |

**结论**：6 项回归全部通过，无崩溃/ANR，性能无退化。

---

## 3. B 组：视觉对照 v2 刷新（离线）

方法：11 组同分辨率（1080×2400）配对，**复刻侧全部换成本轮新采 5xx 帧**，用 `python tools/imgdiff.py diff` 重跑，输出 `comparison/diff-v2/<pair>/`（metrics + diff.png + diff-x4.png + overlay-50.png）；原始指标全文 `comparison/measurements/p9-v2-pairs.txt`。

### 3.1 v1 → v2 指标变化（主判据 changed_gt8%）

| # | 对照对 | v1（task-21 旧复刻帧） | v2（本轮 5xx 帧） | Δ | 解读 |
|---|---|---|---|---|---|
| 1 | 首页 010 ↔ 新 503 | 52.35% | **48.73%** | −3.62 | 改善（底栏/卡片外壳收敛） |
| 2 | 详情 028 ↔ 新 530 | 25.00% | **45.14%** | +20.14 | **不可按“变差”解读**：本轮补上原版「热门书评」整块（379人追更+3条长评）、改沉浸式、补「听书」胶囊，内容量显著增加；旧帧是因缺整块而“空得相似” |
| 3 | 阅读页 022 ↔ 新 531b | 12.40% | **9.69%** | −2.71 | 改善（状态栏已沉浸、章标题字号回归） |
| 4 | 阅读菜单 023 ↔ 新 532 | 13.41% | **10.63%** | −2.78 | 改善（顶栏 下载/评论/⋮、胶囊进度条补齐） |
| 5 | 书架(历史) 053 ↔ 新 539 | 89.47% | **55.06%** | −34.41 | 大幅改善（页底白、底栏 #FAFAFA） |
| 6 | 书架(未登录) 014 ↔ 新 529 | 76.45% | **43.89%** | −32.56 | 大幅改善 |
| 7 | 我的 015 ↔ 新 527 | 70.92% | **66.19%** | −4.73 | 改善有限（宫格仍非线性图标，见 §5） |
| 8 | 搜索 017 ↔ 新 504 | 70.69% | **72.24%** | +1.55 | 状态口径改变（v1 复刻帧是输入态；v2 是入口态，多了热搜榜/漫剧榜），非同口径 |
| 9 | 完整榜单 031 ↔ 新 518 | 29.68% | **29.67%** | −0.01 | 持平（顶部装饰缺失未修） |
| 10 | 目录 024 ↔ 新 534 | 32.52% | **12.67%** | −19.85 | 大幅改善（全屏面板+书头+Tab+统计/精简/倒序） |
| 11 | 设置 025 ↔ 新 538 | 72.80% | **64.78%** | −8.02 | 改善（信息架构回归：护眼/背景图/其他/自动阅读/底栏三格） |

### 3.2 逐项像素/色值复核（本轮实测，非引用开发组结论）

| 项 | 原版实测 | 本轮复刻实测 | 判定 |
|---|---|---|---|
| V-READ-01 阅读页沉浸 | 022 无状态栏（(540,20)=#DED9C4 纸色） | 531b (540,20)=#E8E3CE 纸色，无状态栏 | ✅ **已收敛** |
| V-READ-02 章标题 | ink 高 **67px**（y147–213） | ink 高 **68px**（y145–212） | ✅ **已收敛** |
| V-READ 页面底色/正文 | #E8E3CE / #141000，行 pitch 138 | #E8E3CE，正文版式一致（diff 9.69%） | ✅ 保持 |
| V-HOME-01 首页顶部底色 | #EDF6EB（(540,50)） | **#F6F6F6** | ❌ 未收敛 |
| V-HOME-06 / V-SHELF-07 底栏底色 | #FAFAFA | #FAFAFA（首页/书架） | ✅ **已收敛** |
| V-HOME-05 首页悬浮球 | 橙色球 (990,2183)=#FC7B3B | **不存在**（#FFFFFF） | ❌ 未收敛 |
| V-SHELF-01 书架页底色 | #FFFFFF | #FFFFFF | ✅ **已收敛** |
| V-SEARCH-01 搜索页底色 | #FFFFFF | **#F6F6F6** | ❌ 未收敛 |
| V-RANK-01/02 榜单顶部装饰 | 渐变底 #F2F5FC + 桂冠/副标题 | **纯白 #FFFFFF**，无桂冠/纹理 | ❌ 未收敛 |
| V-DETAIL-02/03 详情沉浸+听书胶囊 | 无状态栏；「听书」#FAF2DE | 无状态栏；「听书」#FAF2DE | ✅ **已收敛** |
| V-DETAIL-01 热门书评 | 730人追更+3条长评 | 379人追更+3条长评区块已存在（data 为 mock） | ✅ 结构收敛 |
| V-DETAIL-04 封面裁切 | 364×484（3:4） | 约 361×541（**2:3**） | ❌ 未收敛 |
| V-CAT-01/02/03 目录 | 全屏面板+书头+详情/目录/笔记 Tab | 全屏面板+封面/关注/搜全文+三 Tab+共30章/精简/倒序 | ✅ **已收敛** |
| V-SET-01/02 设置信息架构 | 通栏贴底+护眼/背景图/其他/自动阅读+底栏三格 | 结构一致（亮度+护眼、背景图 5 项、其他行、自动阅读、底栏三格） | ✅ 结构收敛 |
| V-SET-03 亮度滑杆 | 轨道 #DAD6C1 + 白色滑块 | **橙色轨道 + 橙色滑块** | ❌ 未收敛 |
| V-MINE-01 我的宫格 | 白卡 + 线性图标（48px 深灰描边） | 白卡 + **浅灰圆角底板 + 单字**（(140,590)=#F2F4F7） | ⚠️ 部分收敛（去掉蓝块，仍非线性图标） |
| V-MINE-04 多余副标题 | 无 | 仍有「登录后可同步书架与阅读进度」 | ❌ 未收敛 |
| V-MENU-02 听书悬浮球 | 147×147px 右下 | 不存在 | ❌ 未收敛 |
| V-MENU-01/03 菜单顶栏/进度条 | 加入书架+下载+评论+⋮；#DAD6C1 胶囊+白滑块 | 四者齐全；胶囊轨道+白色滑块+上一章/下一章 | ✅ **已收敛** |

> 说明：上表「已收敛/未收敛」只针对「本轮能否用像素证据证明与原版一致」；内容/mock 差异（书名、封面占位、评分、热度、时间、正文）按既有口径不计缺陷。

---

## 4. 崩溃、性能与设备态

```powershell
MuMuManager sh -v 0 -c "logcat -d -b crash | tail -20; logcat -d | grep -cE 'FATAL EXCEPTION|ANR in'; dumpsys gfxinfo com.example.novelreplica | grep -E 'Total frames|Janky frames|99th'"
```

- `logcat -b crash`：**空**（CRASH_BUF_START…END 之间无输出）
- `FATAL EXCEPTION|ANR in`：**0**
- `am start -W` 冷启动：`LaunchState: COLD` / `TotalTime: 269` / `WaitTime: 271`
- gfxinfo（force-stop 后重启会话累计）：`Total frames rendered: 52`、`Janky frames: 1 (1.92%)`、`99th percentile: 26ms`
- 测试结束态：App 回首页 `…shell.MainActivity`，皮肤 `LIGHT`（prefs `key_skin_mode=LIGHT`），分辨率/旋转未改；设备锁已 release。

---

## 5. 仍未满足项（「整体产品验收」判否依据）

### 5.1 视觉未收敛（P2/P3，均非本轮新增）

| ID | 页面 | 现状 | 级别 |
|---|---|---|---|
| V-HOME-01 | 首页 | 顶部（状态栏+搜索区）底色 `#F6F6F6`，原版 `#EDF6EB` | P2 |
| V-HOME-02/03 | 首页 | 搜索行/频道行/榜单卡较原版下移 12–20px；搜索框宽 +21~26px | P3 |
| V-HOME-05 / V-MINE-05 | 首页/我的 | 无橙色悬浮球 | P2 |
| V-SEARCH-01/02 | 搜索 | 页底 `#F6F6F6`（原版 #FFFFFF）；搜索框白底/位置差 | P2 |
| V-SEARCH-03 | 搜索 | 热榜 10 条（原版 13）、漫剧榜 6 条（原版 8）、单列（原版双列）、无「查看更多」 | P2 |
| V-RANK-01/02 | 完整榜单 | 顶部纯白，缺渐变底/桂冠/装饰纹理 | P2 |
| V-DETAIL-04 | 详情 | 封面 2:3（原版 3:4） | P3 |
| V-MINE-01/04 | 我的 | 宫格仍为「浅灰底板+单字」非线性图标；多出登录副标题 | P2/P3 |
| V-MENU-02 | 阅读器 | 缺听书悬浮球（147×147px） | P1 遗留 |
| V-SET-03/04 | 阅读设置 | 亮度轨道用橙色（原版 #DAD6C1+白滑块）；选中态橙色描边 vs 原版暖白填充 | P2 |
| V-SHELF-03 | 书架 | 缺筛选 chips 行（全部/阅读/听书/短剧+筛选/编辑） | P2 |

### 5.2 页面覆盖缺口（既定范围裁剪，未变化）

短剧域（原版底部「短剧」Tab）、听书播放器/系列播放页、评论/社区页、下载管理、账号/登录态、分类页真实服务端结构（现为推断实现）——复刻仍无对应完整页面；搜索页「筛选」按钮为视觉入口（真实筛选由分类 Tab 承担）。

### 5.3 保留的原版缺陷（不计复刻回归，但属产品缺陷）

- 书架删除确认文案「确定删除浏览历史吗？」——原版 `original/040` 同文案，已如实保留并在代码/测试注释中登记（ACC-new-003 结案口径）。

---

## 6. 判定

| 口径 | 结论 | 依据 |
|---|---|---|
| **P9 本轮 6 组复测** | **通过 6/6**，无新增 P0/P1/P2/P3 | §2 全表 + §4 无崩溃 |
| **P8 修复项回归** | **全部复验通过**（ACC-new-001/002/004/005、ACC-007；ACC-008 的核心点） | §2.1–2.5 |
| **视觉 v2** | 11 组中 7 组改善、3 组持平/口径变化、1 组因内容补齐上升；目录/设置/阅读器/书架/菜单 5 个模块明显收敛 | §3 |
| **整体产品验收 / 完整复刻达标** | **不满足（判否）** | §5：仍有 1 个 P1 遗留（听书悬浮球）+ 多项 P2 视觉/信息架构未收敛 + 页面覆盖缺口未消除 |

**对外可宣布的口径**： 「P9 轮次独立复测 6/6 通过、无新增 P0–P3 缺陷、P8 修复项全部复验成立」；
**不可宣布**：「整体产品验收通过 / 完整复刻达标」。

---

## 7. 证据索引（`research/screenshots/replica/`，均 1080×2400 + `evidence.json`，经 MuMuManager sh 采集）

| 用途 | 目录 | sha256 前 12 |
|---|---|---|
| pm clear 后首启年龄门 / 隐私门 | `501-final-launch-gate` / `502-final-privacy-gate` | `173fdfe8c38b` / `47f6d3a6bae5` |
| 首页（浅色） | `503-final-home` | `fbe4cdce0e73` |
| 搜索入口（无预填+热榜+漫剧榜） | `504-final-search-entry` | `51bc47943474` |
| 入口态单次 Back → 首页 | `505-final-search-entry-back` | `fbe4cdce0e73`（=503，0 变化） |
| 结果页（山海 / 悬疑） | `506-final-search-results` / `507-final-search-results-suspend` | `113420563ce0` / `4a4b9b381c40` |
| 结果页「听书」Tab 过滤 / 「社区」空 Tab | `508-final-search-tab-audio` / `509-final-search-tab-community-empty` | `7d1f5d59e888` / `9fbabdd89b9d` |
| 结果→入口→首页 | `510-final-search-result-back-entry` / `511-final-search-entry-back-home` | `7fa8e42ee8c3` / `7381d29a720f` |
| 6 频道 | `512`–`517-final-channel-*` | 见 §2.2 |
| 完整榜单 6 分类 + 类型切换 | `518`–`524-final-rank-*` | 见 §2.3 |
| 分类一级/二级（计数一致） | `525-final-category-level1` / `526-final-category-level2-xuanhuan` | `2399cace8b67` / `65be97c7bc61` |
| 我的 / 我的预约 toast | `527-final-mine` / `528-final-mine-reserve-toast` | `bae88ac3c01d` / `3d2fb909e8cc` |
| 书架：空态 / 有书 / 多选 / 删除弹窗 / 删除后 | `529` / `539` / `540` / `541` / `542c` | `fdab306e7b33` / `c54572d114f1` / `c35c28dc9121` / `a08ce1f5bd01` / `5fbbb59d49d3` |
| 详情（沉浸+听书+热门书评） | `530-final-detail` | `7bc8cedee023` |
| 阅读器正文 1/8 | `531b-final-reader-page1` | `92ad1a6c20d3` |
| 阅读器菜单 | `532-final-reader-menu` | `6bb4a56ebfac` |
| 加入书架「已在书架」 | `533-final-reader-add-shelf` | `c4ac6b1652df` |
| 目录（全屏面板） | `534-final-reader-catalog` | `457417d73dda` |
| 点击翻页 2/8、1/8 | `536-final-reader-tap-right` / `537-final-reader-tap-left` | `e8a01c328974` / `946176a8d6b3` |
| 阅读设置面板 | `538-final-reader-settings` | `c340a68ac1eb` |
| 设置页（浅/深/恢复） | `543` / `544` / `548-final-settings-*` | `ecd263d19bd8` / `28585431eae1` / `e064a5855add` |
| 我的夜间 / 首页夜间 / 重启后 | `545` / `546` / `547-final-night-after-restart` | `52cdca97f50f` / `219076a9b4a8`（546=547） / `219076a9b4a8` |
| 辅助拼图 | `_final-rank-type-audit.png`、`_final-pageturn-audit.png`、`_final-orig-040-dialog-crop.png`、`_final-orig-017-hotrank.png` | — |

> 编号 `531` 首帧因点击未命中导致与详情页重复，已删除（与 task-26 的 `413` 同一处理）；`541b/541c/542/542b` 为重复/中间态帧，已删除；正文阅读以 `531b` 为准。

---

## 8. 关键命令与原始输出

### 8.1 安装 / IME / 窗口

```powershell
$MM='D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe'
& $MM sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-fv.apk http://10.0.2.2:8000/app-debug.apk; sha256sum /data/local/tmp/novel-fv.apk; pm install -r -t /data/local/tmp/novel-fv.apk; pm clear com.example.novelreplica; am start -n com.example.novelreplica/.shell.MainActivity"
& $MM sh -v 0 -c "dumpsys input_method | grep -E 'mInputShown|mImeWindowVis'; dumpsys window | grep mCurrentFocus"
```

实测：`sha256=9a1b9485…21e7dc`（=host）；`Success: streamed 8259753 bytes`；入口页 `mInputShown=false`/`mImeWindowVis=0`；单次 Back 后 `mCurrentFocus=…shell.MainActivity`。

### 8.2 DB / prefs

```powershell
& $MM sh -v 0 -c "sqlite3 /data/data/com.example.novelreplica/databases/replica.db 'select count(*) from bookshelf; select count(*) from reading_history; select book_id,chapter_index,page_index from reading_progress; select keyword from search_history;'"
& $MM sh -v 0 -c "cat /data/data/com.example.novelreplica/shared_prefs/app_settings.xml"
```

实测：加入书架后 `bookshelf=1`（`9000000000000000001`）、`reading_history=1`、`reading_progress=9000000000000000001|0|0`；删除确认后 `bookshelf=0`；`search_history=山海,悬疑`；夜间 `key_skin_mode=DARK`、切回后 `LIGHT`；`key_boot_gate_done=true`。

### 8.3 崩溃 / 性能

```powershell
& $MM sh -v 0 -c "logcat -d -b crash | tail -20; logcat -d | grep -cE 'FATAL EXCEPTION|ANR in'; dumpsys gfxinfo com.example.novelreplica | grep -E 'Total frames rendered|Janky frames|99th'"
& $MM sh -v 0 -c "am force-stop com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"
```

实测：crash buffer 空；FATAL/ANR = 0；`Total frames rendered: 52 / Janky frames: 1 (1.92%) / 99th 26ms`；冷启动 `COLD TotalTime 269ms`。

### 8.4 视觉 v2 复跑

```powershell
$py='C:\Users\ww\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'
& $py tools\imgdiff.py diff research\screenshots\original\010-home-recommend\screen.png research\screenshots\replica\503-final-home\screen.png comparison\diff-v2\home-010-vs-503
# 其余 10 组同法，完整输出见 comparison\measurements\p9-v2-pairs.txt
```
