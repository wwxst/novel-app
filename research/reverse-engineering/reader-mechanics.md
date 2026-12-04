# 阅读器机制（reader-mechanics）：分页算法、状态机、进度锚点、设置映射

- **任务**：task-5 / P2-E（E 组）
- **负责人**：reader
- **时间**：2026-11-23 15:2x
- **证据范围**：反编译 `research/apk-analysis/decoded/smali_classes{12,16,17}/…`（q16 设置模型、pn7/z0 引擎配置、reader/lib 分页框架）、排版 CSS `research/apk-analysis/reader-css/`、实测截图 `022-reader-page`、UI dump `ui-022/023/024/025/026`、G 组 DB/MMKV 快照（`research/reverse-engineering/data-models.md` §2.4/§2.6）
- **覆盖边界**：分页计算发生在 Native 排版引擎（`libtttext.so`/`libTTHtmlParser.so`/`libskity.so`，见 `native-and-assets.md`），二进制未反编译；本文的"分页算法"是从 **CSS 约束 + 实测行/页几何 + 反编译 Java 侧常量** 反推的可实现模型，非引擎源码。
- **标注**：`[观察]` 反编译字面量或实测；`[推断]` 推导；`[未知]`。

---

## 1. 排版/分页算法（可实现模型）

### 1.1 输入参数
| 参数 | 来源 | 值（默认） |
|---|---|---|
| 视口 | 设备 | 1080×2400 px（411.4×914.3 dp @420dpi） |
| 引擎边距 | `pn7/z0.<init>`：`do7/e.g(ctx,40)` ×2、`do7/e.g(ctx,24)` | top=bottom=**40dp=105px**，左右=**24dp=63px** [观察] |
| 正文字号 | `q16/b`：`reader_font_dp_size` | **24dp=63px**；19 档数组（§3.1） |
| 行距档 | `q16/l`：`reader_lib_key_line_spacing_mode` ∈[−1,2]，默认 1 | 行距 em ∈ {0.35, 0.50, 0.68, 1.00}；段距 em ∈{0.30,0.30,0.41,0.41} |
| 字体 | `reader_lib_font_name` | 当前"方正悠黑"；自然行高 em ≈1.50（实测拟合） |
| 主题 | `reader_lib_theme` ∈1..7 | 2（米黄） |
| 内容盒尺寸 | 由实测 | 宽 954px（1080−2×63）；高 2187px（2400−116−97）[推断] |

### 1.2 行盒与页盒公式（推断，实测锚定）
```
emPx        = 24 * 2.625 = 63                      // 字号
linePitch   = emPx * (fontNaturalLineHeightEm + lineSpaceEm)
            = 63 * (1.50 + 0.68) = 137.3 ≈ 138px   // 实测 137–140
paraGap     = emPx * 2 * paraMarginEm
            = 63 * 0.82 = 51.7 ≈ 52px              // 实测 +51~52
firstIndent = 2 * emPx = 126px                     // CSS text-indent:2em，实测吻合
charsPerLine        = floor(contentWidth / emPx) = floor(954/63) = 15
charsPerLineFirstLn = floor((954-126)/63) = 13
linesPerPage        = floor(contentHeight / linePitch) ≈ floor(2187/138) = 15 行(理论)
                      // 实测章首页净正文 12 行（章标题占位 + 段间距）；满行页需实测
```
- 断行规则：中文按字断行 + 标点挤压（`IReaderConfig$InlinePunctuationCompressType`，默认 `kDisable`），`.body{text-align:justify}` 两端对齐，末行左对齐 [观察：CSS + 反编译接口]。
- 断页规则：**按行断页**（不是按段）；段间距会随段落挤入行高计算；章标题独占新页（每章首页从 `.chapterTitle` 起）；图片 `break-before:always`/`break-after:always`（`fqreader_layout_*.picture*`），图与图注 `break-before:avoid` [观察：CSS]。
- 章首页结构：章标题（1.47em，margin-top 46px）+ `64px`（`chapterTitle+*`）→ 正文段落（首行缩进 2em）[观察：CSS]。
- 页码：全书统一页序（底栏 "1/8696"），分子 = 全书第 N 页，分母 = 全书总页数（服务端/本地预分页结果）。「显示章节页数」选项改为「章内页/章总页」。「读到 x/y 页」为可选进度样式 [观察：strings + UI dump]。

