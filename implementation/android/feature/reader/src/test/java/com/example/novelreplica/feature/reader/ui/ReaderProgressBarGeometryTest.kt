package com.example.novelreplica.feature.reader.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 章节进度条几何（task-23 / VS-P2-08：胶囊轨道 + 白色滑块）。
 *
 * 只测纯函数 [ReaderChapterProgressBar.progressForTouch]，不依赖 View 测量：
 * 滑块圆心可到达 0%/100%，中点四舍五入到 half 量程，越界裁剪。
 */
class ReaderProgressBarGeometryTest {

    private val width = 1000f
    private val radius = 42f // 32dp 滑块在 2.625 密度下 ≈ 84px 直径

    @Test
    fun geometryConstants_matchOriginal() {
        assertEquals(19.8f, ReaderChapterProgressBar.TRACK_HEIGHT_DP, 0.001f)
        assertEquals(32f, ReaderChapterProgressBar.THUMB_DIAMETER_DP, 0.001f)
        assertEquals(1000, ReaderChapterProgressBar.DEFAULT_MAX)
    }

    @Test
    fun touchAtTrackStart_isZero() {
        assertEquals(
            0,
            ReaderChapterProgressBar.progressForTouch(radius, width, radius, max = 29)
        )
    }

    @Test
    fun touchAtTrackEnd_isMax() {
        assertEquals(
            29,
            ReaderChapterProgressBar.progressForTouch(width - radius, width, radius, max = 29)
        )
    }

    @Test
    fun touchAtMiddle_isHalfMax() {
        val middle = width / 2f
        assertEquals(
            15,
            ReaderChapterProgressBar.progressForTouch(middle, width, radius, max = 30)
        )
    }

    @Test
    fun touchOutside_isClamped() {
        assertEquals(0, ReaderChapterProgressBar.progressForTouch(-200f, width, radius, max = 29))
        assertEquals(
            29,
            ReaderChapterProgressBar.progressForTouch(width + 500f, width, radius, max = 29)
        )
    }

    @Test
    fun invalidWidthOrMax_returnsZero() {
        assertEquals(0, ReaderChapterProgressBar.progressForTouch(10f, 0f, radius, max = 10))
        assertEquals(0, ReaderChapterProgressBar.progressForTouch(10f, width, radius, max = 0))
    }
}
