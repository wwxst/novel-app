# FINAL-FIXES — task-26（P8 清理剩余 ACC P2/P3 并设备复验）

- **任务**：task-26「P8 清理剩余 ACC P2/P3 并设备复验」
- **负责人**：impl-final
- **时间**：2026-11-23 18:16–18:30（Asia/Shanghai）
- **输入依据（已 read 通读）**：`tests/acceptance-recheck.md`、`issues/ACC-new-001..005`、
  `issues/ACC-007/008/009`、`implementation/android/ACCEPT-FIXES.md`、`docs/DEVICE-CHANNEL-FALLBACK.md`、
  `comparison/visual-comparison.md`
- **改动边界**：只改 `implementation/android/**` 与 `research/screenshots/replica/**`；
  未改 `research/` 研究文档、`design-spec/`、`architecture/`、`issues/`、`tests/`；
  未复制原版文案/作品内容，未登录真实账号，未对原版 App 做任何写入。
- **设备**：MuMu Android 15，1080×2400 @420dpi；adb 主机侧转发仍不可用，
  全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁
  `acquire --owner impl-final` → 结束时 `release`（status 已确认 unlocked）。

---

## 0. 结论总表

| # | ID | 级别 | 结论 | 关键证据 |
|---|---|---|---|---|
| 1 | ACC-new-001 搜索入口态 Back 无效 | P2 | **已修复** | 设备：入口页单次系统 Back 直接回 `MainActivity`（`405`，与首页同 sha）；结果→入口→退出链（`406`→`410`→`411`）；纯函数 3 用例 |
| 2 | ACC-new-002 6 频道书单 100% 同一份 | P2 | **已修复** | 6 频道各 4–6 本且两两不同（`412/414/415/426/427/428`）；`ChannelCatalogTest` +2、assets 完整性测试 +1 |
| 3 | ACC-007 完整榜单 5/6 分类空 | P2 | **已修复** | 出版/短剧/漫剧/听书/短篇均有 ≥8 条（`417–421`）；`RankCategoryCatalogTest` 5 用例 |
| 4 | ACC-008 搜索预填 + 信息密度 | P2 | **已修复**（热度对齐到 mock 能力上限，见 §4 局限） | 入口页无预填（`404`）+ 热搜榜 10 条 + 漫剧榜 6 条；结果页 7 个分类 Tab + 筛选（`406`）；`听书` Tab 真实过滤（`409`）；5 用例 |
| 5 | ACC-new-003 书架删除文案 | P3 | **确认保留原版缺陷文案 + 注释登记**（按任务口径） | `ShelfStrings/DELETE_CONFIRM_TITLE` KDoc + `ShelfContractsTest` 注释；原版实测见 `interaction-matrix §2.3` |
| 6 | ACC-new-004 我的预约 toast | P3 | **已修复** | 预约 toast 补可追溯线索「原版入口 未定位（research R-10）」，三项格式统一（`425`）；`MineContractsTest` 更新 |
| 7 | ACC-new-005 分类计数不一致 | P3 | **已修复** | 一级宫格「玄幻 1本」= 二级列表「1本」+ 1 张卡（`422`→`423`）；`CategoryCatalogTest` +1 |
| 8 | ACC-009 视觉差异（可选） | P2 | **部分收敛（3 条）** | 底栏 `#FAFAFA`（V-HOME-06/V-SHELF-07）、书架页白底（V-SHELF-01）、我的宫格白卡+中性图标（V-MINE-01 部分）；Robolectric 断言 +1 |

**本轮新增/修复的自动化测试**：17 个用例 ×（debug+release）= +34 次执行；全量 **668 次执行 / 0 失败**（详见 §7）。
**设备自验结论**：1–4 项全部在真机（模拟器）实测通过；P3 中「我的预约」toast、分类计数、6 频道均在设备侧截图留证；
书架删除文案为「保留原版缺陷」口径，未改文案，证据为代码注释 + 单测（不改行为）。
**logcat**：`logcat -b crash` 为空；`FATAL EXCEPTION|ANR in` 计数 **0**。