### 1.3 分页触发与重排
- 触发：字号/字体/行距/段距/页面边距/主题/横竖屏/分屏变化 → `DefaultFrameController.relayout`（日志 `[relayout] 重排版异常：`）[观察：反编译字符串]。
- 重排后位置恢复：先按「章节 id + 段落锚点」重新定位再算页号（见 §4），不是保留旧 page_index——因为页数会变（DB 里 `page_index` 与 `paragraph_id` 同时存在，G 组结论一致）[推断，DB 字段为观察]。
- 预取/缓存：`ReaderCacheManager`（"clear layout data cache"）、`prefix_public_draw_op_cache`（绘制指令缓存 `DrawOpCacheItem`）、`prefix_public_text_para_cache_<bookId>`（段落缓存 TTL 1h）[观察：G 组 data-flow §2]。

## 2. 阅读状态机

```
进入 ReaderActivity
 ├─ 书封页（封面/书名/作者/评分/简介/书评 + 「← 左滑开始阅读」）  ← 详情页"开始阅读"进入时先到此
 │    └─ 左滑 → 正文
 ├─ 读 MMKV reader_last_chapter_id_cache.key_last_chapter_id_list → 快速定位章
 ├─ 读 reader_progress_db_0.t_recent_book_read_progress(book_id) → 精确 page/段落锚点
 ├─ 读设置：reader_font_dp_size / reader_lib_* / reader_lib_theme / page_turn_mode / spacing
 ├─ 取章节内容：内存 → prefix_public_<bookId> 文件缓存(TTL 24h) → 网络
 │    ├─ 缓存命中 → 直接渲染
 │    ├─ 未命中且在线 → loading(DragonLoadingFrameLayout) → 渲染
 │    └─ 未命中且离线 → error_layout(CommonErrorView, enableRefreshWhenNetworkBetter=false) 或 offline 卡片
 ├─ 分页（引擎）→ 显示 page_index/页数/进度
 └─ 翻页/切章循环：
      ├─ 每页写 WAL（原始消费 update_state=0）→ ~21s 聚合写权威进度(update_state=1)
      ├─ 到章末 → 自动进入下一章（loadData=true, interceptTurnPage）
      ├─ 到全书末页 → BookEndActivity（书末页）
      └─ 退出/后台 → 无额外 flush（进度 21s 窗口内丢）
```
- 章节定位日志（反编译 `DefaultFrameController`）：`定位内容到: chapterId = …`、`有缓存，定位到第 N 页`、`无缓存，定位失败，跳转章首，targetText：…`、`精确定位到句子: … offset: …` [观察：字符串]。
- 拦截页：`PageInterceptor` / `interceptTurnPage`（广告/推荐插页），`ChapterEndRecNewStyleLine` 等章末组件 [观察]。

## 3. 设置映射表（代码级，全部 `[观察]` 于 smali）

存储：MMKV `files/mmkv/prefix_public_reader_lib_config_cache`（KMP `KmpSharedPreferencesImpl`，G 组已确认落盘文件名）+ `prefix_public_id_reader_menu_setting_config.key_setting_setting_model_did`（冗余 JSON）。

### 3.1 字号（`q16/b`，默认 `j=0x18=24`）
- 键：`reader_font_dp_size` int(dp)；迁移键 `reader_lib_para_text_size`（旧 px）
- 合法值数组（19 档，硬编码）：`13,15,17,18,19,20,21,22,23,24,25,26,27,28,29,32,36,40,44`（dp）
- 写入接口 `k(I)`：不在数组内则拒绝（打日志），数组内才写 MMKV
- 步进 `f()`：按当前 dp 分段 → 13–19:+4dp；20–24:+3dp；25–30:+2dp；其余 +1dp（再 dp2px）
- 相关键：`reader_lib_font_name`(string, 默认 "")、`key_has_change_font`(bool)、`key_has_reader_text_size_setted`(bool)、`key_is_traditional_chinese`(bool)、`key_mark_hint_font_size_changed`(bool)

### 3.2 行距/段距/页边距（`q16/l`）
| 键 | 类型 | 默认 | 含义 |
|---|---|---|---|
| `reader_lib_key_line_spacing_mode` | int | **1** | 行段间距 4 档预设，运行时限幅 [−1,2]：−1=小/0=较小/1=适中/2=大 |
| `key_local_line_space_setting` | float | 0.0 | 自定义行距值（本地） |
| `key_local_para_space_setting` | float | 0.0 | 自定义段距值（本地） |
| `key_custom_space_line_setting` | float | 0.0 | 自定义行距（滑杆落库） |
| `key_custom_space_para_setting` | float | 0.0 | 自定义段距（滑杆落库） |
| `key_page_space_setting` | int | **0** | 页面边距档位（UI 5 档：小/适中/较大/大/智能匹配） |
| `key_pre_page_margin_mode` / `key_pre_landing_page_margin_mode` | int | — | 智能匹配页边距（进入阅读器写入） |
| `key_has_show_report_page_margin_adapt_dialog` | bool | false | 页边距自适应提示已展示 |

