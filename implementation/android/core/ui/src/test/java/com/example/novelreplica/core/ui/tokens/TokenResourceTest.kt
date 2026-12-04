package com.example.novelreplica.core.ui.tokens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * T05 验收 1/2/6：Token 单测**直接读资源文件**，逐条断言 visual-spec.md 的数值，
 * 并校验 Kotlin [Tokens] 镜像与 `res/values/<file>.xml` 完全一致（防止两边漂移）。
 *
 * 实现方式：纯 JVM 解析 XML（不引入 Robolectric），workingDir 由 core:ui/build.gradle.kts 固定为模块目录。
 */
class TokenResourceTest {

    private val valuesDir: File =
        File(System.getProperty("replica.module.dir") ?: ".", "src/main/res/values")

    // =====================================================================
    // 资源读取工具
    // =====================================================================

    private fun document(fileName: String): Document {
        val file = File(valuesDir, fileName)
        assertTrue("资源文件不存在: ${file.absolutePath}", file.isFile)
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
    }

    /** 读取 `<color name="x">value</color>` / `<dimen name="x">value</dimen>` 这类"文本即值"的元素。 */
    private fun textValueEntries(fileName: String, tag: String): Map<String, String> {
        val nodes = document(fileName).getElementsByTagName(tag)
        val result = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            result[element.getAttribute("name")] = element.textContent.trim()
        }
        return result
    }

    /** 读取指定 style 的 `<item name="...">value</item>` 集合。 */
    private fun styleItems(fileName: String, styleName: String): Map<String, String> {
        val styles = document(fileName).getElementsByTagName("style")
        for (i in 0 until styles.length) {
            val style = styles.item(i) as Element
            if (style.getAttribute("name") != styleName) continue
            val result = LinkedHashMap<String, String>()
            val children = style.childNodes
            for (j in 0 until children.length) {
                val node = children.item(j)
                if (node is Element && node.tagName == "item") {
                    result[node.getAttribute("name")] = node.textContent.trim()
                }
            }
            return result
        }
        throw AssertionError("找不到 style: $styleName ($fileName)")
    }

    private fun styleParent(fileName: String, styleName: String): String {
        val styles = document(fileName).getElementsByTagName("style")
        for (i in 0 until styles.length) {
            val style = styles.item(i) as Element
            if (style.getAttribute("name") == styleName) return style.getAttribute("parent")
        }
        throw AssertionError("找不到 style: $styleName ($fileName)")
    }

    // =====================================================================
    // 颜色
    // =====================================================================

    @Test
    fun colors_matchVisualSpec_andKotlinTokens() {
        val colors = textValueEntries("colors.xml", "color")

        // 逐条对齐 visual-spec.md §1 的核心实测值
        assertEquals("#FA6725", colors["token_brand_orange"])
        assertEquals("#F6F6F6", colors["token_bg_page"])
        assertEquals("#FFFFFF", colors["token_bg_card"])
        assertEquals("#000000", colors["token_text_primary"])
        assertEquals("#999999", colors["token_text_secondary"])
        assertEquals("#D7A461", colors["token_brand_gold"])
        assertEquals("#F64623", colors["token_badge_hot"])
        assertEquals("#141000", colors["token_reader_text_yellow"])
        assertEquals("#E8E3CE", colors["token_reader_bg_yellow"])
        assertEquals("#CC8114", colors["token_reader_highlight_yellow"])

        // Kotlin 镜像 ↔ 资源 完全同步
        val expected: Map<String, Int> = mapOf(
            "token_bg_page" to Tokens.Colors.BG_PAGE,
            "token_bg_card" to Tokens.Colors.BG_CARD,
            "token_text_primary" to Tokens.Colors.TEXT_PRIMARY,
            "token_text_secondary" to Tokens.Colors.TEXT_SECONDARY,
            "token_text_tertiary" to Tokens.Colors.TEXT_TERTIARY,
            "token_brand_orange" to Tokens.Colors.BRAND_ORANGE,
            "token_brand_orange_10" to Tokens.Colors.BRAND_ORANGE_10,
            "token_brand_gold" to Tokens.Colors.BRAND_GOLD,
            "token_gold_number_1" to Tokens.Colors.GOLD_NUMBER_1,
            "token_badge_hot" to Tokens.Colors.BADGE_HOT,
            "token_badge_hot_text" to Tokens.Colors.BADGE_HOT_TEXT,
            "token_search_bg" to Tokens.Colors.SEARCH_BG,
            "token_search_pill_bg" to Tokens.Colors.SEARCH_PILL_BG,
            "token_search_ai_banner" to Tokens.Colors.SEARCH_AI_BANNER,
            "token_banner_login" to Tokens.Colors.BANNER_LOGIN,
            "token_rank_top" to Tokens.Colors.RANK_TOP,
            "token_rank_title_ink" to Tokens.Colors.RANK_TITLE_INK,
            "token_rank_sidebar_bg" to Tokens.Colors.RANK_SIDEBAR_BG,
            "token_divider" to Tokens.Colors.DIVIDER,
            "token_overlay_scrim" to Tokens.Colors.OVERLAY_SCRIM,
            "token_reader_bg_white" to Tokens.Colors.READER_BG_WHITE,
            "token_reader_bg_yellow" to Tokens.Colors.READER_BG_YELLOW,
            "token_reader_bg_green" to Tokens.Colors.READER_BG_GREEN,
            "token_reader_bg_blue" to Tokens.Colors.READER_BG_BLUE,
            "token_reader_bg_black1" to Tokens.Colors.READER_BG_BLACK1,
            "token_reader_bg_black2" to Tokens.Colors.READER_BG_BLACK2,
            "token_reader_bg_black3" to Tokens.Colors.READER_BG_BLACK3,
            "token_reader_text_white" to Tokens.Colors.READER_TEXT_WHITE,
            "token_reader_text_yellow" to Tokens.Colors.READER_TEXT_YELLOW,
            "token_reader_text_green" to Tokens.Colors.READER_TEXT_GREEN,
            "token_reader_text_blue" to Tokens.Colors.READER_TEXT_BLUE,
            "token_reader_text_black1" to Tokens.Colors.READER_TEXT_BLACK1,
            "token_reader_text_black2" to Tokens.Colors.READER_TEXT_BLACK2,
            "token_reader_text_black3" to Tokens.Colors.READER_TEXT_BLACK3,
            "token_reader_text_secondary_yellow" to Tokens.Colors.READER_TEXT_SECONDARY_YELLOW,
            "token_reader_highlight_white" to Tokens.Colors.READER_HIGHLIGHT_WHITE,
            "token_reader_highlight_yellow" to Tokens.Colors.READER_HIGHLIGHT_YELLOW,
            "token_reader_highlight_green" to Tokens.Colors.READER_HIGHLIGHT_GREEN,
            "token_reader_highlight_blue" to Tokens.Colors.READER_HIGHLIGHT_BLUE,
            "token_reader_highlight_black" to Tokens.Colors.READER_HIGHLIGHT_BLACK,
            "token_reader_menu_bg_yellow" to Tokens.Colors.READER_MENU_BG_YELLOW,
            "token_reader_track" to Tokens.Colors.READER_TRACK,
            "token_reader_pill_bg" to Tokens.Colors.READER_PILL_BG,
            "token_reader_card_yellow" to Tokens.Colors.READER_CARD_YELLOW
        )
        assertEquals(expected.size, colors.size)
        for ((name, argb) in expected) {
            assertEquals("颜色 token 不同步: $name", Tokens.Colors.toXmlHex(argb), colors[name])
        }
    }

    // =====================================================================
    // 尺寸 / 间距 / 圆角
    // =====================================================================

    @Test
    fun dimens_matchVisualSpec_andKotlinTokens() {
        val dimens = textValueEntries("dimens.xml", "dimen")

        // 验收硬指标：8dp 卡片圆角、6dp 书封圆角、22dp 胶囊、4dp 栅格、44dp 栏高、12/16dp 页面边距
        assertEquals("8dp", dimens["radius_card"])
        assertEquals("6dp", dimens["radius_cover"])
        assertEquals("22dp", dimens["radius_pill"])
        assertEquals("16dp", dimens["radius_sheet"])
        assertEquals("4dp", dimens["space_4"])
        assertEquals("8dp", dimens["space_8"])
        assertEquals("12dp", dimens["space_12"])
        assertEquals("16dp", dimens["space_16"])
        assertEquals("20dp", dimens["space_20"])
        assertEquals("24dp", dimens["space_24"])
        assertEquals("12dp", dimens["space_page_h"])
        assertEquals("16dp", dimens["space_page_h2"])
        assertEquals("44dp", dimens["height_bottom_tab"])
        assertEquals("44dp", dimens["height_tool_bar"])
        assertEquals("44dp", dimens["height_reader_bottom_bar"])
        assertEquals("37dp", dimens["height_reader_footer"])
        assertEquals("48dp", dimens["height_search_row"])
        assertEquals("38dp", dimens["height_channel_tab_row"])
        assertEquals("66dp", dimens["height_rank_row"])
        assertEquals("80dp", dimens["width_rank_sidebar"])
        assertEquals("56dp", dimens["size_reader_tts"])
        assertEquals("68dp", dimens["size_search_book_cover"])

        val expected: Map<String, Number> = mapOf(
            "space_4" to Tokens.Dimens.SPACE_4,
            "space_8" to Tokens.Dimens.SPACE_8,
            "space_12" to Tokens.Dimens.SPACE_12,
            "space_16" to Tokens.Dimens.SPACE_16,
            "space_20" to Tokens.Dimens.SPACE_20,
            "space_24" to Tokens.Dimens.SPACE_24,
            "space_page_h" to Tokens.Dimens.SPACE_PAGE_H,
            "space_page_h2" to Tokens.Dimens.SPACE_PAGE_H2,
            "radius_card" to Tokens.Dimens.RADIUS_CARD,
            "radius_cover" to Tokens.Dimens.RADIUS_COVER,
            "radius_pill" to Tokens.Dimens.RADIUS_PILL,
            "radius_sheet" to Tokens.Dimens.RADIUS_SHEET,
            "radius_badge" to Tokens.Dimens.RADIUS_BADGE,
            "radius_reader_control" to Tokens.Dimens.RADIUS_READER_CONTROL,
            "radius_reader_swatch" to Tokens.Dimens.RADIUS_READER_SWATCH,
            "height_bottom_tab" to Tokens.Dimens.HEIGHT_BOTTOM_TAB,
            "height_tool_bar" to Tokens.Dimens.HEIGHT_TOOL_BAR,
            "height_reader_top_bar" to Tokens.Dimens.HEIGHT_READER_TOP_BAR,
            "height_reader_bottom_bar" to Tokens.Dimens.HEIGHT_READER_BOTTOM_BAR,
            "height_reader_footer" to Tokens.Dimens.HEIGHT_READER_FOOTER,
            "height_reader_menu_progress" to Tokens.Dimens.HEIGHT_READER_MENU_PROGRESS,
            "height_reader_menu_icon_row" to Tokens.Dimens.HEIGHT_READER_MENU_ICON_ROW,
            "height_search_row" to Tokens.Dimens.HEIGHT_SEARCH_ROW,
            "height_channel_tab_row" to Tokens.Dimens.HEIGHT_CHANNEL_TAB_ROW,
            "height_rank_row" to Tokens.Dimens.HEIGHT_RANK_ROW,
            "height_rank_card" to Tokens.Dimens.HEIGHT_RANK_CARD,
            "height_rank_category_row" to Tokens.Dimens.HEIGHT_RANK_CATEGORY_ROW,
            "height_catalog_item" to Tokens.Dimens.HEIGHT_CATALOG_ITEM,
            "height_badge" to Tokens.Dimens.HEIGHT_BADGE,
            "width_rank_sidebar" to Tokens.Dimens.WIDTH_RANK_SIDEBAR,
            "size_float_button" to Tokens.Dimens.SIZE_FLOAT_BUTTON,
            "size_reader_tts" to Tokens.Dimens.SIZE_READER_TTS,
            "size_search_book_cover" to Tokens.Dimens.SIZE_SEARCH_BOOK_COVER,
            "size_reader_theme_swatch" to Tokens.Dimens.SIZE_READER_THEME_SWATCH,
            "size_reader_icon" to Tokens.Dimens.SIZE_READER_ICON,
            "size_reader_back_icon" to Tokens.Dimens.SIZE_READER_BACK_ICON
        )
        assertEquals(expected.size, dimens.size)
        for ((name, value) in expected) {
            assertEquals("尺寸 token 不同步: $name", "${value}dp", dimens[name])
        }
    }

    // =====================================================================
    // 字号
    // =====================================================================

    @Test
    fun typeSizes_coverVisualSpecRange_andKotlinTokens() {
        val type = textValueEntries("type.xml", "dimen")
        assertEquals("10sp", type["text_size_10"])
        assertEquals("11sp", type["text_size_11"])
        assertEquals("12sp", type["text_size_12"])
        assertEquals("14sp", type["text_size_14"])
        assertEquals("16sp", type["text_size_16"])
        assertEquals("18sp", type["text_size_18"])
        assertEquals("20sp", type["text_size_20"])
        assertEquals("24sp", type["text_size_24"])
        assertEquals("32sp", type["text_size_32"])

        val expected: Map<String, Int> = mapOf(
            "text_size_10" to Tokens.TypeSizes.SIZE_10,
            "text_size_11" to Tokens.TypeSizes.SIZE_11,
            "text_size_12" to Tokens.TypeSizes.SIZE_12,
            "text_size_14" to Tokens.TypeSizes.SIZE_14,
            "text_size_15" to Tokens.TypeSizes.SIZE_15,
            "text_size_16" to Tokens.TypeSizes.SIZE_16,
            "text_size_18" to Tokens.TypeSizes.SIZE_18,
            "text_size_20" to Tokens.TypeSizes.SIZE_20,
            "text_size_24" to Tokens.TypeSizes.SIZE_24,
            "text_size_32" to Tokens.TypeSizes.SIZE_32
        )
        assertEquals(expected.size, type.size)
        for ((name, value) in expected) {
            assertEquals("字号 token 不同步: $name", "${value}sp", type[name])
        }
    }

    // =====================================================================
    // 文本样式 / 主题
    // =====================================================================

    @Test
    fun textStyles_onlyReferenceTokens() {
        val body = styleItems("styles.xml", "TextAppearance.Replica.Body")
        assertEquals("@dimen/text_size_14", body["android:textSize"])
        assertEquals("@color/token_text_primary", body["android:textColor"])

        val caption = styleItems("styles.xml", "TextAppearance.Replica.Caption")
        assertEquals("@dimen/text_size_12", caption["android:textSize"])
        assertEquals("@color/token_text_secondary", caption["android:textColor"])

        val screenTitle = styleItems("styles.xml", "TextAppearance.Replica.ScreenTitle")
        assertEquals("@dimen/text_size_32", screenTitle["android:textSize"])
        assertEquals("bold", screenTitle["android:textStyle"])
        assertEquals("@color/token_rank_title_ink", screenTitle["android:textColor"])

        val tabSelected = styleItems("styles.xml", "TextAppearance.Replica.TabSelected")
        assertEquals("@dimen/text_size_16", tabSelected["android:textSize"])
        assertEquals("bold", tabSelected["android:textStyle"])
        assertEquals("@color/token_text_primary", tabSelected["android:textColor"])

        val tabUnselected = styleItems("styles.xml", "TextAppearance.Replica.TabUnselected")
        assertEquals("@color/token_text_secondary", tabUnselected["android:textColor"])

        val brandButton = styleItems("styles.xml", "TextAppearance.Replica.BrandButton")
        assertEquals("@color/token_brand_orange", brandButton["android:textColor"])
    }

    @Test
    fun themeReferencesTokensOnly() {
        assertEquals("Theme.AppCompat.Light.NoActionBar", styleParent("themes.xml", "Theme.Replica.Root"))
        val theme = styleItems("themes.xml", "Theme.Replica.Root")
        assertEquals("@color/token_brand_orange", theme["colorPrimary"])
        assertEquals("@color/token_bg_page", theme["android:windowBackground"])
        assertEquals("@color/token_text_primary", theme["android:textColorPrimary"])
        assertEquals("@color/token_text_secondary", theme["android:textColorSecondary"])
    }
}