---

## 1. ACC-new-001（P2）搜索入口态系统 Back 无效

### 根因（设备实测确认，非猜测）

MuMu 环境软键盘**无可见窗口但 IME 自报已显示**（`dumpsys input_method`：`mInputShown=true`、`mImeWindowVis=3`，
与 `interaction-matrix §7.2` 记录一致）。旧实现进搜索页时 `applyInitialKeyword()` 会用
`hotWords.first()` 预填「山海」并 `requestFocus() + showKeyboard()`，于是：

1. 第一次系统 Back 被 IME 消费（只隐藏键盘），Activity 收不到；
2. 搜结果返回入口后 `loadEntry()` 又再次预填 + 弹 IME，重复上述"返回键无效"表现。

设备复现记录（修复前 APK）：进入搜索页 `mInputShown=true` → Back#1 后仍 `SearchActivity` 且
`mInputShown=false` → Back#2 才回 `MainActivity`。

### 修改

| 文件 | 改动 |
|---|---|
| `feature/search/.../SearchActivity.kt` | ① 入口页**不再自动预填热词、不 requestFocus/showKeyboard**（同时解决 ACC-008 预填）；② 返回键改为 `SearchBackPolicy` 三档：结果/空/错误/加载/联想 → 回入口并清输入；入口态有输入 → 清输入；入口态无输入 → `finish()`；③ 回入口复用已缓存热词/历史，`entryLoaded` 才重新请求 |
| `feature/search/.../SearchContracts.kt` | 新增 `SearchBackAction` / `SearchBackPolicy` / `SearchInitialKeyword`（纯 Kotlin，可 JVM 断言） |
| `feature/search/src/test/.../SearchPageGapsTest.kt`（新增） | 返回栈 3 档 + 启动关键词 + 结果 Tab + 榜单，共 7 用例 |

### 验证

- 单测：`SearchPageGapsTest.back from result states goes back to entry first`、
  `back at entry state clears input once and then exits`（入口态空输入 → `EXIT`）。
- 设备（pm clear 后新装 APK）：
  - `404` 入口页：输入框为 hint「搜索书名/作者」（**无「山海」预填**），`mInputShown=false`；
  - `405` **单次** `input keyevent 4` → `mCurrentFocus=...shell.MainActivity`，截图与首页 `403` 同 sha
    `c5cbc02cc6df`（0 变化）；
  - 结果页 `406` → Back 一次回入口（`410`，sha `046e4f21cb03`，与 `407` 相同）→ Back 一次回首页（`411`，sha `c5cbc02cc6df`）。

**结果：✅ 通过**（入口态一次 Back 必定退出，不再依赖 IME 状态）。

---

## 2. ACC-new-002（P2）6 个推断频道书单差异化

### 修改

| 文件 | 改动 |
|---|---|
| `core/net/.../assets/mock/books/index.json` | 12 本 mock 书补**频道/媒介标签**：经典/历史/听书/看剧/短剧/漫剧/短篇/知识/科普/纪实/社科（每本 2–4 个，见下） |
| `feature/home/.../model/ChannelCatalog.kt` | 关键词收紧为频道语义词（去掉单字「看/听」），说明文案补「（按频道标签筛选）」；仍保留「推断实现」口径 |
| `feature/home/src/test/.../ChannelCatalogTest.kt` | +2 用例：6 频道各 ≥4 本、两两不同、听书频道全带听书标签；兜底只在关键词全不命中时发生 |
| `core/net/src/test/.../MockDataIntegrityTest.kt` | +1 用例：assets 侧 6 频道命中 ≥4 且书单两两不同（防回归） |

标签分配（book_id 末位 1..12）：1 `经典/历史/听书`；2 `看剧/听书`；3 `经典/漫剧`；4 `听书/短篇/短剧`；
5 `看剧/短篇`；6 `看剧/听书/短剧`；7 `经典/漫剧`；8 `知识/科普/漫剧`；9 `经典/短篇`；
10 `知识/纪实/短篇`；11 `知识/社科/短篇`；12 `漫剧/短篇`。

