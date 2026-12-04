package com.example.novelreplica.shell.ui

import android.view.View
import android.view.ViewGroup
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
 * 悬浮球「存在但不可见」回归单测（task-28 / V-HOME-05 / V-MINE-05）。
 *
 * 缺陷根因（设备 `dumpsys activity top` 实证）：`ContinueReadingBall.onMeasure`
 * 只调用 `setMeasuredDimension`、跳过 `FrameLayout` 的子 View 测量，内部圆球与书本图标
 * 长期是 `0,0-0,0`，橙色球体从未被绘制（v2 截图 (990,2183)=`#FFFFFF`）。
 *
 * 本用例锁定修复契约：按 44dp 精确测量后，球体与图标都必须有非零尺寸。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContinueReadingBallMeasureTest {

    @After
    fun tearDown() {
        AppSkin.setDark(false)
    }

    @Test
    fun `ball measures itself and its content at 44dp`() {
        AppSkin.setDark(false)
        val context = RuntimeEnvironment.getApplication()
        val ball = ContinueReadingBall(context)
        val size = (ContinueReadingBall.DIAMETER_DP * context.resources.displayMetrics.density).toInt()

        val spec = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        ball.measure(spec, spec)

        assertEquals("球体视觉尺寸 44dp（原版 116px @420dpi）", size, ball.measuredWidth)
        assertEquals(size, ball.measuredHeight)

        // 关键断言：内部圆球容器必须被测量（修复前为 0）。
        assertTrue("内部圆球容器未被测量（旧 onMeasure 缺陷）", ball.childCount == 1)
        val circle = ball.getChildAt(0)
        assertTrue("内部圆球宽为 0，悬浮球不可见", circle.measuredWidth > 0)
        assertTrue("内部圆球高为 0，悬浮球不可见", circle.measuredHeight > 0)

        // 书本图标同样必须有非零尺寸。
        val icon = (circle as ViewGroup).getChildAt(0)
        assertTrue("书本图标未测量", icon.measuredWidth > 0 && icon.measuredHeight > 0)
    }

    @Test
    fun `floating ball shows on home shelf mine only`() {
        assertTrue(FloatingBallPolicy.isVisible("HOME"))
        assertTrue(FloatingBallPolicy.isVisible("SHELF"))
        assertTrue(FloatingBallPolicy.isVisible("MINE"))
        assertTrue(!FloatingBallPolicy.isVisible("CATEGORY"))
    }

    @Test
    fun `floating ball color matches measured original FC7B3B`() {
        // 原版 010 实测 (990,2183)=#FC7B3B（ACC-final-001 V-HOME-05 同值）。
        assertEquals(0xFFFC7B3B.toInt(), ContinueReadingBall.ORANGE)
    }
}
