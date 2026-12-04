package com.example.novelreplica.feature.reader.ui

import android.content.Context
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Q2 P1-03 回归：顶栏/底栏**不得硬编码颜色**，7 档主题都必须应用 `palette.textSecondary`；
 * 启动路径（未调用 applyTheme 时）也必须是默认主题的次要文字色（而不是旧的 #666666/#333333）。
 *
 * 14sp 页脚字号同时在此断言（JVM 可测；像素级 ink 高度见 androidTest）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderBarsThemeTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val defaultSecondary: Int =
        ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID).textSecondary

    @Test
    fun startupBars_useDefaultThemeSecondaryColor_notHardcodedGrey() {
        val top = ReaderTopBarView(context)
        val bottom = ReaderBottomBarView(context)
        assertEquals("顶栏返回/标题应为默认主题次要色", defaultSecondary, top.titleTextColor)
        assertEquals(defaultSecondary, top.backTextColor)
        assertEquals("底栏页码/时间应为默认主题次要色", defaultSecondary, bottom.pageTextColor)
        assertEquals(defaultSecondary, bottom.timeTextColor)
        // 旧实现的硬编码灰（P1-03 证据）必须不再出现。
        assertNotEquals(0xFF666666.toInt(), top.titleTextColor)
        assertNotEquals(0xFF333333.toInt(), top.backTextColor)
    }

    @Test
    fun allSevenThemes_applySecondaryTextColor() {
        val top = ReaderTopBarView(context)
        val bottom = ReaderBottomBarView(context)
        for (themeId in 1..7) {
            val palette = ReaderTheme.palette(themeId)
            top.applyTheme(palette)
            bottom.applyTheme(palette)
            assertEquals(
                "theme=$themeId 顶栏标题色",
                palette.textSecondary,
                top.titleTextColor
            )
            assertEquals("theme=$themeId 顶栏返回色", palette.textSecondary, top.backTextColor)
            assertEquals("theme=$themeId 页码色", palette.textSecondary, bottom.pageTextColor)
            assertEquals("theme=$themeId 时间色", palette.textSecondary, bottom.timeTextColor)
        }
    }

    @Test
    fun bottomBarTextSize_is14sp() {
        val bottom = ReaderBottomBarView(context)
        val scaledDensity = context.resources.displayMetrics.scaledDensity
        assertEquals(14f * scaledDensity, bottom.pageTextSizePx, 0.01f)
        assertTrue(bottom.pageTextSizePx > 0f)
    }
}