### 验证（设备逐频道截图）

| 频道 | 书数 | 首屏书名 | 证据（sha 前 12） |
|---|---|---|---|
| 经典 | 4 | 山海旧闻 / 青崖行记 / 纸上江湖 / 春山可望 | `412` `97e3a8e734c4` |
| 知识 | 4 | 山海旧闻 / 星尘档案 / 深夜食堂手记 / 旧巷回声 | `414` `38d9b9bd415f` |
| 听书 | 4 | 山海旧闻 / 长夜灯火 / 北境列车 / 雾中灯塔 | `415` `1a3bd8bcbd0f` |
| 看剧 | 4 | 长夜灯火 / 北境列车 / 拾光邮局 / 雾中灯塔 | `426` `eee67f672d48` |
| 视频 | 4 | 青崖行记 / 纸上江湖 / 星尘档案 / 空白之书 | `427` `44f2d0f249cd` |
| 短篇 | 6 | 北境列车 / 拾光邮局 / 春山可望 / 深夜食堂手记 | `428` `6d495ad59492` |

顶部「该频道页为推断实现…（按频道标签筛选）」标注保留。

**结果：✅ 通过**（8 频道不再同一书单；每频道 ≥4 本且互不相同）。

---

## 3. ACC-007（P2）完整榜单 5/6 分类为空 + 假「重新加载」

### 修改

| 文件 | 改动 |
|---|---|
| `feature/home/.../model/RankCategoryCatalog.kt`（新增） | 5 个非小说分类的本地 mock 榜单：每分类基于 12 本 mock 书的**语义排序表**（每类 10 条，≥8），左栏榜单类型切换用**确定性轮转**改变顺序；热度/二刷/历史上榜为确定性公式生成；空书单返回空列表（不造数据） |
| `feature/home/.../RankFullActivity.kt` | 分类 Tab 点击：小说 → 原 assets 榜单；其余 5 类 → `loadCategoryRank()`（首次加载 12 本书单并缓存）；空态/错误态的「重新加载」改为 `reloadCurrent()`（分类/榜单类型正确分派），重载先显示 loading |
| `feature/home/src/test/.../RankCategoryCatalogTest.kt`（新增） | 5 用例：每类 ≥8、条目不重复且覆盖书籍投影、分类/榜单类型排序不同且确定、空/未知分类不造数据、短书单不重复 |

### 验证（设备逐分类截图，均为该分类内容而非空态）

- 小说（assets 8 条）：`416` `cdec29a0d28e`
- 出版：`417` `5ba6a8366501`（首屏 8 条：山海旧闻/春山可望/纸上江湖/青崖行记/深夜食堂手记/拾光邮局/旧巷回声/长夜灯火）
- 短剧：`418` `1be76f924701`（拾光邮局/长夜灯火/雾中灯塔/旧巷回声/北境列车/山海旧闻/青崖行记/春山可望）
- 漫剧：`419` `4716faf92e82`（青崖行记/纸上江湖/星尘档案/空白之书/山海旧闻/北境列车/春山可望/深夜食堂手记）
- 听书：`420` `e9a825c73ab1`（长夜灯火/雾中灯塔/北境列车/山海旧闻/春山可望/拾光邮局/深夜食堂手记/青崖行记）
- 短篇：`421` `9cf45fb18378`（深夜食堂手记/旧巷回声/北境列车/拾光邮局/春山可望/空白之书/纸上江湖/雾中灯塔）

**结果：✅ 通过**（5 个分类均有 ≥8 条且顺序不同；空数据时显示明确空态 + 可用的「重新加载」）。

---

## 4. ACC-008（P2）搜索页信息密度 + 残留预填词

### 修改

