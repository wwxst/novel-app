package com.example.novelreplica.shell.ui

import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.AppSkin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * ACC-005锛圥1锛塙I 璇佹嵁锛氬叏灞€澶滈棿鐨偆鐪熷疄浣滅敤鍒板澹虫帶浠讹紙涓嶆槸鍙敼鐘舵€佹枃妗堬級銆? *
 * - 棣栭〉椤堕儴娓愬彉锛氬闂村彇娣辫壊鏉匡紝鏃ラ棿浠嶇瓑浜庡師鐗堝疄娴?`#EDF6EB 鈫?#F4F6F1`锛堜笉鐮村潖瑙嗚鍩虹嚎锛夛紱
 * - 搴曢儴 Tab 鏍忥細澶滈棿搴曡壊 = AppSkin 娣辫壊椤靛簳銆侀€変腑鏂囧瓧 = 娴呰壊涓绘枃瀛椼€? *
 * 璇存槑锛歊obolectric锛堝浐瀹?4.13锛宍@Config(sdk=[34])`锛夛紱椤甸潰绾ч噸寤鸿矾寰勮
 * `MainActivity.applySkinBackground/onResume` 涓?`AppThemeControllerTest`銆? */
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
