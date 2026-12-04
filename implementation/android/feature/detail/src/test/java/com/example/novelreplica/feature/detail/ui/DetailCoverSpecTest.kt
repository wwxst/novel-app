package com.example.novelreplica.feature.detail.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 详情封面比例回归单测（task-28 / V-DETAIL-04）。
 *
 * 原版 028 实测：书封 bbox x358–721 / y175–657 = **364×484px**（≈138.7×184.4dp = 3:4）。
 * 复刻此前为 2:3（139×208dp），`visual-comparison-v2` 实测复刻 361×541，与缺口登记一致。
 *
 * 本测试锁定：尺寸常量、3:4 比例、与原版 px 尺寸的换算误差，以及「不得回退 2:3」。
 */
class DetailCoverSpecTest {

    /** 原版参考机 1dp = 2.625px（1080×2400 @420dpi）。 */
    private val pxPerDp = 2.625f

    @Test
    fun `cover size matches measured original 364x484 px`() {
        assertEquals(139, DetailCoverView.COVER_WIDTH_DP)
        assertEquals(185, DetailCoverView.COVER_HEIGHT_DP)
        // 原版 364×484px ÷2.625 ≈ 138.7×184.4dp；常量取整后误差 ≤2px。
        assertTrue(
            "封面宽换算误差过大",
            abs(DetailCoverView.COVER_WIDTH_DP * pxPerDp - 364f) <= 2f
        )
        assertTrue(
            "封面高换算误差过大",
            abs(DetailCoverView.COVER_HEIGHT_DP * pxPerDp - 484f) <= 3f
        )
    }

    @Test
    fun `cover ratio is three to four and no longer two to three`() {
        val ratio = DetailCoverView.COVER_WIDTH_DP.toFloat() / DetailCoverView.COVER_HEIGHT_DP
        assertTrue("封面比例应为 3:4（原版 028 实测）", abs(ratio - 3f / 4f) < 0.01f)
        assertTrue("封面比例不得回退为 2:3", abs(ratio - 2f / 3f) > 0.05f)
    }

    @Test
    fun `cover top offset uses measured y175 px`() {
        // 原版 028：封面顶 y=175px ≈ 66.7dp，故取 67dp。
        assertEquals(67, DetailScreenView.COVER_TOP_MARGIN_DP)
        assertTrue(
            "封面顶位置换算误差过大",
            abs(DetailScreenView.COVER_TOP_MARGIN_DP * pxPerDp - 175f) <= 3f
        )
    }
}
