# design-tokens.md — base APK 设计令牌（Design Tokens）初表

- **任务**：task-1 / P1-A APK 静态逆向研究
- **负责人**：apk-static（A 组）
- **时间**：2026-11-23
- **证据范围**：base APK `research/apk-analysis/apk/com.dragon.read.oversea.gp.apk`（SHA256 `e62edc31…6906cf`，v7.4.3.32 / code 74332）
  - apktool 2.9.3 全量反编译产物：`research/apk-analysis/decoded/res/values/`
  - 统计脚本：`research/apk-analysis/_gen-token-stats.mjs` → `research/apk-analysis/token-stats.json`
  - REA `decode-android-resources`：`research/apk-analysis/resources.raw.json`（778 KB，202 s，evidence 见 §11）
  - 阅读器排版 CSS：`research/apk-analysis/reader-css/`（从 APK `assets/` 解出）
- **覆盖边界**：覆盖 XML 资源层（`res/values*/`、`res/layout*/`、`res/drawable*/`）+ 阅读器 CSS 排版层。Jetpack Compose 页面（`com.dragon.read.kmp.*`、`ui/` 下的 Compose 屏）的令牌在 Kotlin 代码中，未逐一提取。
- **未解决项**：Compose 侧颜色/间距常量、阅读器正文字号的绝对 pt 值、`theme-color:colorN` 的色值映射（见 §10）。

> 标注约定：**观察** = 直接从解码资源读到的字面值；**推断** = 由多条观察归纳；**未知** = 未能验证。

---

## 1. 结论摘要

1. **观察** 设计令牌存在三层命名：
   - `token_*`：语义令牌层，含浅/深成对定义（`_light` / `_dark` 后缀），是真正的 design token 层。共 **354** 个 `token_` 前缀颜色。
   - `token_reader_*`：阅读器专用令牌矩阵，**6 套皮肤 × 5 种底色背景**（见 §3），共 91 + 21×5 = 196 个。
   - `fqbase_dp_N` / `fqbase_sp_N`：数值刻度层（间距/字号），`fqbase_dp_*` 37 个、`fqbase_sp_*` 10 个。
   - 其余机器生成名（`color_XXXXXX` 557 个、`skin_color_*_light/_dark` 603 个）为历史遗留，不建议作为语义令牌使用。
2. **观察** 暗色模式**不使用** Android `values-night` 资源限定符。`res/values-night/colors.xml` 仅 8 KB（vs 主 `colors.xml` 313 KB），暗色靠**资源名 `_dark` 后缀 + 运行时皮肤切换**实现（650+ 对 light/dark 双份颜色）。
3. **观察** 主色/强调色（`res/values/colors.xml`）：
   - `colorAccent = @color/color_FD5346 = #FFFD5346`
   - `colorPrimary = #FFFFFFFF`、`colorPrimaryDark = #FFFFFFFF`（**主色是白色**，不是品牌色）
   - `<color name="Primary">#FFFE2C55</color>`（抖音红，用于抖音侧组件）
   - 真正的**品牌橙**是 `token_orange_brand_light = #FFFA6725` / `_dark = #FFCC561F`
4. **推断** 主题 `AppTheme`（`@style/Theme.AppCompat.Light.NoActionBar`）只把 `colorAccent` 指向品牌红橙，页面大面积背景仍靠布局/皮肤令牌显式指定 → **无法从主题推导整站配色**，必须按 `token_*` 取值。
5. **观察（最重要）** 阅读器正文排版由 **7 个 CSS 文件**驱动（非 WebView，而是 Native 排版引擎）：4 档「行距预设」+ 1 个 v6.4.9 起的「CSS 变量连续缩放」版本。**行距预设只改 `line-space`，不改字号/字体**（§8）。

---

## 2. 品牌与语义色令牌（观察）

来源：`research/apk-analysis/decoded/res/values/colors.xml`（`Select-String 'name="token_'`）。

