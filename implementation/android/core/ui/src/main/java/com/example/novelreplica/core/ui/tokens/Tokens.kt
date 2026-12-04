package com.example.novelreplica.core.ui.tokens

import java.util.Locale

/**
 * 设计 Token（Kotlin 侧镜像，T05）。
 *
 * 与 `res/values/{colors,dimens,type}.xml` 一一对应，`TokenResourceTest` 会断言两边完全一致，
 * 防止"代码里改了、资源里忘改"或反过来。
 *
 * 数值来源：
 * - 颜色：`design-spec/original/visual-spec.md §1/§1.1`、`research/apk-analysis/design-tokens.md §2/§3`；
 * - 尺寸/圆角：`visual-spec.md §3/§4/§5/§7`、`design-tokens.md §4/§6/§7`；
 * - 字号：`visual-spec.md §2`（12/14/16 主干 + 18/20 + 32 大标题 + 阅读器 24）。
 */
object Tokens {

    /** 颜色 token（ARGB Int）。 */
    object Colors {
        // ===== 全局（visual-spec §1） =====
        val BG_PAGE: Int = 0xFFF6F6F6.toInt()
        val BG_CARD: Int = 0xFFFFFFFF.toInt()
        val TEXT_PRIMARY: Int = 0xFF000000.toInt()
        val TEXT_SECONDARY: Int = 0xFF999999.toInt()
        val TEXT_TERTIARY: Int = 0xFFB3B3B3.toInt()
        val BRAND_ORANGE: Int = 0xFFFA6725.toInt()
        val BRAND_ORANGE_10: Int = 0x1AFA6725
        val BRAND_GOLD: Int = 0xFFD7A461.toInt()
        val GOLD_NUMBER_1: Int = 0xFFDCAD6D.toInt()
        val BADGE_HOT: Int = 0xFFF64623.toInt()
        val BADGE_HOT_TEXT: Int = 0xFFFFFFFF.toInt()
        val SEARCH_BG: Int = 0xFFFFFFFF.toInt()
        /** 搜索框灰胶囊底（原版 017 实测 `#F7F7F7`，task-28 / V-SEARCH-02）。 */
        val SEARCH_PILL_BG: Int = 0xFFF7F7F7.toInt()
        val SEARCH_AI_BANNER: Int = 0xFFF3F1FE.toInt()
        val BANNER_LOGIN: Int = 0xFFF3F4EC.toInt()
        val RANK_TOP: Int = 0xFFFAF5F2.toInt()
        val RANK_TITLE_INK: Int = 0xFF592D00.toInt()
        val RANK_SIDEBAR_BG: Int = 0xFFFAFAFA.toInt()
        val DIVIDER: Int = 0x0F000000
        val OVERLAY_SCRIM: Int = 0x59000000

        // ===== 阅读器纸色（reader-spec §4.1） =====
        val READER_BG_WHITE: Int = 0xFFF6F6F6.toInt()
        val READER_BG_YELLOW: Int = 0xFFE8E3CE.toInt()
        val READER_BG_GREEN: Int = 0xFFE4F0D8.toInt()
        val READER_BG_BLUE: Int = 0xFFD8E4F0.toInt()
        val READER_BG_BLACK1: Int = 0xFF0E0E0E.toInt()
        val READER_BG_BLACK2: Int = 0xFF1A1A1A.toInt()
        val READER_BG_BLACK3: Int = 0xFF262626.toInt()

        // ===== 阅读器正文/次要文字色 =====
        val READER_TEXT_WHITE: Int = 0xFF000000.toInt()
        val READER_TEXT_YELLOW: Int = 0xFF141000.toInt()
        val READER_TEXT_GREEN: Int = 0xFF000000.toInt()
        val READER_TEXT_BLUE: Int = 0xFF000000.toInt()
        val READER_TEXT_BLACK1: Int = 0xFFB7B7B7.toInt()
        val READER_TEXT_BLACK2: Int = 0xFF808080.toInt()
        val READER_TEXT_BLACK3: Int = 0xFF8C8C8C.toInt()
        val READER_TEXT_SECONDARY_YELLOW: Int = 0xFF938E7C.toInt()

