# 阅读器视觉与排版规格（reader-spec）

- **任务**：task-5 / P2-E 阅读器专项（E 组）
- **负责人**：reader
- **时间**：2026-11-23 15:2x（所有时间为 Asia/Shanghai）
- **证据范围**：
  - 截图：`research/screenshots/original/021-reader-coverpage/`、`022-reader-page/`、`023-reader-menu/`、`024-reader-catalog/`、`025-reader-settings/`、`026-reader-spacing/`（由 ui-visual 同期采集，本报告做像素级测量）
  - UI dump：`research/runtime/ui-021…ui-026*.tree.txt`（uiautomator，原始 xml 同名）
  - 资源：`research/apk-analysis/decoded/res/{layout,values,drawable}/`（apktool 2.9.3 解包 base APK v7.4.3.32）
  - 反编译：`research/apk-analysis/decoded/smali_classes12/q16/{b,e,l,o,u}.smali`、`smali_classes17/pn7/z0.smali`、`smali_classes17/on7/a.smali`
  - 排版 CSS：`research/apk-analysis/reader-css/prefer_standard_v581.css`、`prefer_v649.css`
- **基线设备**：emulator-5554，1080×2400 px @420dpi（411.4 × 914.3 dp），font_scale=1.0 ⇒ **1 dp = 2.625 px**；本文所有 dp = px / 2.625。
- **标注约定**：`[观察]` 直接测量/读取；`[推断]` 由观察推导；`[未知]` 未能验证。每条数值都注明来源。
- **修订记录**：
  - v1（2026-11-23 15:2x）：首版，静态测量 + 设备实测（字号/行距/边距/主题）。
  - v2（2026-11-23 16:0x，回应 Q3 复核）：① 澄清页脚字号=**14sp**（资源 + 像素复算，见 §1 第 2 条）；② 说明 `12sp` 仅出现在设置面板「字号值」`tv_text_size`，与页脚是不同控件；③ 新增 **§9 页面状态与边界交互**（加载态 `reader_loading`、错误态 `error_layout`/`CommonErrorView`、重试、回弹/首末页提示、下拉加书签、护眼提醒、上下模式底栏隐藏）；④ 主题 5/6/7 底色由"推断"明确标注为**待设备验证**。

> 阅读器正文字号、行距、边距的**权威来源是实测像素 + 反编译常量**，不是"常见阅读器默认值"。
> 当前软件状态（ui-visual 会话）：书《四合院：傻柱的两界人生》，字体=方正悠黑，字号=24，主题=米黄（theme id 2），翻页=覆盖，行段间距=适中，页面边距=适中。

---

## 1. 阅读页整体结构（观察，UI dump + 截图）

`fqreader_activity_reader_new.xml` 根布局 = `TransitionRootView{root_view}`，内含：
`ReaderViewLayout{reader_view}`（正文画布）+ `reader_loading` + `error_layout`（`CommonErrorView{reader_status}` + 返回键）+ `reader_menu_view_container`（菜单层，空容器，运行时挂载）。

阅读正文页（`ui-022-reader-page.tree.txt`，无菜单态）：

| 区域 | id | bounds(px) | 尺寸(px) | 尺寸(dp) | 来源 |
|---|---|---|---|---|---|
| 正文画布 | `reader_view` / `reader_lib_pageview` | `[0,0][1080,2400]` | 1080×2400 | 411.4×914.3 | UI dump |
| 顶栏容器（书/章名条） | `container` | `[0,0][1080,116]` | 1080×116 | 411.4×**44.2** | UI dump |
| 顶栏返回箭头 | `iv_back` | `[63,48][76,74]` | 13×26 | 5×9.9 | UI dump |
| 顶栏标题文本 | `tv_chapter_name` | `[97,34][954,87]` | 857×53 | 326×20.2 | UI dump |
| 底栏容器 | `layout_container` | `[0,2303][1080,2400]` | 1080×**97** | 411.4×**37.0** | UI dump |
| 页码文本 | `tv_page_index` | `[63,2327][178,2376]` | — | 左边距 24dp | UI dump |
| 底部时间 | 匿名 TextView | `[837,2327][926,2376]` | 89×49 | 33.9×18.7 | UI dump |
| 电量图标 | 匿名 View | `[957,2336][1017,2367]` | 60×31 | 22.9×11.8 | UI dump |

- 顶栏/底栏**无独立背景色**：采样 `#E8E3CE` = 页面底色（透明覆盖在正文上）[观察：023 截图像素]。
- 顶栏标题 **14sp**；页码 **14sp**；时间 **14sp**（资源 `fqreader_layout_reader_top.xml` L4、`fqreader_layout_reader_bottom_container.xml` L4 均为 `textSize="14.0sp"`；`fqreader_layout_reader_bottom.xml` 里 20dip/32dip 只是容器高度，不含字号）[观察：资源]。
  - **像素复算（独立验证 14sp）**：12sp 数字 ink 高实测 **23px**（设置面板 `tv_text_size`="24"，12sp，`[397,1461][433,1504]`，025 截图）。若页脚为 12sp，其数字 ink 高应 ≈23px；实测页脚时间 "15:29" ink 高 **27px**（`[840,923]×[2339,2365]`，022 截图）、页码 "1/8696" ink 高 **29px**（含斜杠，`[66,176]×[2339,2367]`）。27/23 ≈ 1.17 = **14/12** ⇒ 页脚 **14sp** 成立。
  - **易混淆点（Q3 复核提出）**：`12sp` 只出现在设置面板"字号值"控件（`res/layout/fqreader_layout_text_size_setting.xml`：`tv_text_size textSize="12.0sp"`、`text_size_name 12sp`）与首末页/退出提示文案（`fqreader_layout_reader_first_final_scroll_tip.xml` 的 `12.0sp`）；**不是**阅读页页脚字号。页脚/顶栏固定 14sp。