| 令牌资源名 | 实际值 | 说明 |
|---|---|---|
| `token_orange_brand_light` | `#FFFA6725` | 品牌橙（浅色模式） |
| `token_orange_brand_dark` | `#FFCC561F` | 品牌橙（暗色模式） |
| `token_orange_brand_70_light` | `#B3FA6725` (70% α) | 品牌橙 70% |
| `token_orange_brand_70_dark` | `#CCCC561F` | |
| `token_orange_brand_10_light` | `#1AFA6725` (≈10% α) | 品牌橙浅底 |
| `token_orange_brand_10_dark` | `#33CC561F` | |
| `token_green_brand_light` / `_dark` | `#FF00AE83` / `#FF008060` | 绿色品牌（正向/成功） |
| `token_green_brand_10_light` / `_dark` | `#1A00AE83` / `#33008060` | |
| `token_gold_brand_light` / `_dark` | `#FFD7A461` / `#FFA8804C` | 金币/会员金 |
| `token_gold_brand_10_light` / `_dark` | `#1AD7A461` / `#33A8804C` | |
| `token_blue_link_light` / `_dark` | `#FF1367C8` / `#FF2F85E6` | 链接蓝 |
| `token_red_delete_light` / `_dark` | `#FFF43207` / `#FFC72906` | 删除/警示红 |
| `token_yellow_collect_light` / `_dark` | `#FFFFB334` / `#FFCC8F2A` | 收藏黄（星标） |
| `token_bg_dialog_ff_light` / `_dark` | `#FFFFFFFF` / `#FF282828` | 对话框底 |
| `token_bg_dialog_f6_light` / `_dark` | `#FFF6F6F6` / `#FF282828` | 对话框底（次） |
| `token_bg_dialog_icon_ff_light` / `_dark` | `#FFFFFFFF` / `#0FFFFFFF` | 对话框图标色 |

其它直接读取到的基础色（`colors.xml`）：
- `black_text = #FF303030`（`AppTheme` 的 `android:textColor`）
- `colorPrimary = colorPrimaryDark = #FFFFFFFF`
- `colorAccent = #FFFD5346`

品牌色对照（**推断**：三套红/橙并存，重建时只需选出品牌橙一套）：
| 名称 | 值 | 出处 |
|---|---|---|
| 番茄品牌橙（现行） | `#FA6725`（暗色 `#CC561F`） | `token_orange_brand_*` |
| 旧强调色 | `#FD5346` | `colorAccent` |
| 抖音红 | `#FE2C55` | `color name="Primary"` |
| 阅读器高亮橙 | `#FA6725`（与品牌橙同值） | `token_reader_global_highlight_white` |

---

## 3. 阅读器皮肤矩阵（观察，最重要的颜色令牌组）

来源：`res/values/colors.xml`，命名规律 `token_reader_<set>_<role>_<bgName>`。

**5 种阅读底色（bgName）——这是阅读器的核心视觉维度：**

| bgName | 语义 | `token_reader_standard_bg_*` 值 |
|---|---|---|
| `white` | 白（默认） | `#FFF6F6F6` |
| `yellow` | 米黄（护眼） | `#FFE8E3CE` |
| `green` | 豆绿（护眼） | `#FFE4F0D8` |
| `blue` | 淡蓝 | `#FFD8E4F0` |
| `black` | 夜间 | `#FF0E0E0E` |

**每个 bgName 下有 5 个角色槽位**（以 `standard` 为例）：
- `bg_<bgName>`（页面底色）、`bg_<bgName>2`、`bg_<bgName>3`（层级递进底色）
- `card_<bgName>`（卡片/浮层底）
- `op_card_<bgName>`（半透明卡片底，如 `white=#CCFFFFFF`、`black=#0FFFFFFF`）

**6 套皮肤集合（set）及其底色对照表（值为 `bg_<bgName>`）：**

