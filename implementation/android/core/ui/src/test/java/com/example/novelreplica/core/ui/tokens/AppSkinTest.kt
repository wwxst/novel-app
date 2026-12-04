package com.example.novelreplica.core.ui.tokens

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ACC-005（P1）证据：全局夜间色板 [AppSkin] 真实区分日夜，且日间与基线 Token 完全一致。
 *
 * 验收旧结论：`key_skin_mode` 写 DARK 后只改状态文案，页面底色/文字仍是浅色。
 * 本测试锁定修复后的契约：夜间页面底色/卡片/文字/分隔线/首页渐变必须变化；
 * 切回浅色必须完全回到 [Tokens] 基线（不破坏视觉基线）。
 */
class AppSkinTest {

    @After
    fun tearDown() {
        // 进程级状态：避免污染同 JVM 的其它用例。
        AppSkin.setDark(false)
    }

    @Test
    fun `light mode returns the measured token baseline`() {
        AppSkin.setDark(false)
        assertFalse(AppSkin.isDark())
        assertEquals(Tokens.Colors.BG_PAGE, AppSkin.pageBackground())
        assertEquals(Tokens.Colors.BG_CARD, AppSkin.cardBackground())
        assertEquals(Tokens.Colors.TEXT_PRIMARY, AppSkin.primaryText())
        assertEquals(Tokens.Colors.TEXT_SECONDARY, AppSkin.secondaryText())
        assertEquals(Tokens.Colors.TEXT_TERTIARY, AppSkin.tertiaryText())
        assertEquals(Tokens.Colors.DIVIDER, AppSkin.divider())
        assertEquals(Tokens.Colors.SEARCH_BG, AppSkin.searchBackground())
        assertEquals(Tokens.Colors.RANK_TOP, AppSkin.rankTop())
        assertEquals(Tokens.Colors.RANK_SIDEBAR_BG, AppSkin.rankSidebarBackground())
        assertEquals(Tokens.Colors.BANNER_LOGIN, AppSkin.bannerLogin())
        assertEquals(AppSkin.LIGHT_HOME_TOP_TOP, AppSkin.homeTopColor(top = true))
        assertEquals(AppSkin.LIGHT_MINE_TOP_BOTTOM, AppSkin.mineTopColor(top = false))
    }

    @Test
    fun `dark mode really changes page card text and divider colors`() {
        AppSkin.setDark(false)
        val lightPage = AppSkin.pageBackground()
        val lightCard = AppSkin.cardBackground()
        val lightText = AppSkin.primaryText()
        val lightSecondary = AppSkin.secondaryText()
        val lightDivider = AppSkin.divider()

        AppSkin.setDark(true)
        assertTrue(AppSkin.isDark())
        assertNotEquals(lightPage, AppSkin.pageBackground())
        assertNotEquals(lightCard, AppSkin.cardBackground())
        assertNotEquals(lightText, AppSkin.primaryText())
        assertNotEquals(lightSecondary, AppSkin.secondaryText())
        assertNotEquals(lightDivider, AppSkin.divider())

        // 夜间：页面/卡片为深色（低亮度），主文字为浅色（高亮度）。
        assertTrue("夜间页面底色应显著变暗", luminance(AppSkin.pageBackground()) < 0.25f)
        assertTrue("夜间卡片底色应显著变暗", luminance(AppSkin.cardBackground()) < 0.25f)
        assertTrue("夜间主文字应为浅色", luminance(AppSkin.primaryText()) > 0.75f)
        assertTrue("夜间次要文字应比主文字暗", luminance(AppSkin.secondaryText()) < luminance(AppSkin.primaryText()))
    }

    @Test
    fun `home and mine header gradients have distinct dark variants`() {
        AppSkin.setDark(true)
        assertNotEquals(AppSkin.homeTopColor(top = true), AppSkin.mineTopColor(top = true))
        assertTrue("夜间首页顶部渐变起点应为深色", luminance(AppSkin.homeTopColor(top = true)) < 0.25f)
        assertTrue("夜间我的页顶部渐变起点应为深色", luminance(AppSkin.mineTopColor(top = true)) < 0.25f)
        assertTrue("夜间渐变起止应不同", AppSkin.homeTopColor(top = true) != AppSkin.homeTopColor(top = false))
    }