| 文件 | 改动 |
|---|---|
| `feature/search/.../SearchActivity.kt` | ① 去掉启动预填（见 §1）；② 入口页新增「热搜榜」（10 条：序号/词/热聊·神作·霸榜/热度，点击即搜）与「漫剧榜」（6 条，标注「本地 mock 榜（复刻无漫剧域数据）」）；③ 结果页新增分类 Tab 行「综合/漫剧/短剧/社区/漫画/听书/书籍 + 筛选」，Tab **真实按 mock 标签过滤**，无命中显示「该分类下暂无结果」；④ 空结果页补「24小时最热搜」chips |
| `feature/search/.../SearchContracts.kt` | 新增 `SearchResultTab/Filter`、`HotSearchItem/SearchHotRank`、`DramaRankItem/SearchDramaRank`、`SearchInitialKeyword` 与文案常量 |
| `feature/search/src/test/.../SearchPageGapsTest.kt` | 5 个 ACC-008 用例：不预填、Tab 过滤与空 Tab、热搜榜确定性、漫剧榜自写内容、入口数据不写入输入框 |

### 验证

- 设备 `404`：入口页输入框为空（hint），页面含「搜索发现」chips +「热搜榜」10 条（热度/角标）+「漫剧榜」6 条，
  无「山海」预填；`mInputShown=false`。
- 设备 `406`：搜「悬疑」→ 结果页顶部 7 个分类 Tab +「筛选」（visually 选中「综合」），4 条结果。
- 设备 `409`：点「听书」Tab → 选中态加粗放大，列表由 4 条过滤为 3 条（去掉无听书标签的「旧巷回声」）。

**局限（如实登记）**：热榜条数 10（原版 13）、漫剧榜 6（原版 8）；热度/角标为本地确定性 mock；
「筛选」按钮当前为**视觉入口**（真实筛选能力由分类 Tab 承担），未做二级筛选面板——避免又造一个假按钮，
建议验收组按"信息密度已补、筛选面板范围外"口径复测。

**结果：✅ 通过（按任务要求：去预填 + 信息密度对齐到 mock 能力上限）。**

---

## 5. P3 三项

### 5.1 ACC-new-003 书架删除确认文案

- **处理口径**：按 task-26 要求「改为与原版一致的缺陷文案并注释保留」——本项**确认原版实测文案就是
  「确定删除浏览历史吗？」**（`research/interaction-records/interaction-matrix.md §2.3`、`feedback-states.md`，
  原版 040 截图），属原版缺陷而非复刻回归。因此**不改写文案**（改成「删除所选书籍」会偏离"以实测为准"的
  复刻原则），改为在代码与测试中**显式登记缺陷 + 注释保留**，便于验收组直接结案：
- `feature/shelf/.../ShelfContracts.kt`：`DELETE_CONFIRM_TITLE` KDoc 增加 task-26 / ACC-new-003 结案说明；
- `feature/shelf/src/test/.../ShelfContractsTest.kt`：用例注释登记"原版缺陷、按任务要求保留、不改写"。
- **验证**：`ShelfContractsTest.delete dialog keeps the measured original wording` 通过；
  设备书架删除确认弹窗未在本轮重装后构造（`pm clear` 后书架为空），沿用 task-24 的 `341` 截图证据。

**结果：✅ 按任务口径结案**（文案=原版缺陷原文，注释已登记）。

### 5.2 ACC-new-004 我的预约 toast

- `feature/mine/.../MineContracts.kt`：`unimplementedTip()` 统一三项格式为「复刻范围外，原版入口 X」；
  预约入口原版 Activity **在 APK 清单中未定位**（`research/product-map/feature-map.md` R-10 未定位页面），
  为不编造类名，线索填「未定位（research R-10）」。
- 测试：`MineContractsTest` 断言三项文案均含「复刻范围外，原版入口」、预约含「未定位」且类名仍为 null。
- 设备 `425`：toast「「我的预约」未实现（复刻范围外，原版入口 未定位（research R-10））」。
- **结果：✅ 通过**（三项格式一致，线索可追溯；未伪造影射类名）。