| set | white | yellow | green | blue | black |
|---|---|---|---|---|---|
| `global`（默认/全局） | `#FFF6F6F6` | `#FFE8E3CE` | `#FFE4F0D8` | `#FFD8E4F0` | `#FF0E0E0E` |
| `standard` | `#FFF6F6F6` | `#FFE8E3CE` | `#FFE4F0D8` | `#FFD8E4F0` | `#FF0E0E0E` |
| `pure` | `#FFEBEAEF` | `#FFFDE6CC` | `#FFBCDECB` | `#FFA7CCDC` | `#FF1C1B23` |
| `clear` | `#FFEBEAEF` | `#FFFDE6CC` | `#FFE2EBDF` | `#FFD3EBFA` | `#FF100F16` |
| `light` | `#FFD7D7DB` | `#FFF7E4CF` | `#FFC9DECB` | `#FFC2DEF0` | `#FF262626` |
| `dark` | `#FFDBDBDB` | `#FFE5CEAF` | `#FFCCDBBD` | `#FFBED8E9` | `#FF1F1F1F` |

> **推断**：`global`/`standard` 的 5 组值完全一致 → 二者可能是「全局兜底」与「标准皮肤」的重复定义；`pure/clear/light/dark` 是不同纸质感/亮度倾向的皮肤变体（`pure` 偏冷白、`clear` 偏暖、`light` 偏灰、`dark` 偏沉）。**未知**：这 6 套集合在 UI 上如何命名/呈现（需动态确认）。

**正文/文字色（`token_reader_global_text_*`，按底色给出）：**

| 角色 | white / yellow / green / blue / black |
|---|---|
| `text_<bgName>`（正文主色） | `#FF000000` / `#FF141000` / `#FF000000` / `#FF000000` / `#FFB7B7B7` |
| `text_70_<bgName>`（70% 次要） | `#B3000000` / `#B3141000` / `#B3000000` / `#B3000000` / `#CCB7B7B7` |
| `text_40_<bgName>`（40% 三级） | `#66000000` / `#66141000` / `#66000000` / `#66000000` / `#99B7B7B7` |
| `text_10_<bgName>`（10% 弱化） | `#1A000000` / `#1A141000` / `#1A000000` / `#1A000000` / `#33B7B7B7` |
| `text_06_<bgName>` | `#0F000000` / `#0F141000` / `#0F000000` / `#0F000000` / `#1AB7B7B7` |
| `text_03_<bgName>` | `#08000000` / `#08141000` / `#08000000` / `#08000000` / `#0FB7B7B7` |

**高亮/选中色（`token_reader_global_highlight_*`）：**
- `white = #FFFA6725`（品牌橙）、`yellow = #FFCC8114`、`green = #FF65992E`、`blue = #FF3D85CC`、`black = #99FA6725`（半透明橙）
- `highlight_10_<bgName>`：10% 透明度版本，用于划线段落底色（`white=#1AFA6725`、`yellow=#1ACC8114`、`green=#1A65992E`、`blue=#1A3D85CC`、`black=#33FA6725`）

**侧栏/按钮（`token_reader_global_sidebar_*` / `button_text_*`）**：`sidebar_white=#FFFFFFFF`、`sidebar_black=#FF595959`；`button_text_white=#FFFFFFFF`、`button_text_black=#99FFFFFF`。

**旧版阅读器主题色（`reader_<color>_theme_*`，仍存在，可能是上一代命名）**：
- `reader_black_theme_bg=#FF161616`、`reader_black_theme_bg_v525=#FF0E0E0E`、`reader_black_theme_text_color=#FF8A8A8A`、`reader_black_theme_menu_color=#FF4C4C4C`
- `reader_blue_theme_bg=#FFCCD8E3`、`reader_blue_theme_accent_color=#FF3D85CC`
- `reader_color_blue_link_black=#FF2F85E6`、`reader_color_blue_link_white=#FF1367C8`

**推断**：`token_reader_*` 是 `reader_*_theme_*` 的重构替代版（新代码用 token，旧代码残留 theme 命名）。

---

## 4. 圆角（radius / corner）令牌（观察）

