package com.example.novel.shell.ui

import android.widget.TextView
import com.example.novel.core.ui.tokens.AppSkin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 全局夜间皮肤真实作用到外壳控件（不是只改状态文案）。
 * - 首页顶部渐变：夜间取深色板，日间仍等于设计稿 `#EDF6EB → #F4F6F1`（不破坏视觉基线）；
 * - 底部 Tab 栏：夜间底色 = AppSkin 深色页底、选中文字 = 浅色主文字。
 * 说明：Robolectric（固定 4.13，`@Config(sdk=[34])`）；页面级重建路径见
 * `MainActivity.applySkinBackground/onResume` 与 `AppThemeControllerTest`。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppSkinUiTest {

    @After
    fun tearDown() {
        AppSkin.setDark(false)
    }

    @Test
    fun `home chrome top gradient switches to dark palette at night`() {
        AppSkin.setDark(true)
        val chrome = HomeChromeLayout(RuntimeEnvironment.getApplication(), includeStatusBarSpacer = false)
        assertEquals("gradient", chrome.topBackgroundKind)
        assertEquals(AppSkin.DARK_HOME_TOP_TOP, chrome.topGradientColors[0])
        assertEquals(AppSkin.DARK_HOME_TOP_BOTTOM, chrome.topGradientColors[1])
        assertTrue("澶滈棿椤堕儴搴斾负娣辫壊", luminance(chrome.topGradientColors[0]) < 0.25f)
    }

    @Test
    fun `home chrome top gradient keeps measured light baseline during day`() {
        AppSkin.setDark(false)
        val chrome = HomeChromeLayout(RuntimeEnvironment.getApplication(), includeStatusBarSpacer = false)
        assertEquals(0xFFEDF6EB.toInt(), chrome.topGradientColors[0])
        assertEquals(0xFFF4F6F1.toInt(), chrome.topGradientColors[1])
    }

    @Test
    fun `bottom tab bar uses dark page and light text at night`() {
        AppSkin.setDark(true)
        val bar = BottomTextTabBar(RuntimeEnvironment.getApplication())
        bar.setTabs(listOf("涔﹀煄", "鍒嗙被", "涔︽灦", "鎴戠殑"))
        assertEquals(AppSkin.DARK_PAGE, bar.backgroundColorForTest())
        val selected = bar.getChildAt(0) as TextView
        assertEquals(AppSkin.primaryText(), selected.currentTextColor)
        assertEquals(0xFFE8E8E8.toInt(), selected.currentTextColor)
    }

    @Test
    fun `bottom tab bar uses measured FAFAFA during day`() {
        AppSkin.setDark(false)
        val bar = BottomTextTabBar(RuntimeEnvironment.getApplication())
        bar.setTabs(listOf("书城", "分类", "书架", "我的"))
        assertEquals(0xFFFAFAFA.toInt(), bar.backgroundColorForTest())
        assertEquals(AppSkin.SHELF_PAGE_LIGHT, AppSkin.shelfPageBackground())
    }

    private fun BottomTextTabBar.backgroundColorForTest(): Int =
        (background as android.graphics.drawable.ColorDrawable).color

    private fun luminance(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }
}
