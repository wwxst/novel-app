# Q3 视觉质疑 · C 组逐条回应与修正报告

- **任务**：task-4 复核回应（对应 `issues/Q3-visual-challenge.md` 83 条复核 / 29 条不通过）
- **负责人**：ui-visual（C 组）
- **时间**：2026-11-23 16:2x–17:0x（Asia/Shanghai）
- **复核对象**：`design-spec/original/{visual-spec.md,pages/01–10}`、`research/screenshots/index.md`、`research/runtime/{colors.json,captures.jsonl,*.py}`、补采截图 046+
- **方法**：①逐条读质疑与 7 份 `issues/_q3_*.txt` 原始输出；②能用文档自己坐标复算的一律复算；③接受的立即改文档/改采样框并重跑脚本；④需设备定论的按 `Q3-visual-recheck-plan.md` P0/P1 补采；⑤不接受的给可复现命令。
- **写作用域**：`research/screenshots/`、`design-spec/original/`、`research/runtime/`、本文件
- **未解决项**：见 §5。

---

## 1. 判定统计（34 条 = 29 不通过 + 2 证据不足 + 3 记录项）

| 判定 | 数量 | 条目 |
|---|---|---|
| **接受** | 24 | C-06 C-09 C-23 C-24 C-26 C-29 D-01 D-03 D-04 I-04 I-05 T-02 T-04 T-06 T-07 T-10 S-01 S-02 S-03 R-02 R-05 R-07 X-03 X-06 |
| **部分接受** | 9 | C-16 C-18 C-21 C-31 T-03 T-05 R-01 X-02 X-05 |
| **不接受** | 1 | **D-02**（树文件乱码指控不成立，见 §3.1） |
| 通过项 | 49 | 维持通过；其中 R-06（卡片 8dp）、T-08（目录章名 15sp）、T-09（4 处资源字号）与本次修正后的口径一致 |

关键：**A 类里 3 条是「结论方向对、表述/口径夸大」**（C-16/C-18/C-21 的 017 底色、T-03 字宽、R-01 阴影、C-31「完全对应」），不是数值错；B 类 7 条全部是**采样框错位**，结论本身成立。

---

## 2. 逐条判定与处置

> 复算命令：`python issues/q3_colors.py`、`python issues/q3_text.py`、`python issues/q3_radius_tabs.py`、`python issues/q3_consistency.py`、`python issues/q3_extra.py`、`python issues/q3_followup.py`、`python issues/q3_check_index.py`（均在 `issues/`，只读 `research/`）。改后复算：`python research/runtime/sample_colors.py`、`python research/runtime/measure_text.py`。

### 2.1 颜色类