来源：`res/values/dimens.xml` 中名称含 `radius|corner` 的 116 个 `<dimen>`；另统计 `res/drawable*` 中 `android:radius` 字面值（`token-stats.json.cornerRadius`）。

**高频字面值（drawable 中 `android:radius` 出现次数，共 116 种取值）：**

| 值 | 次数 | 典型用途 |
|---|---|---|
| `8.0dip` | 394 | 卡片/对话框主圆角 |
| `6.0dip` | 234 | 卡片次圆角、封面圆角 |
| `2.0dip` | 204 | 标签/小圆角 |
| `4.0dip` | 187 | 小卡片/头像 |
| `12.0dip` | 103 | 大卡片 |
| `22.0dip` | 90 | 胶囊按钮（高 44dp / 2） |
| `20.0dip` | 80 | 胶囊按钮 |
| `100.0dip` | 69 | 全圆（圆形按钮/头像） |
| `16.0dip` | 56 | 大卡片 |

**具名圆角令牌（dimens.xml，挑核心）：**
| 资源名 | 值 | 说明 |
|---|---|---|
| `corner_radius` | `8.0dip` | 通用圆角基准 |
| `common_card_background_corners_radius` | `8.0dip` | 通用卡片 |
| `common_book_cover_corners_radius` | `6.0dip` | 书籍封面（**关键**） |
| `cardview_default_radius` | `2.0dip` | CardView 默认 |
| `dlg_btn_radius` | `8.0dip` | 对话框按钮 |
| `agreement_dialog_corner_radius` | `8.0dip` | 协议弹窗 |
| `follow_btn_radius` | `22.0dip` | 关注按钮（胶囊） |
| `fqbase_common_error_button_radius` | `20.0dip` | 错误页按钮 |
| `fqbase_common_login_confirm_button_radius` | `24.0dip` | 登录确认按钮 |
| `fqbase_bg_error_type_no_choose_radius` | `6.0dip` | 错误类型未选 |
| `bookshelf_item_label_radius` / `fqbase_bookshelf_item_label_radius_v2` | `2.0dip` | 书架角标 |
| `bg_bookshelf_add_item_radius` | `2.0dip` | 书架「+」位 |
| `common_brand_button_radius` | `0.0dip` | 品牌按钮（**直角**） |
| `book_mall_video_auto_play_half_screen_card_corner_radius_v2` | `12.0dip` | 书城视频卡 |
| `book_mall_video_infinite_horizontal_card_corner` | `12.0dip` | 书城横滑卡 |
| `comic_detail_recommend_item_corner_radius` | `4.0dip` | 漫画推荐项 |
| `common_short_series_detail_continue_play_button_radius` | `22.0dip` | 短剧继续播放（胶囊） |
| `fqreader_reader_seek_bar_corner` / `reader_seek_bar_corner` | `2.0dip` | 阅读器进度条 |
| `actor_page_three_col_video_radius` | `12.0dip` | 演员页三列视频 |

---

## 5. 字号（typography）（观察）

### 5.1 数值刻度令牌
`fqbase_sp_09 … fqbase_sp_18` = `9, 10, 11, 12, 13, 14, 15, 16, 17, 18`（单位 `sp`，10 档，步长 1sp）。

### 5.2 布局中实际使用分布（`res/layout*` 7625 个 XML，共 125 种 `android:textSize` 取值）

| 值 | 出现次数 |
|---|---|
| `12.0sp` | 2730 |
| `14.0sp` | 2533 |
| `16.0sp` | 1538 |
| `18.0sp` | 502 |
| `@dimen/fqbase_sp_14` | 393 |
| `10.0sp` | 366 |
| `9.0sp` | 341 |
| `@dimen/fqbase_sp_12` | 329 |
| `15.0sp` | 238 |
| `20.0sp` | 155 |
| `11.0sp` | 139 |
| `17.0sp` | 129 |
| `13.0sp` | 122 |