        // ===== 阅读器高亮/选中 =====
        val READER_HIGHLIGHT_WHITE: Int = 0xFFFA6725.toInt()
        val READER_HIGHLIGHT_YELLOW: Int = 0xFFCC8114.toInt()
        val READER_HIGHLIGHT_GREEN: Int = 0xFF65992E.toInt()
        val READER_HIGHLIGHT_BLUE: Int = 0xFF3D85CC.toInt()
        val READER_HIGHLIGHT_BLACK: Int = 0x99FA6725.toInt()

        // ===== 阅读器控件底（实测米黄主题） =====
        val READER_MENU_BG_YELLOW: Int = 0xFFE8E3CE.toInt()
        val READER_TRACK: Int = 0xFFDAD6C1.toInt()
        val READER_PILL_BG: Int = 0xFFDAD6C1.toInt()
        val READER_CARD_YELLOW: Int = 0xFFFAF2DE.toInt()

        /**
         * ARGB Int → Android XML 颜色字面量：
         * 不透明输出 `#RRGGBB`，带透明度输出 `#AARRGGBB`（与 res/values/colors.xml 写法一致）。
         */
        fun toXmlHex(argb: Int): String {
            val alpha = (argb ushr 24) and 0xFF
            return if (alpha == 0xFF) {
                String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)
            } else {
                String.format(Locale.ROOT, "#%08X", argb)
            }
        }
    }

    /** 尺寸/间距 token（dp 值，Int；个别实测值保留 .5dp）。 */
    object Dimens {
        const val SPACE_4: Int = 4
        const val SPACE_8: Int = 8
        const val SPACE_12: Int = 12
        const val SPACE_16: Int = 16
        const val SPACE_20: Int = 20
        const val SPACE_24: Int = 24

        const val SPACE_PAGE_H: Int = 12
        const val SPACE_PAGE_H2: Int = 16

        const val RADIUS_CARD: Int = 8
        const val RADIUS_COVER: Int = 6
        const val RADIUS_PILL: Int = 22
        const val RADIUS_SHEET: Int = 16
        const val RADIUS_BADGE: Int = 2
        const val RADIUS_READER_CONTROL: Int = 16
        const val RADIUS_READER_SWATCH: Int = 100

        const val HEIGHT_BOTTOM_TAB: Int = 44
        const val HEIGHT_TOOL_BAR: Int = 44
        const val HEIGHT_READER_TOP_BAR: Int = 44
        const val HEIGHT_READER_BOTTOM_BAR: Int = 44
        const val HEIGHT_READER_FOOTER: Int = 37
        const val HEIGHT_READER_MENU_PROGRESS: Int = 58
        const val HEIGHT_READER_MENU_ICON_ROW: Double = 46.5
        const val HEIGHT_SEARCH_ROW: Int = 48
        const val HEIGHT_CHANNEL_TAB_ROW: Int = 38
        const val HEIGHT_RANK_ROW: Int = 66
        const val HEIGHT_RANK_CARD: Int = 400
        const val HEIGHT_RANK_CATEGORY_ROW: Int = 49
        const val HEIGHT_CATALOG_ITEM: Int = 75
        const val HEIGHT_BADGE: Int = 14

        const val WIDTH_RANK_SIDEBAR: Int = 80
        const val SIZE_FLOAT_BUTTON: Int = 44
        const val SIZE_READER_TTS: Int = 56
        const val SIZE_SEARCH_BOOK_COVER: Int = 68
        const val SIZE_READER_THEME_SWATCH: Int = 32
        const val SIZE_READER_ICON: Int = 24
        const val SIZE_READER_BACK_ICON: Int = 13
    }

    /** 字号 token（sp 值；阅读器正文字号来自 ReaderSettings，不在此固定）。 */
    object TypeSizes {
        const val SIZE_10: Int = 10
        const val SIZE_11: Int = 11
        const val SIZE_12: Int = 12
        const val SIZE_14: Int = 14
        const val SIZE_15: Int = 15
        const val SIZE_16: Int = 16
        const val SIZE_18: Int = 18
        const val SIZE_20: Int = 20
        const val SIZE_24: Int = 24
        const val SIZE_32: Int = 32
    }

    /** 全局字号缩放 5 档（data-schema.md §4.3 `key_font_scale_level`，设计选择）。 */
    object FontScale {
        val LEVELS: List<Float> = listOf(0.85f, 1.0f, 1.15f, 1.3f, 1.5f)
        const val DEFAULT_LEVEL: Int = 2
    }
}