| ID | 判定 | 回应与证据 | 已改 |
|---|---|---|---|
| C-06 010 榜单卡底坐标 | **接受（B）** | 复现：`(600,700,60,60)` 众数 `#150329` 占比仅 0.2%，是书封插画（`_q3_followup.txt` F1）；卡内 9 点（含 `(900,1000)`）全 `#FFFFFF`。结论**不变**，坐标错 | 01 §3 改 `(900,1000)`；`colors.json` `rank_card_bg` 改框 |
| C-09 010 爆款角标坐标 | **接受（B）** | `(97,1407)` 落白色字；角标全框 `#F64623±4` 444/3978 px，`(62,1390)=#F5431E`、`(70,1400)=#F64826`（F2） | 01 §3 改 `(62,1390)`；colors.json 改 `(62,1398,6,6)`→`#F64623` |
| C-16/C-18 017 页面底 | **部分接受** | 结论需细化：**页边 `x=10` 全高 `#FFFFFF`**（C-17 通过），但**页内是两块卡片大色块**：左榜卡主体 `#FFF8F5`（60,1200–560,1800 众数 264717px）、右漫剧卡 `#F8F6FB`（`_q3_extra.txt` E3/F7）。「整页白底」表述不成立 | 06 §1 色彩段重写；visual-spec 增 `bg.page.white`；colors.json 增 `page_edge_bg`/`left_rank_card_bg`/`right_rank_card_bg` 并各带 `box_note` |
| C-21 017 左卡底 | **部分接受** | `#FBF0E6` 只出现在**热搜 1–3 名高亮带**（E3 单点 `(300,900)=#E9CAA2` 亦为高亮带）；左卡主体 `#FFF8F5` | 06 §1 已改；colors.json `left_rank_card_bg=#FFF8F5` |
| C-23/K-05 020 空态 CTA | **接受（A）** | 复现（E8/F3）：横向 `#FE8546(#FE894A)→#FA6B29(#FB6F2E)`、纵向 `#FC7939→#FD7E3E`；资源 `layout_search_book_mall_entrance.xml` `app:brandStyleType=@integer/fqbase_brand_gradient`。014 的 `#FA6725` 才是纯色（C-15 通过） | visual-spec 新增 `brand.orange.gradient` token 并区分「大按钮=渐变/文字链接=纯橙」；06 §3 改；colors.json 增渐变两端点 |
| C-24 025 面板底坐标 | **接受（B）** | 面板边缘 6 条留白带 `#E8E3CE` 94.9–100%（F4）；原采样框落亮度滑杆轨道 | colors.json `panel_bg` 改 `(10,1300,20,40)`→`#E8E3CE` |
| C-26 025 选中胶囊 | **接受（A）** | 025 纯白(≥252)像素=0、`#FAF2DE` 10102px；026 `#FAF2DE` 24960px（E7）；修正采样后 `(360,1870,40,20)=#FAF2DE` share 82% | 08 §4/§5 改 `#FAF2DE`（=`token_reader_standard_card_yellow`）；colors.json 025/026 `selected_pill_bg` 改框并落值 |
| C-29 031 侧栏坐标 | **接受（B）** | 侧栏文本带 y610–644（选中 `#000`）/ y741+（未选 `#969696`，F6/E12）；原框落顶部分类 Tab 行 | 09 §3 采样点改 `(42,610)`/`(42,741)`；colors.json 改框（选中 `#000000`、未选 `#969696`） |
| C-31 7 色板「完全对应」 | **部分接受** | 数值 7/7 正确；「完全对应资源」不成立：`#1A1A1A` 与最近资源项 ΔRGB=9/5；「6 套皮肤×5 底色」与「7 档主题」不是同一维度 | visual-spec §1.1 改写为「1–5 与 `token_reader_global_bg_*` 同值；6/7 无精确同值项，语义待动态确认」 |

### 2.2 字号 / 字宽 / dp

| ID | 判定 | 回应与证据 | 已改 |
|---|---|---|---|
| T-02 阅读器页脚 12sp | **接受（A）** | 资源 `fqreader_layout_reader_bottom_container.xml`：`tv_page_index android:textSize="14.0sp"`；29px 数字墨迹按 0.72–0.79 反推 13.7–15.6sp。**资源优先，12sp 错** | visual-spec §2、08 §1 改 **14sp**；`measure_text.py` 该行加资源列 |
| T-03 「字宽 63px」 | **部分接受** | 24sp 结论不变；`63px=24sp` 是 **em advance**，实测 advance 中位 64px、单字墨迹宽中位 57px（T-03/4b）。原文「字宽实测 63px」表述不准 | visual-spec §2、08 §1 改为「字号 24sp=63px（em advance；advance 中位 64px、单字墨迹 57px）」 |
| T-04 / D-03 反推比率 | **接受（A）** | 脚本实际打印 `sp@0.90`，文档写 `ink/0.95`，且单一比率无法解释 CJK(0.952)/阅读器(0.913)/数字(0.72–0.79) | visual-spec §2 增「三分法」表 + 优先规则；`measure_text.py` 改为同时打印 `@0.95/@0.90/digit@0.75` 并加资源列 |
| T-05 / X-02 底栏选中字号 | **部分接受** | 事实成立：010/012 选中 41px(16sp)、014/015/016/034 选中 46–47px(≈18sp，inkW 91 vs 80–81)。但「规则」现有 6 页无法区分「按 Tab 位不同」 vs 「切换动画未完成」 | 文档先标「两种实测」（10 §5、visual-spec §2）；按 P-01 补采 046+ 定论（结果见 §4） |
| T-06 031 左侧栏 16sp | **接受（A）** | 侧栏文本带 ink 35–37px→14.0–14.8sp；原 40px 采样框落在顶部分类 Tab 行 | visual-spec §2、09 §2/§3 改 **14sp**（选中 Bold/未选 `#969696`）；colors.json 改框 |
| T-07 09 §2 列表书名 16sp | **接受（A）** | ink 35px→14.0sp，与 visual-spec §2 矛盾 | 09 §2/§3 改 **14sp** |
| T-10 章标题采样框 | **接受（记录）** | 标题带 y147–212，原框从 y=165 起截掉顶部 18px；改用带偏移后 ink 67px→26.8sp，结论 27sp 成立 | `measure_text.py` 标题框改 `(40,140,700,90)` |
| D-04 悬浮球端点 | **接受** | `2242÷2.625=854.10`，文档 853.6 为笔误 | visual-spec §3、01 §2 改 **854.1dp** |