**推断**：字号体系以 **12 / 14 / 16 sp** 为三档主干（12=辅助说明、14=正文/列表主文本、16=标题/强调），18/20 sp 用于页面标题。

### 5.3 全局字号缩放（重要）
**观察** `res/values/strings.xml` 存在全局字号设置：
- `mine_app_font_size` = 「字体大小」
- `mine_preview_text_scale` = 「字体大小预览」
- `mine_preview_desc` = 「设置后会改变书城、分类、书架、我的等页面的字体大小，选择适合自己的字体大小。」
- `big_word_size` = 「大字号」、`normal_word_size` = 「标准字号」
- `font_size_adapter_dialog_bottom_tip` = 「字号调整后播放器将立即生效，重启APP后可全局生效」

**推断**：App 有一个**用户可调的全局文字缩放系数**，作用于书城/分类/书架/我的（不只是阅读器）。重建时应把字号做成可缩放变量而非硬编码 sp。

### 5.4 字体文件（`assets` / `res/font`）
| 文件 | 大小 | 位置 |
|---|---|---|
| `DouYinFaXianSansBold.ttf` | 330356 B | `assets/composeResources/com.dragon.read.component.biz.impl.ug.generated.resources/font/` |
| `cj_pay_number_condensed_medium.otf` | 9404 B | `assets/composeResources/douyinkmp…financial.base.cj_common.generated.resources/font/` |
| `roboto_regular.ttf` | 4752 B | `res/font/` |
| `poiret_one_regular.ttf` | 3492 B | `assets/fonts/` |
| `DouyinNumberJR-Medium123.ttf` | 2440 B | `assets/` |

**推断**：中文正文**不使用自带中文字体**（无 CJK 字库文件）→ 正文走系统字体；自带字体仅用于数字/装饰/支付数字。阅读器「换字体」若无内置字库则依赖系统字体或运行时下发（**未知**）。

---

## 6. 间距（spacing）（观察）

`fqbase_dp_*` 是唯一成体系的间距刻度（37 档）：`0, 1, 2, 4, 6, 7, 8, 10, 11, 12, 14, 16, 19, 20, 22, 24, 25, 26, 28, 30, 32, 36, 38, 40, 42, 44, 46, 48, 50, 54, 56, 64, 68, 76, 128`（单位 `dip`）。

布局中字面间距使用分布（`res/layout*`，`padding` 176 种取值 / `margin` 414 种取值）：

| padding 值 | 次数 | margin 值 | 次数 |
|---|---|---|---|
| `16.0dip` | 2158 | `16.0dip` | 5591 |
| `12.0dip` | 1841 | `12.0dip` | 3358 |
| `4.0dip` | 1652 | `8.0dip` | 2955 |
| `8.0dip` | 1340 | `4.0dip` | 2903 |
| `6.0dip` | 990 | `20.0dip` | 2172 |
| `2.0dip` | 954 | `10.0dip` | 1718 |
| `10.0dip` | 840 | `6.0dip` | 1447 |
| `20.0dip` | 710 | `2.0dip` | 1250 |
| `14.0dip` | 348 | `24.0dip` | 676 |
| | | `32.0dip` | 523 |

**推断**：4 / 8 / 12 / 16 / 20 / 24 dp 为实际主序列（4dp 基准栅格），页面水平边距几乎固定 **16dp**（margin 16 出现 5591 次，最多）。

---

## 7. 尺寸（尺寸类核心令牌，观察）

