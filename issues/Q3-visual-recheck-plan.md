# Q3 视觉规范 · 重采/重测计划（Recheck Plan）

- **任务**：task-8 配套交付（供 C 组或后续执行者使用）
- **负责人**：challenger-visual
- **时间**：2026-11-23
- **依据**：`issues/Q3-visual-challenge.md` 的 29 条「不通过」+ 2 条「证据不足」
- **设备基线**：`emulator-5554`，1080×2400 @420dpi（411.4×914.3dp），`font_scale=1.0`，Android 15
- **硬约束**：动态操作前 `node tools\device-lock.mjs acquire --owner <name> --ttl 1800`，结束 `release`；截图必须用**新目录** `research/screenshots/original/037-…` 起（禁止覆盖 010–036）；每张记 `sha256 / evidence_id / 像素尺寸` 到 `research/screenshots/index.md` 与 `captures.jsonl`
- **本轮不驱动模拟器**：以下全部是需要**新采集**才能定论的项目，本报告只给可执行的采集卡

---

## 1. 优先级总表

| 优先级 | 数量 | 判据 |
|---|---|---|
| **P0 必采**（不定论就会做错界面） | 6 组 | 底栏选中态、字体缩放 1.3、加载/错误态、夜间、书架白底卡片边界、017 底色 |
| **P1 应采**（影响 token 准确性） | 5 组 | 阅读器其他纸色下的胶囊/高亮、031 选中切换、详情页底色随纸色、我的页搜索条、弹层圆角 |
| **P2 建议采**（完整性） | 3 组 | 索引补登记、按压/长按态、频道其他 Tab |
| **无需重采，只改文档** | 8 条 | 见 §4 |

---

## 2. P0 采集卡

### P-01 底部主 Tab「选中态」四页对照（最高优先级）

| 项 | 内容 |
|---|---|
| 要解决的疑问 | 选中字号到底是 16sp 还是 18sp？现有 010/012 选中=41px(16sp)，014/015/016/034 选中=46–47px(≈18sp) |
| 采集步骤 | 1) 冷启动停在书城（**等 3s 让 Tab 动画/字体缩放完成**）→ 截 `037-tab-sel-bookstore` + dump；2) 点「短剧」等 3s → `038-tab-sel-series`；3) 点「书架」等 3s → `039-tab-sel-bookshelf`；4) 点「我的」等 3s → `040-tab-sel-mine`；5) 回到书城再等 3s 复采 `041-tab-sel-bookstore-retry`（排除「首帧未完成」） |
| 关键命令 | `tools\rea.cmd capture-adb-screen emulator-5554 --output-directory research/screenshots/original/037-tab-sel-bookstore --json`<br>`adb -s emulator-5554 shell uiautomator dump /sdcard/ui037.xml` + pull + `node tools\ui-tree.mjs …` |
| 验收标准 | 4 页 × 选中 Tab 的 `name_view` bounds 与墨迹高（`ink_bbox`）全部一致 → 定论；若仍分两种，记录「按 Tab 位不同」并补第 5 张 |
| 影响文档 | visual-spec §2「底部主 Tab（选中）」、§8.5「底部导航只有文字…选中加粗」、10 §5「底栏热区」 |

### P-02 字体缩放 1.3（`font_scale=1.3`）

| 项 | 内容 |
|---|---|
| 要解决的疑问 | 全局字号设置（A 组 `mine_app_font_size`）生效后，44dp 底栏 / 38dp 搜索行 / 固定行数截断会怎样变化 |
| 采集步骤 | 1) `adb shell settings put system font_scale 1.3`；2) 强杀重开 App；3) 逐页截图：010→`042-fs13-home`、014→`043-fs13-bookshelf`、017→`044-fs13-search`、031→`045-fs13-rank`、022→`046-fs13-reader`（阅读器不受系统 font_scale 影响也需证明）；4) 每页 dump；5) **必须恢复** `font_scale 1.0` 并复验 `wm size/density` |
| 验收标准 | 每页给出「是否换行/截断/溢出/底栏是否被撑高」对照表；阅读器页需证明 ReaderScaleTextView 是否随系统缩放 |
| 影响文档 | visual-spec §2 全表（所有 sp 值需标注「基线 1.0」）、§6 页面骨架、§8.2 可缩放等级建议 |