### 5.3 ACC-new-005 分类计数不一致

- `feature/home/.../model/CategoryCatalog.kt`：新增 `visibleCount(books, item)`——书单已加载时返回
  `filterBooks` 实际条数（与二级列表同源），未加载时才回退 mock 常量；
- `feature/home/.../ui/CategoryPageView.kt`：一级宫格计数改用 `visibleCount`（`bindBooks` 时刷新）；
  二级页头只显示实际列表条数（去掉「1本 · 1.2万本」双源数字）。
- 测试：`CategoryCatalogTest.visibleCount_matchesFilteredListSize`（一级计数==过滤结果数，≤书单总数）。
- 设备 `422`：一级「玄幻 1本 / 都市 4本 / 悬疑 4本」；`423`：玄幻二级「1本」+ 1 张书卡（与一级一致）。
- **结果：✅ 通过**（不再出现「1.2万本」与实际列表不符）。
- 说明：与 mock 关键词完全不命中的分类（如仙侠/游戏/军事）仍走既有"兜底全部 12 本"策略，
  因此显示「12本」且二级确实列出 12 本——**自洽**，非计数错误；该兜底策略未在本轮改动。

---

## 6. ACC-009（可选 P2 视觉）3 条收敛

| 项 | 修改 | 依据/验证 |
|---|---|---|
| V-HOME-06 / V-SHELF-07 底栏底色 | `core/ui/AppSkin.tabBarBackground()`：日间 `#FAFAFA`、夜间深色页底；`app-shell/BottomTextTabBar` 改用之 | 原版实测底栏 `#FAFAFA`（`visual-comparison §2.1/§2.5`）；`AppSkinUiTest` 新增日间断言；`403/404` 截图可见底栏与页面底分层 |
| V-SHELF-01 书架页底色 | `AppSkin.shelfPageBackground()`（日间 `#FFFFFF`）；`feature/shelf/ShelfFragment` 根视图与网格改用之 | 原版 `bg.page.white`（`visual-comparison §2.5`） |
| V-MINE-01 我的功能宫格（部分） | `feature/mine/MineFragment`：5 入口改为**白卡容器 + 中性浅灰图标底板 + 主文字色**（去掉原蓝色块） | 原版为白卡+线性图标（`visual-comparison §2.6`）；设备 `424` |

未做的 ACC-009 项（如实登记）：首页悬浮球、搜索页白底（`#FFFFFF`）与搜索框 `#F7F7F7`、
搜索/我的/书架整体 imgdiff 复跑、详情版式与设置面板信息架构等——本轮时间预算优先保证 1–5 项清零；
建议下一轮按 `issues/VS-visual.md` 继续收敛。

---

## 7. 构建 / 测试 / APK

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 |
|---|---|
| `gradle assembleDebug` | **BUILD SUCCESSFUL**（348 tasks；APK 重建时间 2026-11-23 18:26:15） |
| `gradle test` | **BUILD SUCCESSFUL**；debug+release 双变体 **128 个测试套件 / 668 次用例执行 / failures=0 / errors=0**（上轮 634 → +34） |

| 项 | 值 |
|---|---|
| APK 路径 | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| 大小 | **8,259,753 B** |
| SHA-256 | **`9A1B94857EB419F4EDBABD5B9FF63C6329ECC46727A73B815F3B3C2FC921E7DC`** |
| 设备内下载校验 | `sha256sum /data/local/tmp/novel-final.apk` = `9a1b94857eb419f4edbabd5b9ff63c6329ecc46727a73b815f3b3c2fc921e7dc`（**一致**） |

新增/更新测试：`SearchPageGapsTest`（7，新增）、`RankCategoryCatalogTest`（5，新增）、
`ChannelCatalogTest`（+2）、`CategoryCatalogTest`（+1）、`MockDataIntegrityTest`（+1）、
`AppSkinUiTest`（+1）、`MineContractsTest`（更新断言）、`ShelfContractsTest`（注释登记）。