### 2.3 索引与数据质量

| ID | 判定 | 回应与证据 | 已改 |
|---|---|---|---|
| I-04 010 缺 captured_at | **接受** | 补 `null` + `captured_at_note`（15:21 锁后、011 15:22:34 前，推定 15:21:5x）；其余 24 条单调递增 | `captures.jsonl` |
| I-05 索引未登记目录/PNG | **接受** | 补登记 035–045（含归属与用途）+ 新建 `research/runtime/runtime-captures.md`（38 张 PNG 的 bytes/sha/尺寸/mtime/亮度 + 「theme-5/6/7 与 036 同 SHA = 夜间切换失败」负证据） | `research/screenshots/index.md` §5、`research/runtime/runtime-captures.md` |
| D-01 colors.json 16 条错框 | **接受** | 见 §3.2；修正后 94 条全部带 `box_note`，`mode` 类附带 `mode_share`，<30% 的 9 条已标 `expected_mixed`+原因（渐变/视频/照片框），非平面采样不再伪装成纯色 | `research/runtime/sample_colors.py`、`colors.json`（旧文件备份 `colors.before-q3.json`） |

### 2.4 状态覆盖 / 可实现性 / 一致性

| ID | 判定 | 回应与证据 | 已改/待办 |
|---|---|---|---|
| S-01 加载/错误/重试/下拉刷新 | **接受（覆盖缺口）** | 确认 10 份页面文档 0 覆盖，而资源有 `reader_loading`、`error_layout`+`CommonErrorView` | 已纳入 P-03 补采（046+，见 §4），结果回填 `pages/11-states.md` |
| S-02 夜间 | **接受为「证据不足」** | 7 色板含夜间值但无夜间正文帧；`theme-5/6/7.png` 与 036 同 SHA（负证据已登记） | P-04 补采（046+） |
| S-03 font_scale 1.3 | **接受为「证据不足」** | A 组已证 App 有全局字号设置；本组全部截图为 1.0 | P-02 补采（046+，测完恢复 1.0） |
| R-01 「全局不使用明显投影」 | **部分接受** | 抓图内确实未检出（F8：卡片/按钮/悬浮球边界为硬跳变）；但资源有 93 处 elevation + 12+ shadow drawable，「全局」夸大 | visual-spec §4 改为「010–034 抓图范围内未检出；组件级以资源/补采为准」 |
| R-02 书封轻微投影 | **接受** | 028 封面边缘 `#E2DDC8→#02023C` / `#DFDAC5→#4D4651` 硬跳变，无 2–8px 暗带（E10） | 07 §1 删除「带轻微投影」 |
| R-05 主 CTA 单色 | **接受（A）** | 同 C-23 | visual-spec §1 增渐变 token；§8 建议区分大按钮/文字链接 |
| R-07 弹层圆角 | **接受** | 最小二乘拟合 r=44px=16.8dp（`_q3_radius_tabs.txt` [R]）；原 39px 偏低 | visual-spec §3/§4、08 §3 改 **16.8dp**（工程可用 16dp） |
| X-03 我的页搜索条 | **接受** | 白带 x52..806 / y72..170 = 287.6×37.7dp（比首页窄 18dp、下移 9px） | 05 §2 改精确 bounds |
| X-05 页面底色 token | **部分接受** | 010/015/016/019/029/030/034=`#F6F6F6`；**014=`#FFFFFF`**；017/033 页边白但页内装饰色块 | visual-spec §1 增 `bg.page.white`；04 §3 改页底 `#FFFFFF`；06 §1 已细分 |
| X-06 书架 feed 卡边界 | **接受** | 014 页底与卡底同白、无阴影 → 卡片边界几乎不可辨（复刻风险） | 04 §3 标注风险；P-06 补采 4× 放大边界判定 |

