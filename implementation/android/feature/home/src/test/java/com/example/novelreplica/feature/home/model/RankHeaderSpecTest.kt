package com.example.novelreplica.feature.home.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 完整榜单顶部装饰规格单测（task-28 / V-RANK-01/02）。
 *
 * 原版 031 顶部装饰在 v2 对照里完全缺失（复刻纯白、无桂冠），是 changed_gt8% 持平
 * 在 29.67% 的主因之一。本测试把「实测采样色 + 桂冠几何 + 头部高度」固化为契约，
 * 防止后续修改把装饰又删回白底。
 */
class RankHeaderSpecTest {

    @Test
    fun `horizontal gradient stops match measured original samples`() {
        val stops = RankHeaderSpec.HORIZONTAL_STOPS
        assertEquals("原版 031 横向采样为 5 段", 5, stops.size)
        // 031 y=20 行实测：(10,20)=#FFF9F9 … (1070,20)=#DAEDF6
        assertEquals(0xFFFFF9F9.toInt(), stops.first())
        assertEquals(0xFFFEFCFD.toInt(), stops[1])
        assertEquals(0xFFF0F9FE.toInt(), stops[2])
        assertEquals(0xFFE7F3FF.toInt(), stops[3])
        assertEquals(0xFFDAEDF6.toInt(), stops.last())
        // 左暖右冷：首段偏暖白（R 最高、R≥B），末段偏淡蓝（B>G）。
        val first = stops.first()
        val last = stops.last()
        val r0 = first ushr 16 and 0xFF
        val g0 = first ushr 8 and 0xFF
        val b0 = first and 0xFF
        val r1 = last ushr 16 and 0xFF
        val g1 = last ushr 8 and 0xFF
        val b1 = last and 0xFF
        assertTrue(r0 > r1)
        assertTrue(g0 > g1)
        assertTrue("首段为暖白（R≥G=B）", r0 >= g0 && g0 >= b0 - 1)
        assertTrue("末段为淡蓝（B>G）", b1 > g1)
    }

    @Test
    fun `peach glow and laurel gold match measured palette`() {
        // 原版 031 (880,200)=#F5D5AD 暖桃色光晕。
        assertEquals(0xFFF5D5AD.toInt(), RankHeaderSpec.PEACH_GLOW)
        // 桂冠金色与 token_brand_gold 同系（R>G>B 的暖金）。
        val gold = RankHeaderSpec.LAUREL_GOLD
        val r = gold ushr 16 and 0xFF
        val g = gold ushr 8 and 0xFF
        val b = gold and 0xFF
        assertTrue("桂冠应为金色（R>G>B）", r > g && g > b)
        assertTrue("桂冠叶数应 ≥5（原版目测 6 片/支）", RankHeaderSpec.LAUREL_LEAVES_PER_BRANCH >= 5)
    }

    @Test
    fun `laurels are mirrored around the title center`() {
        val width = 1080
        val left = RankHeaderSpec.leftLaurelCenterX(width)
        val right = RankHeaderSpec.rightLaurelCenterX(width)
        assertTrue("左桂冠应在左半屏", left < width / 2f)
        assertTrue("右桂冠应在右半屏", right > width / 2f)
        assertEquals("左右桂冠应关于屏心镜像", width / 2f, (left + right) / 2f, 0.01f)
        assertNotEquals(left, right)
        // 原版 031 桂冠约在 y≈246px / 410px 头部。
        assertTrue(abs(RankHeaderSpec.laurelCenterY(410) - 246f) < 1f)
    }

    @Test
    fun `header keeps measured 156dp and 32sp title`() {
        assertEquals(156, RankHeaderSpec.HEIGHT_DP)
        assertEquals(32f, RankHeaderSpec.TITLE_SP, 0.01f)
        assertEquals(14f, RankHeaderSpec.SUBTITLE_SP, 0.01f)
        assertTrue(RankHeaderSpec.matchesMeasuredHeader(156, 32f))
        assertTrue(!RankHeaderSpec.matchesMeasuredHeader(150, 32f))
        assertTrue(!RankHeaderSpec.matchesMeasuredHeader(156, 30f))
        assertEquals(2, RankHeaderSpec.WAVE_COUNT)
    }
}