| 资源名 | 值 | 说明 |
|---|---|---|
| `fqbase_common_tool_bar_height` | `44.0dip` | 通用工具栏高（同 `annie_title_bar_height`、`polaris_title_bar_height`、`series_post_template_title_bar_height` = 44dip） |
| `title_bar_height` | `49.0dip` | 旧版标题栏 |
| `post_title_bar_height` | `54.0dip` | 社区帖标题栏 |
| `story_title_bar_height` | `42.0dip` | 故事页标题栏 |
| `fqreader_reader_bottom_bar_height` | `44.0dip` | 阅读器底部栏 |
| `reader_seek_bar_size` / `fqreader_reader_seek_bar_size` | `18.0dip` | 阅读器进度条滑块 |
| `fqreader_reader_seekbar_hint_height` | `56.0dip` | 阅读器进度提示条 |
| `reader_tts_icon_height` / `_width` | `56.0dip` / `56.0dip` | TTS 悬浮按钮 |
| `reader_tts_icon_margin_bottom` | `135.0dip` | TTS 按钮距底 |
| `search_result_book_square_cover_width` | `68.0dip` | 搜索结果方形封面 |
| `search_full_text_book_cover_width` | `36.0dip` | 搜索结果全文模式小封面 |
| `history_item_cover_height` | `84.0dip` | 历史记录封面高 |
| `bookshelf_item_label_height` | `14.0dip` | 书架角标高 |
| `book_mall_bottom_tab_state_icon_size` | `16.0dip` | 书城底部 tab 状态图标 |

> 基准设备：1080×2400 @ 420dpi ⇒ **411dp × 914dp**（见 `docs/RESEARCH-CONVENTIONS.md` §2）。换算：`px = dp × 420 / 160 = dp × 2.625`，例如 44dp = 115.5 px，16dp = 42 px。

**px/dp/sp 标注说明**：`dip` 与 `dp` 在 Android 中等价（源码里两种写法混用，本报告保留原始写法 `dip`）。`sp` 受系统 `font_scale` 影响；基线 `font_scale=1.0` 时 1sp = 2.625 px。

---

## 8. 阅读器正文排版令牌（CSS 引擎）— **最重要的排版事实**

来源：base APK `assets/` 下 7 个 CSS 文件，已解出到 `research/apk-analysis/reader-css/`。
**推断**：这些 CSS 由 Native 排版引擎解释（`libtttext.so` / `libTTHtmlParser.so` / `libskity.so`，见 `native-and-assets.md`），不是 WebView —— 因为使用了非标准属性 `line-space`、`theme-color:colorN#alpha`、`font-family:Songti/Kaiti/Heiti`。

### 8.1 文件清单（观察）
| 文件 | 字节 | 用途（推断） |
|---|---|---|
| `prefer_standard_v581.css` | 7051 | 排版预设「标准」（行距 0.68em） |
| `prefer_looser_v581.css` | 6989 | 排版预设「宽松」（行距 1em） |
| `prefer_narrow_v581.css` | 6999 | 排版预设「紧凑」（行距 0.5em） |
| `prefer_x_narrow_v581.css` | 7016 | 排版预设「超紧凑」（行距 0.35em） |
| `prefer_v649.css` | 8135 | **v6.4.9+ 新版**：改用 CSS 变量 + 连续缩放 |
| `default.css` | 2372 | EPUB / 本地书兜底排版（h1/h2/h3 语义） |
| `local_prefer_css.css` | 101 | 极简兜底（仅 body 边距 + h1~h3 加粗） |
| `story.css` / `story_v1~v3.css` / `story_post.css` | 1453~7407 | 「故事/短篇」体裁专用排版 |
| `novel.css` / `novel_like.css` | 425 / 581 | 小说体裁补充样式 |

### 8.2 四档排版预设的差异 —— **只差行距**
| 预设 | `.body` / `p` 的 `line-space` | `p` 的 `margin-top/bottom` | `ul/ol` margin |
|---|---|---|---|
| `looser` | `1em` | `0.41em` | `0.41em` |
| `standard` | `0.68em` | `0.41em` | `0.41em` |
| `narrow` | `0.5em` | `0.3em` | `0.3em` |
| `x_narrow` | `0.35em` | `0.3em` | `0.21em` |

**结论（观察）**：字号、字体族、`text-indent:2em`、`text-align:justify`、标题 `1.47em` 在四档中**完全相同**；切换「行距」只改 `line-space` 与段间距。