---

## 2.9 已修正项清单（离线完成，可直接验收）

> 全部为「只需改文档/数据」的修正；每条给出修正前后与证据。修改文件均在文件头含修订记录。

| # | 文件 | 修正前 | 修正后 | 依据 |
|---|---|---|---|---|
| 1 | `visual-spec.md §2`、`pages/08-reader.md §1` | 阅读器页脚 12sp | **14sp** | 资源 `tv_page_index android:textSize="14.0sp"`（T-02） |
| 2 | `pages/08-reader.md §4/§5`、`visual-spec.md §2` | 选中胶囊白底 `#FFFFFF` | **`#FAF2DE`**（= `token_reader_standard_card_yellow`） | 025/026 纯白=0、`#FAF2DE` 10102/24960px（C-26/X-07） |
| 3 | `visual-spec.md §2`、`pages/08-reader.md §1` | 「字宽实测 63px」 | **「字号 24sp=63px（em advance）；advance 中位 64px、单字墨迹宽中位 57px」** | T-03/4b |
| 4 | `visual-spec.md §2`、`measure_text.py` | `ink/0.95` 单比率（脚本实际 0.90） | **三分法：CJK 0.95 / 数字 0.72–0.79 / 阅读器 0.91；资源字面值优先**；脚本打印三列并加资源列 | T-04/D-03 |
| 5 | `visual-spec.md §2`、`pages/09-rank-full.md §2/§3` | 榜单左侧栏 16sp | **14sp**（选中 Bold `#000` / 未选 14sp `#969696`） | T-06/F6 |
| 6 | `pages/09-rank-full.md §2/§3` | 列表书名 16sp | **14sp** | T-07 |
| 7 | `visual-spec.md §3/§4`、`pages/08-reader.md §3` | 弹层圆角「39px=14.9dp≈16dp」 | **最小二乘拟合 r=44px=16.8dp**（工程取 16dp） | R-07 `[R]` |
| 8 | `pages/07-book-detail.md §3` | 详情页底 `#E1DCC7` +「推断 5% 黑叠色」 | **主体 `#E8E3CE`；`#E0DBC6→#E4DFCA` 仅 y<~850 顶部渐变带** | E9 |
| 9 | `pages/07-book-detail.md §1` | 「书封带轻微投影」 | **删除**（边缘硬跳变） | R-02/E10 |
| 10 | `visual-spec.md §4` | 「全局不使用明显投影」 | **「010–034 抓图内未检出；APK 有 93 处 elevation + 285 个 `*shadow*` drawable，组件级以资源/补采为准」** | R-01（C 组复算 93 处一致） |
| 11 | `visual-spec.md §1`、`pages/06-search.md §3` | 主 CTA 仅纯色 `#FA6725` | 新增 **`brand.orange.gradient`（`#FE8546→#FA6B29`，`fqbase_brand_gradient`）**；大按钮=渐变、文字链接=纯橙（014） | R-05/C-23 |
| 12 | `visual-spec.md §3`、`pages/01-home-recommend.md §2` | 悬浮球下沿 853.6dp | **854.1dp**（2242÷2.625） | D-04 |
| 13 | `pages/06-search.md §1` | 017「整页白底 / 左卡 #FBF0E6 / 右卡 #F3EEF9」 | **页边 `#FFFFFF`；左卡主体 `#FFF8F5`、右卡主体 `#F8F6FB`；`#FBF0E6` 仅为热搜 1–3 名高亮带** | C-16/C-18/C-21 |
| 14 | `visual-spec.md §1`、`pages/04-tab-bookshelf.md §3` | 只有 `bg.page #F6F6F6` | 新增 **`bg.page.white #FFFFFF`**（书架页底）；书架 feed 卡与页底同白、边界风险已标注 | X-05/X-06 |
| 15 | `pages/05-tab-mine.md §2` | 我的页搜索条「约 [42,63][854,162] 与首页同高」 | **白带 x52..806 / y72..170 = 287.6×37.7dp**（窄 18dp、下移 9px） | X-03（C 组复算一致） |
| 16 | `visual-spec.md §1.1` | 7 色板「与资源完全对应」 | **1–5 与 `token_reader_global_bg_*` 同值；6/7 无精确同值项（ΔRGB 5–9），语义待动态确认** | C-31 |
| 17 | `pages/10-navigation-and-state.md §5` | 底栏选中 16sp（单一） | **两种实测**：书城/短剧 16sp（41px）、书架/我的 18sp（46–47px）；规则待 P-01 | T-05/X-02 |
| 18 | `research/runtime/colors.json` + `sample_colors.py` | 16 条采样框错位、无来源说明 | **94 条重跑 + `box_note` + `mode_share`**；<30% 的 9 条标 `expected_mixed`+原因；旧文件 `colors.before-q3.json` | D-01（含 C-06/C-09/C-24/C-29/色板/当前章/轨道/关键词高亮/020 按钮） |
| 19 | `research/runtime/captures.jsonl` | 010 缺 `captured_at` | 补 `null` + `captured_at_note`；文件转无 BOM | I-04 |
| 20 | `research/screenshots/index.md`、`research/runtime/runtime-captures.md`（新建） | 035–045 目录与 38 张 runtime PNG 未登记 | 补登记（含归属/用途/负证据）；`theme-5/6/7` 与 036 同 SHA 记为夜间切换失败 | I-05 |
| 21 | `design-spec/original/pages/11-states.md`（新建） | 无状态矩阵 | 状态矩阵骨架 + 已实证/待采/TODO 三态标注 | S-01/S-02/S-03 |