- 页面边距最终作用于引擎 `getMarginTop/Bottom`（40dp 基准）与左右 24dp；环境变量 `getConcaveHeight()`（刘海/挖孔）另有补偿 [推断：getter 存在，未见调用点]。
- 4 档预设只改 `line-space` 与 `p margin`，字号/字体/缩进/对齐**不变**（CSS 逐行比对结论）。

### 3.3 主题（`q16/u`）
| 键 | 类型 | 默认 | 含义 |
|---|---|---|---|
| `reader_lib_theme` | int | **2** | 当前生效主题 1..7 |
| `reader_lib_reader_day_theme` | int | **2** | 日间主题（默认值见 `o16/e.<init>`：`iput 0x2`）|
| `reader_lib_reader_dark_theme` | int | **5** | 夜间主题；命中「更多夜间模式」实验时默认 = 5+(darkCount−1)，G 组实测 7 ⇒ darkCount=3 |
| `reader_custom_bg_theme` | int | 1 | 自定义背景主题 id |
| `key_intelligent_theme` | bool | true | 智能主题（跟随系统日/夜切换） |
| `key_has_reader_dark_theme_changed` | bool | false | 用户是否手改过夜间主题 |
| `key_setting_theme_hint_show_timestamp` | long | 0 | 主题引导 3 天内不重复 |

- 主题色值表见 `design-spec/original/reader-spec.md` §4.1（7 档：`#F6F6F6 / #E8E3CE / #E4F0D8 / #D8E4F0 / #0E0E0E / #1A1A1A / #262626`，截图色板逐点采样 + `token_reader_global_bg_*` 资源一致）。
- `pn7/z0.getBackgroundColor()` 走旧映射（1..5→`reader_*_theme_bg`），与实际页面底色（token 值）**不一致**：实测页面=#E8E3CE(token)，旧资源 yellow=#DED9C5 ⇒ 页面绘制不以该方法为真值，复刻时以 token 表为准 [观察+推断]。

### 3.4 翻页（`q16/o`）
| 键 | 类型 | 默认 | 含义 |
|---|---|---|---|
| `reader_lib_page_turn_mode` | int | **2** | 1=仿真 2=覆盖 3=平移 4=上下 5=无动画（合法 (0,6)）|
| `reader_lib_auto_read_page_turn_mode` | int | 2 | 自动阅读时翻页模式 |
| `reader_lib_key_auto_page_speed_gear` | int | 3 | 自动阅读速度档 |
| `reader_lib_key_left_right_auto_page_speed_gear` | int | 3 | 左右翻页自动速度档 |
| `key_volume_key_page_turn` | bool | — | 音量键翻页 |

### 3.5 其他阅读设置键（G 组 MMKV 实测存在，语义由资源文案确定）
`key_one_hand_turn_page`(单手模式)、`key_lock_screen_time`(屏幕常亮)、`key_pull_down_add_bookmark`(下拉添加书签)、`key_reader_progress_type`(阅读进度样式)、`key_auto_listen_read_sync`(边听边读)、`key_show_title_play_button`、`key_pre_page_margin_mode`、`key_highlight_enabled`(划线)、`key_reader_type<bookId>`(阅读器类型, 实测 3)。

### 3.6 设备实测校准（2026-11-23 15:38–16:05，emulator-5554）
- **字号步进**：A+/A- 每次 **±1 dp**（UI 24→25→26→27，A- 逐次回落），即沿 §3.1 的 19 项数组移动；代码里的 4/3/2/1dp 步进函数（`q16/b.f()`）并非按钮行为。
- **行距 4 档实测行 pitch**（font 24dp，字体无关）：小 **113–114**、较小 **129**、适中 **138**、大 **152–154** px；段间额外 **+41 / +49 / +50 / +63** px。⇒ 本版本是 v649 连续缩放语义（4 档=预设按钮，自定义=两条滑杆）。
- **页面边距实测**：小/适中/较大/大 ⇒ 左右各 **20 / 24 / 28 / 32 dp**（步长 4dp），左右对称；智能匹配弹提示并写 `key_has_show_report_page_margin_adapt_dialog=1`。
- **主题**：1/2/3/4 实测底色 `#F6F6F6 / #E8E3CE / #E4F0D8 / #D8E4F0`；5/6/7（夜间）切换时弹「切换夜间模式」确认框（关闭"夜间跟随系统"），确认后生效。
- **总页数随排版变化**：同章默认 8694 → 行距大 9727 → 行距较小 8176。⇒ 页码/总页数不是持久化事实，必须由当前排版重算。
- **MMKV 落盘滞后**：设置变更后 0.7–1.2s 内 pull 仍可能是旧值（异步写）。读值做实验时必须"变更→等 UI 反馈→再 pull 多次取最后值"。
- 以上实测的截图/MMKV 原始文件：`research/runtime/*.png`、`research/runtime/mmkv/*.mmkv`；解析脚本 `research/reverse-engineering/reader-mmkv-parse.py`。