### 8.3 正文/标题排版令牌（`prefer_standard_v581.css`，观察）
| 选择器 | 语义 | 关键声明 |
|---|---|---|
| `.body` | 正文段落 | `font-family:Heiti`；`font-size:1em`；`text-indent:2em`（首行缩进 2 字符）；`text-align:justify`；`font-weight:regular`；`line-space:0.68em` |
| `p` | 兜底段 | `line-space:0.68em`；`margin:0.41em 0` |
| `.chapterTitle` | 章标题 | `font-family:Songti`；`font-size:1.47em`；`font-weight:bold`；`margin:46px 0 0 0`；`text-align:left`；`line-space:0.2em` |
| `.chapterTitleNum` | 章序号 | `Songti`；`0.79em`；bold |
| `.sectionTitle` | 节标题 | `Songti`；`1.16em`；regular；`line-space:0.68em` |
| `.sectionSecTitle` | 三级标题 | `Songti`；`1em`；regular；`margin-top:24px` |
| `.collectTitle` | 扉页标题 | `Songti`；`1.42em`；medium；`margin:80px 72px 8px 0` |
| `.collectAuthor` | 扉页作者 | `Kaiti`；`1em` |
| `.quoteDefaultAlignLeft/Right` | 引言（左/右对齐） | `Kaiti`；`1em`；`line-space:0.5em` |
| `.poemBody` / `.poemAuthor` / `.poemSecTitle` | 诗词正文/作者/合集标题 | `Kaiti` / `Kaiti` / `Songti`；`1em` / `0.84em` / `1em`；`line-space:0.4em` / `0.5em` / `0.68em` |
| `.dramaCharacter` / `.dramaDialogue` / `.dramaAction` | 话剧角色/台词/动作 | `Kaiti` bold / `Heiti` / `Kaiti`；均 `1em` |
| `.globalSpeaker` | 注释旁白 | `Kaiti`；`1em`；`margin-left:45px`；`line-space:0.5em` |
| `.pictureDesc` | 图注 | `Kaiti`；`0.84em`；`theme-color:color1#0.6` |
| `.pictureTitle` | 图题 | `0.73em`；`theme-color:color1#0.7` |
| `code, .bdCode` | 代码块 | `font-family:monospace`；`0.8em`；**`border-radius:6px`**；**`padding:12px`**；`background-color:color9#0.06` |
| `.bdFootnote` | 脚注气泡 | `width:0.69em; height:0.84em` |

**章/节间距（选择器相邻规则，观察）**：`.chapterTitle+*` = `64px`；`*+.sectionTitle` = `72px`；`.chapterTitle+.sectionTitle` = `64px`；`.sectionSecTitle+*` = `4px`；`*+.globalSpeaker` = `40px`；`*+.poemAuthor` = `0.42em`。

### 8.4 字体族映射（观察 → 推断）
CSS 里只写**字体族别名**，不写字体文件：
- `Heiti` → 正文（黑体）
- `Songti` → 章/节标题（宋体）
- `Kaiti` → 引言/诗词/图注（楷体）
- `monospace` → 代码
- `'FZShengShiKaiShuS-M-GB'` → 方正盛世楷书（出现在 `default.css` 的 `quoteDefault`；**该字体文件不在 assets 中，未知是否运行时下发**）

**推断**：阅读器字体族是「族别名」抽象层，别名→具体字体的解析在 Native 引擎/设置里；正文默认黑体、标题默认宋体。

### 8.5 v6.4.9 起的连续缩放（`prefer_v649.css`，观察）
```css
body {
  --para-margin-v:        calc(0.4em  * var(--margin-scale, 1));
  --primary-margin-v:     calc(56px  * var(--margin-scale, 1));
  --large-margin-v:       calc(60px  * var(--margin-scale, 1));
  --small-margin-v:       calc(40px  * var(--margin-scale, 1));
  --primary-line-space:   calc(0.7em * var(--spacing-scale, 1));
  --secondary-line-space: calc(0.5em * var(--spacing-scale, 1));
}
p { line-space: var(--primary-line-space); margin: var(--para-margin-v) 0; }
```
**推断**：新版本把「行距」「段间距」从 4 档离散预设升级为**两个连续缩放变量**：`--spacing-scale`（行距）与 `--margin-scale`（段间距）。重建阅读器时应按「行距 / 段间距 / 字号 三个独立缩放系数」建模。