> 另：`measure_text.py` 章标题采样框由 `(52,165,560,80)` 修正为 `(40,140,700,90)`（原框截掉顶部 18px，T-10 记录项）。

## 3. 不接受 / 需澄清项

### 3.1 D-02「树文件 text 乱码」——**不接受**（文件无缺陷，是控制台编码）

复现：

```powershell
python -c "b=open(r'research/runtime/ui-010-home-recommend.tree.txt','rb').read(); t=b.decode('utf-8'); print(len(b), '推荐榜' in t, '书城' in t)"
# 输出：26441 True True
```

`ui-010-*.tree.txt` 为 **合法 UTF-8**（26441 B），含「推荐榜/书城」；乱码只出现在 PowerShell 5.1 的 `Get-Content`/`Select-String` 控制台输出（系统代码页 GBK），用 `read` 工具或 Python `utf-8` 读取均正常。→ 文件层不需要修；建议后续脚本统一 `-Encoding UTF8`（我在 `research/runtime/*.ps1` 中已如此）。

### 3.2 对「R-07 与 q3_consistency [7d] 矛盾」的说明

`[7d]` 用「首行 inset≈半径」得 榜单卡 11px≈4.2dp，与同报告 `[R]` 最小二乘拟合 **r=21px=8.0dp（SSE=3，判定通过 R-06）** 冲突。首行 inset 不是圆角半径（受抗锯齿/描边影响），本组仍采用 `[R]` 拟合值：卡片 **8dp**、弹层 **16.8dp**。

