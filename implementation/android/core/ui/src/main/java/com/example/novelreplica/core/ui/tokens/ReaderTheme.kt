package com.example.novelreplica.core.ui.tokens

/**
 * 阅读器 7 档主题色板（`reader-spec.md §4.1`）。
 *
 * 色值来自实测/资源双证据：theme × (底/正文/次要/高亮) 4 组中，1–4 与 5–7 的底/正文为实测，
 * 高亮 1–4 为资源值，5–7 统一取资源 `token_reader_global_highlight_black=#99FA6725`。
 * `controlBackground` 只在米黄主题实测（#DAD6C1），其余主题待 C 组补测，暂用同值占位。
 */
data class ReaderThemePalette(
    val id: Int,
    val name: String,
    /** 页面底色（= 阅读器纸色）。 */
    val background: Int,
    /** 正文主色。 */
    val text: Int,
    /** 次要文字色（顶栏/页码，40% 透明度版本）。 */
    val textSecondary: Int,
    /** 高亮/选中色（目录当前章等）。 */
    val highlight: Int,
    /** 菜单/目录/设置弹层底色 = 当前纸色（本 App 最显著差异化视觉）。 */
    val menuBackground: Int,
    /** 控件底（未选中胶囊/滑杆轨道）。 */
    val controlBackground: Int,
    /** 选中胶囊/卡片底（米黄主题实测 #FAF2DE）。 */
    val cardBackground: Int
)

/** 阅读器主题注册表；`themeId = 1..7` 与设置面板 7 个色板一一对应。 */
object ReaderTheme {
    const val DEFAULT_THEME_ID: Int = 2
    const val DEFAULT_DARK_THEME_ID: Int = 5

    private const val CONTROL_BG_PLACEHOLDER = 0xFFDAD6C1.toInt()

    val palettes: List<ReaderThemePalette> = listOf(
        ReaderThemePalette(
            id = 1,
            name = "白",
            background = Tokens.Colors.READER_BG_WHITE,
            text = Tokens.Colors.READER_TEXT_WHITE,
            textSecondary = 0x66000000,
            highlight = Tokens.Colors.READER_HIGHLIGHT_WHITE,
            menuBackground = Tokens.Colors.READER_BG_WHITE,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 2,
            name = "米黄",
            background = Tokens.Colors.READER_BG_YELLOW,
            text = Tokens.Colors.READER_TEXT_YELLOW,
            textSecondary = 0x66141000,
            highlight = Tokens.Colors.READER_HIGHLIGHT_YELLOW,
            menuBackground = Tokens.Colors.READER_BG_YELLOW,
            controlBackground = Tokens.Colors.READER_PILL_BG,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 3,
            name = "豆绿",
            background = Tokens.Colors.READER_BG_GREEN,
            text = Tokens.Colors.READER_TEXT_GREEN,
            textSecondary = 0x66000000,
            highlight = Tokens.Colors.READER_HIGHLIGHT_GREEN,
            menuBackground = Tokens.Colors.READER_BG_GREEN,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 4,
            name = "淡蓝",
            background = Tokens.Colors.READER_BG_BLUE,
            text = Tokens.Colors.READER_TEXT_BLUE,
            textSecondary = 0x66000000,
            highlight = Tokens.Colors.READER_HIGHLIGHT_BLUE,
            menuBackground = Tokens.Colors.READER_BG_BLUE,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 5,
            name = "夜间1",
            background = Tokens.Colors.READER_BG_BLACK1,
            text = Tokens.Colors.READER_TEXT_BLACK1,
            textSecondary = 0x99B7B7B7.toInt(),
            highlight = Tokens.Colors.READER_HIGHLIGHT_BLACK,
            menuBackground = Tokens.Colors.READER_BG_BLACK1,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 6,
            name = "夜间2",
            background = Tokens.Colors.READER_BG_BLACK2,
            text = Tokens.Colors.READER_TEXT_BLACK2,
            textSecondary = 0x99808080.toInt(),
            highlight = Tokens.Colors.READER_HIGHLIGHT_BLACK,
            menuBackground = Tokens.Colors.READER_BG_BLACK2,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        ),
        ReaderThemePalette(
            id = 7,
            name = "夜间3",
            background = Tokens.Colors.READER_BG_BLACK3,
            text = Tokens.Colors.READER_TEXT_BLACK3,
            textSecondary = 0x998C8C8C.toInt(),
            highlight = Tokens.Colors.READER_HIGHLIGHT_BLACK,
            menuBackground = Tokens.Colors.READER_BG_BLACK3,
            controlBackground = CONTROL_BG_PLACEHOLDER,
            cardBackground = Tokens.Colors.READER_CARD_YELLOW
        )
    )

    /** 取主题色板；非法 id 回退默认主题（2），避免 UI 崩溃。 */
    fun palette(themeId: Int): ReaderThemePalette =
        palettes.firstOrNull { it.id == themeId } ?: palettes.first { it.id == DEFAULT_THEME_ID }

    /** 日/夜主题 id 归一化：白天 1..4，夜间 5..7。 */
    fun isNightTheme(themeId: Int): Boolean = themeId in 5..7
}
