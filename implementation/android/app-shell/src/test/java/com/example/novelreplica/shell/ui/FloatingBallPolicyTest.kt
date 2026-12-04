package com.example.novelreplica.shell.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 悬浮球显示策略单测（task-23 / VS-P2-03）。
 *
 * 原版实测：首页 010 / 我的 015 / 书架 053、014 有悬浮球；分类页与二级页没有。
 * 策略纯函数化，避免在各 Fragment 里散落判断。
 */
class FloatingBallPolicyTest {

    @Test
    fun visibleOnHomeShelfMine() {
        assertTrue(FloatingBallPolicy.isVisible("HOME"))
        assertTrue(FloatingBallPolicy.isVisible("SHELF"))
        assertTrue(FloatingBallPolicy.isVisible("MINE"))
    }

    @Test
    fun hiddenOnCategoryAndUnknown() {
        assertFalse(FloatingBallPolicy.isVisible("CATEGORY"))
        assertFalse(FloatingBallPolicy.isVisible(""))
        assertFalse(FloatingBallPolicy.isVisible("READER"))
    }

    @Test
    fun ballGeometry_matchesMeasured116px() {
        // 原版 116×116px @420dpi = 44dp；右距 32px ≈ 12dp；球底距底栏上沿 44px ≈ 16dp（+44dp 底栏）。
        org.junit.Assert.assertEquals(44, ContinueReadingBall.DIAMETER_DP)
        org.junit.Assert.assertEquals(12, ContinueReadingBall.MARGIN_END_DP)
        org.junit.Assert.assertEquals(60, ContinueReadingBall.MARGIN_BOTTOM_DP)
    }
}