---

## 4. 重采完成情况（046 起，设备锁 owner=ui-visual-2 / ttl 1200）

> 设备窗口：interaction 组持有锁至 16:3x，C 组按「busy 每 60s 重试、最多 20 分钟」执行；若始终拿不到，记录为「仍需设备补采」并给出采集卡（§5）。

<!-- CAPTURE_RESULTS -->
### 4.0 C 组独立复算（与质疑方数值一致，可复现）

```powershell
python research/runtime/q3_recheck_visual.py
```

| 复算项 | C 组实测 | 质疑方 | 一致 |
|---|---|---|---|
| 010 底部「书城」选中 ink | W81 × **H41**（16.4sp@0.95） | 41px | ✅ |
| 014 底部「书架」选中 ink | W91 × **H46**（18.4sp） | 46px | ✅ |
| 015 底部「我的」选中 ink | W91 × **H47**（18.8sp） | 47px | ✅ |
| 015 我的页搜索条 | 755×99px = **287.6×37.7dp**（x52..806 / y72..170） | 287.6×37.7dp | ✅ |
| 资源：阅读器页脚 | `tv_page_index android:textSize="14.0sp"` | 14sp | ✅ |
| 资源：主 CTA | `BrandTextButton{book_mall_entrance}` + `app:brandStyleType=@integer/fqbase_brand_gradient` | 渐变 | ✅ |
| 资源：阴影/elevation | 全部 layout* 目录合计 **93 处 `android:elevation=`**；`*shadow*` drawable 285 个 | 93 处 / 12+ | ✅（口径一致） |

→ **T-05 的「两种实测」成立**（已写入 visual-spec §2 与 10 §5），但其「规则」（按 Tab 位 vs 动画未完成）必须靠 P-01 同会话连续切换才能定论。

### 4.2 通道降级与 047–056 作废（2026-11-23 16:35）

- **通道裁决**：adb 主机转发不可恢复（`docs/DEVICE-CHANNEL-FALLBACK.md`），改 `tools\capture.mjs`（截图）+ `MuMuManager sh`（输入/状态）；`uiautomator dump` 不可用，新页面结构改用截图 + `dumpsys activity top/window`；010–034 的 adb 期 UI 树仍有效。
- **锁违规与作废**：16:31–16:33 在 business 组持锁期间，C 组误执行 tap/swipe/back/am start（lead 通报，business 一条 R-01 证据作废）。由此产出的 **047–056 共 10 张全部作废**：不进入任何规范/验收，隔离说明 `research/screenshots/original/_INVALID-047-056-lockviolation.md`，原始记录 `research/runtime/captures-mumush.invalid-lockviolation.jsonl`；释放后删除并重采。
- **流程修正（已固化）**：`q3-recapture3.ps1` 启动时读 `device-lock.mjs status`，**owner ≠ ui-visual-2 直接 ABORT**；每条 guest 命令追加 `; echo __UIV__` 唯一标记；执行清单与逐张坐标见 `research/runtime/q3-recapture-plan.md`。
- **待执行**：business 释放后按 047–069 一次跑完 Phase 1 → load → 2 → 3，Phase 3 末尾恢复 `font_scale=1.0` / `wm 1080x2400` / `density 420` 并复验（069），再 release。

### 4.1 设备基础设施事件链（16:19–16:23，已结案）

**事实链（观察，可复现）**

