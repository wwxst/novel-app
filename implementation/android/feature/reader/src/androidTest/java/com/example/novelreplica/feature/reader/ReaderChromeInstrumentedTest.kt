package com.example.novelreplica.feature.reader

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.feature.reader.ui.ReaderBottomBarView
import com.example.novelreplica.feature.reader.ui.ReaderTopBarView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * **Q2 P1-03 运行时回归（instrumented）**：顶/底栏 7 档主题色 + 页脚 **14sp**
 * 在真实 Android 资源/字体环境下成立（Robolectric 之外的第二层证据）。
 */
@RunWith(AndroidJUnit4::class)
class ReaderChromeInstrumentedTest {

    @Test
    fun bottomBarFooter_is14sp_andAllSevenThemesApply() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val scaledDensity = context.resources.displayMetrics.scaledDensity

        instrumentation.runOnMainSync {
            val bottom = ReaderBottomBarView(context)
            val top = ReaderTopBarView(context)

            assertEquals("页脚 14sp", 14f * scaledDensity, bottom.pageTextSizePx, 0.01f)

            for (themeId in 1..7) {
                val palette = ReaderTheme.palette(themeId)
                bottom.applyTheme(palette)
                top.applyTheme(palette)
                assertEquals("theme=$themeId 页码色", palette.textSecondary, bottom.pageTextColor)
                assertEquals("theme=$themeId 时间色", palette.textSecondary, bottom.timeTextColor)
                assertEquals("theme=$themeId 顶栏标题色", palette.textSecondary, top.titleTextColor)
                assertEquals("theme=$themeId 返回色", palette.textSecondary, top.backTextColor)
            }
        }
    }
}