    @Test
    fun `switching back to light restores baseline exactly`() {
        AppSkin.setDark(true)
        val darkPage = AppSkin.pageBackground()
        AppSkin.setDark(false)
        assertNotEquals(darkPage, AppSkin.pageBackground())
        assertEquals(Tokens.Colors.BG_PAGE, AppSkin.pageBackground())
        assertEquals(Tokens.Colors.TEXT_PRIMARY, AppSkin.primaryText())
    }

    @Test
    fun `status bar icons are light on dark skin`() {
        AppSkin.setDark(false)
        assertFalse(AppSkin.lightStatusBarIcons())
        AppSkin.setDark(true)
        assertTrue(AppSkin.lightStatusBarIcons())
    }

    @Test
    fun `search page uses measured white background and F7F7F7 input pill`() {
        AppSkin.setDark(false)
        // 原版 017/019/020 页底 #FFFFFF；搜索框灰胶囊 #F7F7F7（task-28 / V-SEARCH-01/02）。
        assertEquals(0xFFFFFFFF.toInt(), AppSkin.searchPageBackground())
        assertEquals(Tokens.Colors.SEARCH_BG, AppSkin.searchPageBackground())
        assertEquals(0xFFF7F7F7.toInt(), AppSkin.searchInputBackground())
        assertEquals(0xFFF7F7F7.toInt(), Tokens.Colors.SEARCH_PILL_BG)
        // 夜间仍走深色搜索底，不回落白底。
        AppSkin.setDark(true)
        assertEquals(AppSkin.DARK_PAGE, AppSkin.searchPageBackground())
        assertEquals(AppSkin.DARK_SEARCH_BG, AppSkin.searchInputBackground())
    }

    @Test
    fun `shell status bar band uses measured per-tab colors`() {
        AppSkin.setDark(false)
        // task-28 / V-HOME-01：原版 010/015/053 顶部实测 #EDF6EB / #EDF7EB / #F4FEF2。
        assertEquals(0xFFEDF6EB.toInt(), AppSkin.shellTopColor("HOME"))
        assertEquals(0xFFEDF7EB.toInt(), AppSkin.shellTopColor("MINE"))
        assertEquals(0xFFF4FEF2.toInt(), AppSkin.shellTopColor("SHELF"))
        assertEquals(Tokens.Colors.BG_PAGE, AppSkin.shellTopColor("CATEGORY"))
        // 首页状态栏带与首页容器渐变起点必须同值，拼接才无断层。
        assertEquals(AppSkin.homeTopColor(top = true), AppSkin.shellTopColor("HOME"))
        // 夜间统一深色页底（原版夜间未取样，保持 ACC-005 基线）。
        AppSkin.setDark(true)
        assertEquals(AppSkin.DARK_PAGE, AppSkin.shellTopColor("HOME"))
        assertEquals(AppSkin.DARK_PAGE, AppSkin.shellTopColor("SHELF"))
    }

    @Test
    fun `shelf filter chip selected color matches measured 053`() {
        AppSkin.setDark(false)
        // 原版 053 选中 chip 底 #FEEBDB（品牌橙 15% 叠加白底）。
        assertEquals(0xFFFEEBDB.toInt(), AppSkin.shelfChipSelectedBackground())
        AppSkin.setDark(true)
        assertEquals(AppSkin.DARK_CARD, AppSkin.shelfChipSelectedBackground())
    }

    @Test
    fun `search entry hot rank cards use measured 017 colors`() {
        AppSkin.setDark(false)
        // task-29 / P11：原版 017 双列异形卡的实测卡底与角标色。
        assertEquals(0xFFFFF8F5.toInt(), AppSkin.searchHotRankCardBackground())
        assertEquals(0xFFF8F6FB.toInt(), AppSkin.searchDramaRankCardBackground())
        assertEquals(0xFFFEEBE1.toInt(), AppSkin.searchHotTagBackground())
        // 页边仍是纯白（卡底 ≠ 页底），夜间走深色卡。
        assertEquals(0xFFFFFFFF.toInt(), AppSkin.searchPageBackground())
        AppSkin.setDark(true)
        assertEquals(AppSkin.DARK_CARD, AppSkin.searchHotRankCardBackground())
        assertEquals(AppSkin.DARK_CARD, AppSkin.searchDramaRankCardBackground())
        assertEquals(AppSkin.DARK_SEARCH_HOT_TAG, AppSkin.searchHotTagBackground())
    }

    private fun luminance(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }
}