### P-03 加载 / 错误 / 重试 / 下拉刷新 四态

| 项 | 内容 |
|---|---|
| 要解决的疑问 | S-01：10 份页面文档 0 覆盖，但资源有 `reader_loading`、`error_layout`+`CommonErrorView{reader_status}`（`app:enableRefresh`） |
| 构造方式（按可行性降序） | ① **断网**：`adb shell svc wifi disable; adb shell svc data disable` → 冷启进 010、进 014、开 022 正文、翻下一章 → 截加载骨架/错误页；② 弱网：`adb shell settings put global http_proxy 127.0.0.1:9`（端口不通）制造超时；③ 恢复网络后点「重试」再截一张（证明重试入口） |
| 建议目录 | `047-loading-home`、`048-error-home`、`049-loading-reader`、`050-error-reader-retry`、`051-pull-refresh-home`（下拉 200px 松手瞬间） |
| 验收标准 | 每态一张图 + 文本节点（错误文案、按钮文案）+ 主色/按钮色；明确「骨架屏 vs spinner」 |
| 影响文档 | 新增 `design-spec/original/pages/11-states.md`（或并入 10-navigation-and-state） |

### P-04 夜间 / 深色（阅读器 + 书城）

| 项 | 内容 |
|---|---|
| 要解决的疑问 | S-02：色板有夜间 3 档色值，但**无夜间正文页**；`theme-5/6/7.png` 与 `036` 同 SHA（切换未生效） |
| 采集步骤 | 1) 进阅读器 → 呼出菜单 → 设置 → 点第 5 个色板（夜间1）→ 关闭面板 → 截 `052-reader-night1`；2) 同法第 6/7 个 → `053-reader-night2`、`054-reader-night3`；3) 每态 dump；4) 若切换后画面不变，**也必须记录 SHA 相同**作为负证据；5) 我的页点「月亮」图标 → `055-mine-nightmode` |
| 验收标准 | 每张给出：纸色、正文色、顶栏/页脚色、菜单底/胶囊底、进度轨道色；若失败，记录 `dumpsys` 里 theme id 是否变化 |
| 影响文档 | visual-spec §1.1 / §9、08-reader §6、05-tab-mine §4 |

### P-05 017 搜索入口页底色图层

| 项 | 内容 |
|---|---|
| 要解决的疑问 | C-16/C-18/C-21：`(540,300)=#FFEEE5`、`(540,1900)=#FFF8F5`、左卡主体 `#FFF8F5`、右卡 `#F8F6FB`；文档写「页面底 #FFFFFF / 左卡 #FBF0E6 / 右卡 #F3EEF9」 |
| 采集步骤 | 1) 重采入口页首屏（`056-search-entry-recheck`）；2) 同页 **UI 树 dump**（Compose 节点少也要存原始 xml）；3) 页面**不做任何点击**，另采「低热榜数据」态（换一个无历史记录的账号态/清缓存后）确认底色是否随内容变；4) 用 AI 搜索 banner 上下的连续竖向切片（x=540, y=200..2000 每 20px）核对渐变方向 |
| 验收标准 | 给出「左卡/右卡/AI banner/搜索发现/历史」各块的底色 HEX + 边界 y；明确 017 是否有整页暖色渐变 |
| 影响文档 | 06-search §1「色彩」、visual-spec §1 `search.bg` |

### P-06 014 书架页 feed 卡边界

