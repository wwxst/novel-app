package com.example.novelreplica.feature.detail.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 详情「听书」胶囊几何（task-38 / P19，VS-P2-05 / B-07）。
 *
 * 判据：原版 028 帧色掩码 bbox `(911,70)–(1016,139)` = 106×70px（@420dpi）。
 */
class DetailListenPillSpecTest {

    private val density = 2.625f

    @Test
    fun pixelGeometry_matchesOriginal028() {
        assertEquals("宽 106px", 106, DetailListenPillSpec.widthPx(density))
        assertEquals("高 70px", 70, DetailListenPillSpec.heightPx(density))
        assertEquals("距顶 70px", 70, DetailListenPillSpec.topMarginPx(density))
        assertEquals("距右 63px", 63, DetailListenPillSpec.endMarginPx(density))
    }

    @Test
    fun dpValues_areConsistentAtOtherDensities() {
        assertEquals(40, DetailListenPillSpec.widthPx(1f))
        assertEquals(27, DetailListenPillSpec.heightPx(1f))
        assertTrue(DetailListenPillSpec.widthPx(3f) > DetailListenPillSpec.widthPx(2f))
    }

    @Test
    fun radius_isHalfOfHeight_soShapeIsPill() {
        assertEquals(DetailListenPillSpec.HEIGHT_DP / 2f, DetailListenPillSpec.radiusDp(), 0.0001f)
        assertEquals(13.35f, DetailListenPillSpec.radiusDp(), 0.0001f)
    }

    @Test
    fun textSize_staysAtWave2Value() {
        assertEquals(13f, DetailListenPillSpec.TEXT_SP, 0.0001f)
    }
}