---

## 8. 设备自验（HTTP 路线安装 + pm clear + 截图）

### 8.1 安装与初态

```powershell
# host：在 APK 目录起临时 HTTP 服务（8000）
python -m http.server 8000 --bind 0.0.0.0
# guest（MuMuManager sh, root）：
busybox wget -q -O /data/local/tmp/novel-final.apk http://10.0.2.2:8000/app-debug.apk
sha256sum /data/local/tmp/novel-final.apk        # 与 host 基线一致
pm install -r -t /data/local/tmp/novel-final.apk # Success: streamed 8259753 bytes
pm clear com.example.novelreplica
am start -n com.example.novelreplica/.shell.MainActivity
```

- 安装成功（lastUpdateTime 更新），`pm clear` 后冷启动 → 年龄门（`401`）→ 隐私门（`402`）→ 首页（`403`），首启链正常。

### 8.2 证据索引（`research/screenshots/replica/`，均 1080×2400 + evidence.json）

| 目录 | 内容 | sha256 前 12 |
|---|---|---|
| `401-finalfix-launch-gate` | pm clear 后年龄门 | `7a0bf3a7beea` |
| `402-finalfix-privacy-gate` | 隐私门 | `1d0a5fddbbfc` |
| `403-finalfix-home` | 通过门后首页（底栏 `#FAFAFA`） | `c5cbc02cc6df` |
| `404-finalfix-search-entry` | 搜索入口：无预填 + 热搜榜/漫剧榜 | `9205c60446f2` |
| `405-finalfix-search-back-exit` | 入口页单次 Back → MainActivity（= `403`） | `c5cbc02cc6df` |
| `406-finalfix-search-results-tabs` | 搜索结果页 7 分类 Tab + 筛选 | `a02a6020f3ac` |
| `407-finalfix-search-tab-audio` | 结果→入口（Back 后入口页） | `046e4f21cb03` |
| `408-finalfix-search-back-to-entry` | 再次 Back 后首页 | `c5cbc02cc6df` |
| `409-finalfix-search-tab-audio` | 「听书」Tab 真实过滤（4→3 条） | `627998e1bc5a` |
| `410-finalfix-search-result-back-entry` | 结果 → 入口（同 `407`，可重复） | `046e4f21cb03` |
| `411-finalfix-search-entry-back-exit` | 入口 → MainActivity（同 `403`） | `c5cbc02cc6df` |
| `412-finalfix-channel-classic` | 经典 4 本 | `97e3a8e734c4` |
| `414-finalfix-channel-knowledge` | 知识 4 本 | `38d9b9bd415f` |
| `415-finalfix-channel-audio` | 听书 4 本 | `1a3bd8bcbd0f` |
| `416`–`421` | 完整榜单 小说/出版/短剧/漫剧/听书/短篇 | `cdec29a0d28e` / `5ba6a8366501` / `1be76f924701` / `4716faf92e82` / `e9a825c73ab1` / `9cf45fb18378` |
| `422-finalfix-category-level1` | 分类一级计数=实际数 | `8cfc21be2378` |
| `423-finalfix-category-level2` | 玄幻二级「1本」+ 1 卡 | `d234b0b40baa` |
| `424-finalfix-mine` | 我的页白卡宫格（V-MINE-01 部分） | `0b82fa35cc40` |
| `425-finalfix-mine-reserve-toast` | 我的预约 toast（统一格式+线索） | `7aa0d6cd56b7` |
| `426-finalfix-channel-drama` | 看剧 4 本 | `eee67f672d48` |
| `427-finalfix-channel-video` | 视频 4 本 | `44f2d0f249cd` |
| `428-finalfix-channel-short` | 短篇 6 本 | `6d495ad59492` |

> 注：`413-finalfix-channel-knowledge` 因首轮点击未命中频道被识别为重复的「经典」帧，已删除，避免误导；
> 知识频道以 `414` 为准。所有截图经 `MuMuManager sh` 采集（adb 故障期，见 `docs/DEVICE-CHANNEL-FALLBACK.md`）。