| 项 | 内容 |
|---|---|
| 要解决的疑问 | X-06：014 页底 `#FFFFFF` 与 feed 卡同白、无阴影 → 卡片边界不可辨；需要确认是「原版就这样」还是「有 1px 描边/极淡阴影未被识别」 |
| 采集步骤 | 1) 重采 `057-bookshelf-feed`；2) **截图后做局部 4× 放大**（500–560 × 1000–1200 跨列边界的区域），保存到 `issues/` 供评审（不改原图）；3) 上滑 1 屏再采 `058-bookshelf-feed-scrolled`（确认卡片之间的间距/边界）；4) dump 取 feed 卡 bounds |
| 验收标准 | 判定三选一：无描边无阴影 / 有 1px 浅描边（给出 HEX）/ 有极淡阴影（给出 2–8px 渐变区间 HEX） |
| 影响文档 | 04-tab-bookshelf §3、visual-spec §1 `bg.page`+§4 阴影、§8.1 |

---

## 3. P1 / P2 采集卡（简表）

| ID | 优先级 | 采什么 | 为什么 | 验收 |
|---|---|---|---|---|
| P-07 | P1 | 阅读器切到**白色纸(#F6F6F6)/豆绿/淡蓝**三个主题后，设置面板的「选中胶囊 / 控件底 / 进度轨道 / 当前章高亮」各一张（`059…061-…`） | 现有 025/026 只在米黄纸下测过；`#FAF2DE` 是米黄专用 card 色，其他纸色应分别为 `card_white/green/blue`（资源 `token_reader_standard_card_*`），规范没写 | 每纸色给出 4 个色值 + 与资源 `card_<bg>` 比对 |
| P-08 | P1 | 031 完整榜单：点左侧另一项（如「完本榜」）后截图 + dump；再点顶部分类 Tab「出版」后截图 | 现只有「推荐榜/小说」一个选中态，跨项后的选中/未选样式、列表行是否换布局未验证；09 §3「排名数字 1–3 彩色」也自称「未逐一采样」 | 选中态样式（是否背景条/字重）+ 1–3 名色值 |
| P-09 | P1 | 详情页（028）分别在**白色纸 / 夜间**下各一张 | E9 证明详情页主体是 `#E8E3CE` 且顶部有 `#E0DBC6→#E4DFCA` 渐变带；需确认该渐变是否跟随纸色（否则 07 §3 的「自带 5% 黑叠色」推断无解） | 两种纸色下：主体色、顶部渐变起止色、y 范围 |
| P-10 | P1 | 我的页（015）搜索条放大测量 + dump | X-03：实测 287.6×37.7dp、y=72..170，文档写「约 [42,63][854,162] 与首页同高」（差 18dp 宽 / 9px 位） | 精确 bounds + 右侧图标区边界 |
| P-11 | P1 | 024 目录弹层顶角 + 025 设置面板顶角各一张 4× 放大 | P-07：圆角拟合 44px=16.8dp，文档写「实测 39px=14.9dp」；需确认 025 面板是否同为 16dp | 两处拟合半径（±1px） |
| P-12 | P2 | 索引补登记 | I-05：035/036 目录、`research/runtime/*.png` 38 张无索引；`010` 缺 `captured_at` | `index.md` 补齐 or 明确标注归属；`captures.jsonl` 补 010 时间 |
| P-13 | P2 | 按压态/长按态 | 规格未覆盖：底栏 Tab 按压、榜单行按压、书籍长按菜单（01 §6 自称未采） | 各 1 张 + 状态差异描述 |
| P-14 | P2 | 频道其他 Tab（经典/知识/听书/看剧/视频/短篇）各 1 张 | 02 只采「小说」并声明同构未知；复刻 8 个频道时无依据 | 结构是否同构（筛选行/chips/书卡） |

---

## 4. 无需重采，只需修文档/修数据（省去采集成本）

| 项 | 现状 | 应改为 | 依据 |
|---|---|---|---|
| 阅读器页脚字号 | 12sp | **14sp** | 资源 `fqreader_layout_reader_bottom_container.xml`；T-02 |
| 阅读器选中胶囊 | `#FFFFFF`（08 §4、08 §5） | **`#FAF2DE`**（= `token_reader_standard_card_yellow`） | 025/026 实测，两图纯白像素=0；C-26/X-07 |
| 「字宽实测 63px」 | 63px=字宽 | **「字号 24sp=63px（em advance；实测字距中位 64px、单字墨迹宽中位 57px）」** | T-03 |
| 字号反推方法 | `ink/0.95` | 三种比率：CJK 0.95 / 数字 0.72–0.79 / 阅读器引擎 0.91；并让 `measure_text.py` 与文档口径一致（现打印 0.90） | T-04 |
| 榜单左侧分类字号 | 16sp | **14sp**（ink 35–37px） | T-06 |
| 09 §2 列表书名 | 16sp | **14sp**（与 visual-spec §2 统一） | T-07 |
| 弹层圆角 | 14.9dp（39px） | **16.8dp（44px）**，或标注「16dp token / 实测 44px」 | P-07 |
| 详情页底色 | `#E1DCC7` +「推断 5% 黑叠色」 | **主体 `#E8E3CE`；`#E0DBC6`–`#E4DFCA` 仅页面顶部 y<850 的渐变带** | E9（`q3_extra.py`） |
| 「书封带轻微投影」 | 07 §1 | **删除**（无像素证据；边缘为硬跳变） | P-02 / E10 |
| 「全局不使用明显投影」 | 「全局」 | 「**010–034 抓图范围内未检出投影**；APK 存在 93 处 elevation 与 12+ shadow drawable，组件级以资源/补采为准」 | P-01 |
| 主 CTA 颜色 | 仅 `#FA6725` | 增 `brand.orange.gradient`（`#FE8546→#FA6B29`，资源 `brandStyleType=fqbase_brand_gradient`）；大按钮=渐变，文字链接=纯橙 | P-05 / C-23 |
| 悬浮球 bounds 端点 | 853.6dp | **854.1dp**（2242÷2.625） | D-04 |
| 色板「完全对应资源」 | 完全对应 | 「1–5 与 `token_reader_global_bg_*` 同值；6/7 无精确同值项（±9 最接近 pure/dark/light），语义待动态确认」 | C-31 |
| `colors.json` 16 条错框 | 见 challenge §2.8 | 修 `sample_colors.py` 坐标后重跑：C-06→`(900,1000)`、C-09→`(62,1390)`、C-24→面板边缘带、C-29→`(42,741,…)`；色板改 y=1619 圆心；当前章高亮改 y≈750；进度轨道改 y≈2123；关键词高亮改 y≈407；`017/015 page_bg` 改页边 | D-01 |

---

## 5. 采集后必须回填的位置

1. `research/screenshots/index.md` 采集总表（037 起）+ `research/runtime/captures.jsonl`（含 `captured_at`）；
2. `research/runtime/colors.json` 修框重跑（保留旧文件为 `colors.before-q3.json` 以便对比）；
3. `design-spec/original/visual-spec.md` §1 / §2 / §4 / §5 / §8、`pages/04/06/07/08/09`、`10-navigation-and-state.md`；
4. 新增 `design-spec/original/pages/11-states.md`（加载/错误/空/夜间/字体缩放矩阵）；
5. 本文件 §2 的验收结论回写到 `issues/Q3-visual-challenge.md`（把对应条目判定改为通过/维持不通过）。

## 6. 采集顺序建议（一次设备锁内完成，减少重开 App）

```
031 榜单（P-08 切榜单/分类）
→ 010 首页（P-05 搜索入口前顺带）
→ 017 搜索入口（P-05）
→ 014 书架（P-06）→ 020 搜索空态（已有，略）
→ 015 我的（P-10）→ 031 详情（P-09 白纸）
→ 阅读器 022/023/024/025/026（P-07 三纸色 + P-11 圆角）
→ 夜间 5/6/7（P-04）→ 我的页夜间（P-04）
→ 断网态（P-03，最后做，因为会破坏当前会话）
→ 字体缩放 1.3（P-02，必须放最后并在结束时恢复 1.0）
→ 底栏选中四页（P-01，恢复 1.0 后重开 App 做）
```