### 8.6 主题色索引（观察）
CSS 使用 `theme-color: colorN#alpha`（如 `color1#0.6`、`color9#0.06`）——正文内的图注/代码底色**跟随阅读器皮肤色板 color1…color9**，而非固定 hex。**未知**：`color1…color9` 在代码中的具体色值映射；可确定 `color1` 用于「次要文字色」、`color9` 用于「代码块底色」。

---

## 9. 复用建议（给 design-spec / implementation）

1. 用 §2 的 `token_orange_brand_*` 作为**唯一**强调色来源；不要用 `colorAccent`(#FD5346) 或 `Primary`(#FE2C55)，二者是历史/抖音遗留。
2. 用 §3 的 **6 套皮肤 × 5 底色**矩阵建模阅读器主题；最小可用集只需 `global` 一套（= `standard`），但要保留 `skin` 维度以便扩展。
3. 圆角统一取 `{2,4,6,8,12,16,20,22,100} dp` 一组：主卡片 8dp、封面 6dp、胶囊 22dp、角标 2dp。
4. 间距统一 4dp 栅格：`4/8/12/16/20/24`，页面左右 16dp。
5. 字号 `12/14/16/18/20 sp` 五档，并做成可全局缩放的变量。
6. 阅读器正文按 §8.3 的 `.body` 规则实现：黑体、`1em`、首行缩进 2em、两端对齐、行距系数可调；章标题宋体 1.47em、字号随正文缩放。

---

## 10. 无法验证清单

| 项 | 原因 |
|---|---|
| Compose 页面的实际颜色/间距 | 令牌在 Kotlin 代码与 `composeResources` 中，未逐文件提取；`res/values` 不含 Compose 常量 |
| 阅读器正文字号的绝对 pt/sp 默认值与可选区间 | 字号状态由代码/本地设置持久化；资源层只有「字号设置」文案，未见数值区间定义 |
| 6 套 reader 皮肤在 UI 上的名称与顺序 | 需动态观察阅读器皮肤面板 |
| `values-sw411dp` / `values-w*` 等 12 个限定符目录对令牌的覆盖情况 | 本次只统计 `values/` 主目录 |
| 行距（lineHeight）默认值 | 资源层只有 `line_spacing_extra`（2.0~2.5dip）；阅读器行距在 CSS `line-space`（§8.2） |
| 阅读器行距/段间距滑块的取值范围 | `--spacing-scale`/`--margin-scale` 的注入值在代码内，未提取 |
| `theme-color:color1…color9` 的具体色值 | 需在 smali 或运行时确认 |
| 深色模式是否真的走 `_dark` 后缀（而非系统 night） | 从资源命名推断，未做运行时验证 |

---

## 11. 证据索引

| 证据 | 位置 / ID |
|---|---|
| base APK 摘要 | SHA256 `e62edc31a387ac2e4327b8d52e27f43b86f9db6ae12a8265e136421b5c6906cf`，274,245,390 B |
| 包/版本元数据 | `research/apk-analysis/inventory/package-basics.json`（REA `inspect_android_package`，evidence `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`） |
| 资源解码 | `research/apk-analysis/resources.raw.json`（REA `decode-android-resources`，202 s，778,492 B） |
| 颜色/尺寸/样式/字符串 | `research/apk-analysis/decoded/res/values/{colors,dimens,styles,strings}.xml`（apktool 2.9.3） |
| 布局统计 | `research/apk-analysis/token-stats.json`（由 `_gen-token-stats.mjs` 生成） |
| 阅读器排版 CSS | `research/apk-analysis/reader-css/*.css`（从 base APK `assets/` 解出，7+7 个文件） |