## 4. 进度锚点（与 DB 对齐）

### 4.1 权威表 `reader_progress_db_0`
`t_chapter_read_progress(book_id, chapter_id)` / `t_recent_book_read_progress(book_id)`，G 组实测行（`data-models.md` §2.4）：
```
chapter_id / chapter_index / page_index(0基) / paragraph_id(0基) / line_in_paragraph_offset
start_container_index / start_element_index / start_element_offset
book_page_progress(本章内%) / chapter_recent_read_progress_rate / chapter_show_read_progress_rate
total_chapter_count_progress_rate(全书%) / short_story_pager_progress_rate
book_type="READ" / genre_type="NOVEL" / update_state=1 / ms_timestamp / create_timestamp_ms
```
- **恢复位置必须用「段落锚点」**（paragraph_id + line offset + container/element/offset），`page_index` 仅用于同排版下快速跳转；字号/行距变化后 page_index 失效 [观察：字段并存 + `DefaultFrameController` 定位日志]。
- 双写：`reader_real_consume_progress_db_0`（原始，update_state=0）→ ~21s 聚合 → 权威库（update_state=1）→ `t_read_chapter_progress_upload_record` 待上报 [观察：G 组时间线]。
- MMKV 快速恢复键：`reader_last_chapter_id_cache.key_last_chapter_id_list`（实测=当前 chapter_id）[观察]。

### 4.2 页码口径
- 底栏 `tv_page_index` 文本格式 `N/M`：N=全书第 N 页，M=全书总页数（实测 "1/8696"、"3/26005" 两个会话）[观察：UI dump]。
- 目录项进度 `读到 X%`：本章内已读百分比（`chapter_show_read_progress_rate`，实测第 1 章首屏 5%）[观察]。
- 菜单拖动条 `seek_bar`：章级拖动（配 上一章/下一章），拖动结束跳章 [推断：控件类型 + 布局]。

## 5. 翻页框架与动画（反编译结构）
- 层级：`ReaderOverScrollView(over_scroll_view)` → `FrameLayout(frame_pager_container)` → `ReaderFramePager(frame_pager)` → 每页 `FrameLayout` + `reader_lib_pageview`（正文）+ 顶/底栏覆盖层 [观察：UI dump + `fqreader_layout_readerview.xml`]。
- 过滚动参数（`fqreader_layout_readerview.xml`）：`leftOverScroll=164dip`、`rightOverScroll=164dip`、`topOverScroll=148dip`、`bottomOverScroll=148dip`、`frictionFactorX/Y=0.5`、`enableEdgeGlow=false`、`enableOverFling=false` [观察：资源]。
- 翻页状态机：`FramePager`（`ReaderTurnPageState`/`ReaderTurnPageDestination`/`Direction` 注解与枚举），`page\b.smali` 按 `getPageTurnMode()` 分支处理底部按钮状态与吸附 [观察：反编译]。
- 首/末页提示：`reader_first_scroll_text=已到第一页`、`reader_final_scroll_text=已到最后一页`（`fqreader_layout_reader_first_final_scroll_tip`）[观察]。

## 6. 无法验证 / 未知
1. **Native 引擎分页的精确舍入**（最后一行是否允许压 1–2px、标点悬挂、孤行控制）——需逐页截图穷举或反编译 `.so`，本次未做。
2. 字体自然行高系数 1.50 由实测拟合；已用"方正悠黑↔系统字体"两组截图验证 body 行位逐行一致（见 §3.6），但其他字体/字号极端档（13dp、44dp）未测。
3. ~~行距 4 档实测~~ **已实测**（§3.6：113.5/129/138/152.5px）。
4. ~~页面边距 5 档~~ **已实测**（§3.6：20/24/28/32dp）。
5. ~~字号 ± 行为~~ **已实测**（§3.6：每次 ±1dp 沿 19 项数组移动）。
6. `reader_lib_key_line_spacing_mode` 的 int 与 4 档 UI 名称对应 **已实测**：−1=小、0=较小、1=适中、2=大。
7. 翻页动画参数（时长、插值器、卷曲半径）未实测（设备时间窗不足）。
8. 夜间主题 5/6/7 的页面底色未直接取样（被确认框拦截），推断为 `#0E0E0E/#1A1A1A/#262626`（= token_reader_global_bg_black/black2/black3）。
9. 目录跳章、拖条跳章后的页码/进度联动未实测。
10. 断网/离线读章行为未实测（见 `reader-cache-offline.md` §7）。
