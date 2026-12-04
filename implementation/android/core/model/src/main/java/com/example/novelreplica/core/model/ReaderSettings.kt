package com.example.novelreplica.core.model

/**
 * 阅读设置快照，对应 `data-schema.md §4.1` 的 `reader_settings.xml` 键与默认值。
 *
 * 默认值 / 取值域均来自实测证据：
 * - 字号 24dp、19 档数组、A± 每次 ±1dp：[C:reader-spec.md §4.3] + [E:reader-interactions.md §4]
 * - 行距档默认 1、四档 pitch 113/129/138/153 px（24dp）：[E:reader-interactions.md §4]
 * - 页边距 5 档、**默认 1 = 适中 24dp**（实测 UI 默认选中"适中"、内容盒 954px）：
 *   [E:reader-interactions.md §4]；唯一真相源，见 [PAGE_MARGIN_INK_DP]（Q2 P1-06 修复）。
 * - 主题默认 2（1..7）：[C:reader-spec.md §4.1]
 * - 翻页默认 2（1..5）：[C:reader-spec.md §4.4]
 */
data class ReaderSettings(
    /** 键 `reader_font_dp_size`，默认 24（dp）。 */
    val fontSizeDp: Int = DEFAULT_FONT_SIZE_DP,
    /** 键 `reader_lib_font_name`，默认 ""（显示"系统字体"）。 */
    val fontName: String = "",
    /** 键 `reader_lib_key_line_spacing_mode`，取值 [-1,2]，默认 1。 */
    val lineSpacingMode: Int = DEFAULT_LINE_SPACING_MODE,
    /** 键 `key_page_space_setting`，取值 0..4，默认 1（UI 实测选中"适中"= 24dp 墨迹边距）。 */
    val pageMarginMode: Int = DEFAULT_PAGE_MARGIN_MODE,
    /** 键 `key_local_line_space_setting`（自定义滑杆，首版不实现）。 */
    val localLineSpace: Float = 0f,
    /** 键 `key_local_para_space_setting`（自定义滑杆，首版不实现）。 */
    val localParagraphSpace: Float = 0f,
    /** 键 `reader_lib_theme`，1..7，默认 2（米黄）。 */
    val themeId: Int = DEFAULT_THEME_ID,
    /** 键 `reader_lib_reader_day_theme`，默认 2。 */
    val dayThemeId: Int = DEFAULT_THEME_ID,
    /** 键 `reader_lib_reader_dark_theme`，默认 5（实测会话曾为 7）。 */
    val darkThemeId: Int = DEFAULT_DARK_THEME_ID,
    /** 键 `key_intelligent_theme`，默认 true（跟随系统日/夜）。 */
    val intelligentTheme: Boolean = true,
    /** 键 `reader_lib_page_turn_mode`，1..5，默认 2（覆盖）。 */
    val pageTurnMode: Int = DEFAULT_PAGE_TURN_MODE,
    /** 键 `key_volume_key_page_turn`，默认 false。 */
    val volumeKeyPageTurn: Boolean = false,
    /** 键 `key_one_hand_turn_page`，默认 false。 */
    val oneHandTurnPage: Boolean = false,
    /** 键 `key_lock_screen_time`，默认 false。 */
    val lockScreenTime: Boolean = false,
    /** 键 `key_reader_progress_type`，0=章内页/页数，2=百分比（复刻只实现 0/2）。 */
    val progressType: Int = 0
) {
    companion object {
        const val DEFAULT_FONT_SIZE_DP: Int = 24
        const val DEFAULT_LINE_SPACING_MODE: Int = 1

        /**
         * 默认页边距档 = **1（适中 / 24dp / 63px @420dpi）**。
         *
         * Q2 P1-06：此前 `core:model` 为 0（20dp）而 `:feature:reader` 为 1（24dp），
         * 两个 store 写同一个 `reader_settings` 文件，缺省值不一致会让内容盒在 954/974px
         * 之间无声漂移。现统一为 1，`ReaderTypography.DEFAULT_PAGE_MARGIN_MODE` 直接引用本常量。
         */
        const val DEFAULT_PAGE_MARGIN_MODE: Int = 1
        const val DEFAULT_THEME_ID: Int = 2
        const val DEFAULT_DARK_THEME_ID: Int = 5
        const val DEFAULT_PAGE_TURN_MODE: Int = 2

        /** `reader_font_dp_size` 的 19 档硬编码数组（[C:reader-spec.md §4.3]）。 */
        val FONT_SIZE_STEPS_DP: List<Int> =
            listOf(13, 15, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 32, 36, 40, 44)

        /** 行距档 → 24dp 下实测行 pitch（px，[E:reader-interactions.md §4]）。 */
        val LINE_PITCH_PX_AT_24DP: Map<Int, Int> = mapOf(-1 to 113, 0 to 129, 1 to 138, 2 to 153)

        /** 行距档 → 24dp 下实测段间额外间距（px，同上）。 */
        val PARAGRAPH_GAP_PX_AT_24DP: Map<Int, Int> = mapOf(-1 to 41, 0 to 49, 1 to 50, 2 to 63)

        /** 页边距档 → 实测正文左右墨迹边距（dp，[E:reader-interactions.md §4]）；4=智能匹配按适中。 */
        val PAGE_MARGIN_INK_DP: Map<Int, Int> = mapOf(0 to 20, 1 to 24, 2 to 28, 3 to 32, 4 to 24)

        /** 验字号是否落在 19 档数组内（原版 `q16/b.k(I)` 行为）。 */
        fun isValidFontSize(dp: Int): Boolean = FONT_SIZE_STEPS_DP.contains(dp)

        /** 翻页模式合法区间 1..5（原版 `q16/o.g(I)` 校验）。 */
        fun isValidPageTurnMode(mode: Int): Boolean = mode in 1..5

        /** 主题合法区间 1..7。 */
        fun isValidThemeId(themeId: Int): Boolean = themeId in 1..7

        /** 行距档合法区间 [-1, 2]。 */
        fun isValidLineSpacingMode(mode: Int): Boolean = mode in -1..2
    }
}