| 时间 | 事件 | 证据 |
|---|---|---|
| 15:49–16:19 | interaction 组持有设备锁（ttl 1800） | `node tools\device-lock.mjs status` |
| 16:0x–16:19 | 等待期间 `adb devices` 显示 `emulator-5554 offline`；`MuMuManager info` 显示 VM 已启动、`adb_port=16384` | `issues/Q3-response-visual.md` 本节 |
| 16:19:50 | C 组轮询（owner `ui-visual-2`）在第 16 次尝试拿到锁 | `device-lock.mjs status` |
| 16:20 | `adb kill-server/start-server`、`adb connect 127.0.0.1:16384/5555`、`MuMuManager adb -v 0 -c connect` 全部失败；`adb devices` 无在线设备 | 命令原始输出 |
| 16:21 | VM 内验证：`MuMuManager.exe sh -v 0 -c "echo ok"` → `ok`；`getprop init.svc.adbd` → `running`；`ip addr` 正常 → **Android 活着，只是 host↔guest adb 转发失效** | 命令原始输出 |
| 16:21 | 尝试 `MuMuManager control -v 0 restart`（`errcode: 0`）后仍 `offline` | 命令原始输出 |
| 16:22 | lead 通报：`MuMuNxDevice` 多次崩溃，指令**暂停一切 adb/MuMuManager 调用，等待 VM 恢复通知** | lead 消息 |
| 16:23 | C 组释放设备锁（`{"released":true}`），停止所有轮询后台任务 | `device-lock.mjs release` |

**结论**：P0/P1 共 11 组重采**一项未完成**，不是采集失败或状态构造失败，而是 **host 侧 adb 转发基础设施故障**；证据链完整，无编造截图。恢复后按 §4.2 通道（`q3-recapture3.ps1`，编号 047–069）执行，见 `research/runtime/q3-recapture-plan.md`。

**4.1 附：原 adb 方案执行顺序（已被 §4.2 的 mumush 方案取代）**

```powershell
node tools\device-lock.mjs acquire --owner ui-visual-2 --ttl 1800
adb -s emulator-5554 shell "wm size 1080x2400; wm density 420; settings put system font_scale 1.0"
powershell -NoProfile -ExecutionPolicy Bypass -File research\runtime\q3-recapture.ps1 -Phase 1   # 046–057 (P-01/P-05/P-06/P-08/P-10)
powershell -NoProfile -ExecutionPolicy Bypass -File research\runtime\q3-recapture.ps1 -Phase 2   # 058–074 (P-04/P-07/P-09)
powershell -NoProfile -ExecutionPolicy Bypass -File research\runtime\q3-recapture.ps1 -Phase 3   # 075–081 (P-02 + 恢复复验)
python research\runtime\q3_analyze.py   # 直接输出可回填的色值/字号表
node tools\device-lock.mjs release
```

**恢复后需回填的位置**：本文件 §4.2 表、`research/screenshots/index.md` §5.3、`research/runtime/captures.jsonl`（含 `captured_at`）、`design-spec/original/pages/11-states.md`、`visual-spec.md §2`（底栏选中规则）。

---

### 4.3 重采结果（047–069，MuMuManager sh 通道，2026-11-23 16:46–17:00）

**完成 5/6 个 P0 组 + 3/5 个 P1 组**（原始记录 `research/runtime/captures-mumush.jsonl`，清单与逐张状态见 `research/screenshots/index.md` §5.3）：

| 组 | 状态 | 关键结果 |
|---|---|---|
| P-01 底栏选中态 | ✅ 定论 | **选中=18sp（46–47px）**；冷启动默认帧 41px（16sp）→ 此前「两种实测」是**冷启动首帧未完成放大**，非按 Tab 位不同（047–051） |
| P-02 font_scale=1.3 | ✅ | 文字等比放大（16sp→53px、18sp→59px）；**底栏 116→131px（+15px，44.2→49.9dp）**，内容上移；恢复后复验 41px/2284 正常（064–069） |
| P-05 017 底色 | ✅（口径扩展） | 当前登录态：页边 `#F5F6F5/#F6F6F6`、卡片 `#FFFFFF`；与 adb 期 017 的暖/紫卡不同 → **底色随内容/登录态变化**，不能只用一套值（052） |
| P-06 书架卡边界 | ⚠️ 部分 | 053/054 实为书架**「历史」子 Tab（已登录 3 列网格）**：页底 `#FFFFFF` 确认；原「为你推荐 feed」未覆盖 |
| P-10 我的搜索条 | ✅ | 白带 755×99px = **287.6×37.7dp**，与质疑方一致（055） |
| P-04 夜间 / P-07 其他纸色 / P-09 详情随纸色 | ❌ | 色板点击**无效果**：057 基线 与 062「绿纸」**字节相同**（sha `f9111b658074`），060/063 色值仍 `#E8E3CE`；061 为夜间按钮点击后的覆盖层，非夜间正文 → 负证据，需交互组确认色板热区/确认框 |
| P-03 加载/错误 | ❌ | 未取得有效帧（代理黑洞下 056 未产出）；建议 interaction 组在专门会话补采 |
| P-08 榜单切换 | ❌ | 本轮未采（TTL/优先级取舍） |