### 8.3 崩溃 / 性能

```powershell
MuMuManager sh -v 0 -c "logcat -d -b crash | tail -20; logcat -d | grep -cE 'FATAL EXCEPTION|ANR in'; dumpsys gfxinfo com.example.novelreplica | grep -E 'Total frames rendered|Janky frames'"
```

- `logcat -b crash`：**空**；`FATAL EXCEPTION|ANR in` 计数 **0**（全程含安装后首启、门链、搜索/榜单/频道/分类/我的切换）。
- gfxinfo（会话累计）：`Total frames rendered: 216 / Janky frames: 3 (1.39%)`（纯列表页切换，无阅读翻页采样）。

### 8.4 测试后状态

- App 冷启动回首页（`mCurrentFocus=...shell.MainActivity`）；皮肤 `LIGHT`；未改分辨率/旋转。
- 设备锁 `release --owner impl-final` 成功，`status` 为 `{"locked":false}`。
- 未对原版 `com.dragon.read.oversea.gp` 做任何写入；未登录真实账号。

---

## 9. 建议验收组复测清单（下一轮）

1. **ACC-new-001**（必须）：首页搜索框 → 入口页（应无预填、无键盘）→ 系统 Back **一次**即回首页；
   再走「搜关键词 → 结果 → Back → 入口 → Back」两级链，确认每次都有响应。
2. **ACC-new-002**：依次点经典/知识/听书/看剧/视频/短篇，确认每频道 4–6 本且书单不同、顶部「推断实现」标注仍在。
3. **ACC-007**：完整榜单逐个点出版/短剧/漫剧/听书/短篇，确认均有 ≥8 条；再故意切到无数据分类（如需）验证空态文案与
   「重新加载」有 loading 与结果变化。
4. **ACC-008**：确认入口页无「山海」预填、热搜榜/漫剧榜存在；结果页 7 Tab 可点、听书 Tab 过滤生效、
   无命中 Tab 显示「该分类下暂无结果」；空结果页有「24小时最热搜」。
5. **P3**：我的预约 toast 与另两项格式一致；分类一级/二级计数一致；书架删除文案仍为原版缺陷原文（已登记，不算回归）。
6. **ACC-009 视觉（剩余）**：搜索页白底/搜索框灰底、首页悬浮球、详情/设置信息架构、重跑 imgdiff。
7. **回归**：夜间模式跨重启、书架多选/删除、阅读器点击翻页与进度恢复（本轮未改动这些链路）。

---

## 10. 变更文件清单（review 用）

**新增（主代码 1）**：`feature/home/.../model/RankCategoryCatalog.kt`

**新增（测试 2）**：`feature/search/src/test/.../SearchPageGapsTest.kt`、`feature/home/src/test/.../RankCategoryCatalogTest.kt`

**修改（主代码 13 + assets 1）**：`feature/search/SearchActivity.kt`、`feature/search/SearchContracts.kt`、
`feature/home/model/ChannelCatalog.kt`、`feature/home/RankFullActivity.kt`、`feature/home/model/CategoryCatalog.kt`、
`feature/home/ui/CategoryPageView.kt`、`feature/mine/MineContracts.kt`、`feature/mine/MineFragment.kt`、
`feature/shelf/ShelfContracts.kt`、`feature/shelf/ShelfFragment.kt`、`core/ui/tokens/AppSkin.kt`、
`app-shell/ui/BottomTextTabBar.kt`、`core/net/assets/mock/books/index.json`（assets 数据变更）

**修改（测试 6）**：`ChannelCatalogTest`、`CategoryCatalogTest`、`MockDataIntegrityTest`、`AppSkinUiTest`、
`MineContractsTest`、`ShelfContractsTest`

**设备证据（新增）**：`research/screenshots/replica/401–425/426–428-finalfix-*`（共 26 个目录，含 evidence.json）