- 顶栏标题在截图中显示为**书名**（"四合院：傻柱的两界人生"），不是章名 [观察：022 截图 + tree]。`tv_chapter_name` 语义为"顶部标题"，在章首页显示书名，正文内另行绘制章标题。[推断]
- 顶栏左右内边距：资源 `paddingStart=20.0dip`、`paddingBottom=7.0dip`，`iv_back` 尺寸 wrap（drawable `fqreader_img_reader_back`），标题 `marginStart=8dip` [观察：资源]。
- 底栏：`fqreader_layout_reader_bottom.xml` = `View(20dip, gone)` + `include 高度 32.0dip`；`_bottom_container.xml` 为 ConstraintLayout，左右 `paddingStart/End=24dip`，页码 14sp，右侧时间/电量 [观察：资源 + UI dump]。**底栏 37dp ≠ 资源 20+32dp 之和**——实际 layout_container 高度由 page_index 文本行高决定（32dp include 被 wrap 约束）。

## 2. 正文排版核心数值（观察：截图逐像素测量）

测量方法：`research/reverse-engineering/reader-pixels.py`，对 `022-reader-page/screen.png` 做「背景色众数 + 行带检测 + 行首/列边界」，背景色 `#E8E3CE`，阈值 luma 差 >90。

| 指标 | 实测值(px) | 换算(dp / em) | 说明 |
|---|---|---|---|
| 页面背景色 | `#E8E3CE` | — | = `token_reader_global_bg_yellow`(#FFE8E3CE)，theme id 2（米黄） |
| 正文主色 | `#141000` | — | = `token_reader_global_text_yellow`(#FF141000) |
| 次要文字色（顶栏/页码） | `#938E7C` | — | = `#66141000`(40% α) 叠加在 `#E8E3CE` 上的合成值，逐位吻合 |
| 正文字号 | **63** | **24 dp** | 字宽逐字测量 63px；`reader_font_dp_size` 默认 24，`dp2px(24)=63` |
| 同行行距（行 pitch） | **137–140（均值 ≈138）** | 52.6 dp = **2.19 em** | 连续正文行 band 起点差 |
| 段间额外间距 | **+51 ~ +52** | 19.4–19.8 dp = **0.82 em** | = CSS `p{margin:0.41em 0}` 上下各 0.41em |
| 左边距（正文） | **63** | **24 dp** | 首行缩进后 ink 起点 193 = 63+126(+4 侧承) |
| 右边距（正文） | **63** | **24 dp** | ink 最右 1012–1015；内容右边界 1080-63=1017 |
| 内容可用宽度 | **954** | 363.4 dp | = 1080 − 2×63 |
| 首行缩进 | **126** | 2 em = 48 dp | CSS `.body{text-indent:2em}`；实测首行 ink 起点 193 = 63+126+4 |
| 每行字数（非首行） | **15 字** | — | 15×63=945 ≤ 954 < 16×63=1008 |
| 每行字数（段首行） | **13 字** | — | 可用宽 954−126=828 ⇒ 13×63=819 ≤ 828 < 14×63=882 |
| 章标题字号 | ink 高 67px | **1.47 em = 92.6 px (35.3 dp)** | CSS `.chapterTitle{font-size:1.47em}`；宋体 bold |
| 章标题左边距 | 63 | 24 dp | 标题无缩进、左对齐 |
| 章标题上间距 | 46 px(内容区顶起算) | 17.5 dp | CSS `.chapterTitle{margin:46px 0 0 0}`（绝对 px，不随字号缩放） |
| 章标题→正文首段 | 正文首行 ink 339，标题 ink 底 213 | — | CSS `.chapterTitle+*{margin-top:64px}` |

### 2.1 行距精确公式（推断 + 实测锚定）
- 实测：fontSize=63px、theme 2、字体=方正悠黑、行段间距=适中（`reader_lib_key_line_spacing_mode=1` = CSS `line-space:0.68em`）时 pitch=138px。
- 拟合：`pitch = fontSize × (1.50 + 0.68) = 63 × 2.18 = 137.3 ≈ 138`（1.50 = 该字体自然行高 em 系数）[推断]
- 因此实现式：**`lineHeight = fontSizePx × (fontNaturalLineHeightEm + lineSpaceEm)`**，其中 `lineSpaceEm` 取 4 档预设（见 §4.2）；`fontNaturalLineHeightEm` 由字体度量决定，默认字体需另测（见 §7 待验证）。
- 段间距：`paragraphGap = 2 × 0.41 × fontSize`（适中=0.82em；紧凑 0.60em；宽松 0.82em；超紧凑 0.60em，见 reader-css）。

### 2.2 每页容量（实测）
- **实测内容盒**：顶部 = 顶栏下沿 **115.5 px（44 dp）**，底部上限 = 底栏上沿 **2303 px**；内容盒 ≈ **954 × 2187.5 px（363.4 × 833.3 dp）**（满行页首行 ink top 154/155、14 行/页推导，见 §7.1）。
- 满行页实测 **14 行**（行 pitch 138）；理论 15 行在带段间距时放不下（差 4px）。
- 每行字数：非首行 **15 字**、段首行 **13 字** ⇒ 单页净字数 ≈ **180–200 字**（满行页）；章首页因章标题占位为 12 行。
- 旁证：目录显示第 1 章 2303 字；全书总页数 8694（默认排版）/566 章 ⇒ 约 15.4 页/章（不同章字数不等）。
- 引擎侧可用区（反编译）：`ReaderConfig.getMarginTop()=getMarginBottom()=40dp=105px`、横向 `24dp=63px`（`smali_classes17/pn7/z0.smali` 构造函数：`do7/e.g(ctx,0x28)` ×2、`do7/e.g(ctx,0x18)`）；横向边距与截图 63px **完全一致**，纵向则以上方实测的"顶栏下沿"为准（引擎 40dp + 顶栏视觉差约 4dp）。[观察：smali + 截图]

## 3. 阅读菜单（中央点击后）

`ui-023-reader-menu.tree.txt` / `ui-025-reader-settings.tree.txt`：

| 区域 | id | bounds(px) | 尺寸(px) | 尺寸(dp) |
|---|---|---|---|---|
| 顶部工具条容器 | `menu_nav_top_layout` | `[0,0][1080,179]` | 1080×179 | 411.4×68.2 |
| 顶部条内容行 | RelativeLayout | `[0,63][1080,179]` | 1080×116 | 411.4×44.2 |
| 返回 | `back_button` | `[42,89][105,152]` | 63×63 | 24×24 |
| 加入书架 | TextView | `[517,63][693,179]` | 176×114 | 67×43.4 |
| 听书悬浮球 | `listen` | `[891,1874][1038,2021]` | 147×147 | 56×56（= `reader_tts_icon_width/height=56dip`）|
| 底部面板容器 | `menu_layout` | `[0,2073][1080,2400]` | 1080×327 | 411.4×124.6 |
| 章节进度区 | `progress_layout` | `[0,2074][1080,2226]` | 1080×152 | 411.4×57.9 |
| 上一章 | `previous_one` | `[63,2084][174,2216]` | 111×132 | 42.3×50.3 |
| 章节拖动条 | `seek_bar` | `[174,2089][906,2210]` | 732×121 | 278.9×46.1 |
| 下一章 | `next_one` | `[906,2084][1017,2216]` | 111×132 | 42.3×50.3 |
| 底部导航容器 | `bottom_container` | `[0,2226][1080,2348]` | 1080×122 | 411.4×46.5 |
| 目录/夜间/设置 三格 | RelativeLayout ×3 | `[42,2238][374,2345]` 等 | 332×107 | 126.5×40.8 |
| 三格图标 | `iv_catalog/iv_theme/iv_setting` | `[176,2238][239,2301]` | 63×63 | 24×24 |
| 三格文字 | `tv_catalog` 等 | `[182,2306][234,2345]` | — | 11sp（资源 22px 文本高） |

- 菜单遮罩：正文变暗使用的面板色采样 `#DAD6C1`（按钮/控件底），面板本体 `#E8E3CE` 与页面同色 [观察：025 像素]。
- 章节拖动条为 `SeekBar`（可拖动跳章），两侧"上一章/下一章"为文本按钮；底部三格 = 目录 / 夜间(切换日/夜主题) / 设置。

## 4. 设置面板（观察：UI dump 精确 bounds + 截图取色）

设置面板整体：`setting_layout` = `[0,1244][1080,2226]`，高 982px=374dp；顶部 0.5dp 分隔线（`view_top_line`），底部 0.5dp 分隔线（alpha 0.1）。

| 行 | 控件 | bounds(px) | 尺寸(px)/dp | 颜色/文本 | 来源 |
|---|---|---|---|---|---|
| 亮度 | `seekbar_brightness` | `[106,1277][835,1398]` | 729×121 / 277.7×46.1 | 轨道 #DAD6C1 | UI dump+像素 |
| 护眼模式 | `layout_eye_protection` | `[835,1277][1038,1398]` | — | 文本"护眼模式"+眼睛图标 42×42px | UI dump |
| 字号 | 行容器 | `[42,1430][1038,1535]` | 996×105 | — | UI dump |
| 字号- | `text_size_minus_bg` | `[148,1441][365,1524]` | 217×83 / 82.7×31.6 | 圆角胶囊 #DAD6C1 | UI dump+像素 |
| 字号值 | `tv_text_size` | `[397,1461][433,1504]` | 36×43 | 文本"24"，12sp | UI dump+资源 |
| 字号+ | `text_size_plus_bg` | `[465,1441][682,1524]` | 217×83 | 胶囊 #DAD6C1 | UI dump |
| 字体 | `wrapper_text_font`/`tv_text_font` | `[724,1441][1038,1524]` | 314×83 | 文本"方正悠黑"，14sp | UI dump+资源 |
| 颜色 | 行 | `[42,1567][1038,1672]` | 996×105 | 标签"颜色" | UI dump |
| 主题色板 | `rv_theme` 7 个 item | `[148,1578]…[1036,1661]`，item 84×83，步距 134 | 32×31.6dp，步距 51.0dp | 7 个圆形色板 | UI dump |
| 颜色1..7 实际色值 | — | 圆心采样 | — | `#F6F6F6` / `#E8E3CE` / `#E4F0D8` / `#D8E4F0` / `#0E0E0E` / `#1A1A1A` / `#262626` | 像素采样 |
| 背景 | `rv_background` | `[117,1720][1080,1793]` | 963×73 | 4 张图片背景 + "自定义+" | UI dump |
| 翻页 | `mo_page_turn` | `[148,1852][1038,1936]` | 890×84 | 5 选项，每格 176×84（67×32dp）：仿真/覆盖/平移/上下/无动画 | UI dump |
| 其他 | 行 | `[42,1978][1038,2062]` | 996×84 | 间距设置 / 评论设置 / 更多 | UI dump |
| 自动阅读 | `auto_read_click` | `[42,2062][1038][2225]` | 996×163 | "开启自动阅读 ▷" | UI dump |
| 底栏目录 | `tv_catalog` | `[182,2306][234,2345]` | — | 图标 63×63 + 文字 | UI dump |
| 夜间 | `tv_theme` | `[514,2306][566,2345]` | — | 同上 | UI dump |
| 设置 | `tv_setting` | `[846,2306][898,2345]` | — | 同上 | UI dump |

### 4.1 主题（观察 + 反编译）
- 主题共 **7 档**（设置面板 7 个色板），色值 = `token_reader_global_bg_*`，与反编译 `q16/u` 的 `reader_lib_theme`(1..7) 对应。**1–4 底色已设备像素实测**；**5/6/7（夜间）底色为推断值，待设备验证**（点击时被「切换夜间模式」确认框拦截，未完成确认后的取样）：

| id | 名称 | 页面底色(实测/资源) | 正文主色 | 次要(40%) | 说明 |
|---|---|---|---|---|---|
| 1 | 白 | `#F6F6F6` | `#000000` | `#66000000` | token_reader_global_bg_white |
| 2 | 米黄（默认） | `#E8E3CE` | `#141000` | `#66141000` | 默认值 2；截图实测吻合 |
| 3 | 豆绿 | `#E4F0D8` | `#000000` | `#66000000` | |
| 4 | 淡蓝 | `#D8E4F0` | `#000000` | `#66000000` | |
| 5 | 夜间1 | `#0E0E0E`（推断，待设备验证） | `#B7B7B7` | `#99B7B7B7` | 默认夜间目标 id=5 |
| 6 | 夜间2 | `#1A1A1A`（推断，待设备验证） | `#808080` | `#99808080` | token_reader_global_bg_black2 |
| 7 | 夜间3 | `#262626`（推断，待设备验证） | `#8C8C8C` | `#998C8C8C` | token_reader_global_bg_black3；G 组观测 dark_theme=7 |
- 高亮/选中：`token_reader_global_highlight_30??` 实际取 `highlight_<theme>`；米黄主题 `#CC8114`（选中文字）、`#1ACC8114`（划线底色）；夜间 `#99FA6725`。[观察：colors.xml]
- 卡片/选中胶囊：`token_reader_standard_card_yellow=#FAF2DE`（**已像素实测**：025 截图中选中"覆盖"胶囊区域众数=#FAF2DE，8265 px；资源同名 token 亦为 #FAF2DE）[观察]。
- 控件底（未选中胶囊/按钮）：**实测 `#DAD6C1`**（无同名资源，推断为运行时肤色合成，见 §7）。

### 4.2 行段间距（观察：资源 + 反编译 + UI dump）
- 设置项：`间距设置` 弹层（`ui-026`），面板 `[0,1769][1080,2400]`；标题"间距设置"；两个子项：
  1. **行段间距**：5 选项 `小 / 较小 / 适中 / 大 / 自定义`，每格 201×84px（76.6×32dp），选中项高亮块 201×74；当前选中=**适中**。
  2. **页面边距**：5 选项 `小 / 适中 / 较大 / 大 / 智能匹配`，每格 201×84px；当前选中=**适中**。
- 反编译映射 `q16/l`：`reader_lib_key_line_spacing_mode` int，默认 **1**，运行时限幅 `[-1, 2]` ⇒ 4 档预设；`key_page_space_setting` int，默认 0；`key_local_line_space_setting`/`key_local_para_space_setting`/`key_custom_space_line_setting`/`key_custom_space_para_setting` 为 float（自定义滑杆连续值，默认 0.0）。
- 4 档预设 ↔ CSS（`reader-css/prefer_*_v581.css`，字号/字体/缩进/对齐完全相同，**只差行距与段间距**；但设备实测显示本版本是 v649 连续缩放语义，4 档为预设按钮，实测 pitch 见 §7.2）：

| mode | UI 名称 | CSS 文件 | line-space | p margin(=段间距/2) | 推得行 pitch @24dp/方正悠黑 | 推得段间额外 |
|---|---|---|---|---|---|---|
| −1 | 小 | prefer_x_narrow_v581 | 0.35em | 0.30em | 63×(1.5+0.35)=116.6 | 2×0.30×63=37.8 |
| 0 | 较小 | prefer_narrow_v581 | 0.50em | 0.30em | 63×2.00=126 | 37.8 |
| 1 | 适中 | prefer_standard_v581 | 0.68em | 0.41em | **138（实测 138 ✓）** | **51.7（实测 52 ✓）** |
| 2 | 大 | prefer_looser_v581 | 1.00em | 0.41em | 63×2.50=157.5 | 51.7 |
- `prefer_v649.css` 为连续缩放版：`--spacing-scale`/`--margin-scale` 两个 CSS 变量，`p{line-space:calc(0.7em*var(--spacing-scale,1)); margin:calc(0.4em*var(--margin-scale,1)) 0}`；"自定义"滑杆即注入这两个 scale。[推测：v649 由引擎选中；以实测切换结果校准，见 §7]

### 4.3 字号（观察：反编译常量 + UI dump）
- `reader_font_dp_size` int，默认 **24**（dp），存 dp 值；`dp2px(24)=63px`。
- **可选档位仅 19 个**（`q16/e.a()` 数组，硬编码）：`13, 15, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 32, 36, 40, 44`（dp）；px = ×2.625 ⇒ `34, 39, 45, 47, 50, 53, 55, 58, 60, 63, 66, 68, 71, 74, 76, 84, 95, 105, 116`。
- 只接受上述数组内的值（`q16/b.k(I)` 校验 `ArraysKt.contains`，否则丢弃并打日志）。
- 步进（`q16/b.f()`，按当前字号分段）：13–19dp 段 +4dp、20–24dp 段 +3dp、25–30dp 段 +2dp、其余 +1dp（dp 步进经 `dp2px` 转 px）。**UI 实际按档位数组移动还是按此步进，见 §7 实测**。
- A-/A+ 按钮：217×83px 胶囊；中间显示当前值（"24"）。

### 4.4 翻页模式（观察：反编译 + UI dump）
- 5 种，UI 顺序固定：`仿真 / 覆盖 / 平移 / 上下 / 无动画`。
- 存储键 `reader_lib_page_turn_mode` int，默认 **2**，合法区间 `(0,6)` 即 **1..5**（`q16/o.g(I)` 校验）⇒ 映射：

| 值 | UI 名称 | 语义 |
|---|---|---|
| 1 | 仿真 | 仿真书页卷曲（curl） |
| 2 | 覆盖 | 新页覆盖旧页（默认，当前选中） |
| 3 | 平移 | 水平平移 |
| 4 | 上下 | 垂直滚动（"上下翻页模式暂不支持显示"提示对应 `show_reader_bottom_switch_hint`） |
| 5 | 无动画 | 直接切换 |

- 自动阅读有独立的翻页模式 `reader_lib_auto_read_page_turn_mode`(默认 2)、`reader_lib_key_auto_page_speed_gear`(默认 3)、`reader_lib_key_left_right_auto_page_speed_gear`(默认 3)。

### 4.5 更多设置（观察：资源 + MMKV 键）
`fqreader_layout_reader_more_settings.xml` = 标题"更多设置"(48dp MenuTitleView) + RecyclerView（左右 padding 20dp，switch/forward 两种 item）。对应 MMKV 键（G 组实测存在）：
`key_volume_key_page_turn`（音量键翻页）、`key_one_hand_turn_page`（单手模式）、`key_lock_screen_time`（屏幕常亮/锁屏时间）、`key_pull_down_add_bookmark`（下拉页面快捷添加书签）、`key_reader_progress_type`（阅读进度设置 → `fqreader_layout_reader_progress_type_new.xml`：显示章节页数 / 显示章内已读百分比 / 章首页数 / 本章字数）、`key_auto_listen_read_sync`（边听边读同步）、`key_show_title_play_button`、`key_pre_page_margin_mode`（智能匹配页边距）、`key_highlight_enabled`（划线）。
- 进度显示样式在 UI 上表现为底栏页码文本，两种口径示例文案：`读到 123/3324 页` 与 `88%`、`本章字数`、`章首页数`（strings.xml）[观察]。

### 4.6 字体（观察：反编译 + UI dump）
- 键 `reader_lib_font_name`（string，默认 `""` → 显示"系统字体"）；字体清单来自 `reader_db_0.reader_font_config`（49 行，服务端下发，字体文件落 `files/font/`）。当前会话显示 **"方正悠黑"**。
- 字体弹层入口：字号行右侧 `wrapper_text_font`（314×83px，文本+箭头）。

## 5. 目录（观察：`ui-024-reader-catalog.tree.txt`）

面板 `[0,115][1080,2226]`（顶部留 115px = 状态栏+顶栏），结构：

| 区块 | 元素 | bounds(px) | 尺寸(px)/dp | 文本/说明 |
|---|---|---|---|---|
| 头部 | `book_header_layout` | `[0,115][1080,340]` | 1080×225 | 书封+书名+作者+关注+搜全文 |
| 书封 | `book_cover` | `[42,167][157,340]` | 115×173 / 43.8×65.9 | `common_book_cover_corners_radius=6dip` |
| 书名 | `book_title` | `[189,175][748,244]` | 559×69 | 长按可选 |
| 作者 | `tv_author_name` | `[247,270][427,322]` | — | + 头像 47×47px |
| 关注 | `follow_view` | `[443,266][566,326]` | 123×60 / 46.9×22.9 | 胶囊 |
| 搜全文 | `search_btn` | `[823,256][1038,340]` | 215×84 | 图标+文本 |
| Tab | `catalog_sliding_tab` | `[0,382][519,487]` | 519×105 / 40dp 高 | 详情 / 目录 / 笔记（当前=目录） |
| 统计行 | `title_total_chapters` | `[42,528][784,573]` | — | "共566章 已完结" |
| 精简/倒序 | `title_tv_mode` / `title_tv_chapter_sort` | `[816,526][916,574]` / `[979,526][1043,574]` | — | "精简"、"倒序" 可切换 |
| 列表 | `catalog_recycler_view` | `[0,613][1080,2226]` | — | 每项高 **196px = 74.7dp** |
| 当前章高亮 | `iv_current_item` | `[42,745][84,787]` | 42×42 | 当前章左侧图标 |
| 章名 | `chapter_name` | `[84,737][389,795]` | — | 文本高 58px ⇒ 16sp 级 |
| 章内进度 | `tv_progress_up` | `[933,742][1038,790]` | — | "读到5%"（右对齐） |
| 章副信息 | `sub_text` | `[42,806][402,854]` | — | "2303字・03月12日 19:05"（字数+更新时间） |

- 目录数据：566 章（该书完本），首个非当前项的章名从 x=42 起（无左图标占位），当前章从 x=84 起（图标占位 42px）[观察]。
- 切换章节：点列表项 → 阅读页跳到该章；底部 `上一章/下一章` 按钮与拖动条同样可跨章。跨章后底栏页码分母（全书总页数）不变、分子变为该章首页全局页序（"1/8696" → 章内跳转时更新）[推断，见 §7]。

## 6. 视觉细节汇总（可直接实现）
- 圆角：字号按钮/更多按钮/翻页选项/间距选项 = 胶囊（`radius=90dip`，实际按高度取半圆 16dp；资源 `fqreader_bg_more_bg`/`fqreader_bg_text_size_change_white` 均写 `corners radius=90.0dip`）[观察：资源]。
- 主题色板圆点：直径 32dp（84px），选中加 1.3dp 描边（`fqreader_bg_theme_*`：`stroke width=1.2999878dip`，宋体无）[观察：资源]。
- 夜间色板叠加月亮图标（`fqbase_icon_theme_moon_v525`，内边距 8dp）。
- 背景图区域：4 个图片背景项 159×73px（60.6×27.8dp）+ "自定义"项（图标行+文本），支持骨架/下载进度遮罩 [UI dump]。
- 菜单顶部 3 图标：听书（Compose）、UGC 开关、更多（⋮）。
- 阅读页无状态栏文字（全屏沉浸），但顶栏位于状态栏区域内：[观察：截图 y=0..63 无系统状态栏图标]。

## 7. 设备实测校准结果（2026-11-23 15:38–16:05，emulator-5554）

设备实测（详细过程见 `research/interaction-records/reader-interactions.md`，原始数据 `research/runtime/*.png`、`research/runtime/mmkv/*.mmkv`）：

### 7.1 满行页几何（决定性测量）
- 满行页（第 2/3 页）首行 ink top = **154 / 155 px**；正文行 band 高 56–60px。
- 推导内容盒顶部 = 154 − (138−60)/2 ≈ **115 px ≈ 44 dp**（= 顶栏高度 44dp），底部上限 = 底栏顶 **2303 px**；内容盒高 ≈ **2187 px（833 dp）**。
  - 说明：引擎配置里 `getMarginTop/Bottom=40dp`，但实际正文起点=顶栏下沿 44dp；复刻时按「正文区=顶栏下沿到底栏上沿」实现更贴近观测（40dp 为引擎内边距，顶栏再叠加 4dp 视觉差）。
- 满行页实测 **14 行/页**（第 2 页行首：154, 292, 434, 621, 759, 949, 1088, 1227, 1364, 1503, 1692, 1830, 1969, 2109）；最后一页 15 行差 4px 放不下（段间距参与行高累计）。
- 每行字数：非首行 **15 字**（15×63=945≤954），段首行 **13 字**（可用 828px）；实测行右边界 1012–1015（内容右界 1017）。
- 全书总页数随排版实时变化（同一章）：默认 **8694**；行距「大」**9727**；行距「较小」**8176**。⇒ 页码/总页数必须由排版结果重算，不能持久化当权威。

### 7.2 行段间距 4 档（实测 pitch，字号 24dp / 字体 方正悠黑）
| mode | UI | 实测行 pitch | 段间额外 | 与 CSS 关系 |
|---|---|---|---|---|
| −1 | 小 | **113–114 px** | **+41 px** | `line-space`≈0.31em、段距≈0.65em（连续缩放版 v649 的结果，非 v581 的 0.35em/0.30em） |
| 0 | 较小 | **129 px** | **+49 px** | ≈0.55em / 0.78em |
| 1 | 适中（默认） | **138 px** | **+50 px** | 0.68em / 0.82em（与 v581 `prefer_standard` 一致） |
| 2 | 大 | **152–154 px** | **+63 px** | ≈0.92em / 1.00em |
- 结论：**本版本行距是连续量（v649 的 spacing-scale），4 档只是预设按钮**；"自定义"暴露两条滑杆（行距/段距）。复刻时应实现「行距系数 + 段距系数」两个连续参数，4 个预设取上述实测值。
- 拟合基准行高：`pitch ≈ fontSize×(1.49+lineSpaceEm)`（适中：63×2.18=137.3 ≈ 138）。字体从"方正悠黑"到"系统字体"实测**行位完全一致**（035 与 022 的 body band 起点逐行相同）⇒ 自然行高系数 1.5 是引擎常量而非字体度量。

### 7.3 页面边距 5 档（实测 ink 边界）
| 档位 | 左 ink | 右 ink | 推导边距(dp) |
|---|---|---|---|
| 小 | 55 px | 1026 px | **20 dp**（52.5px + 2.5 侧承） |
| 适中（默认） | 65 px | 1014 px | **24 dp**（63px） |
| 较大 | 75 px | 1004 px | **28 dp** |
| 大 | 86 px | 993 px | **32 dp** |
| 智能匹配 | — | — | 弹「智能匹配页边距」提示；MMKV 新增 `key_has_show_report_page_margin_adapt_dialog=1` |
- 步长 **4dp**；左右对称。
- `key_page_space_setting` 实测在切换后仍为 0（异步落盘滞后），**不能把 0 当作"小"**；UI 选中态与几何才是真值来源。

### 7.4 字号
- A+/A- **每次 ±1 dp**：24 → 25 → 26 → 27（实测 UI 数字），A- 逐次 27→26→25→24。
- 档位取自 19 项数组（见 §4.3），即 24→25→26→27 是数组相邻项；13 为最小、44 为最大。
- 持久化键 `reader_font_dp_size` 回读为 24（测试后已回位）；存在异步落盘滞后。

### 7.5 主题（实测像素）
- theme 1/2/3/4 页面底色实测 **#F6F6F6 / #E8E3CE / #E4F0D8 / #D8E4F0**，与设置面板色板圆点同值，也与 `token_reader_global_bg_*` 一致。
- theme 5/6/7（夜间）点击后弹「切换夜间模式」确认框：「手动切换将关闭「夜间模式跟随系统」功能，可点击"阅读器-日夜间"重新打开」，按钮 取消 / **确认（品牌橙 #FA6725）**。⇒ 夜间主题与「智能主题/夜间跟随系统」互斥，切换需二次确认。
- 正文主色实测 #141000（米黄）、顶栏/页码 40% 文字实测 #938E7C（= #66141000 over #E8E3CE）。
- 设置面板控件底色实测 **#DAD6C1**（米黄主题），选中胶囊 **#FAF2DE**（= token_reader_standard_card_yellow）；`#DAD6C1` 在资源中无同名项（推断为运行时肤色合成，其他主题取值未逐档采样）。

### 7.6 顶栏文案规则（实测）
- 章首页：顶栏标题显示**书名**（如"四合院：傻柱的帝国时代"）。
- 章内页：顶栏标题显示**章名**（如"第1章 何大清跑路"）。
- 菜单打开时顶栏为 179px（68dp）高（含状态栏 63px），会遮住章标题上沿——这是菜单态的正常覆盖，不是排版错误。

### 7.7 仍未验证（原因）
| 项 | 原因 |
|---|---|
| 5 种翻页动画的时长/缓动/位移 | 设备时间窗不足，未做 screenrecord 抽帧；仅确认选中态与存储映射 |
| 长按选词/划线面板 | `key_highlight_enabled=0` 且未触发 |
| 自动阅读（自动翻页速度档）表现 | 入口存在未点测 |
| 夜间 3 档（5/6/7）页面底色 | 被"切换夜间模式"确认框拦住，未做确认后取样；推断为 `#0E0E0E/#1A1A1A/#262626` |
| 控件底色其他主题取值 | 只采样米黄主题 |
| 目录点章跳转后的页码联动 | 未点选跳章 |
| 断网/缓存离线行为 | 未取得断网实测窗口（见 `reader-cache-offline.md` §7） |

## 8. 证据索引
| 证据 | 路径 |
|---|---|
| 阅读页截图 | `research/screenshots/original/022-reader-page/screen.png` |
| 阅读页 UI 树 | `research/runtime/ui-022-reader-page.{xml,tree.txt}` |
| 菜单/设置/间距/目录 截图 | `.../original/023-reader-menu`、`025-reader-settings`、`026-reader-spacing`、`024-reader-catalog` |
| 对应 UI 树 | `research/runtime/ui-02{3,4,5,6}-*.tree.txt` |
| 像素测量脚本 | `research/reverse-engineering/reader-pixels.py` |
| 排版 CSS | `research/apk-analysis/reader-css/prefer_{standard,looser,narrow,x_narrow}_v581.css`、`prefer_v649.css` |
| 反编译设置模型 | `smali_classes12/q16/{b,e,l,o,u}.smali`（字号数组/间距/翻页/主题） |
| 引擎配置实现 | `smali_classes17/pn7/z0.smali`、`smali_classes17/on7/a.smali` |
| 布局/资源 | `res/layout/fqreader_activity_reader_new.xml`、`fqreader_layout_reader_{top,bottom,bottom_container}.xml`、`fqreader_layout_text_size_setting.xml`、`fqreader_layout_turn_page_setting.xml`、`fqreader_layout_multi_space.xml`、`fqreader_layout_theme_setting.xml`、`res/drawable/fqreader_bg_theme_*.xml`、`res/values/colors.xml` |

## 9. 页面状态与边界交互（加载 / 错误 / 重试 / 回弹 / 下拉 / 提醒）

> 本节回应 Q3 复核：补全阅读器「非稳态」组件。所有尺寸来自 `research/apk-analysis/decoded/res/layout/`，行为部分区分观察/推断。

### 9.1 层级与可见性（观察：fqreader_activity_reader_new.xml）
`TransitionRootView{root_view}` 子 View 顺序即 Z 序（后者在上）：
1. `ReaderViewLayout{reader_view}` 正文画布（始终存在，fill_parent）
2. `DragonLoadingFrameLayout{reader_loading}` 加载层（layout_gravity=center、wrap_content、默认 gone）
3. `LinearLayout{error_layout}` 错误层（fill_parent、默认 gone）
4. `FrameLayout{reader_menu_view_container}` 菜单层（fill_parent、空容器）

⇒ 加载/错误/菜单均为覆盖式，不销毁正文布局；关闭后同排版参数下无需重新分页。

### 9.2 加载态（观察：资源 + strings）
- 组件：`com.dragon.read.widget.DragonLoadingFrameLayout`，居中，wrap_content（无固定尺寸）；文案 `loading`=「加载中」；默认隐藏，进入阅读器/切章/网络取章时显示。[观察]
- 未采集到加载态截图（设备窗口内未捕获）⇒ 加载动画样式（转圈/骨架）**待设备验证**；资源另有 `fqreader_layout_skeleton_reader_loading.xml` / `_title_loading` 骨架屏，推断为章节标题/内容骨架。[推断]

### 9.3 错误态与重试（观察：资源 + strings）
- 容器：`error_layout`（vertical LinearLayout，fill_parent，默认 gone）。
- 返回：`back` ImageView **24×24dp**（63×63px），`layout_marginTop=11dp`（≈29px）、`layout_marginStart=20dp`（≈52.5px），图标 `fqbase_icon_search_back`。
- 主体：`CommonErrorView{reader_status}`（fill_parent × wrap_content），属性 **`app:enableRefreshWhenNetworkBetter="false"`** ⇒ **网络恢复后不自动刷新**，必须用户手动点重试。
- 文案：`network_unavailable_retry`=「网络出错，请点击重试」。
- 全文搜索错误态（独立视图 `fqreader_layout_reader_search_error.xml`）：14sp、文字色 `color_303030_40`（#66101010）、`paddingTop=120dp`（315px）、gravity=center_horizontal、同文案。
- 复刻要求：错误页保留返回入口 24dp/11dp/20dp 三个偏移；重试必须是显式交互，不做"网络恢复自动重载"。

### 9.4 回弹与首/末页提示（观察：fqreader_layout_reader_first_final_scroll_tip.xml + fqreader_layout_readerview.xml）
- 与 `ReaderOverScrollView` 参数一一对应：`topOverScroll=148dip`、`bottomOverScroll=148dip`、`leftOverScroll=164dip`、`rightOverScroll=164dip`、frictionFactorX/Y=0.5、enableOverFling=false、enableEdgeGlow=false。
- 回弹触区：`view_top_tip`/`view_bottom_tip` 高 **148dp**（translationY=∓148dp）；`view_left_tip`/`view_right_tip` 宽 **164dp**（translationX=∓164dp）。
- 首/末页提示文字：`tv_top_tip`/`tv_bottom_tip`/`tv_left_tip`/`tv_right_tip` **14sp**，文案「已到第一页」（reader_first_scroll_text）/「已到最后一页」（reader_final_scroll_text）；两侧装饰线 12dp×0.5dp、与文字间距 8dp；旧版布局整体位移 ±42dp（上/下）与 ±49dp（左/右）。
- 新版退出提示（`ll_reader_{top,bottom,left,right}_exit_tip_layout`）：容器 28dp，文字 **12sp**，含 NavigateMoreView 箭头（8dp），四方向位移 ±44dp；具体文案运行时下发，**待设备验证**。
- 上下翻页模式下：`show_reader_bottom_switch_hint`=「上下翻页模式暂不支持显示」⇒ 底栏页码/时间等显示被隐藏。[观察：strings；触发条件推断]

### 9.5 下拉 / 章末 / 书末（观察：strings + MMKV + page-inventory）
- 下拉加书签：更多设置项「下拉页面快捷添加书签」（`pull_down_add_bookmark`），对应 MMKV `key_pull_down_add_bookmark`，G 组实测默认 **0（关闭）**；开启后下拉手势添加/删除书签（`bookmark_pull_down_guide`=「下拉页面可添加/删除书签」）。
- 章末：`reader_continue_read_next_chapter`=「继续阅读下一章」、`reader_continue_read_next_page`=「继续阅读下一页」（末页继续入口）。
- 书末：进入 `BookEndActivity` 书末页（page-inventory P-DETAIL-02）。
- 健康提醒：`reader_healthy_reading_title`=「让眼睛休息一下吧」、`reader_time_tip_text`=「温馨提醒：小说好看，也要记得休息哦！」（阅读时长提醒弹层，触发阈值**待设备验证**）。

### 9.6 与正文排版的关系
- 加载/错误层覆盖正文时，正文内容盒（954×2187.5px）不变；错误页为全屏居中布局，不复用正文边距。
- 回弹提示贴在 over-scroll 边界外侧（148/164dp），与正文内容盒各边（顶 44dp / 底 37dp / 左右 24dp）不是同一套数值，实现时分开定义。