**流程合规**：本轮两段锁均 `ui-visual-2` 持有（16:46:33–16:53:47、16:54:03–16:59:xx）并在结束时 `release`；全部 guest 命令带 `; echo __UIV__`；结束时复验 `wm 1080x2400 / density 420 / font_scale 1.0`。**未再发生在他人持锁期操作**。
## 5. 仍需设备补采 / 剩余缺口

### 5.1 未完成的重采组（全部 11 组，原因见 §4.1）

| 组 | 优先级 | 内容 | 计划编号 | 阻塞原因 |
|---|---|---|---|---|
| P-01 底栏选中态 | P0 | 书城/短剧/书架/我的 × 连续切换 + 回书城复采 | 046–050 | adb 转发失效 |
| P-02 font_scale=1.3 | P0 | 首页/书架/搜索/榜单/阅读器扉页；测完恢复 1.0 | 075–079（+080/081 复验） | 同上 |
| P-03 加载/错误/重试 | P0 | 断网/代理黑洞构造 | 待定（未分配编号） | 同上 + MuMu 缓存导致构造不稳定 |
| P-04 夜间 | P0 | 阅读器夜间1/2/3 + 我的页夜间 | 068–074 | 同上 |
| P-05 017 底色图层 | P0 | 页面底/左卡/右卡/高亮带分层 | 055 | 同上 |
| P-06 书架卡边界 | P0 | 卡与页底同白是否 1px 描边/极淡阴影 | 056–057 | 同上 |
| P-07 其他纸色胶囊 | P1 | 白/豆绿/淡蓝 × 设置面板+目录 | 060–067 | 同上 |
| P-08 榜单切换 | P1 | 左侧栏「完本榜」+ 分类「出版」 | 052–053 | 同上 |
| P-09 详情页白纸/夜间 | P1 | 详情页随纸色变化 | 063/071 | 同上 |
| P-10 我的页搜索条 | P1 | 精确 bounds + dump | 054 | 同上 |
| P-11 圆角 4× 放大 | P1 | 024/025 圆角拟合 | 无需新增截图（离线裁剪即可） | **已完成**：采用 `issues/q3_radius_tabs.py` 最小二乘拟合 16.8dp |

### 5.2 恢复后仍可能采不到的项（预先声明）

- 「错误 + 重试」页：App 命中本地缓存时不会进错误态；若代理黑洞仍无效，按「资源存在但无截图」登记，不编造视觉。
- 底栏选中「真规则」：若 046–050 仍出现两种字号，则定为「按页面实现不同」（复刻时按页面分别实现），并记录为产品现状而非测量误差。

### 5.3 本轮**已闭环**的离线项（不依赖设备）

见 §3（文档修正）与 §2.1–2.4 的「已改」列；`colors.json` 已重跑并带 `box_note`/`mode_share`，旧文件备份为 `colors.before-q3.json`。

---

## 6. 复算命令汇总（本次修正均可复现）

```powershell
# 颜色（修正后 94 条，含 box_note / mode_share / expected_mixed）
python research/runtime/sample_colors.py
# 字号（三分法 + 资源列 + 修正后的章标题框）
python research/runtime/measure_text.py
# 质疑方原始脚本（对照用）
python issues/q3_colors.py; python issues/q3_text.py; python issues/q3_radius_tabs.py
python issues/q3_consistency.py; python issues/q3_extra.py; python issues/q3_followup.py
```
