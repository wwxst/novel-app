package com.example.novelreplica.feature.reader.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P12 / task-31：听书悬浮球规格回归（纯 JVM，无 Android 依赖）。
 *
 * 证据：原版 023（菜单展开）实测球 bbox `(891,1874)–(1037,2020)`、147×147px、深棕 `#715E40`
 * + 暖白「听」；原版 022（菜单收起）/024（目录）无球。
 */
class ReaderTtsBallSpecTest {

    private val density = 2.625f

    @Test
    fun constants_matchOriginal023Evidence() {
        assertEquals("球径 56dp = 原版 147px", 56, ReaderTtsBallSpec.DIAMETER_DP)
        assertEquals("距右 16dp（1080−1038=42px）", 16, ReaderTtsBallSpec.MARGIN_END_DP)
        assertEquals("距底 144dp（2400−2021=379px）", 144, ReaderTtsBallSpec.MARGIN_BOTTOM_DP)
        assertEquals("球底深棕", 0xFF715E40.toInt(), ReaderTtsBallSpec.BALL_COLOR)
        assertEquals("「听」暖白", 0xFFFFF1E0.toInt(), ReaderTtsBallSpec.GLYPH_COLOR)
        assertEquals("图标为「听」字（不是耳机图形）", "听", ReaderTtsBallSpec.GLYPH)
    }

    @Test
    fun bounds_reproduceOriginalBallBboxWithin2Px() {
        val bounds = ReaderTtsBallSpec.bounds(1080, 2400, density)
        assertEquals("原版左缘 891", 891.0, bounds.left.toDouble(), 2.0)
        assertEquals("原版上缘 1874", 1874.0, bounds.top.toDouble(), 2.0)
        assertEquals("原版右缘（开区间）1038", 1038.0, bounds.right.toDouble(), 2.0)
        assertEquals("原版下缘（开区间）2021", 2021.0, bounds.bottom.toDouble(), 2.0)
        assertEquals("147px", 147, bounds.width)
        assertEquals("147px", 147, bounds.height)
    }

    @Test
    fun ballOnlyVisibleWhenMenuOpen() {
        assertTrue("菜单展开（原版 023）才显示", ReaderTtsBallSpec.isVisible(menuOpen = true))
        assertFalse("菜单收起（原版 022）不显示", ReaderTtsBallSpec.isVisible(menuOpen = false))
    }

    @Test
    fun ballDoesNotOverlapShellContinueReadingBall() {
        // app-shell 的「继续阅读」橙色球（首页/我的/书架）：44dp、距右 12dp、距底 60dp（010/015 实测）。
        val shellBallSize = Math.round(44 * density)
        val shellRight = 1080 - Math.round(12 * density)
        val shellBottom = 2400 - Math.round(60 * density)
        val shellTop = shellBottom - shellBallSize
        val readerBall = ReaderTtsBallSpec.bounds(1080, 2400, density)
        assertTrue(
            "听书球（阅读器页）与继续阅读球（首页/我的/书架）不得重叠",
            readerBall.bottom <= shellTop
        )
    }

    @Test
    fun differentDensityKeeps56Dp() {
        assertEquals("mdpi 56px", 56, ReaderTtsBallSpec.diameterPx(1f))
        assertEquals("420dpi 147px", 147, ReaderTtsBallSpec.diameterPx(2.625f))
        assertEquals("480dpi 168px", 168, ReaderTtsBallSpec.diameterPx(3f))
    }
}
